package lt.musumod.raides;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Blokai, kurie buvo iškasti kol chunkas buvo dingęs, o paskui atkurti. Jų grobis jau atiduotas,
 * todėl kasami antrą kartą jie nieko nebeduoda. Taip deimantų neįmanoma padauginti.
 */
final class HarvestedBlocks {
	private final Map<ResourceKey<Level>, Long2ObjectMap<Block>> marks = new HashMap<>();

	void mark(ResourceKey<Level> dimension, BlockPos pos, Block block) {
		this.marks.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>()).put(pos.asLong(), block);
	}

	boolean isMarked(ResourceKey<Level> dimension, BlockPos pos, Block block) {
		Long2ObjectMap<Block> inDimension = this.marks.get(dimension);
		return inDimension != null && inDimension.get(pos.asLong()) == block;
	}

	/** Pamiršta žymas ten, kur pažymėto bloko nebėra. */
	void sweep(MinecraftServer server, VanishEngine engine) {
		this.marks.forEach((dimension, inDimension) -> {
			ServerLevel level = server.getLevel(dimension);
			if (level == null) {
				return;
			}

			inDimension.long2ObjectEntrySet().removeIf(entry -> {
				BlockPos pos = BlockPos.of(entry.getLongKey());
				int chunkX = SectionPos.blockToSectionCoord(pos.getX());
				int chunkZ = SectionPos.blockToSectionCoord(pos.getZ());
				if (engine.isVanished(level, ChunkPos.pack(chunkX, chunkZ))) {
					return false;
				}

				LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
				return chunk != null && !chunk.getBlockState(pos).is(entry.getValue());
			});
		});
	}

	ListTag save() {
		ListTag list = new ListTag();
		this.marks.forEach((dimension, inDimension) -> inDimension.forEach((pos, block) -> {
			CompoundTag tag = new CompoundTag();
			tag.store("dimension", Level.RESOURCE_KEY_CODEC, dimension);
			tag.putLong("pos", pos);
			tag.store("block", BuiltInRegistries.BLOCK.byNameCodec(), block);
			list.add(tag);
		}));
		return list;
	}

	void load(ListTag list) {
		this.marks.clear();
		list.compoundStream().forEach(tag -> this.mark(
			tag.read("dimension", Level.RESOURCE_KEY_CODEC).orElseThrow(),
			BlockPos.of(tag.getLongOr("pos", 0L)),
			tag.read("block", BuiltInRegistries.BLOCK.byNameCodec()).orElseThrow()
		));
	}
}
