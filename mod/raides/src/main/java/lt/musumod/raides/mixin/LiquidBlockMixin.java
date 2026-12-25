package lt.musumod.raides.mixin;

import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.VanishEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gretimo chunko lava prie duobės krašto nesustingsta nuo duobėje bėgančio vandens. */
@Mixin(LiquidBlock.class)
public abstract class LiquidBlockMixin {
	@Inject(method = "shouldSpreadLiquid", at = @At("HEAD"), cancellable = true)
	private void raides$keepNeighbourLava(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
		VanishEngine engine = RaidesMod.engine();
		if (engine == null || !engine.hasVanished() || engine.isVanished(level, pos)) {
			return;
		}

		for (Direction direction : Direction.Plane.HORIZONTAL) {
			if (engine.isVanished(level, pos.relative(direction))) {
				cir.setReturnValue(true);
				return;
			}
		}
	}
}
