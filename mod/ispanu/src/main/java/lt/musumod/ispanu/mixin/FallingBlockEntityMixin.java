package lt.musumod.ispanu.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import lt.musumod.ispanu.PlacedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Padetas smelis lieka "padetas" ir nukrites. */
@Mixin(FallingBlockEntity.class)
abstract class FallingBlockEntityMixin {
	@Unique
	private static final String ISPANU_PLACED = "ispanu_padetas";

	@Inject(method = "fall", at = @At("RETURN"))
	private static void ispanu$startFalling(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<FallingBlockEntity> result) {
		if (!level.isClientSide() && PlacedBlocks.unmark(level, pos)) result.getReturnValue().addTag(ISPANU_PLACED);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean ispanu$land(Level level, BlockPos pos, BlockState state, Operation<Boolean> original) {
		boolean changed = original.call(level, pos, state);
		if (changed && ((FallingBlockEntity) (Object) this).entityTags().contains(ISPANU_PLACED)) PlacedBlocks.mark(level, pos);
		return changed;
	}
}
