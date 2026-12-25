package lt.musumod.ldk;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;

/** Vanilla dialogu langai. Mygtukai kviecia /ldk komandas, todel tas pats veikia ir is pokalbio. */
public final class Dialogai {
	private static final int PLOTIS = 320;

	private Dialogai() {
	}

	public static void pasakojimas(ServerPlayer p, Uzduotis u) {
		rodyk(p, u.veikejas.vardas, List.of(istorija(u), Tekstas.t("Užduotis: " + u.darbas, ChatFormatting.GREEN)),
			List.of(mygtukas("Imuosi užduoties", "/ldk priimti")));
	}

	/** Perskaityti dar karta: nieko nekeicia. */
	public static void pakartojimas(ServerPlayer p, Uzduotis u, boolean yraKlausimas) {
		rodyk(p, u.veikejas.vardas, List.of(istorija(u)),
			yraKlausimas ? List.of(mygtukas("Atgal prie klausimo", "/ldk klausimas")) : List.of());
	}

	public static void eiga(ServerPlayer p, Uzduotis u, Zaidejas z) {
		rodyk(p, u.veikejas.vardas, List.of(Tekstas.t(u.darbas), Tekstas.t(u.eiga(p, z), ChatFormatting.YELLOW)),
			List.of(mygtukas("Pakartok pasakojimą", "/ldk pasakojimas")));
	}

	public static void klausimas(ServerPlayer p, Uzduotis u) {
		List<ActionButton> mygtukai = new ArrayList<>();
		for (int i = 0; i < u.atsakymai.size(); i++) mygtukai.add(mygtukas(u.atsakymai.get(i), "/ldk atsakyti " + (i + 1)));
		mygtukai.add(mygtukas("Pakartok pasakojimą", "/ldk pasakojimas"));
		rodyk(p, u.veikejas.vardas, List.of(Tekstas.t("Ačiū! Dabar atsakyk į klausimą."), Tekstas.t(u.klausimas, ChatFormatting.YELLOW)), mygtukai);
	}

	public static void zinute(ServerPlayer p, String antraste, String tekstas) {
		rodyk(p, antraste, List.of(Tekstas.t(tekstas)), List.of());
	}

	public static void rinkinys(ServerPlayer p) {
		Zaidejas z = Duomenys.zaidejas(p);
		List<Component> kunas = new ArrayList<>();
		kunas.add(Tekstas.t(Turinys.ISPEJIMAS + " Tikrame miške rink tik tuos grybus, kuriuos tikrai pažįsti.", ChatFormatting.YELLOW));
		for (Gerybe g : Gerybe.visos()) {
			int n = z.surinkta(g);
			MutableComponent eil;
			if (n == 0) {
				eil = Tekstas.t("??? – dar nerasta", ChatFormatting.DARK_GRAY);
			} else {
				eil = Tekstas.t(g.pavadinimas, g.nuodinga() ? ChatFormatting.RED : ChatFormatting.GREEN)
					.append(Tekstas.t(" (" + g.lotyniskai + ") – surinkta: " + n + "\n", ChatFormatting.GRAY))
					.append(Tekstas.t(g.aprasymas, ChatFormatting.WHITE));
			}
			kunas.add(eil);
		}
		rodyk(p, "Gamtininko knyga: " + z.rusys() + " iš " + Gerybe.visos().size(), kunas, List.of(mygtukas("Mano užduotis", "/ldk")));
	}

	public static void pagalba(ServerPlayer p) {
		Zaidejas z = Duomenys.zaidejas(p);
		Uzduotis u = Uzduotis.dabartine(z);
		String dabar;
		if (u == null) dabar = "Visos istorijos užduotys atliktos. Rink likusias gėrybes ir prekiauk!";
		else if (z.busena(u) == Zaidejas.NEPRADETA) dabar = "Pasikalbėk su veikėju: " + u.veikejas.vardas + ".";
		else if (z.busena(u) == Zaidejas.VYKDOMA) dabar = u.darbas + " " + u.eiga(p, z) + " Tada grįžk pas veikėją: " + u.veikejas.vardas + ".";
		else dabar = "Atsakyk į klausimą. Jį užduos " + u.veikejas.vardas + ".";
		rodyk(p, "LDK ir grybavimas", List.of(
			Tekstas.t("Miške rink grybus ir uogas (dešinysis klavišas), parduok juos turguje pas Oną ir klausykis istorijų. "
				+ "Kompasas rodo kelią į gyvenvietę. Po lietaus gėrybių dygsta daugiau."),
			Tekstas.t(dabar, ChatFormatting.YELLOW)),
			List.of(mygtukas("Mano rinkinys", "/ldk rinkinys")));
	}

	private static Component istorija(Uzduotis u) {
		boolean legenda = u.priedas.startsWith("LEGENDA");
		return Tekstas.t(u.pasakojimas + "\n\n").append(Tekstas.t(u.priedas,
			legenda ? new ChatFormatting[] {ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC} : new ChatFormatting[] {ChatFormatting.GRAY}));
	}

	private static ActionButton mygtukas(String tekstas, String komanda) {
		return new ActionButton(new CommonButtonData(Tekstas.t(tekstas), 260), Optional.of(new StaticAction(new ClickEvent.RunCommand(komanda))));
	}

	private static void rodyk(ServerPlayer p, String antraste, List<Component> kunas, List<ActionButton> mygtukai) {
		p.openDialog(Holder.direct(dialogas(antraste, kunas, mygtukai)));
	}

	private static Dialog dialogas(String antraste, List<Component> kunas, List<ActionButton> mygtukai) {
		List<DialogBody> body = new ArrayList<>();
		for (Component c : kunas) body.add(new PlainMessage(c, PLOTIS));
		ActionButton uzdaryti = new ActionButton(new CommonButtonData(Tekstas.t("Uždaryti"), 150), Optional.empty());
		CommonDialogData bendra = new CommonDialogData(Tekstas.t(antraste), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		if (mygtukai.isEmpty()) return new MultiActionDialog(bendra, List.of(uzdaryti), Optional.empty(), 1);
		return new MultiActionDialog(bendra, mygtukai, Optional.of(uzdaryti), 1);
	}
}
