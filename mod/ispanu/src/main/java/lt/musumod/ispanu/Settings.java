package lt.musumod.ispanu;

/**
 * ČIA KEISK SKAIČIUS. Visos lengvai keičiamos režimo reikšmės yra tik šiame faile.
 *
 * Pakeitęs paleisk testus (./gradlew :ispanu:build). Testai patys ima reikšmes iš čia, todėl
 * pakeisti 10 į 20 galima drąsiai. Laikas skaičiuojamas milisekundėmis: 1000 = 1 sekundė.
 * Pabraukimas skaičiuje (30_000) nieko nereiškia, tik padeda skaityti.
 */
public final class Settings {
	public static final long SECOND = 1_000;
	public static final long MINUTE = 60 * SECOND;

	// ---------- Bonusas ----------

	/** Kiek kartų daugiau grobio ar žalos duoda naujas arba kartotinas žodis. */
	public static final int BIG_MULTIPLIER = 10;
	/** Kiek kartų daugiau duoda žodis, kurį kartoti dar anksti arba kurio atsakymas ką tik parodytas. */
	public static final int SMALL_MULTIPLIER = 3;
	/** Kiek laiko galioja bonusas. */
	public static final long BONUS_TIME = 30 * SECOND;
	/** Kas kiek laiko tas pats žodis gali duoti mažąjį daugiklį. Turi būti ilgiau už BONUS_TIME. */
	public static final long SMALL_BONUS_EVERY = 5 * MINUTE;

	// ---------- Patirties taškai už atsakymą ----------

	public static final int XP_BIG = 8;
	public static final int XP_SMALL = 2;
	/** Papildomai, jei parašytas teisingas artikelis. */
	public static final int XP_ARTICLE = 3;

	// ---------- Kartojimas ----------

	/** Po kiek laiko pirmą kartą kartoti naują arba pamirštą žodį. */
	public static final long FIRST_REVIEW = 10 * MINUTE;
	/** Po kiek dienų kartoti vėliau: rytoj, po 3 dienų, po savaitės ir t. t. Paskutinis skaičius kartojasi. */
	public static final int[] REVIEW_DAYS = {1, 3, 7, 16, 35};
	/** Kelintą valandą prasideda nauja mokymosi diena. */
	public static final int NEW_DAY_HOUR = 4;

	// ---------- Užuominos ir priešai ----------

	/** Kiek laiko dar galima atsakyti nusisukus nuo daikto. */
	public static final long PROMPT_TIME = 30 * SECOND;
	/** Kiek laiko priešas stovi sustingęs. */
	public static final long FREEZE_TIME = 5 * SECOND;
	/** Kas kiek laiko žaidėjas gali sustingdyti kitą priešą. */
	public static final long FREEZE_COOLDOWN = 45 * SECOND;
	/** Iš kiek blokų atstumo atpažįstamas blokas ir gyvūnas ar priešas. */
	public static final double BLOCK_RANGE = 6;
	public static final double ENTITY_RANGE = 16;

	// ---------- Klausimai pokalbyje ----------

	/** Kas kiek laiko užduodamas neprivalomas klausimas. */
	public static final long QUESTION_EVERY = 4 * MINUTE;
	/** Kiek laiko laukiama atsakymo. */
	public static final long QUESTION_TIME = 90 * SECOND;

	private Settings() {
	}
}
