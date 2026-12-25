package lt.musumod.raides.mixin;

import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.VanishEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Jau iškasto bloko negalima patraukti stūmokliu, nes taip dingtų jo žyma. */
@Mixin(PistonBaseBlock.class)
public abstract class PistonBaseBlockMixin {
	@Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
	private static void raides$keepHarvested(
		BlockState state, Level level, BlockPos pos, Direction direction, boolean allowDestroyable, Direction connectionDirection,
		CallbackInfoReturnable<Boolean> cir
	) {
		VanishEngine engine = RaidesMod.engine();
		if (engine != null && !level.isClientSide() && engine.isHarvested(level, pos, state)) {
			cir.setReturnValue(false);
		}
	}
}
