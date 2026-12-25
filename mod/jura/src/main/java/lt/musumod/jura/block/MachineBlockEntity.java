package lt.musumod.jura.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class MachineBlockEntity extends BlockEntity {
	protected int progress;

	protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public abstract boolean accepts(ItemStack stack);

	/** Paima iš krūvelės, kiek telpa. */
	public abstract void insert(ItemStack stack, Player player);

	public abstract Component status();

	protected abstract boolean canWork(ServerLevel level);

	protected abstract int duration();

	protected abstract void finish(ServerLevel level);

	/** Kas iškrenta sugriovus. */
	protected abstract Iterable<ItemStack> contents();

	public void serverTick(ServerLevel level) {
		boolean working = this.canWork(level);
		if (this.getBlockState().getValue(MachineBlock.WORKING) != working) {
			level.setBlockAndUpdate(this.worldPosition, this.getBlockState().setValue(MachineBlock.WORKING, working));
		}
		if (!working) {
			return;
		}
		this.progress++;
		this.setChanged();
		if (this.progress % 20 == 0) {
			level.sendParticles(ParticleTypes.WAX_ON, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5, 2, 0.25, 0.05, 0.25, 0.0);
		}
		if (this.progress >= this.duration()) {
			this.progress = 0;
			this.finish(level);
		}
	}

	protected int percent() {
		return this.progress * 100 / this.duration();
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (this.level != null) {
			for (ItemStack stack : this.contents()) {
				Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), stack);
			}
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("Progress", this.progress);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.progress = input.getIntOr("Progress", 0);
	}
}
