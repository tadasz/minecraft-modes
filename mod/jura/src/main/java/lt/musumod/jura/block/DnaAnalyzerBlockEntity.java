package lt.musumod.jura.block;

import java.util.List;
import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Fosilija -> atsitiktinės rūšies DNR arba, jei nepasisekė, kaulamilčiai. */
public class DnaAnalyzerBlockEntity extends MachineBlockEntity {
	public static final int CAPACITY = 16;
	private int fossils;

	public DnaAnalyzerBlockEntity(BlockPos pos, BlockState state) {
		super(JuraContent.DNA_ANALYZER_ENTITY, pos, state);
	}

	/** roll – atsitiktinis skaičius nuo 0 iki 99. Tikimybės surašytos JuraSettings. */
	public static Item result(int roll) {
		if (roll < JuraSettings.TRICERATOPS_DNA_CHANCE) {
			return JuraContent.TRICERATOPS_DNA;
		}
		roll -= JuraSettings.TRICERATOPS_DNA_CHANCE;
		if (roll < JuraSettings.VELOCIRAPTOR_DNA_CHANCE) {
			return JuraContent.VELOCIRAPTOR_DNA;
		}
		roll -= JuraSettings.VELOCIRAPTOR_DNA_CHANCE;
		return roll < JuraSettings.TYRANNOSAURUS_DNA_CHANCE ? JuraContent.TYRANNOSAURUS_DNA : Items.BONE_MEAL;
	}

	@Override
	public boolean accepts(ItemStack stack) {
		return stack.is(JuraContent.FOSSIL);
	}

	@Override
	public void insert(ItemStack stack, Player player) {
		int count = Math.min(stack.getCount(), CAPACITY - this.fossils);
		this.fossils += count;
		stack.consume(count, player);
		this.setChanged();
	}

	@Override
	public Component status() {
		return this.fossils == 0 ? Component.translatable("jura.analyzer.empty") : Component.translatable("jura.analyzer.working", this.fossils, CAPACITY, this.percent());
	}

	@Override
	protected boolean canWork(ServerLevel level) {
		return this.fossils > 0;
	}

	@Override
	protected int duration() {
		return JuraSettings.ANALYZER_TICKS;
	}

	@Override
	protected void finish(ServerLevel level) {
		this.fossils--;
		Item result = result(level.getRandom().nextInt(100));
		ItemEntity drop = new ItemEntity(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5, new ItemStack(result));
		drop.setDeltaMovement(0, 0.15, 0);
		level.addFreshEntity(drop);
		level.playSound(null, this.worldPosition, result == Items.BONE_MEAL ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.7F, 0.8F);
	}

	@Override
	protected Iterable<ItemStack> contents() {
		return this.fossils > 0 ? List.of(new ItemStack(JuraContent.FOSSIL, this.fossils)) : List.of();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("Fossils", this.fossils);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.fossils = input.getIntOr("Fossils", 0);
	}
}
