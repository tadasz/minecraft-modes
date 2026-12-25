package lt.musumod.raides.mixin;

import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.VanishEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dingusiame chunke blokų laikas sustoja: likęs smėlis kabo ore, o ne krenta. Skysčiai teka toliau. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	@Inject(method = "tickBlock", at = @At("HEAD"), cancellable = true)
	private void raides$freezeBlocks(BlockPos pos, Block type, CallbackInfo ci) {
		VanishEngine engine = RaidesMod.engine();
		if (engine != null && engine.isVanished((ServerLevel)(Object)this, pos)) {
			ci.cancel();
		}
	}
}
