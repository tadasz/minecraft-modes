package lt.musumod.ldk;

/** Zaidimo skaiciai is ldk_turinys/nustatymai.json. */
public final class Nustatymai {
	private static final Irasas N = Irasas.vienas("nustatymai.json");

	/** Kiek grasiu duodama uz visa rinkini. */
	public static final int RINKINIO_PRIZAS = N.skaicius("rinkinio_prizas", 0, 64);
	/** Kiek papildomu grasiu duodama atsakius is pirmo karto. */
	public static final int PRIEDAS_UZ_PIRMA_KARTA = N.skaicius("priedas_uz_pirma_karta", 0, 64);
	/** Kas kiek laiko bandoma sudyginti naujas gerybes. 1 sekunde = 20 zaidimo ticku. */
	public static final int DYGIMAS_KAS_TICKU = 20 * N.skaicius("dygimas_kas_sekundziu", 1, 3600);
	public static final int DYGIMO_BANDYMAI = N.skaicius("dygimo_bandymai", 0, 100);
	public static final int DYGIMO_BANDYMAI_LYJANT = N.skaicius("dygimo_bandymai_lyjant", 0, 100);
	/** Kiek daugiausia gerybiu gali ataugti arti viena kitos. */
	public static final int DAUGIAUSIA_ARTI = N.skaicius("daugiausia_gerybiu_arti", 1, 50);

	private Nustatymai() {
	}
}
