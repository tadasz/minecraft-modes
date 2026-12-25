package lt.musumod.jura.entity;

import java.util.List;
import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Mažas gaujos medžiotojas: puola tik su gauja, atidaro medines duris, peršoka vieno bloko tvorą. */
public class Velociraptor extends Dinosaur {
	private int packSize = 1;

	public Velociraptor(EntityType<? extends Velociraptor> type, Level level) {
		super(type, level);
		this.xpReward = 8;
		this.getNavigation().setCanOpenDoors(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, JuraSettings.RAPTOR_HEALTH).add(Attributes.ATTACK_DAMAGE, JuraSettings.RAPTOR_DAMAGE).add(Attributes.MOVEMENT_SPEED, JuraSettings.RAPTOR_SPEED)
				.add(Attributes.FOLLOW_RANGE, JuraSettings.RAPTOR_SIGHT).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.SAFE_FALL_DISTANCE, 6.0);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, target -> !this.isRaised() && !this.isBaby() && !this.dares(target),
				10.0F, 1.0, 1.3, EntitySelector.NO_CREATIVE_OR_SPECTATOR));
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
		this.goalSelector.addGoal(4, new OpenDoorGoal(this, false));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
				(target, level) -> this.isDangerous() && this.dares(target)));
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false,
				(target, level) -> this.isDangerous() && !(target instanceof Dinosaur)));
		this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Dinosaur.class, 20, true, false,
				(target, level) -> this.isRaised() && target instanceof Velociraptor raptor && !raptor.isRaised()));
	}

	/** Vienas raptorius žmogaus vengia, nebent badauja arba auka nusilpusi. */
	public boolean dares(LivingEntity target) {
		return this.packSize >= 2 || this.getFood() <= 5 || target.getHealth() <= JuraSettings.RAPTOR_WEAK_PLAYER_HEALTH;
	}

	/** Artimi suaugę raptoriai, įskaitant jį patį. Laukiniai ir augintiniai – skirtingos gaujos. */
	private List<Velociraptor> pack() {
		return this.level().getEntitiesOfClass(Velociraptor.class, this.getBoundingBox().inflate(JuraSettings.RAPTOR_PACK_RANGE),
				other -> other.isAlive() && !other.isBaby() && other.isRaised() == this.isRaised());
	}

	public int getPackSize() {
		return this.packSize;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (this.tickCount % 20 == 1) {
			this.packSize = Math.max(1, this.pack().size());
		}
		super.customServerAiStep(level);
		LivingEntity target = this.getTarget();
		if (target != null && this.tickCount % 20 == 0 && this.onGround() && this.distanceToSqr(target) > 4.0 && this.distanceToSqr(target) < 100.0
				&& (this.horizontalCollision || this.getNavigation().isDone())) {
			// Atsirėmė į kliūtį arba kelias baigėsi – šoka aukos link
			this.leap(target.position().subtract(this.position()));
		}
	}

	@Override
	protected void tryEscape(ServerLevel level) {
		BlockPos pos = this.blockPosition();
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos wall = pos.relative(direction);
			boolean blocked = level.getBlockState(wall).getCollisionShape(level, wall).max(Direction.Axis.Y) > 1.0;
			if (blocked && level.getBlockState(wall.above()).getCollisionShape(level, wall.above()).isEmpty()) {
				this.leap(Vec3.atLowerCornerOf(direction.getUnitVec3i()));
				return;
			}
		}
	}

	private void leap(Vec3 way) {
		Vec3 push = way.multiply(1, 0, 1).normalize().scale(0.45);
		this.setDeltaMovement(push.x, JuraSettings.RAPTOR_LEAP, push.z);
		this.needsSync = true;
	}

	@Override
	protected void onTargetSpotted(ServerLevel level, LivingEntity target) {
		this.playSound(this.voice(), 1.5F, 1.1F);
		if (this.isDangerous() && target instanceof Player) {
			for (Velociraptor other : this.pack()) {
				if (other != this && other.getTarget() == null && other.isDangerous()) {
					other.setTarget(target);
				}
			}
		}
	}

	@Override
	public boolean isPredator() {
		return true;
	}

	@Override
	public boolean eats(ItemStack stack) {
		return stack.is(JuraContent.CARNIVORE_FOOD);
	}

	@Override
	protected SoundEvent voice() {
		return JuraContent.RAPTOR_CALL;
	}
}
