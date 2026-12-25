package lt.musumod.ispanu.mixin;

import lt.musumod.ispanu.PlacedBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mixin – musu kodas, iterptas i Minecraft klase. Cia isimename kiekviena zaidejo padeta bloka: Fabric tam ivykio neturi. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	@Inject(method = "placeBlock", at = @At("RETURN"))
	private void ispanu$markPlaced(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> result) {
		if (result.getReturnValueZ()) PlacedBlocks.placed(context.getLevel(), context.getClickedPos(), state);
	}
}
