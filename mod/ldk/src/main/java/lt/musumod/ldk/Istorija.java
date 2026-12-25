package lt.musumod.ldk;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** Uzduociu eiga: pokalbis - darbas - klausimas - atlygis. */
public final class Istorija {
	private static final double ATSTUMAS = 10;

	private Istorija() {
	}

	/** Zaidejas paspaude veikeja. */
	public static void kalbek(ServerPlayer p, Veikejas v, Entity entity) {
		if (v.prekiauja) {
			Turgus.atverk(p, entity);
			return;
		}
		Zaidejas z = Duomenys.zaidejas(p);
		Uzduotis dabar = Uzduotis.dabartine(z);
		Uzduotis jo = null;
		if (dabar != null && dabar.veikejas == v) jo = dabar;
		else for (Uzduotis u : Uzduotis.visos()) if (u.veikejas == v && z.atlikta(u)) jo = u;
		if (jo == null || jo != dabar) {
			if (jo != null) Dialogai.pakartojimas(p, jo, false);
			else if (dabar == null) Dialogai.zinute(p, v.vardas, "Sveikas atvykęs! Užduočių tau neturiu.");
			else Dialogai.zinute(p, v.vardas, "Sveikas atvykęs! Istoriją pasakojame iš eilės. Dabar tavęs laukia " + dabar.veikejas.vardas + ".");
			return;
		}
		if (z.busena(jo) == Zaidejas.VYKDOMA && jo.ivykdyk(p, z)) {
			z.busena(jo, Zaidejas.KLAUSIMAS);
			Duomenys.pakeista(p);
		}
		switch (z.busena(jo)) {
			case Zaidejas.NEPRADETA -> Dialogai.pasakojimas(p, jo);
			case Zaidejas.VYKDOMA -> Dialogai.eiga(p, jo, z);
			default -> Dialogai.klausimas(p, jo);
		}
	}

	public static boolean priimk(ServerPlayer p) {
		Zaidejas z = Duomenys.zaidejas(p);
		Uzduotis u = salia(p, z);
		if (u == null || z.busena(u) != Zaidejas.NEPRADETA) return false;
		z.busena(u, Zaidejas.VYKDOMA);
		z.klaidos = 0;
		Duomenys.pakeista(p);
		p.sendSystemMessage(Tekstas.t("Nauja užduotis: ", ChatFormatting.GOLD).append(Tekstas.t(u.darbas, ChatFormatting.WHITE)));
		return true;
	}

	/** Atsakymo numeris nuo 1. Grazina true, jei atsakyta teisingai. */
	public static boolean atsakyk(ServerPlayer p, int numeris) {
		Zaidejas z = Duomenys.zaidejas(p);
		Uzduotis u = salia(p, z);
		if (u == null || z.busena(u) != Zaidejas.KLAUSIMAS) return false;
		if (numeris != u.teisingas) {
			z.klaidos++;
			Duomenys.pakeista(p);
			Dialogai.zinute(p, u.veikejas.vardas, "Ne visai. " + u.uzuomina + " Pasikalbėk su manimi ir bandyk dar kartą.");
			return false;
		}
		int grasiai = u.grasiai + (z.klaidos == 0 ? Nustatymai.PRIEDAS_UZ_PIRMA_KARTA : 0);
		z.atlik(u);
		Duomenys.pakeista(p);
		Pinigai.duok(p, grasiai);
		Pinigai.duok(p, u.dovana());
		p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.0F);
		Uzduotis kita = Uzduotis.dabartine(z);
		Dialogai.zinute(p, u.veikejas.vardas, u.patvirtinimas + " Gauni " + Tekstas.grasius(grasiai) + " ir dovaną. "
			+ (kita == null ? "Išklausei visas istorijas – dabar esi LDK metraštininkas!" : "Toliau tavęs laukia " + kita.veikejas.vardas + "."));
		return true;
	}

	/** Dabartine uzduotis, jei jos veikejas stovi salia. */
	public static Uzduotis salia(ServerPlayer p, Zaidejas z) {
		Uzduotis u = Uzduotis.dabartine(z);
		if (u == null) return null;
		if (!u.veikejas.arti(p.level(), p.blockPosition(), ATSTUMAS).isEmpty()) return u;
		p.sendSystemMessage(Tekstas.t("Prieik arčiau – su tavimi nori kalbėti " + u.veikejas.vardas + ".", ChatFormatting.RED));
		return null;
	}
}
