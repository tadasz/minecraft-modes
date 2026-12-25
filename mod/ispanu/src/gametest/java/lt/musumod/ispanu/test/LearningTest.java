package lt.musumod.ispanu.test;

import static lt.musumod.ispanu.AnswerCheck.ArticleUse;
import static lt.musumod.ispanu.AnswerCheck.Match;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import lt.musumod.ispanu.AnswerCheck;
import lt.musumod.ispanu.Game;
import lt.musumod.ispanu.Learner;
import lt.musumod.ispanu.ProgressStore;
import lt.musumod.ispanu.Settings;
import lt.musumod.ispanu.Word;
import lt.musumod.ispanu.WordBook;
import lt.musumod.ispanu.WordList;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Atsakymu tikrinimas, kartojimo tvarkarastis, zodziu failai ir issaugojimas. */
public class LearningTest {
	private static final ZoneId ZONE = ZoneId.of("Europe/Vilnius");

	private static long at(int day, int hour) {
		return LocalDateTime.of(2026, 3, 1, hour, 0).plusDays(day - 1).atZone(ZONE).toInstant().toEpochMilli();
	}

	private static void match(GameTestHelper helper, String id, String typed, Match expected) {
		WordList words = Game.get().words();
		helper.assertValueEqual(AnswerCheck.check(words.get(id), typed, words).match(), expected, id + " <- " + typed);
	}

	@GameTest
	public void wordFilesAreClean(GameTestHelper helper) {
		helper.assertValueEqual(Game.get().words().problems(), List.of(), "zodziu failu klaidos");
		helper.assertValueEqual(Game.get().targets().problems(), List.of(), "taikiniu klaidos");
		long world = Game.get().words().all().stream().filter(w -> !w.school()).count();
		helper.assertTrue(world >= 100, "per mazai zodziu: " + world);
		for (Word word : Game.get().words().all()) {
			helper.assertTrue(AnswerCheck.check(word, word.full(), Game.get().words()).match() == Match.EXACT, "nepriimta: " + word.full());
			for (String s : word.synonyms()) helper.assertTrue(AnswerCheck.check(word, s, Game.get().words()).accepted(), "nepriimtas sinonimas " + s);
		}
		helper.succeed();
	}

	@GameTest
	public void answersAreForgiving(GameTestHelper helper) {
		match(helper, "arbol", "árbol", Match.EXACT);
		match(helper, "arbol", "  El ÁRBOL! ", Match.EXACT);
		match(helper, "arbol", "arbol", Match.ACCENT);
		match(helper, "arbol", "a\u0301rbol", Match.EXACT); // kirtis atskiru simboliu, kaip is macOS
		match(helper, "arbol", "abrol", Match.TYPO);
		match(helper, "arbol", "arboles", Match.TYPO);
		match(helper, "patata", "papa", Match.EXACT);
		match(helper, "araña", "araña", Match.EXACT);
		match(helper, "araña", "arana", Match.ENYE);
		match(helper, "araña", "la arana", Match.ENYE);
		match(helper, "seta", "champinon", Match.ENYE);
		helper.succeed();
	}

	@GameTest
	public void wrongAnswersStayWrong(GameTestHelper helper) {
		match(helper, "gato", "pato", Match.TYPO); // pato sarase nera, todel tai tik klaidele
		match(helper, "palo", "pala", Match.WRONG);
		match(helper, "pala", "palo", Match.WRONG);
		match(helper, "padre", "papa", Match.ACCENT); // papá, nors papa yra ir bulvė
		match(helper, "pez", "pescado", Match.WRONG);
		match(helper, "pan", "pa", Match.CLOSE);
		match(helper, "sol", "sal", Match.CLOSE);
		match(helper, "arbol", "labas", Match.WRONG);
		match(helper, "arbol", "", Match.WRONG);
		helper.succeed();
	}

	@GameTest
	public void articlesAreOptional(GameTestHelper helper) {
		WordList words = Game.get().words();
		helper.assertValueEqual(AnswerCheck.check(words.get("vaca"), "vaca", words).article(), ArticleUse.NONE, "be artikelio");
		helper.assertValueEqual(AnswerCheck.check(words.get("vaca"), "la vaca", words).article(), ArticleUse.RIGHT, "la vaca");
		helper.assertValueEqual(AnswerCheck.check(words.get("vaca"), "el vaca", words).article(), ArticleUse.WRONG, "el vaca");
		helper.assertTrue(AnswerCheck.check(words.get("vaca"), "el vaca", words).accepted(), "blogas artikelis nebaudziamas");
		helper.assertValueEqual(AnswerCheck.check(words.get("agua"), "el agua", words).article(), ArticleUse.RIGHT, "el agua");
		helper.assertValueEqual(AnswerCheck.check(words.get("agua"), "la agua", words).article(), ArticleUse.WRONG, "la agua");
		helper.assertValueEqual(words.get("arbol").masked(), "el á _ _ _ _", "uzuomina");
		helper.succeed();
	}

	@GameTest
	public void reviewsFollowRealTime(GameTestHelper helper) {
		Word word = Game.get().words().get("arbol");
		Learner l = new Learner();
		long now = at(2, 19);
		helper.assertValueEqual(l.hint(word), Learner.Hint.FULL, "naujas rodomas visas");
		helper.assertValueEqual(l.success(word, false, now, ZONE), Settings.BIG_MULTIPLIER, "naujas");
		helper.assertValueEqual(l.hint(word), Learner.Hint.LETTER, "antra karta tik raide");

		helper.assertValueEqual(l.status(word, now + Settings.FIRST_REVIEW - 1), Learner.Status.READY, "po 9 min.");
		now += Settings.FIRST_REVIEW;
		helper.assertValueEqual(l.status(word, now), Learner.Status.DUE, "po 10 min.");
		helper.assertValueEqual(l.success(word, false, now, ZONE), Settings.BIG_MULTIPLIER, "kartotinas");
		helper.assertValueEqual(l.hint(word), Learner.Hint.NONE, "trecia karta be uzuominos");

		// Kita diena, net jei nepraejo 24 valandos; tada 3, 7, 16 ir 35 dienos
		int day = 2 + Settings.REVIEW_DAYS[0];
		for (int next : new int[] {Settings.REVIEW_DAYS[1], Settings.REVIEW_DAYS[2], Settings.REVIEW_DAYS[3]}) {
			helper.assertValueEqual(l.status(word, at(day, 3)) == Learner.Status.DUE, false, day + " d. 3 val.");
			helper.assertValueEqual(l.status(word, at(day, 15)), Learner.Status.DUE, day + " d. 15 val.");
			l.success(word, false, at(day, 15), ZONE);
			day += next;
		}
		helper.assertTrue(l.learned(word), "ismoktas");
		helper.assertValueEqual(l.status(word, at(day - 1, 15)), Learner.Status.READY, "dar nereikia kartoti");
		helper.succeed();
	}

	@GameTest
	public void mistakesBringWordBackSooner(GameTestHelper helper) {
		Word word = Game.get().words().get("arbol");
		Learner l = new Learner();
		Learner.Progress p = new Learner.Progress();
		p.stage = 4;
		p.due = at(5, 4);
		l.words.put(word.id(), p);
		long now = at(5, 15);
		helper.assertFalse(l.help(word, now), "pirma pagalba tik raide");
		helper.assertValueEqual(l.hint(word), Learner.Hint.LETTER, "raide");
		helper.assertValueEqual(p.lapses, 0, "dar ne klaida");
		helper.assertTrue(l.help(word, now), "antra pagalba parodo zodi");
		helper.assertValueEqual(p.stage, 2, "etapas sumazejo");
		helper.assertValueEqual(l.success(word, true, now, ZONE), Settings.SMALL_MULTIPLIER, "perrasymas po parodymo – 3x");
		helper.assertValueEqual(p.stage, 2, "perrasymas nekelia etapo");
		helper.assertValueEqual(l.status(word, now + Settings.FIRST_REVIEW), Learner.Status.DUE, "grizta po 10 min.");

		// Su viena raide – pilnas bonusas, bet kartoti jau rytoj
		now += Settings.FIRST_REVIEW;
		l.help(word, now);
		helper.assertValueEqual(l.success(word, false, now, ZONE), Settings.BIG_MULTIPLIER, "su raide");
		helper.assertValueEqual(p.stage, 2, "etapas nepakito");
		helper.assertValueEqual(l.status(word, at(6, 15)), Learner.Status.DUE, "rytoj");
		helper.succeed();
	}

	@GameTest
	public void sameWordCannotBeFarmed(GameTestHelper helper) {
		Word word = Game.get().words().get("piedra");
		Learner l = new Learner();
		long now = at(2, 12);
		l.success(word, false, now, ZONE);
		helper.assertFalse(l.promptable(word, now + Settings.BONUS_TIME), "iskart po bonuso");
		helper.assertTrue(l.promptable(word, now + Settings.SMALL_BONUS_EVERY), "po 5 min. galima 3x");
		int stage = l.progress(word).stage;
		long due = l.progress(word).due;
		helper.assertValueEqual(l.success(word, false, now + Settings.SMALL_BONUS_EVERY, ZONE), Settings.SMALL_MULTIPLIER, "ankstyvas kartojimas");
		helper.assertValueEqual(l.progress(word).stage, stage, "ankstyvas nekelia etapo");
		helper.assertValueEqual(l.progress(word).due, due, "ankstyvas nekeicia laiko");
		Word table = Game.get().words().get("mesa");
		l.success(table, false, now, ZONE);
		helper.assertFalse(l.promptable(table, now + Settings.SMALL_BONUS_EVERY), "zodis be galios be reikalo neklausiamas");
		helper.succeed();
	}

	@GameTest
	public void progressSurvivesRestart(GameTestHelper helper) throws IOException {
		Path folder = Files.createTempDirectory("ispanu-test");
		UUID id = UUID.randomUUID();
		Word word = Game.get().words().get("araña");
		Learner before = new Learner();
		before.name = "Testuotojas_ąž";
		before.success(word, false, at(2, 12), ZONE);
		before.help(word, at(2, 13));
		before.bank(word);
		new ProgressStore(folder).save(id, before);

		Learner after = new ProgressStore(folder).load(id);
		helper.assertValueEqual(after.name, "Testuotojas_ąž", "vardas");
		helper.assertValueEqual(after.progress(word).stage, 1, "etapas");
		helper.assertValueEqual(after.progress(word).due, before.progress(word).due, "laikas");
		helper.assertValueEqual(after.progress(word).lapses, 1, "klaidos");
		helper.assertTrue(after.progress(word).banked, "laukiantis bonusas");

		// Sugadintas failas nedingsta
		Files.writeString(folder.resolve(id + ".json"), "{sugadinta");
		helper.assertTrue(new ProgressStore(folder).load(id).words.isEmpty(), "pradeda is naujo");
		try (var files = Files.list(folder)) {
			helper.assertTrue(files.anyMatch(f -> f.toString().contains("sugadintas")), "kopija liko");
		}
		helper.succeed();
	}

	@GameTest
	public void schoolFileIsEasyToEdit(GameTestHelper helper) {
		String text = "\uFEFF# Šeima\r\nla tía / la tita = teta\r\nhola - labas\r\n\r\nblogai\r\nla vaca = karvė\r\nel lápiz\t=\tpieštukas\r\nel fin de semana = savaitgalis";
		WordList list = WordList.parse("la | vaca | karvė | | gyvunas:cow", text);
		helper.assertValueEqual(list.all().size(), 5, "zodziu skaicius");
		helper.assertValueEqual(list.get("tia").full(), "la tía", "artikelis");
		helper.assertTrue(AnswerCheck.check(list.get("tia"), "tita", list).accepted(), "sinonimas");
		helper.assertValueEqual(list.get("hola").lithuanian(), "labas", "su bruksniu");
		helper.assertTrue(AnswerCheck.check(list.get("fin de semana"), "el fin de semana", list).accepted(), "keli zodziai");
		helper.assertValueEqual(list.problems().size(), 2, "klaidos: " + list.problems());
		helper.assertTrue(list.problems().getFirst().contains("5 eilutė"), "eilutes numeris: " + list.problems());
		helper.succeed();
	}

	@GameTest
	public void wordBookHidesDueAnswers(GameTestHelper helper) {
		WordList words = Game.get().words();
		Learner l = new Learner();
		long now = at(2, 12);
		l.success(words.get("arbol"), false, now, ZONE);
		String learning = WordBook.body(WordBook.Page.MOKAUSI, l, words, now).getString();
		helper.assertTrue(learning.contains("medis = el árbol"), learning);
		String due = WordBook.body(WordBook.Page.KARTOTI, l, words, now + Settings.FIRST_REVIEW).getString();
		helper.assertTrue(due.contains("medis") && !due.contains("árbol"), due);
		String report = String.join("\n", WordBook.report(l, words, now));
		helper.assertTrue(report.contains("dar mokosi 1"), report);
		helper.succeed();
	}
}
