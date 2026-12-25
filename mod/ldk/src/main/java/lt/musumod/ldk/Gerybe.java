package lt.musumod.ldk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

/** Misko gerybe: grybas arba uoga. Visos aprasytos faile ldk_turinys/gerybes.json. */
public final class Gerybe {
	private static final Map<String, Gerybe> VISOS = ikelk();

	public final String id;
	public final String pavadinimas;
	public final String lotyniskai;
	public final boolean uoga;
	/** 0 - valgoma, 1 - nuodinga, 2 - labai nuodinga */
	public final int nuodingumas;
	/** Kiek vienetu superkama uz viena grasi; 0 - nesuperkama. */
	public final int uzGrasi;
	public final int minDerlius;
	public final int maxDerlius;
	/** Kaip daznai dygsta, palyginti su kitomis. */
	public final int svoris;
	public final String aprasymas;
	private final List<ResourceKey<Biome>> biomai = new ArrayList<>();
	private final List<TagKey<Biome>> biomuGrupes = new ArrayList<>();

	private Gerybe(Irasas i) {
		id = i.tekstas("id");
		if (!id.matches("[a-z0-9_]+")) throw i.klaida("id gali būti tik mažosios raidės be lietuviškų ženklų, skaičiai ir _");
		pavadinimas = i.tekstas("pavadinimas");
		lotyniskai = i.tekstas("lotyniskai");
		uoga = i.taipNe("uoga");
		nuodingumas = i.skaicius("nuodingumas", 0, 2);
		uzGrasi = i.skaicius("uz_grasi", 0, 64);
		svoris = i.skaicius("svoris", 1, 1000);
		aprasymas = i.tekstas("aprasymas");
		List<String> derlius = i.tekstai("derlius");
		try {
			minDerlius = Integer.parseInt(derlius.getFirst());
			maxDerlius = Integer.parseInt(derlius.getLast());
		} catch (NumberFormatException e) {
			throw i.klaida("„derlius“ turi būti du skaičiai, pvz. [2, 4]");
		}
		if (derlius.size() != 2 || minDerlius < 1 || maxDerlius < minDerlius || maxDerlius > 64) {
			throw i.klaida("„derlius“ turi būti du skaičiai nuo 1 iki 64, pirmas ne didesnis, pvz. [2, 4]");
		}
		for (String b : i.tekstai("biomai")) {
			// # priekyje reiskia visa biomu grupe, pvz. #minecraft:is_forest
			boolean grupe = b.startsWith("#");
			Identifier biomas = Identifier.tryParse(grupe ? b.substring(1) : b);
			if (biomas == null) throw i.klaida("neteisingas biomas „" + b + "“");
			if (grupe) biomuGrupes.add(TagKey.create(Registries.BIOME, biomas));
			else biomai.add(ResourceKey.create(Registries.BIOME, biomas));
		}
	}

	private static Map<String, Gerybe> ikelk() {
		Map<String, Gerybe> visos = new LinkedHashMap<>();
		for (Irasas i : Irasas.sarasas("gerybes.json")) {
			Gerybe g = new Gerybe(i);
			if (visos.put(g.id, g) != null) throw i.klaida("toks id jau yra");
		}
		return visos;
	}

	public static List<Gerybe> visos() {
		return List.copyOf(VISOS.values());
	}

	/** Gerybe pagal id arba null. */
	public static Gerybe pagal(String id) {
		return VISOS.get(id);
	}

	public boolean auga(Holder<Biome> biomas) {
		return biomai.stream().anyMatch(biomas::is) || biomuGrupes.stream().anyMatch(biomas::is);
	}

	public List<ResourceKey<Biome>> biomai() {
		return biomai;
	}

	public List<TagKey<Biome>> biomuGrupes() {
		return biomuGrupes;
	}

	public boolean nuodinga() {
		return nuodingumas > 0;
	}

	public Block blokas() {
		return Turinys.BLOKAI.get(this);
	}

	public Item daiktas() {
		return Turinys.GERYBES.get(this);
	}

	@Override
	public String toString() {
		return id;
	}
}
