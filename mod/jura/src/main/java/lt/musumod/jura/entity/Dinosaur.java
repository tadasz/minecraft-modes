package lt.musumod.jura.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import lt.musumod.jura.JuraSettings;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Bendra visų dinozaurų dalis: sotumas, laukinis ar išaugintas, pabėgęs ar aptvare. */
public abstract class Dinosaur extends Animal implements GeoEntity {
	public static final int MAX_FOOD = 100;
	private static final int ENCLOSURE_CHECK_TICKS = 100;

	private static final EntityDataAccessor<Integer> FOOD = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> RAISED = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");

	private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
	private int looseTicks;

	protected Dinosaur(EntityType<? extends Dinosaur> type, Level level) {
		super(type, level);
	}

	// ---- Taisyklės, kurias keičia rūšys ----

	public abstract boolean isPredator();

	/** Ar valgo tokį daiktą (iš rankos arba nuo žemės). */
	public abstract boolean eats(ItemStack stack);

	protected abstract SoundEvent voice();

	/** Alkanas, uždarytas ir be taikinio: bando ištrūkti. */
	protected void tryEscape(ServerLevel level) {
	}

	// ---- Būsena ----

	public int getFood() {
		return this.entityData.get(FOOD);
	}

	public void setFood(int food) {
		this.entityData.set(FOOD, Math.clamp(food, 0, MAX_FOOD));
	}

	public boolean isHungry() {
		return this.getFood() < JuraSettings.HUNGRY_BELOW;
	}

	/** Išaugintas iš DNR, o ne laukinis. */
	public boolean isRaised() {
		return this.entityData.get(RAISED);
	}

	public void setRaised(boolean raised) {
		this.entityData.set(RAISED, raised);
	}

	public boolean isLoose() {
		return this.isRaised() && this.looseTicks >= JuraSettings.LOOSE_LIMIT_TICKS;
	}

	/** Ar dabar medžioja žmones: alkanas plėšrūnas arba per ilgai laisvėje buvęs augintinis. */
	public boolean isDangerous() {
		return this.isPredator() && !this.isBaby() && (this.isHungry() || this.isLoose());
	}

	/** Paverčia ką tik išsiritusiu jaunikliu. */
	public void hatch() {
		this.setRaised(true);
		this.setFood(JuraSettings.RAISED_START_FOOD);
		this.setBaby(true);
		this.setPersistenceRequired();
	}

	public void feed(int amount) {
		this.setFood(this.getFood() + amount);
		this.heal(4.0F);
		if (this.isBaby()) {
			this.ageUp(getSpeedUpSecondsWhenFeeding(-this.getAge()), true);
		}
		this.playSound(SoundEvents.GENERIC_EAT.value(), 1.0F, 0.7F);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY(0.8), this.getZ(), 6, 0.5, 0.3, 0.5, 0.0);
		}
	}

	// ---- Elgsena ----

	/** Tikslai: mažesnis skaičius – svarbiau. Rūšys savo tikslus prideda prie šitų. */
	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new EatDroppedFoodGoal(this));
		this.goalSelector.addGoal(2, new PanicGoal(this, 1.3) {
			@Override
			protected boolean shouldPanic() {
				return Dinosaur.this.isBaby() ? super.shouldPanic() : Dinosaur.this.isOnFire();
			}
		});
		this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !this.isBaby() && super.canAttack(target);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (this.tickCount % (this.isRaised() ? JuraSettings.RAISED_HUNGER_TICKS : JuraSettings.WILD_HUNGER_TICKS) == 0) {
			this.setFood(this.getFood() - 1);
		}
		if (this.tickCount % 200 == 0 && this.getFood() > 50) {
			this.heal(1.0F);
		}
		// Aptvaro paieška brangi, todėl daroma retai, o skirtingi dinozaurai – skirtingu metu
		if ((this.tickCount + this.getId()) % ENCLOSURE_CHECK_TICKS == 0 && this.isRaised()) {
			this.updateLoose(level);
			if (this.isPredator() && !this.isBaby() && this.isHungry() && this.getTarget() == null) {
				this.tryEscape(level);
			}
		}
		// Pasisotinęs plėšrūnas palieka žaidėją ramybėje, nebent tas ką tik jį puolė
		if (this.isPredator() && this.getTarget() instanceof Player player && !this.isDangerous() && this.getLastHurtByMob() != player) {
			this.setTarget(null);
		}
	}

	private void updateLoose(ServerLevel level) {
		if (this.isLeashed() || Enclosure.isEnclosed(level, this.blockPosition())) {
			this.looseTicks = 0;
		} else {
			this.looseTicks = Math.min(JuraSettings.LOOSE_LIMIT_TICKS, this.looseTicks + ENCLOSURE_CHECK_TICKS);
		}
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity entity, DamageSource source) {
		if (this.isPredator()) {
			this.setFood(this.getFood() + JuraSettings.FOOD_PER_KILL);
		}
		return super.killedEntity(level, entity, source);
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		this.triggerAnim("action", "attack");
		return super.doHurtTarget(level, target);
	}

	@Override
	public void setTarget(@Nullable LivingEntity target) {
		// Kviečiama ir tada, kai taikinys nesikeičia, todėl riaumojame tik radę naują
		boolean spotted = target != null && this.getTarget() == null;
		super.setTarget(target);
		if (spotted && this.getTarget() != null && this.level() instanceof ServerLevel level) {
			this.onTargetSpotted(level, this.getTarget());
		}
	}

	protected void onTargetSpotted(ServerLevel level, LivingEntity target) {
	}

	// ---- Žaidėjo veiksmai ----

	@Override
	public boolean isFood(ItemStack stack) {
		return false; // neveisiami: nauji tik iš DNR
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return null;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (this.eats(stack)) {
			if (!this.level().isClientSide()) {
				if (this.getFood() >= MAX_FOOD) {
					player.sendOverlayMessage(Component.translatable("jura.dino.full", this.getDisplayName()));
				} else {
					this.usePlayerItem(player, hand, stack);
					this.feed(JuraSettings.FOOD_PER_ITEM);
					player.sendOverlayMessage(this.status());
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
			if (!this.level().isClientSide()) {
				player.sendOverlayMessage(this.status());
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	public Component status() {
		String mood;
		if (this.isDangerous()) {
			mood = this.isHungry() ? "hungry" : "loose";
		} else if (this.isHungry()) {
			mood = "wants_food";
		} else {
			mood = !this.isRaised() ? "wild" : this.looseTicks > 0 ? "outside" : "calm";
		}
		return Component.translatable("jura.dino.status", this.getDisplayName(), this.getFood(), MAX_FOOD, Component.translatable("jura.dino.mood." + mood));
	}

	// ---- Garsai, išsaugojimas, animacijos ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return this.voice();
	}

	@Override
	protected @Nullable SoundEvent getHurtSound(DamageSource source) {
		return this.voice();
	}

	@Override
	protected @Nullable SoundEvent getDeathSound() {
		return this.voice();
	}

	@Override
	public int getAmbientSoundInterval() {
		return 240;
	}

	@Override
	public boolean removeWhenFarAway(double distSqr) {
		return !this.isRaised();
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
		return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(false) : group);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(FOOD, JuraSettings.WILD_START_FOOD);
		data.define(RAISED, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Food", this.getFood());
		output.putBoolean("Raised", this.isRaised());
		output.putInt("LooseTicks", this.looseTicks);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setFood(input.getIntOr("Food", JuraSettings.WILD_START_FOOD));
		this.setRaised(input.getBooleanOr("Raised", false));
		this.looseTicks = input.getIntOr("LooseTicks", 0);
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		controllers.add(new AnimationController<Dinosaur>("move", 5, test -> {
			if (!test.isMoving()) {
				return test.setAndContinue(IDLE);
			}
			double speed = test.animatable().getDeltaMovement().horizontalDistanceSqr();
			return test.setAndContinue(speed > 0.03 || test.animatable().isAggressive() ? RUN : WALK);
		}));
		controllers.add(new AnimationController<Dinosaur>("action", 2, test -> PlayState.STOP)
				.triggerableAnim("attack", RawAnimation.begin().thenPlay("attack"))
				.triggerableAnim("roar", RawAnimation.begin().thenPlay("roar")));
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return this.animations;
	}
}
