package lt.musumod.ispanu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/** Po viena JSON faila zaidejui pasaulio aplanke, todel pazanga patenka i pasaulio kopijas. */
public final class ProgressStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private final Path folder;

	public ProgressStore(Path folder) {
		this.folder = folder;
	}

	private Path file(UUID player) {
		return folder.resolve(player + ".json");
	}

	public Learner load(UUID player) {
		Path file = file(player);
		if (!Files.exists(file)) return new Learner();
		try {
			return read(file);
		} catch (IOException | JsonParseException e) {
			// Sugadinto failo neperrasome: ji dar gali isgelbeti suauges
			Path broken = folder.resolve(player + ".sugadintas-" + System.currentTimeMillis());
			IspanuMod.LOGGER.error("Nepavyko perskaityti pazangos {}, perkeliu i {}", file, broken, e);
			try {
				Files.move(file, broken);
			} catch (IOException move) {
				throw new IllegalStateException("Pazangos failo negalima nei perskaityti, nei perkelti: " + file, move);
			}
			return new Learner();
		}
	}

	private static Learner read(Path file) throws IOException {
		Learner learner = GSON.fromJson(Files.readString(file), Learner.class);
		if (learner == null || learner.words == null) throw new JsonParseException("tuscias failas");
		learner.words.values().removeIf(java.util.Objects::isNull);
		return learner;
	}

	public void save(UUID player, Learner learner) {
		try {
			Files.createDirectories(folder);
			Path temp = folder.resolve(player + ".tmp");
			Files.writeString(temp, GSON.toJson(learner));
			Files.move(temp, file(player), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			IspanuMod.LOGGER.error("Nepavyko issaugoti pazangos {}", player, e);
		}
	}

	/** Visi zaideje, ir neprisijunge: suaugusiojo ataskaitai. */
	public Map<UUID, Learner> loadAll() {
		Map<UUID, Learner> all = new LinkedHashMap<>();
		if (!Files.isDirectory(folder)) return all;
		try (Stream<Path> files = Files.list(folder)) {
			for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
				try {
					all.put(UUID.fromString(file.getFileName().toString().replace(".json", "")), read(file));
				} catch (IOException | IllegalArgumentException | JsonParseException e) {
					IspanuMod.LOGGER.warn("Praleidziu {}", file, e);
				}
			}
		} catch (IOException e) {
			IspanuMod.LOGGER.error("Nepavyko perskaityti {}", folder, e);
		}
		return all;
	}
}
