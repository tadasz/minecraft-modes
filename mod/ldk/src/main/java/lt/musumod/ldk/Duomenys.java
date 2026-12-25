package lt.musumod.ldk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Rezimo duomenys pasaulio aplanke: gyvenvietes vieta ir zaideju pazanga. */
public class Duomenys extends SavedData {
	private static final Codec<Duomenys> CODEC = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.optionalFieldOf("gyvenviete").forGetter(d -> Optional.ofNullable(d.gyvenviete)),
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, Zaidejas.CODEC).optionalFieldOf("zaidejai", Map.of()).forGetter(d -> d.zaidejai)
	).apply(i, Duomenys::new));

	// Tipas be savo datafixer taisykliu (paliekamas toks, koks irasytas)
	public static final SavedDataType<Duomenys> TIPAS =
		new SavedDataType<>(LdkMod.id("duomenys"), Duomenys::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private BlockPos gyvenviete;
	private final Map<UUID, Zaidejas> zaidejai;

	public Duomenys() {
		this(Optional.empty(), Map.of());
	}

	private Duomenys(Optional<BlockPos> gyvenviete, Map<UUID, Zaidejas> zaidejai) {
		this.gyvenviete = gyvenviete.orElse(null);
		this.zaidejai = new HashMap<>(zaidejai);
	}

	public static Duomenys gauk(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TIPAS);
	}

	public static Zaidejas zaidejas(ServerPlayer player) {
		return gauk(player.level().getServer()).zaidejas(player.getUUID());
	}

	public static void pakeista(ServerPlayer player) {
		gauk(player.level().getServer()).setDirty();
	}

	public Zaidejas zaidejas(UUID id) {
		return zaidejai.computeIfAbsent(id, x -> new Zaidejas());
	}

	/** Gyvenvietes centras (zemes lygis) arba null, jei dar nepastatyta. */
	public BlockPos gyvenviete() {
		return gyvenviete;
	}

	public void gyvenviete(BlockPos pos) {
		gyvenviete = pos;
		setDirty();
	}
}
