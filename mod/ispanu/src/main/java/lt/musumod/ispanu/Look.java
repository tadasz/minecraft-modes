package lt.musumod.ispanu;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** I ka zaidejas ziuri: gyvis, blokas, vanduo arba, jei nieko nera, daiktas rankoje. */
public final class Look {
	/** enemy yra tik tada, kai matomas priesas. */
	public record Seen(Word word, Mob enemy) {
	}

	private Look() {
	}

	public static Seen at(ServerPlayer player, Targets targets) {
		Vec3 eye = player.getEyePosition();
		Vec3 direction = player.getViewVector(1);
		Vec3 far = eye.add(direction.scale(Settings.ENTITY_RANGE));

		HitResult wall = player.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 end = wall.getType() == HitResult.Type.MISS ? far : wall.getLocation();
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end,
				player.getBoundingBox().expandTowards(direction.scale(Settings.ENTITY_RANGE)).inflate(1),
				e -> e instanceof LivingEntity && e.isAlive() && !e.isInvisible(), 0.2F);
		if (entity != null) {
			Word word = targets.entity(entity.getEntity());
			if (word != null) return new Seen(word, targets.enemy(entity.getEntity()) != null && entity.getEntity() instanceof Mob mob ? mob : null);
		}

		boolean diving = player.isEyeInFluid(FluidTags.WATER);
		BlockHitResult block = player.level().clip(new ClipContext(eye, eye.add(direction.scale(Settings.BLOCK_RANGE)), ClipContext.Block.OUTLINE,
				diving ? ClipContext.Fluid.NONE : ClipContext.Fluid.SOURCE_ONLY, player));
		if (block.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = block.getBlockPos();
			Word word = targets.block(player.level().getBlockState(pos).getBlock());
			if (word != null) return new Seen(word, null);
		}
		Word held = targets.item(player.getMainHandItem().getItem());
		return held == null ? null : new Seen(held, null);
	}
}
