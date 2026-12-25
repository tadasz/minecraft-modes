package lt.musumod.ldk;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Vienas irasas is resources/ldk_turinys/*.json failo.
 * Jei kas nors parasyta neteisingai, serveris sustoja ir klaidos tekste matyti failas, irasas ir laukas.
 */
public final class Irasas {
	private final String kur;
	private final JsonObject json;

	private Irasas(String kur, JsonObject json) {
		this.kur = kur;
		this.json = json;
	}

	/** Failas, kuriame yra irasu sarasas: [ {...}, {...} ]. */
	public static List<Irasas> sarasas(String failas) {
		JsonElement visas = skaityk(failas);
		if (!visas.isJsonArray()) throw new IllegalStateException(failas + ": failas turi prasidėti [ ir baigtis ]");
		List<Irasas> irasai = new ArrayList<>();
		int nr = 0;
		for (JsonElement e : visas.getAsJsonArray()) {
			nr++;
			if (!e.isJsonObject()) throw new IllegalStateException(failas + ": " + nr + " įrašas turi būti tarp { ir } (gal yra nereikalingas kablelis?)");
			JsonObject o = e.getAsJsonObject();
			String vardas = o.has("id") ? "„" + o.get("id").getAsString() + "“" : "Nr. " + nr;
			irasai.add(new Irasas(failas + ", įrašas " + vardas, o));
		}
		return irasai;
	}

	/** Failas, kuriame yra vienas irasas: { ... }. */
	public static Irasas vienas(String failas) {
		JsonElement visas = skaityk(failas);
		if (!visas.isJsonObject()) throw new IllegalStateException(failas + ": failas turi prasidėti { ir baigtis }");
		return new Irasas(failas, visas.getAsJsonObject());
	}

	private static JsonElement skaityk(String failas) {
		try (InputStream in = Irasas.class.getResourceAsStream("/ldk_turinys/" + failas)) {
			if (in == null) throw new IllegalStateException("Nerastas failas ldk_turinys/" + failas);
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				return JsonParser.parseReader(reader);
			}
		} catch (JsonParseException e) {
			throw new IllegalStateException(failas + ": JSON klaida, patikrink kablelius ir kabutes. " + e.getMessage(), e);
		} catch (IOException e) {
			throw new IllegalStateException(failas + ": nepavyko perskaityti", e);
		}
	}

	public IllegalStateException klaida(String kas) {
		return new IllegalStateException(kur + ": " + kas);
	}

	public boolean yra(String laukas) {
		return json.has(laukas);
	}

	public String tekstas(String laukas) {
		JsonElement e = laukas(laukas);
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString() || e.getAsString().isBlank()) {
			throw klaida("laukas „" + laukas + "“ turi būti tekstas kabutėse");
		}
		return e.getAsString();
	}

	public int skaicius(String laukas, int nuo, int iki) {
		JsonElement e = laukas(laukas);
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) throw klaida("laukas „" + laukas + "“ turi būti skaičius be kabučių");
		double n = e.getAsDouble();
		if (n != Math.rint(n) || n < nuo || n > iki) throw klaida("laukas „" + laukas + "“ turi būti sveikasis skaičius nuo " + nuo + " iki " + iki);
		return (int) n;
	}

	public boolean taipNe(String laukas) {
		JsonElement e = laukas(laukas);
		if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isBoolean()) throw klaida("laukas „" + laukas + "“ turi būti true arba false be kabučių");
		return e.getAsBoolean();
	}

	public List<String> tekstai(String laukas) {
		JsonElement e = laukas(laukas);
		if (!e.isJsonArray() || e.getAsJsonArray().isEmpty()) throw klaida("laukas „" + laukas + "“ turi būti sąrašas, pvz. [\"a\", \"b\"]");
		List<String> l = new ArrayList<>();
		for (JsonElement x : e.getAsJsonArray()) {
			if (!x.isJsonPrimitive()) throw klaida("sąraše „" + laukas + "“ turi būti tik tekstai (gal yra nereikalingas kablelis?)");
			l.add(x.getAsString());
		}
		return List.copyOf(l);
	}

	/** Irasas irase: "laukas": { ... }. */
	public Irasas vidinis(String laukas) {
		JsonElement e = laukas(laukas);
		if (!e.isJsonObject()) throw klaida("laukas „" + laukas + "“ turi būti tarp { ir }");
		return new Irasas(kur + ", dalis „" + laukas + "“", e.getAsJsonObject());
	}

	private JsonElement laukas(String laukas) {
		JsonElement e = json.get(laukas);
		if (e == null || e.isJsonNull()) throw klaida("trūksta lauko „" + laukas + "“");
		return e;
	}
}
