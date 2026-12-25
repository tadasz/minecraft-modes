package lt.musumod.raides.mixin;

import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.VanishEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.CollectingNeighborUpdater;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gretimo chunko fakelai, lovos ir pan. nesužino apie duobę, todėl nenukrenta. */
@Mixin(CollectingNeighborUpdater.class)
public abstract class CollectingNeighborUpdaterMixin {
	@Shadow
	@Final
	private Level level;

	@Inject(method = "shapeUpdate", at = @At("HEAD"), cancellable = true)
	private void raides$isolateHole(
		Direction direction, BlockState neighborState, BlockPos pos, BlockPos neighborPos, int updateFlags, int updateLimit, CallbackInfo ci
	) {
		VanishEngine engine = RaidesMod.engine();
		if (engine != null && !this.level.isClientSide() && engine.isVanished(this.level, neighborPos) && !engine.isVanished(this.level, pos)) {
			ci.cancel();
		}
	}
}
