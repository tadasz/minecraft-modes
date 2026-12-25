package lt.musumod.ispanu;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Zaidejui rodomi tekstai. */
final class Texts {
	private Texts() {
	}

	static List<Component> welcome() {
		return List.of(
				text("¡Hola! Čia ispaniški žodžiai duoda galių.", ChatFormatting.GOLD),
				text("Pažiūrėk į medį, akmenį, gyvūną ar priešą ir pokalbyje (T) parašyk jo pavadinimą ispaniškai.", ChatFormatting.WHITE),
				text("Naujas arba kartotinas žodis – " + Settings.BIG_MULTIPLIER + "×, mokamas – " + Settings.SMALL_MULTIPLIER
						+ "×. Galia veikia " + Settings.BONUS_TIME / Settings.SECOND + " s ir tik tam daiktui.", ChatFormatting.WHITE),
				text("Nežinai? Parašyk ? ir gausi pagalbą. Žodžių knyga: klavišas G arba /zodziai.", ChatFormatting.GRAY));
	}

	private static Component hintText(Learner learner, Session.Prompt prompt) {
		Word word = prompt.word;
		return switch (prompt.revealed ? Learner.Hint.FULL : learner.hint(word)) {
			case FULL -> spanish(word);
			case LETTER -> text(word.masked(), ChatFormatting.AQUA);
			case NONE -> text("ispaniškai?", ChatFormatting.AQUA);
		};
	}

	static Component prompt(Learner learner, Session.Prompt prompt, long now) {
		Learner.Status status = learner.status(prompt.word, now);
		boolean full = !prompt.revealed && (status == Learner.Status.NEW || status == Learner.Status.DUE);
		String reward = !prompt.word.hasPower() || prompt.question ? "" : "  (" + (full ? Settings.BIG_MULTIPLIER : Settings.SMALL_MULTIPLIER) + "×)";
		return text(prompt.word.lithuanian() + " = ", ChatFormatting.WHITE)
				.append(hintText(learner, prompt)).append(text(reward, ChatFormatting.GOLD));
	}

	/** Pagalba po klaidos arba "?". */
	static Component hintLine(Learner learner, Session.Prompt prompt) {
		boolean full = prompt.revealed || learner.hint(prompt.word) == Learner.Hint.FULL;
		return text(full ? "Perrašyk: " : "Pagalba: ", ChatFormatting.YELLOW)
				.append(text(prompt.word.lithuanian() + " = ", ChatFormatting.WHITE)).append(hintText(learner, prompt));
	}

	static Component question(Learner learner, Session.Prompt prompt) {
		String start = learner.progress(prompt.word).stage == 0 ? "Naujas žodis, perrašyk: " : "Ar prisimeni? ";
		return text("❓ " + start, ChatFormatting.LIGHT_PURPLE)
				.append(text(prompt.word.lithuanian() + " = ", ChatFormatting.WHITE)).append(hintText(learner, prompt))
				.append(text("  (gali ir neatsakyti)", ChatFormatting.DARK_GRAY));
	}

	/** Visada rodo taisyklinga forma su artikeliu ir, jei reikia, viena trumpa pataisa. */
	static Component correct(Word word, AnswerCheck.Result result) {
		MutableComponent line = text("✔ ", ChatFormatting.GREEN)
				.append(result.match() == AnswerCheck.Match.ENYE ? markEnye(word) : spanish(word))
				.append(text(" = " + word.lithuanian(), ChatFormatting.WHITE));
		String note = switch (result.match()) {
			case ACCENT -> result.synonym() ? "" : "nepamiršk kirčio ženklo";
			case ENYE -> "n ir ñ yra skirtingos raidės";
			case TYPO -> "įsižiūrėk, kaip rašoma";
			default -> "";
		};
		if (result.synonym()) note = "„" + result.answer() + "“ irgi tinka";
		if (result.article() == AnswerCheck.ArticleUse.WRONG) note = "artikelis čia „" + word.article() + "“";
		if (word.article().equals("el") && word.feminine()) note += (note.isEmpty() ? "" : "; ") + "daugiskaita: las " + word.spanish() + "s";
		if (result.article() == AnswerCheck.ArticleUse.RIGHT) note += (note.isEmpty() ? "" : "; ") + "puiku, su artikeliu!";
		return note.isEmpty() ? line : line.append(text("  " + note, ChatFormatting.YELLOW));
	}

	private static Component markEnye(Word word) {
		MutableComponent out = Component.empty();
		for (String c : word.full().split("")) out.append(text(c, c.equals("ñ") ? ChatFormatting.RED : ChatFormatting.AQUA));
		return out;
	}

	static Component banked(Word word) {
		return text("Dovana palauks: " + Settings.BIG_MULTIPLIER + "× įsijungs, kai kitą kartą kasi, medžiosi ar kausiesi (" + word.lithuanian() + ").", ChatFormatting.GOLD);
	}

	static Component bonus(Word word, int multiplier, long left) {
		return text(word.full() + "  " + multiplier + "×  " + Math.max(0, (left + 999) / 1000) + " s", ChatFormatting.WHITE);
	}

	static Component milestone(String player, long count) {
		return text("★ " + player + " jau moka ispaniškų žodžių: " + count + "!", ChatFormatting.GOLD);
	}

	static Component spanish(Word word) {
		return text(word.full(), ChatFormatting.AQUA);
	}

	static MutableComponent text(String text, ChatFormatting color) {
		return Component.literal(text).withStyle(color);
	}
}
