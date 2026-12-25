package lt.musumod.raides.mixin;

import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.VanishEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Į duobę skysčiai bėga laisvai, bet iš dingusio chunko į nepaliestą gretimą – ne. */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
	@Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
	private void raides$stayInChunk(LevelAccessor accessor, BlockPos pos, BlockState state, Direction direction, FluidState target, CallbackInfo ci) {
		VanishEngine engine = RaidesMod.engine();
		if (engine != null && accessor instanceof Level level && direction.getAxis().isHorizontal()
			&& engine.isVanished(level, pos.relative(direction.getOpposite())) && !engine.isVanished(level, pos)) {
			ci.cancel();
		}
	}
}
