package lt.musumod.ldk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Vieno zaidejo pazanga. Pakeitus butina kviesti Duomenys.pakeista(), kitaip pakeitimas nebus issaugotas. */
public class Zaidejas {
	/** Uzduoties busenos: dar nepriimta - daromas darbas - laukiama atsakymo. */
	public static final int NEPRADETA = 0;
	public static final int VYKDOMA = 1;
	public static final int KLAUSIMAS = 2;

	/** Pirmoje versijoje buvo saugomas tik uzduoties numeris. Pagal sia eile ji paverciame uzduociu id. */
	private static final List<String> SENA_EILE = List.of("mindaugas", "gediminas", "vytautas", "zalgiris");

	/** Kaip pazanga irasoma i faila. Nauja lauka dek su optionalFieldOf, kad senu pasauliu duomenys tiktu. */
	public static final Codec<Zaidejas> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("rinkinys", Map.of()).forGetter(z -> z.rinkinys),
		Codec.STRING.listOf().optionalFieldOf("atliktos", List.of()).forGetter(z -> List.copyOf(z.atliktos)),
		Codec.STRING.optionalFieldOf("priimta", "").forGetter(z -> z.priimta),
		Codec.INT.optionalFieldOf("busena", 0).forGetter(z -> z.busena),
		Codec.INT.optionalFieldOf("klaidos", 0).forGetter(z -> z.klaidos),
		Codec.INT.optionalFieldOf("uzdirbta", 0).forGetter(z -> z.uzdirbta),
		Codec.BOOL.optionalFieldOf("pradzios_daiktai", false).forGetter(z -> z.pradziosDaiktai),
		Codec.BOOL.optionalFieldOf("rinkinys_baigtas", false).forGetter(z -> z.rinkinysBaigtas),
		Codec.INT.optionalFieldOf("uzduotis", 0).forGetter(z -> 0)
	).apply(i, Zaidejas::new));

	private final Map<String, Integer> rinkinys;
	private final Set<String> atliktos;
	/** Uzduoties, kuriai galioja busena, id. */
	private String priimta;
	private int busena;
	public int klaidos;
	public int uzdirbta;
	public boolean pradziosDaiktai;
	public boolean rinkinysBaigtas;

	public Zaidejas() {
		this(Map.of(), List.of(), "", 0, 0, 0, false, false, 0);
	}

	private Zaidejas(Map<String, Integer> rinkinys, List<String> atliktos, String priimta, int busena, int klaidos, int uzdirbta,
			boolean pradziosDaiktai, boolean rinkinysBaigtas, int senasNumeris) {
		this.rinkinys = new HashMap<>(rinkinys);
		this.atliktos = new TreeSet<>(atliktos);
		this.priimta = priimta;
		this.busena = busena;
		this.klaidos = klaidos;
		this.uzdirbta = uzdirbta;
		this.pradziosDaiktai = pradziosDaiktai;
		this.rinkinysBaigtas = rinkinysBaigtas;
		if (atliktos.isEmpty() && priimta.isEmpty()) {
			int n = Math.clamp(senasNumeris, 0, SENA_EILE.size());
			this.atliktos.addAll(SENA_EILE.subList(0, n));
			if (busena != NEPRADETA && n < SENA_EILE.size()) this.priimta = SENA_EILE.get(n);
		}
	}

	public boolean atlikta(Uzduotis u) {
		return atliktos.contains(u.id);
	}

	public int busena(Uzduotis u) {
		return u.id.equals(priimta) ? busena : NEPRADETA;
	}

	public void busena(Uzduotis u, int nauja) {
		priimta = u.id;
		busena = nauja;
	}

	public void atlik(Uzduotis u) {
		atliktos.add(u.id);
		priimta = "";
		busena = NEPRADETA;
		klaidos = 0;
	}

	public int surinkta(Gerybe g) {
		return rinkinys.getOrDefault(g.id, 0);
	}

	/** Grazina true, jei tokia gerybe rasta pirma karta. */
	public boolean pridek(Gerybe g, int kiek) {
		return rinkinys.merge(g.id, kiek, Integer::sum) == kiek;
	}

	public int rusys() {
		return (int) Gerybe.visos().stream().filter(g -> surinkta(g) > 0).count();
	}
}
