package lt.musumod.raides.mixin;

import java.util.List;
import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.VanishEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dingimo metu jau iškastas ir po to atkurtas blokas antrą kartą nieko neduoda. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
	@Shadow
	protected abstract BlockState asState();

	@Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
	private void raides$noSecondHarvest(LootParams.Builder params, CallbackInfoReturnable<List<ItemStack>> cir) {
		VanishEngine engine = RaidesMod.engine();
		if (engine != null) {
			Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
			if (origin != null && engine.isHarvested(params.getLevel(), BlockPos.containing(origin), this.asState())) {
				cir.setReturnValue(List.of());
			}
		}
	}
}
