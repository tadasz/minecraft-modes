package lt.musumod.ldk;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Smulkus teksto pagalbininkai. Visi tekstai literal, kad lietuviskai matytusi su bet kokia kliento kalba. */
public final class Tekstas {
	private Tekstas() {
	}

	public static MutableComponent t(String tekstas) {
		return Component.literal(tekstas);
	}

	public static MutableComponent t(String tekstas, ChatFormatting... stilius) {
		return Component.literal(tekstas).withStyle(stilius);
	}

	/** Lietuviska daugiskaita: 1 grašis, 2 grašiai, 10 grašių, 21 grašis. */
	public static String kiek(int n, String vienas, String keli, String daug) {
		int d = n % 10;
		int s = n % 100;
		if (d == 0 || (s >= 11 && s <= 19)) return n + " " + daug;
		return n + " " + (d == 1 ? vienas : keli);
	}

	/** Galininkas: gavai 1 grašį, 2 grašius, 10 grašių. */
	public static String grasius(int n) {
		return kiek(n, "grašį", "grašius", "grašių");
	}
}
