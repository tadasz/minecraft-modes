package lt.musumod.raides;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.SavedTick;

/** Viso chunko kopija prieš dingimą. Talpyklų turinys sąmoningai nekopijuojamas: jos nedingsta. */
final class ChunkSnapshot {
	private static final Codec<List<SavedTick<Block>>> BLOCK_TICKS = SavedTick.codec(BuiltInRegistries.BLOCK.byNameCodec()).listOf();
	private static final Codec<List<SavedTick<Fluid>>> FLUID_TICKS = SavedTick.codec(BuiltInRegistries.FLUID.byNameCodec()).listOf();

	final ResourceKey<Level> dimension;
	final ChunkPos pos;
	final char letter;
	final List<PalettedContainer<BlockState>> sections;
	final Map<BlockPos, CompoundTag> blockEntities;
	final LongOpenHashSet containers;
	final ChunkAccess.PackedTicks ticks;
	/** Tekančio (ne šaltinio) skysčio blokai kaimyniniuose chunkuose prie pat krašto. */
	final Map<BlockPos, BlockState> borderFlow;
	Path file;

	private ChunkSnapshot(
		ResourceKey<Level> dimension, ChunkPos pos, char letter, List<PalettedContainer<BlockState>> sections,
		Map<BlockPos, CompoundTag> blockEntities, LongOpenHashSet containers, ChunkAccess.PackedTicks ticks, Map<BlockPos, BlockState> borderFlow
	) {
		this.dimension = dimension;
		this.pos = pos;
		this.letter = letter;
		this.sections = sections;
		this.blockEntities = blockEntities;
		this.containers = containers;
		this.ticks = ticks;
		this.borderFlow = borderFlow;
	}

	static ChunkSnapshot capture(ServerLevel level, LevelChunk chunk, char letter, Map<BlockPos, BlockState> borderFlow) {
		List<PalettedContainer<BlockState>> sections = new ArrayList<>();
		for (LevelChunkSection section : chunk.getSections()) {
			sections.add(section.getStates().copy());
		}

		Map<BlockPos, CompoundTag> blockEntities = new LinkedHashMap<>();
		LongOpenHashSet containers = new LongOpenHashSet();
		for (BlockPos pos : List.copyOf(chunk.getBlockEntitiesPos())) {
			BlockEntity blockEntity = chunk.getBlockEntity(pos);
			if (blockEntity == null) {
				continue;
			}

			if (LetterRule.isContainer(chunk.getBlockState(pos), blockEntity)) {
				containers.add(pos.asLong());
			} else {
				blockEntities.put(pos.immutable(), blockEntity.saveWithFullMetadata(level.registryAccess()));
			}
		}

		return new ChunkSnapshot(
			level.dimension(), chunk.getPos(), letter, sections, blockEntities, containers,
			chunk.getTicksForSerialization(level.getGameTime()), borderFlow
		);
	}

	BlockState stateAt(int sectionIndex, int x, int y, int z) {
		return this.sections.get(sectionIndex).get(x, y, z);
	}

	CompoundTag save(ServerLevel level) {
		CompoundTag tag = NbtUtils.addCurrentDataVersion(new CompoundTag());
		tag.store("dimension", Level.RESOURCE_KEY_CODEC, this.dimension);
		tag.putInt("x", this.pos.x());
		tag.putInt("z", this.pos.z());
		tag.putString("letter", String.valueOf(this.letter));
		Codec<PalettedContainer<BlockState>> codec = level.palettedContainerFactory().blockStatesContainerCodec();
		ListTag sectionTags = new ListTag();
		for (PalettedContainer<BlockState> section : this.sections) {
			CompoundTag sectionTag = new CompoundTag();
			sectionTag.store("block_states", codec, section);
			sectionTags.add(sectionTag);
		}

		tag.put("sections", sectionTags);
		ListTag blockEntityTags = new ListTag();
		blockEntityTags.addAll(this.blockEntities.values());
		tag.put("block_entities", blockEntityTags);
		tag.putLongArray("containers", this.containers.toLongArray());
		tag.store("block_ticks", BLOCK_TICKS, this.ticks.blocks());
		tag.store("fluid_ticks", FLUID_TICKS, this.ticks.fluids());
		ListTag flowTags = new ListTag();
		this.borderFlow.forEach((pos, state) -> {
			CompoundTag flowTag = new CompoundTag();
			flowTag.putLong("pos", pos.asLong());
			flowTag.store("state", BlockState.CODEC, state);
			flowTags.add(flowTag);
		});
		tag.put("border_flow", flowTags);
		return tag;
	}

	static ResourceKey<Level> dimensionOf(CompoundTag tag) {
		return tag.read("dimension", Level.RESOURCE_KEY_CODEC).orElseThrow();
	}

	static ChunkSnapshot load(ServerLevel level, CompoundTag tag) {
		Codec<PalettedContainer<BlockState>> codec = level.palettedContainerFactory().blockStatesContainerCodec();
		List<PalettedContainer<BlockState>> sections = new ArrayList<>();
		tag.getListOrEmpty("sections").compoundStream().forEach(sectionTag -> sections.add(sectionTag.read("block_states", codec).orElseThrow()));
		if (sections.size() != level.getSectionsCount()) {
			throw new IllegalStateException("Netinkamas sekciju skaicius: " + sections.size());
		}

		Map<BlockPos, CompoundTag> blockEntities = new LinkedHashMap<>();
		tag.getListOrEmpty("block_entities").compoundStream().forEach(blockEntityTag -> blockEntities.put(
			new BlockPos(blockEntityTag.getIntOr("x", 0), blockEntityTag.getIntOr("y", 0), blockEntityTag.getIntOr("z", 0)), blockEntityTag
		));
		Map<BlockPos, BlockState> borderFlow = new HashMap<>();
		tag.getListOrEmpty("border_flow").compoundStream().forEach(flowTag -> borderFlow.put(
			BlockPos.of(flowTag.getLongOr("pos", 0L)), flowTag.read("state", BlockState.CODEC).orElseThrow()
		));
		return new ChunkSnapshot(
			dimensionOf(tag),
			new ChunkPos(tag.getIntOr("x", 0), tag.getIntOr("z", 0)),
			tag.getStringOr("letter", "A").charAt(0),
			sections,
			blockEntities,
			new LongOpenHashSet(tag.getLongArray("containers").orElse(new long[0])),
			new ChunkAccess.PackedTicks(tag.read("block_ticks", BLOCK_TICKS).orElse(List.of()), tag.read("fluid_ticks", FLUID_TICKS).orElse(List.of())),
			borderFlow
		);
	}
}
