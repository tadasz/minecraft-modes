package lt.musumod.ldk;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * Istorijos uzduotis is ldk_turinys/uzduotys.json. Atliekamos tokia eile, kokia surasytos faile.
 * Faktu saltiniai surasyti docs/modes/ldk.md - keisdamas istorijos teksta patikrink ir juos.
 */
public final class Uzduotis {
	private static final List<Uzduotis> VISOS = ikelk();

	/** Ka reikia padaryti: ATNESK - atiduoti daiktu, UZDIRBK - uzdirbti turguje, RASK_RUSIU - rasti skirtingu gerybiu. */
	public enum Tipas {
		ATNESK, UZDIRBK, RASK_RUSIU
	}

	public final String id;
	public final Veikejas veikejas;
	public final String pasakojimas;
	public final String priedas;
	public final Tipas tipas;
	public final String darbas;
	/** Tinkamos gerybes, kai tipas ATNESK. */
	public final List<Gerybe> kas;
	public final int kiek;
	public final String klausimas;
	public final List<String> atsakymai;
	/** Teisingo atsakymo numeris, skaiciuojant nuo 1. */
	public final int teisingas;
	public final String uzuomina;
	public final String patvirtinimas;
	public final int grasiai;
	private final Irasas dovana;

	private Uzduotis(Irasas i) {
		id = i.tekstas("id");
		veikejas = Veikejas.pagal(i.tekstas("veikejas"));
		if (veikejas == null) throw i.klaida("veikejai.json nėra veikėjo „" + i.tekstas("veikejas") + "“");
		if (veikejas.prekiauja) throw i.klaida("prekiaujantis veikėjas negali duoti užduočių");
		pasakojimas = i.tekstas("pasakojimas");
		priedas = i.tekstas("priedas");
		Irasas d = i.vidinis("darbas");
		darbas = d.tekstas("tekstas");
		tipas = switch (d.tekstas("tipas")) {
			case "atnesk" -> Tipas.ATNESK;
			case "uzdirbk" -> Tipas.UZDIRBK;
			case "rask_rusiu" -> Tipas.RASK_RUSIU;
			default -> throw d.klaida("„tipas“ gali būti atnesk, uzdirbk arba rask_rusiu");
		};
		kiek = d.skaicius("kiek", 1, tipas == Tipas.RASK_RUSIU ? Gerybe.visos().size() : 1000);
		kas = new ArrayList<>();
		if (tipas == Tipas.ATNESK) {
			for (String g : d.tekstai("kas")) {
				if (Gerybe.pagal(g) == null) throw d.klaida("gerybes.json nėra „" + g + "“");
				kas.add(Gerybe.pagal(g));
			}
		}
		klausimas = i.tekstas("klausimas");
		atsakymai = i.tekstai("atsakymai");
		if (atsakymai.size() < 2 || atsakymai.size() > Komandos.DAUGIAUSIA_ATSAKYMU) {
			throw i.klaida("atsakymų turi būti nuo 2 iki " + Komandos.DAUGIAUSIA_ATSAKYMU);
		}
		teisingas = i.skaicius("teisingas", 1, atsakymai.size());
		uzuomina = i.tekstas("uzuomina");
		patvirtinimas = i.tekstas("patvirtinimas");
		grasiai = i.skaicius("grasiai", 0, 64);
		dovana = i.vidinis("dovana");
		// Patikriname jau dabar, kad klaida paaisketu paleidziant serveri, o ne zaidejui atsakius
		if (dovana.yra("knyga")) dovana.vidinis("knyga").tekstai("puslapiai");
		else daiktas(dovana);
	}

	private static List<Uzduotis> ikelk() {
		List<Uzduotis> visos = new ArrayList<>();
		Set<String> idai = new HashSet<>();
		for (Irasas i : Irasas.sarasas("uzduotys.json")) {
			Uzduotis u = new Uzduotis(i);
			if (!idai.add(u.id)) throw i.klaida("toks id jau yra");
			visos.add(u);
		}
		return List.copyOf(visos);
	}

	public static List<Uzduotis> visos() {
		return VISOS;
	}

	/** Pirma dar neatlikta uzduotis arba null, kai atliktos visos. */
	public static Uzduotis dabartine(Zaidejas z) {
		for (Uzduotis u : VISOS) if (!z.atlikta(u)) return u;
		return null;
	}

	/** Pazanga zaidejui, pvz. "Turi: 2 iš 3." */
	public String eiga(ServerPlayer player, Zaidejas z) {
		String pradzia = switch (tipas) {
			case ATNESK -> "Turi: ";
			case UZDIRBK -> "Turguje uždirbai grašių: ";
			case RASK_RUSIU -> "Radai rūšių: ";
		};
		return pradzia + Math.min(kiek, padaryta(player, z)) + " iš " + kiek + ".";
	}

	/** Jei darbas padarytas, paima reikalingus daiktus ir grazina true. */
	public boolean ivykdyk(ServerPlayer player, Zaidejas z) {
		if (tipas == Tipas.ATNESK) return Pinigai.paimk(player, this::tinka, kiek);
		return padaryta(player, z) >= kiek;
	}

	private int padaryta(ServerPlayer player, Zaidejas z) {
		return switch (tipas) {
			case ATNESK -> Pinigai.kiekTuri(player, this::tinka);
			case UZDIRBK -> z.uzdirbta;
			case RASK_RUSIU -> z.rusys();
		};
	}

	private boolean tinka(ItemStack stack) {
		return kas.stream().anyMatch(g -> stack.is(g.daiktas()));
	}

	/** Pagamina dovana. Ji buna knyga su puslapiais arba bet kuris daiktas, jei reikia - su savo pavadinimu. */
	public ItemStack dovana() {
		if (dovana.yra("knyga")) {
			Irasas k = dovana.vidinis("knyga");
			ItemStack knyga = new ItemStack(Items.WRITTEN_BOOK);
			knyga.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
				Filterable.passThrough(k.tekstas("pavadinimas")), k.tekstas("autorius"), 0,
				k.tekstai("puslapiai").stream().map(p -> Filterable.<net.minecraft.network.chat.Component>passThrough(Tekstas.t(p))).toList(), true));
			return knyga;
		}
		ItemStack stack = new ItemStack(daiktas(dovana));
		if (dovana.yra("pavadinimas")) stack.set(DataComponents.ITEM_NAME, Tekstas.t(dovana.tekstas("pavadinimas")));
		return stack;
	}

	/** Lauke "daiktas" nurodytas daiktas, pvz. minecraft:shield. */
	static Item daiktas(Irasas i) {
		Identifier id = Identifier.tryParse(i.tekstas("daiktas"));
		if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) throw i.klaida("nėra daikto „" + i.tekstas("daiktas") + "“");
		return BuiltInRegistries.ITEM.getValue(id);
	}

	@Override
	public String toString() {
		return id;
	}
}
