package lt.musumod.raides;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * Daug vieno chunko blokų iš karto. Daro tą patį, ką LevelChunk.setBlockState be šalutinių poveikių,
 * bet aukščių žemėlapius ir šviesos šaltinius perskaičiuoja vieną kartą, o šviesai duoda vieną užduotį:
 * po vieną bloką pilnas chunkas serverį sustabdydavo iki 0,3 s.
 */
final class BulkEdit {
	private final ServerLevel level;
	private final LevelChunk chunk;
	private final LevelChunkSection[] sections;
	private final boolean[] wasEmpty;
	private final LongArrayList lightChanges = new LongArrayList();

	BulkEdit(ServerLevel level, LevelChunk chunk) {
		this.level = level;
		this.chunk = chunk;
		this.sections = chunk.getSections();
		this.wasEmpty = new boolean[this.sections.length];
		for (int i = 0; i < this.sections.length; i++) {
			this.wasEmpty[i] = this.sections[i].hasOnlyAir();
		}
	}

	void set(int sectionIndex, BlockPos pos, BlockState state) {
		BlockState old = this.sections[sectionIndex].setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state, false);
		if (LightEngine.hasDifferentLightProperties(old, state)) {
			this.lightChanges.add(pos.asLong());
		}

		boolean sameBlock = old.is(state.getBlock());
		if (!sameBlock && old.hasBlockEntity()) {
			this.chunk.removeBlockEntity(pos);
		}

		if (state.hasBlockEntity()) {
			BlockEntity existing = this.chunk.getBlockEntity(pos);
			if (existing == null) {
				BlockEntity created = ((EntityBlock)state.getBlock()).newBlockEntity(pos.immutable(), state);
				if (created != null) {
					this.chunk.addAndRegisterBlockEntity(created);
				}
			} else {
				existing.setBlockState(state);
				// Iš naujo užregistruotas gauna tinkamą tikintį objektą (pvz., krosnis užgeso), bet lieka tas pats.
				this.chunk.removeBlockEntity(pos);
				this.chunk.addAndRegisterBlockEntity(existing);
			}
		}
	}

	void finish() {
		Heightmap.primeHeightmaps(this.chunk, EnumSet.of(
			Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE
		));
		this.chunk.initializeLightSources();
		ServerChunkCache chunkSource = this.level.getChunkSource();
		ThreadedLevelLightEngine light = chunkSource.getLightEngine();
		for (int i = 0; i < this.sections.length; i++) {
			boolean empty = this.sections[i].hasOnlyAir();
			if (empty != this.wasEmpty[i]) {
				SectionPos section = SectionPos.of(this.chunk.getPos(), this.chunk.getSectionYFromSectionIndex(i));
				light.updateSectionStatus(section, empty);
				chunkSource.onSectionEmptinessChanged(section.x(), section.y(), section.z(), empty);
			}
		}

		if (!this.lightChanges.isEmpty()) {
			LayerLightEventListener block = light.getLayerListener(LightLayer.BLOCK);
			LayerLightEventListener sky = light.getLayerListener(LightLayer.SKY);
			light.addTask(this.chunk.getPos().x(), this.chunk.getPos().z(), ThreadedLevelLightEngine.TaskType.PRE_UPDATE, () -> {
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
				for (int i = 0; i < this.lightChanges.size(); i++) {
					pos.set(this.lightChanges.getLong(i));
					block.checkBlock(pos);
					sky.checkBlock(pos);
				}
			});
		}

		this.chunk.markUnsaved();
	}
}
