package lt.musumod.ispanu;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Zaideju padeti blokai, issaugoti kartu su chunk'u: is ju dauginto grobio nera. */
public final class PlacedBlocks {
	private static final AttachmentType<LongOpenHashSet> PLACED = AttachmentRegistry.<LongOpenHashSet>builder()
			.persistent(Codec.LONG_STREAM.xmap(s -> new LongOpenHashSet(s.toArray()), s -> LongStream.of(s.toLongArray())))
			.buildAndRegister(IspanuMod.id("padeti_blokai"));

	private PlacedBlocks() {
	}

	static void init() {
	}

	public static void placed(Level level, BlockPos pos, BlockState state) {
		if (level.isClientSide()) return;
		// Is sodinuko uzauges medis yra tikras medis
		if (state.getBlock() instanceof SaplingBlock) unmark(level, pos);
		else mark(level, pos);
	}

	public static void mark(Level level, BlockPos pos) {
		LevelChunk chunk = level.getChunkAt(pos);
		if (chunk.getAttachedOrCreate(PLACED, LongOpenHashSet::new).add(pos.asLong())) chunk.markUnsaved();
	}

	public static boolean unmark(Level level, BlockPos pos) {
		LevelChunk chunk = level.getChunkAt(pos);
		LongOpenHashSet set = chunk.getAttached(PLACED);
		if (set == null || !set.remove(pos.asLong())) return false;
		chunk.markUnsaved();
		return true;
	}

	public static boolean isPlaced(Level level, BlockPos pos) {
		return isPlaced(level.getChunkAt(pos), pos);
	}

	public static boolean isPlaced(LevelChunk chunk, BlockPos pos) {
		LongOpenHashSet set = chunk.getAttached(PLACED);
		return set != null && set.contains(pos.asLong());
	}

	/** Pasetas derlius skaiciuojamas tik subrendes; visi kiti blokai – tik jei ju nepadejo zaidejas. */
	public static boolean mayMultiply(Level level, BlockPos pos, BlockState state) {
		if (state.getBlock() instanceof CropBlock crop) return crop.isMaxAge(state);
		return !isPlaced(level, pos);
	}

	/** Stumoklis perkelia bloka: zyme keliauja kartu. */
	public static void moved(Level level, List<BlockPos> positions, Direction direction) {
		List<BlockPos> marked = new ArrayList<>();
		for (BlockPos pos : positions) {
			if (unmark(level, pos)) marked.add(pos.relative(direction));
		}
		marked.forEach(pos -> mark(level, pos));
	}
}
