package lt.musumod.jura;

/**
 * VISOS LENGVAI KEIČIAMOS VERTĖS. Pradėk nuo čia.
 *
 * <p>Pakeitei skaičių – paleisk {@code scripts/deploy.sh jura} ir iš naujo serverį.
 * Laikas Minecraft skaičiuojamas tikais: 20 tikų = 1 sekundė, 1200 tikų = 1 minutė.
 * Skaičius su raide F gale (pvz. 8.0F) palik su F, su tašku (pvz. 140.0) – su tašku.
 */
public final class JuraSettings {
	public static final int SECOND = 20;
	public static final int MINUTE = 60 * SECOND;

	// ---- Dinozaurai -------------------------------------------------------------
	// HEALTH – gyvybės (žaidėjas turi 20 = 10 širdelių). DAMAGE – žala vienu kirčiu (zombis – 3).
	// SPEED – greitis (zombis – 0.23, vilkas – 0.3). Daugiau nei 0.5 jau beveik nepabėgama.
	// SIGHT – iš kiek blokų pastebi auką.

	public static final double REX_HEALTH = 140.0;
	public static final double REX_DAMAGE = 14.0;
	public static final double REX_SPEED = 0.27;
	public static final double REX_SIGHT = 48.0;
	/** Kiek laiko reikia nejudėti, kad tiranozauras žaidėjo nebematytų. */
	public static final int REX_STILL_TICKS = 2 * SECOND;
	/** Arčiau šio atstumo (blokais) jis žaidėją užuodžia, net jei tas nejuda. */
	public static final double REX_SMELL_RANGE = 4.0;

	public static final double RAPTOR_HEALTH = 22.0;
	public static final double RAPTOR_DAMAGE = 3.0;
	public static final double RAPTOR_SPEED = 0.33;
	public static final double RAPTOR_SIGHT = 40.0;
	/** Per kiek blokų raptoriai laikomi viena gauja. */
	public static final double RAPTOR_PACK_RANGE = 24.0;
	/** Žaidėją, kuriam liko tiek gyvybių ar mažiau, puola ir vienas raptorius. */
	public static final float RAPTOR_WEAK_PLAYER_HEALTH = 8.0F;
	/**
	 * Šuolio jėga. 0.52 pakelia apie 1,8 bloko: peršoka vieno bloko tvorą, bet ne dviejų.
	 * Nuo 0.62 peršoka ir dviejų – tada nepraeis testas raptorsCannotLeapTwoHighFence.
	 */
	public static final double RAPTOR_LEAP = 0.52;

	public static final double TRICERATOPS_HEALTH = 70.0;
	public static final double TRICERATOPS_DAMAGE = 9.0;
	public static final double TRICERATOPS_SPEED = 0.22;

	// ---- Sotumas (0–100) --------------------------------------------------------

	/** Žemiau šios ribos plėšrūnas alkanas ir puola. */
	public static final int HUNGRY_BELOW = 30;
	/** Kiek sotumo duoda vienas maisto gabalas. */
	public static final int FOOD_PER_ITEM = 25;
	/** Kiek sotumo duoda sumedžiota auka. */
	public static final int FOOD_PER_KILL = 40;
	/** Laukiniai atsiranda alkani, todėl iškart medžioja. */
	public static final int WILD_START_FOOD = 10;
	public static final int RAISED_START_FOOD = 60;
	/** Kas kiek laiko dingsta 1 sotumo taškas. Mažesnis skaičius – greičiau alksta. */
	public static final int WILD_HUNGER_TICKS = 4 * SECOND;
	public static final int RAISED_HUNGER_TICKS = 12 * SECOND;
	/** Kiek laiko augintinis gali būti ne aptvare, kol tampa pavojingas. */
	public static final int LOOSE_LIMIT_TICKS = MINUTE;

	// ---- Medžioklė --------------------------------------------------------------

	/** Ramus laikas kiekvieno bandymo pradžioje. */
	public static final int GRACE_TICKS = 5 * MINUTE;
	/** Kas kiek laiko ateina nauja banga. */
	public static final int WAVE_TICKS = 90 * SECOND;
	/** Kiek laukinių dinozaurų gali būti netoli žaidėjo pirmą dieną, kiek pridedama kasdien ir kiek daugiausia. */
	public static final int NEARBY_FIRST_DAY = 6;
	public static final int NEARBY_PER_DAY = 2;
	public static final int NEARBY_MAX = 14;
	/** Tiranozauro tikimybė procentais antrą dieną = pirmas + antras skaičius, paskui kasdien + antras, bet ne daugiau už trečią. */
	public static final int REX_CHANCE = 15;
	public static final int REX_CHANCE_PER_DAY = 10;
	public static final int REX_CHANCE_MAX = 50;

	// ---- Laboratorija -----------------------------------------------------------

	public static final int ANALYZER_TICKS = 10 * SECOND;
	public static final int INCUBATOR_TICKS = 2 * MINUTE;
	/** Tikimybės procentais gauti rūšies DNR. Kas lieka iki 100, tas nepavyksta (kaulamilčiai). Suma negali viršyti 100. */
	public static final int TRICERATOPS_DNA_CHANCE = 35;
	public static final int VELOCIRAPTOR_DNA_CHANCE = 25;
	public static final int TYRANNOSAURUS_DNA_CHANCE = 15;

	private JuraSettings() {
	}
}
