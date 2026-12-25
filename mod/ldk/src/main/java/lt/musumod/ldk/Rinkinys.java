package lt.musumod.ldk;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;

/** Rinkinio pildymas. */
public final class Rinkinys {
	private Rinkinys() {
	}

	public static void surinkta(ServerPlayer player, Gerybe g, int kiek) {
		Zaidejas z = Duomenys.zaidejas(player);
		boolean nauja = z.pridek(g, kiek);
		Duomenys.pakeista(player);
		if (nauja) {
			player.sendSystemMessage(Tekstas.t("Nauja rinkinyje: ", ChatFormatting.GREEN)
				.append(Tekstas.t(g.pavadinimas, ChatFormatting.WHITE))
				.append(Tekstas.t(" (" + z.rusys() + "/" + Gerybe.visos().size() + "). ", ChatFormatting.GREEN))
				.append(Tekstas.t(g.aprasymas, g.nuodinga() ? ChatFormatting.RED : ChatFormatting.GRAY)));
		}
		if (!z.rinkinysBaigtas && z.rusys() == Gerybe.visos().size()) {
			z.rinkinysBaigtas = true;
			Pinigai.duok(player, Nustatymai.RINKINIO_PRIZAS);
			player.sendSystemMessage(Tekstas.t("Surinkai visą rinkinį! Dabar esi miško žinovas ir gauni "
				+ Tekstas.grasius(Nustatymai.RINKINIO_PRIZAS) + ".", ChatFormatting.GOLD));
		}
	}
}
