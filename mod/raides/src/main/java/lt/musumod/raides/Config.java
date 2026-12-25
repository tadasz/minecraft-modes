package lt.musumod.raides;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Nustatymai, kuriuos galima keisti žaidžiant: /raides set. Pradinės reikšmės yra {@link Nustatymai}.
 *
 * <p>Į config/raides.json rašoma tik tai, kas skiriasi nuo pradinių reikšmių. Jei rašytume viską,
 * senas failas užgožtų vėliau kode pakeistus skaičius.
 */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public int period;
	public int spin;
	public int countdown;
	public int gone;
	public int diamonds;

	Config() {
		this.reset();
	}

	public void reset() {
		this.period = Nustatymai.KAS_KIEK_RATAS;
		this.spin = Nustatymai.SUKIMASIS;
		this.countdown = Nustatymai.ATSKAITA;
		this.gone = Nustatymai.BE_BLOKU;
		this.diamonds = Nustatymai.TIKSLAS;
		this.clamp();
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("raides.json");
	}

	static Config load() {
		Config config = new Config();
		if (Files.exists(file())) {
			try {
				Map<String, Integer> changed = GSON.fromJson(Files.readString(file()), new TypeToken<Map<String, Integer>>() { }.getType());
				if (changed != null) {
					config.apply(changed);
				}
			} catch (IOException | JsonParseException e) {
				RaidesMod.LOGGER.error("Netinkamas {}, naudoju pradinius nustatymus", file(), e);
			}
		}

		return config;
	}

	public void apply(Map<String, Integer> changed) {
		this.period = changed.getOrDefault("period", this.period);
		this.spin = changed.getOrDefault("spin", this.spin);
		this.countdown = changed.getOrDefault("countdown", this.countdown);
		this.gone = changed.getOrDefault("gone", this.gone);
		this.diamonds = changed.getOrDefault("diamonds", this.diamonds);
		this.clamp();
	}

	/** Tik tos reikšmės, kurios skiriasi nuo pradinių. */
	public Map<String, Integer> changes() {
		Map<String, Integer> now = this.all();
		Map<String, Integer> defaults = new Config().all();
		now.entrySet().removeIf(entry -> entry.getValue().equals(defaults.get(entry.getKey())));
		return now;
	}

	Map<String, Integer> all() {
		Map<String, Integer> all = new LinkedHashMap<>();
		all.put("period", this.period);
		all.put("spin", this.spin);
		all.put("countdown", this.countdown);
		all.put("gone", this.gone);
		all.put("diamonds", this.diamonds);
		return all;
	}

	void save() {
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), GSON.toJson(this.changes()));
		} catch (IOException e) {
			RaidesMod.LOGGER.error("Nepavyko issaugoti {}", file(), e);
		}
	}

	/** Raundas turi tilpti tarp dviejų ratų, o nulinių laikų būti negali. */
	void clamp() {
		this.spin = Math.max(1, this.spin);
		this.countdown = Math.max(1, this.countdown);
		this.gone = Math.max(1, this.gone);
		this.diamonds = Math.max(1, this.diamonds);
		this.period = Math.max(this.spin + this.countdown + this.gone + 1, this.period);
	}
}
