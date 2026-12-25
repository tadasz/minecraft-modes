package lt.musumod.jura.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DnaAnalyzerBlock extends MachineBlock {
	public DnaAnalyzerBlock(Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DnaAnalyzerBlockEntity(pos, state);
	}
}
