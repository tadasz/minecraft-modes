package lt.musumod.ispanu;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

/** Vieno zaidejo mokymosi busena ir kartojimo tvarkarastis. Laikas visada paduodamas is isores. */
public final class Learner {
	/** Nuo sio etapo zodis laikomas ismoktu: prisimintas kita diena be uzuominos. */
	public static final int LEARNED_STAGE = 3;

	public enum Status { NEW, DUE, READY, RESTING }

	public enum Hint { FULL, LETTER, NONE }

	/** Issaugoma JSON faile; lauku vardu nekeisk. */
	public static final class Progress {
		/** 0 – dar nematytas; kiekvienas laiku prisimintas kartas prideda 1. */
		public int stage;
		public long due;
		public int correct;
		public int lapses;
		public long lastBonus;
		/** Prasyta papildomos uzuominos ir dar neatsakyta. */
		public boolean hinted;
		/** Bonusas uz atsakyta klausima laukia pirmo tinkamo bloko ar smugio. */
		public boolean banked;
	}

	public String name = "";
	public boolean welcomed;
	public Map<String, Progress> words = new LinkedHashMap<>();

	public Progress progress(Word word) {
		Progress p = words.get(word.id());
		return p == null ? new Progress() : p;
	}

	private Progress edit(Word word) {
		return words.computeIfAbsent(word.id(), k -> new Progress());
	}

	public Status status(Word word, long now) {
		Progress p = progress(word);
		if (p.stage == 0) return Status.NEW;
		if (now >= p.due) return Status.DUE;
		return now - p.lastBonus >= Settings.SMALL_BONUS_EVERY ? Status.READY : Status.RESTING;
	}

	/** Ar verta rodyti uzuomina: zodziai be galios klausiami tik tada, kai laikas mokytis. */
	public boolean promptable(Word word, long now) {
		return switch (status(word, now)) {
			case NEW, DUE -> true;
			case READY -> word.hasPower();
			case RESTING -> false;
		};
	}

	public Hint hint(Word word) {
		Progress p = progress(word);
		if (p.stage == 0) return Hint.FULL;
		if (p.stage == 1) return p.hinted ? Hint.FULL : Hint.LETTER;
		return p.hinted ? Hint.LETTER : Hint.NONE;
	}

	/**
	 * Klaida arba "?": pirma pirmoji raide, paskui visas zodis.
	 *
	 * @return true, jei atsakymas jau parodytas ir zodis grizta kartoti po FIRST_REVIEW
	 */
	public boolean help(Word word, long now) {
		Hint shown = hint(word);
		if (shown == Hint.FULL) return true;
		Progress p = edit(word);
		if (shown == Hint.NONE) {
			p.hinted = true;
			return false;
		}
		p.lapses++;
		p.stage = Math.max(1, p.stage - 2);
		p.hinted = false;
		p.due = now + Settings.FIRST_REVIEW;
		return true;
	}

	/**
	 * Teisingas atsakymas.
	 *
	 * @param revealed atsakymas ka tik buvo parodytas, todel tai perrasymas, o ne prisiminimas
	 * @return bonuso daugiklis
	 */
	public int success(Word word, boolean revealed, long now, ZoneId zone) {
		Status status = status(word, now);
		Progress p = edit(word);
		p.correct++;
		p.lastBonus = now;
		if (revealed && p.stage > 0) return Settings.SMALL_MULTIPLIER;
		if (status != Status.NEW && status != Status.DUE) return Settings.SMALL_MULTIPLIER; // ankstyvas kartojimas tvarkarascio nekeicia
		if (p.hinted) {
			p.hinted = false;
			p.due = dueAfter(Math.min(p.stage, 2), now, zone);
		} else {
			p.stage++;
			p.due = dueAfter(p.stage, now, zone);
		}
		return Settings.BIG_MULTIPLIER;
	}

	public void bank(Word word) {
		edit(word).banked = true;
	}

	public boolean takeBanked(Word word) {
		Progress p = words.get(word.id());
		if (p == null || !p.banked) return false;
		p.banked = false;
		return true;
	}

	/** Kada kartoti: 1 etapas – po FIRST_REVIEW, toliau pagal REVIEW_DAYS, ne valandomis, o kalendoriaus dienomis. */
	static long dueAfter(int stage, long now, ZoneId zone) {
		if (stage <= 1) return now + Settings.FIRST_REVIEW;
		LocalDate today = Instant.ofEpochMilli(now).atZone(zone).minusHours(Settings.NEW_DAY_HOUR).toLocalDate();
		int days = Settings.REVIEW_DAYS[Math.min(stage - 2, Settings.REVIEW_DAYS.length - 1)]; // 2 etapas – pirmas kartojimas dienomis
		return today.plusDays(days).atTime(Settings.NEW_DAY_HOUR, 0).atZone(zone).toInstant().toEpochMilli();
	}

	public boolean learned(Word word) {
		return progress(word).stage >= LEARNED_STAGE;
	}

	public boolean difficult(Word word) {
		Progress p = progress(word);
		return p.lapses >= 2 && p.stage < 4;
	}
}
