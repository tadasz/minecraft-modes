package lt.musumod.jura.game;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lt.musumod.jura.JuraMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Kiek tikų kas išgyveno: dabartinis bandymas ir rekordas. Skaičiuojamas tik žaidžiant praleistas laikas. */
public class SurvivalData extends SavedData {
	public record Entry(String name, int life, int best) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("name").forGetter(Entry::name),
				Codec.INT.fieldOf("life").forGetter(Entry::life),
				Codec.INT.fieldOf("best").forGetter(Entry::best)).apply(i, Entry::new));
	}

	private static final Codec<SurvivalData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(Codec.STRING, Entry.CODEC).fieldOf("players").forGetter(d -> d.players),
			Codec.BOOL.optionalFieldOf("station_built", false).forGetter(d -> d.stationBuilt)).apply(i, SurvivalData::new));
	public static final SavedDataType<SurvivalData> TYPE = new SavedDataType<>(JuraMod.id("survival"), SurvivalData::new, CODEC, DataFixTypes.LEVEL);

	private final Map<String, Entry> players;
	private boolean stationBuilt;

	public SurvivalData() {
		this(Map.of(), false);
	}

	private SurvivalData(Map<String, Entry> players, boolean stationBuilt) {
		this.players = new HashMap<>(players);
		this.stationBuilt = stationBuilt;
	}

	public static SurvivalData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	public Entry get(ServerPlayer player) {
		return this.players.getOrDefault(player.getStringUUID(), new Entry(player.getScoreboardName(), 0, 0));
	}

	public int addTime(ServerPlayer player, int ticks) {
		Entry old = this.get(player);
		int life = old.life() + ticks;
		this.players.put(player.getStringUUID(), new Entry(player.getScoreboardName(), life, Math.max(life, old.best())));
		this.setDirty();
		return life;
	}

	/** Baigia bandymą ir grąžina, kiek jis truko. */
	public int endLife(ServerPlayer player) {
		Entry old = this.get(player);
		this.players.put(player.getStringUUID(), new Entry(player.getScoreboardName(), 0, old.best()));
		this.setDirty();
		return old.life();
	}

	public List<Entry> records() {
		return this.players.values().stream().filter(e -> e.best() > 0).sorted(Comparator.comparingInt(Entry::best).reversed()).toList();
	}

	public boolean isStationBuilt() {
		return this.stationBuilt;
	}

	public void markStationBuilt() {
		this.stationBuilt = true;
		this.setDirty();
	}

	/** Tikras laikas, pvz. „1 val. 5 min.“ arba „42 sek.“ */
	public static String format(int ticks) {
		int seconds = ticks / 20;
		if (seconds < 60) {
			return seconds + " sek.";
		}
		int minutes = seconds / 60;
		return minutes < 60 ? minutes + " min. " + seconds % 60 + " sek." : minutes / 60 + " val. " + minutes % 60 + " min.";
	}
}
