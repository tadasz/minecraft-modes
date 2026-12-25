package lt.musumod.raides;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * ČIA KEISK. Visos lengvai keičiamos režimo reikšmės vienoje vietoje.
 * Pakeitęs paleisk testus: ./gradlew :raides:build (daugiau: docs/vadovai/raides.md).
 */
public final class Nustatymai {
	// ---------------- Laikai sekundėmis ----------------

	/** Kas kiek sukasi ratas: nuo vieno rato pradžios iki kito. 180 = 3 minutės. */
	public static final int KAS_KIEK_RATAS = 180;
	/** Kiek laiko raidės sukasi. */
	public static final int SUKIMASIS = 5;
	/** Kiek laiko turi žaidėjai susirasti saugų bloką. */
	public static final int ATSKAITA = 10;
	/** Kiek laiko blokų nebūna. */
	public static final int BE_BLOKU = 20;
	/** Likus tiek sekundžių, atskaita parausta ir garsas paaukštėja. */
	public static final int PAVOJUS = 3;

	// ---------------- Pergalė ----------------

	/** Kiek reikia surinkti. */
	public static final int TIKSLAS = 15;
	/** Ką reikia rinkti, pvz. Items.EMERALD. */
	public static final Item RENKAMAS_DAIKTAS = Items.DIAMOND;
	/** Iš devynių daiktų pagaminamas blokas: skaičiuojamas kaip 9. */
	public static final Item RENKAMAS_BLOKAS = Items.DIAMOND_BLOCK;
	/** Kaip daiktas vadinamas tekstuose: „15 ko?“ */
	public static final String KO = "deimantų";

	// ---------------- Ratas ----------------

	/** Raidės, kurios gali iškristi. Visos vienodai tikėtinos. */
	public static final String RAIDES = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
	/** Kiek ratas sulėtėja pabaigoje. 0 = visą laiką vienodai greitas. */
	public static final int LETEJIMAS = 9;

	// ---------------- Spalvos ----------------

	public static final ChatFormatting SPALVA_SUKANTIS = ChatFormatting.YELLOW;
	public static final ChatFormatting SPALVA_ATSKAITOS = ChatFormatting.GOLD;
	public static final ChatFormatting SPALVA_PAVOJAUS = ChatFormatting.RED;
	public static final ChatFormatting SPALVA_PERGALES = ChatFormatting.AQUA;

	// ---------------- Garsai ----------------

	public static final Holder<SoundEvent> GARSAS_SUKANTIS = SoundEvents.NOTE_BLOCK_HAT;
	public static final Holder<SoundEvent> GARSAS_ISKRITO = SoundEvents.NOTE_BLOCK_BELL;
	public static final Holder<SoundEvent> GARSAS_ATSKAITOS = SoundEvents.NOTE_BLOCK_PLING;
	public static final Holder<SoundEvent> GARSAS_DINGO = garsas(SoundEvents.BEACON_DEACTIVATE);
	public static final Holder<SoundEvent> GARSAS_GRIZO = garsas(SoundEvents.BEACON_ACTIVATE);
	public static final Holder<SoundEvent> GARSAS_PERGALES = garsas(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);

	// ---------------- Tekstai (raidę, sekundes ir vardus kodas įrašo vietoj %s) ----------------

	public static final String TEKSTAS_PRADZIA = "Raidžių ratas";
	public static final String TEKSTAS_TIKSLAS = "Laimi pirmas, suradęs %s " + KO;
	public static final String TEKSTAS_ISKRITO = "Iškrito raidė %s. Atsistok ant bloko, kurio angliškas pavadinimas prasideda šia raide!";
	public static final String TEKSTAS_DINGS = "Blokai dings po %s s";
	public static final String TEKSTAS_DINGO = "Laikykis! Viskas grįš po %s s";
	public static final String TEKSTAS_LAIMEJO = "%s laimėjo!";
	public static final String TEKSTAS_JAU_ISKASTAS = "Šį bloką kažkas jau iškasė rato metu, todėl jis tuščias";

	private Nustatymai() {
	}

	/** Minecraft dalį garsų laiko „voke“ (Holder), dalį – be jo. Čia įdedame į voką ir tuos, kurie be jo. */
	private static Holder<SoundEvent> garsas(SoundEvent sound) {
		return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound);
	}
}
