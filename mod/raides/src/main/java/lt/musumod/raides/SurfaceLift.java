package lt.musumod.raides;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Žaidėjo iškėlimas iš atsistačiusio chunko ant žemės paviršiaus. */
public final class SurfaceLift {
	private SurfaceLift() {
	}

	/**
	 * @param standingY aukštis, kuriame žaidėjas stovėjo blokams dingstant, arba null, jei jo ten nebuvo
	 * @return ar žaidėjas perkeltas
	 */
	public static boolean liftIfInHole(ServerPlayer player, @Nullable Double standingY) {
		ServerLevel level = player.level();
		if (player.isSpectator() || !player.isAlive() || player.getY() < level.getMinY()) {
			return false;
		}

		boolean stuck = isStuck(player);
		boolean below = player.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
		// Kas visą laiką išstovėjo ant išlikusio bloko, tas duobėje nebuvo ir jam vieta liko laisva.
		boolean stayedPut = standingY != null && Math.abs(standingY - player.getY()) < 1.0;
		return (stuck || below && !stayedPut) && lift(player);
	}

	/** Prisijungus: chunkas galėjo atsistatyti, kol žaidėjas buvo atsijungęs. */
	public static boolean liftIfStuck(ServerPlayer player) {
		return !player.isSpectator() && player.isAlive() && player.getY() >= player.level().getMinY() && isStuck(player) && lift(player);
	}

	private static boolean isStuck(ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
		BlockPos eyes = BlockPos.containing(player.getEyePosition());
		return level.getBlockState(feet).isSuffocating(level, feet) || level.getBlockState(eyes).isSuffocating(level, eyes);
	}

	private static boolean lift(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 target = level.dimensionType().hasCeiling() ? findUnderCeiling(player) : findSurface(player);
		if (target == null) {
			return false;
		}

		player.stopRiding();
		player.teleportTo(level, target.x, target.y, target.z, Set.of(), player.getYRot(), player.getXRot(), true);
		player.setDeltaMovement(Vec3.ZERO);
		player.resetFallDistance();
		return true;
	}

	/** Arčiausias to paties chunko stulpelis, kurio paviršiuje saugu stovėti. */
	private static @Nullable Vec3 findSurface(ServerPlayer player) {
		ServerLevel level = player.level();
		ChunkPos chunk = player.chunkPosition();
		Vec3 best = null;
		double bestScore = Double.MAX_VALUE;
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
				for (Heightmap.Types type : new Heightmap.Types[]{Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.MOTION_BLOCKING}) {
					int y = level.getHeight(type, x, z);
					if (y <= level.getMinY() || !isSafe(player, x, y, z)) {
						continue;
					}

					double dx = x + 0.5 - player.getX();
					double dz = z + 0.5 - player.getZ();
					// Sausuma geriau už vandenį.
					double score = dx * dx + dz * dz + (level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty() ? 0 : 1000);
					if (score < bestScore) {
						bestScore = score;
						best = new Vec3(x + 0.5, y, z + 0.5);
					}

					break;
				}
			}
		}

		return best;
	}

	/** Nether: virš lubų nekeliame, ieškome artimiausios laisvos vietos aukštyn, paskui žemyn. */
	private static @Nullable Vec3 findUnderCeiling(ServerPlayer player) {
		ServerLevel level = player.level();
		ChunkPos chunk = player.chunkPosition();
		int top = level.getMinY() + level.dimensionType().logicalHeight() - 2;
		int start = Math.min(player.getBlockY(), top);
		for (int step = 0; step <= top - level.getMinY(); step++) {
			for (int y : step == 0 ? new int[]{start} : new int[]{start + step, start - step}) {
				if (y <= level.getMinY() || y >= top) {
					continue;
				}

				Vec3 best = null;
				double bestDistance = Double.MAX_VALUE;
				for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
					for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
						BlockPos floor = new BlockPos(x, y - 1, z);
						double distance = player.distanceToSqr(x + 0.5, player.getY(), z + 0.5);
						if (distance < bestDistance && !level.getBlockState(floor).getCollisionShape(level, floor).isEmpty() && isSafe(player, x, y, z)) {
							bestDistance = distance;
							best = new Vec3(x + 0.5, y, z + 0.5);
						}
					}
				}

				if (best != null) {
					return best;
				}
			}
		}

		return null;
	}

	private static boolean isSafe(Entity player, int x, int y, int z) {
		ServerLevel level = (ServerLevel)player.level();
		BlockPos feet = new BlockPos(x, y, z);
		BlockPos floor = feet.below();
		if (!level.getFluidState(feet).isEmpty()
			|| level.getFluidState(floor).is(net.minecraft.tags.FluidTags.LAVA)
			|| level.getBlockState(feet).is(net.minecraft.tags.BlockTags.FIRE)
			|| level.getBlockState(floor).is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
			|| level.getBlockState(floor).is(net.minecraft.world.level.block.Blocks.CACTUS)) {
			return false;
		}

		AABB box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(x + 0.5, y, z + 0.5).deflate(1.0E-3);
		return level.noCollision(player, box);
	}
}
