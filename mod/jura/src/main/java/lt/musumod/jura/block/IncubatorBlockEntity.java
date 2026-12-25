package lt.musumod.jura.block;

import java.util.List;
import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraSettings;
import lt.musumod.jura.entity.Dinosaur;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** DNR + kiaušinis + šiluma iš apačios -> išaugintas jauniklis. */
public class IncubatorBlockEntity extends MachineBlockEntity {
	private ItemStack dna = ItemStack.EMPTY;
	private ItemStack egg = ItemStack.EMPTY;

	public IncubatorBlockEntity(BlockPos pos, BlockState state) {
		super(JuraContent.INCUBATOR_ENTITY, pos, state);
	}

	private boolean isDna(ItemStack stack) {
		return JuraContent.DNA.containsKey(stack.getItem());
	}

	@Override
	public boolean accepts(ItemStack stack) {
		return this.isDna(stack) || stack.is(ItemTags.EGGS);
	}

	@Override
	public void insert(ItemStack stack, Player player) {
		if (this.isDna(stack) && this.dna.isEmpty()) {
			this.dna = stack.copyWithCount(1);
			stack.consume(1, player);
		} else if (stack.is(ItemTags.EGGS) && this.egg.isEmpty()) {
			this.egg = stack.copyWithCount(1);
			stack.consume(1, player);
		}
		this.setChanged();
	}

	private boolean isHeated() {
		if (this.level == null) {
			return false;
		}
		BlockState below = this.level.getBlockState(this.worldPosition.below());
		return below.is(JuraContent.INCUBATOR_HEAT) && (!below.hasProperty(CampfireBlock.LIT) || below.getValue(CampfireBlock.LIT));
	}

	@Override
	public Component status() {
		if (this.dna.isEmpty()) {
			return Component.translatable("jura.incubator.needs_dna");
		}
		if (this.egg.isEmpty()) {
			return Component.translatable("jura.incubator.needs_egg", this.dna.getHoverName());
		}
		if (!this.isHeated()) {
			return Component.translatable("jura.incubator.cold");
		}
		return Component.translatable("jura.incubator.working", this.dna.getHoverName(), this.percent());
	}

	@Override
	protected boolean canWork(ServerLevel level) {
		return !this.dna.isEmpty() && !this.egg.isEmpty() && this.isHeated();
	}

	@Override
	protected int duration() {
		return JuraSettings.INCUBATOR_TICKS;
	}

	@Override
	protected void finish(ServerLevel level) {
		EntityType<? extends Dinosaur> type = JuraContent.DNA.get(this.dna.getItem());
		Dinosaur baby = type == null ? null : type.create(level, EntitySpawnReason.BREEDING);
		if (baby == null) {
			return;
		}
		this.dna = ItemStack.EMPTY;
		this.egg = ItemStack.EMPTY;
		this.setChanged();
		baby.hatch();
		baby.snapTo(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0, this.worldPosition.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
		level.addFreshEntity(baby);
		level.playSound(null, this.worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.8F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, baby.getX(), baby.getY(0.5), baby.getZ(), 15, 0.4, 0.4, 0.4, 0.0);
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(baby) < 32 * 32) {
				player.sendSystemMessage(Component.translatable("jura.incubator.hatched", baby.getDisplayName()));
				CriteriaTriggers.SUMMONED_ENTITY.trigger(player, baby);
			}
		}
	}

	@Override
	protected Iterable<ItemStack> contents() {
		return List.of(this.dna, this.egg);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("Dna", ItemStack.OPTIONAL_CODEC, this.dna);
		output.store("Egg", ItemStack.OPTIONAL_CODEC, this.egg);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.dna = input.read("Dna", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		this.egg = input.read("Egg", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
	}
}
