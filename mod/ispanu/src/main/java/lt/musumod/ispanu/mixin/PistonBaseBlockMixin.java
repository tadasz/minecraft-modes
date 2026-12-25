package lt.musumod.ispanu.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import lt.musumod.ispanu.PlacedBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Kai stumoklis pastumia blokus, "padeta" zyme persikelia kartu; kitaip ja butu galima nusiplauti. */
@Mixin(PistonBaseBlock.class)
abstract class PistonBaseBlockMixin {
	@ModifyExpressionValue(method = "moveBlocks", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/piston/PistonStructureResolver;getToPush()Ljava/util/List;"))
	private List<BlockPos> ispanu$moveMarks(List<BlockPos> positions, @Local(argsOnly = true) Level level,
			@Local(argsOnly = true) Direction direction, @Local(argsOnly = true) boolean extending) {
		if (!level.isClientSide()) PlacedBlocks.moved(level, positions, extending ? direction : direction.getOpposite());
		return positions;
	}
}
