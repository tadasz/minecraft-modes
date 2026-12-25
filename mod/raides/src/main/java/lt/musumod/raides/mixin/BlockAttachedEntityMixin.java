package lt.musumod.raides.mixin;

import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.VanishEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Paveikslai ir rėmeliai palaukia, kol siena grįš. */
@Mixin(BlockAttachedEntity.class)
public abstract class BlockAttachedEntityMixin {
	@Shadow
	protected BlockPos pos;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void raides$waitForWall(CallbackInfo ci) {
		VanishEngine engine = RaidesMod.engine();
		Entity self = (Entity)(Object)this;
		if (engine == null || !engine.hasVanished() || self.level().isClientSide()) {
			return;
		}

		boolean near = engine.isVanished(self.level(), this.pos);
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			near |= engine.isVanished(self.level(), this.pos.relative(direction));
		}

		if (near) {
			ci.cancel();
		}
	}
}
