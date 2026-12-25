package lt.musumod.jura.entity;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ar vieta aptverta: vaikštant (lipant per 1 bloką, šokant žemyn) iš jos negalima išeiti. Atviri vartai = neaptverta. */
public final class Enclosure {
	/** Didžiausias aptvaro plotas blokais. */
	public static final int MAX_CELLS = 1024;
	private static final int MAX_DROP = 3;

	private Enclosure() {
	}

	/** „Užlieja“ plotą nuo dinozauro į visas puses: jei plotas pasibaigia nepasiekęs ribos, išeiti nėra kur. */
	public static boolean isEnclosed(ServerLevel level, BlockPos start) {
		LongOpenHashSet seen = new LongOpenHashSet();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		seen.add(start.asLong());
		queue.add(start.immutable());
		while (!queue.isEmpty()) {
			if (seen.size() > MAX_CELLS) {
				return false;
			}
			BlockPos cell = queue.poll();
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				BlockPos next = step(level, cell, cell.relative(direction));
				if (next != null && seen.add(next.asLong())) {
					queue.add(next);
				}
			}
		}
		return true;
	}

	/** Kur atsidurtum žengęs į gretimą langelį; null – kelias užtvertas. Tvora aukštesnė už 1 bloką, todėl neperlipama. */
	private static BlockPos step(ServerLevel level, BlockPos from, BlockPos to) {
		if (!level.isLoaded(to)) {
			return to; // neužkrauta teritorija laikoma laisve: plotas greitai viršys ribą
		}
		if (!isOpen(level, to)) {
			VoxelShape shape = level.getBlockState(to).getCollisionShape(level, to);
			boolean climbable = shape.max(Direction.Axis.Y) <= 1.0;
			return climbable && isOpen(level, to.above()) && isOpen(level, from.above()) ? to.above() : null;
		}
		BlockPos floor = to;
		for (int i = 0; i < MAX_DROP && isOpen(level, floor.below()); i++) {
			floor = floor.below();
		}
		return floor;
	}

	private static boolean isOpen(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}
}
