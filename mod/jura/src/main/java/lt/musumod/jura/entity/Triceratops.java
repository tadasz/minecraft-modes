package lt.musumod.jura.entity;

import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraSettings;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.EatBlockGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Taikus žolėdis: ganosi, o užpultas gina visą bandą ragais. */
public class Triceratops extends Dinosaur {
	public Triceratops(EntityType<? extends Triceratops> type, Level level) {
		super(type, level);
		this.xpReward = 12;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, JuraSettings.TRICERATOPS_HEALTH).add(Attributes.ATTACK_DAMAGE, JuraSettings.TRICERATOPS_DAMAGE).add(Attributes.MOVEMENT_SPEED, JuraSettings.TRICERATOPS_SPEED)
				.add(Attributes.FOLLOW_RANGE, 20.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.ATTACK_KNOCKBACK, 2.0)
				.add(Attributes.ARMOR, 6.0).add(Attributes.STEP_HEIGHT, 1.0);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.6, true));
		this.goalSelector.addGoal(5, new EatBlockGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
	}

	@Override
	public void ate() {
		super.ate();
		this.setFood(this.getFood() + 20);
	}

	@Override
	public boolean isPredator() {
		return false;
	}

	@Override
	public boolean eats(ItemStack stack) {
		return stack.is(JuraContent.HERBIVORE_FOOD);
	}

	@Override
	protected SoundEvent voice() {
		return JuraContent.TRICERATOPS_CALL;
	}
}
