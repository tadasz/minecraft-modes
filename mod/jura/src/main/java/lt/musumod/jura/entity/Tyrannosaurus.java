package lt.musumod.jura.entity;

import java.util.ArrayList;
import java.util.List;
import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraSettings;
import lt.musumod.jura.game.HuntDirector;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Vienišas didysis plėšrūnas. Mato tik judantį žaidėją ir pralaužia silpnas sienas. */
public class Tyrannosaurus extends Dinosaur {
	private static final double SMASH_RANGE = 14.0;
	private int smashTicks;
	private long nextRoar;

	public Tyrannosaurus(EntityType<? extends Tyrannosaurus> type, Level level) {
		super(type, level);
		this.xpReward = 40;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, JuraSettings.REX_HEALTH).add(Attributes.ATTACK_DAMAGE, JuraSettings.REX_DAMAGE).add(Attributes.MOVEMENT_SPEED, JuraSettings.REX_SPEED)
				.add(Attributes.FOLLOW_RANGE, JuraSettings.REX_SIGHT).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ATTACK_KNOCKBACK, 1.5)
				.add(Attributes.STEP_HEIGHT, 1.1);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
				(target, level) -> this.isDangerous() && target instanceof Player player && this.notices(player)));
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false,
				(target, level) -> this.isDangerous() && !(target instanceof Tyrannosaurus)));
		this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Dinosaur.class, 20, true, false,
				(target, level) -> this.isRaised() && target instanceof Dinosaur dino && dino.isPredator() && !dino.isRaised()));
	}

	/** Nejudančio žaidėjo nemato, nebent jis visai šalia arba ką tik įkando pats. */
	public boolean notices(Player player) {
		return !HuntDirector.isStandingStill(player) || this.distanceToSqr(player) < JuraSettings.REX_SMELL_RANGE * JuraSettings.REX_SMELL_RANGE || this.getLastHurtByMob() == player;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		LivingEntity target = this.getTarget();
		if (target instanceof Player player && !this.notices(player)) {
			this.setTarget(null);
			this.getNavigation().stop();
			target = null;
		}
		if (target != null && this.isDangerous() && this.distanceToSqr(target) < SMASH_RANGE * SMASH_RANGE
				&& (this.horizontalCollision || this.getNavigation().isDone()) && !this.isWithinMeleeAttackRange(target)) {
			// Kelio prie aukos nėra: laužia tai, kas tiesiai priekyje. Kuo kietesnis blokas, tuo ilgiau
			this.smashTicks++;
			Vec3 way = target.position().subtract(this.position()).multiply(1, 0, 1).normalize();
			AABB front = this.getBoundingBox().move(way.scale(1.5));
			List<BlockPos> blocks = this.breakable(level, front, false);
			float hardness = 0;
			for (BlockPos pos : blocks) {
				hardness = Math.max(hardness, level.getBlockState(pos).getDestroySpeed(level, pos));
			}
			if (!blocks.isEmpty() && this.smashTicks > 10 + 15 * hardness) {
				this.smash(level, blocks);
			}
		} else {
			this.smashTicks = 0;
		}
	}

	@Override
	protected void tryEscape(ServerLevel level) {
		List<BlockPos> blocks = this.breakable(level, this.getBoundingBox().inflate(1.5, 0, 1.5), true);
		if (!blocks.isEmpty()) {
			this.smash(level, blocks);
		}
	}

	private List<BlockPos> breakable(ServerLevel level, AABB area, boolean onlyPenWalls) {
		List<BlockPos> found = new ArrayList<>();
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return found;
		}
		AABB box = area.deflate(0.01);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 0.1, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			BlockState state = level.getBlockState(pos);
			float hardness = state.getDestroySpeed(level, pos);
			if (!state.isAir() && hardness >= 0 && hardness <= 3.0F && state.getFluidState().isEmpty() && !state.hasBlockEntity()
					&& !state.is(JuraContent.REX_PROOF) && !state.getCollisionShape(level, pos).isEmpty()
					&& (!onlyPenWalls || state.is(JuraContent.PEN_WALLS))) {
				found.add(pos.immutable());
			}
		}
		return found;
	}

	private void smash(ServerLevel level, List<BlockPos> blocks) {
		this.smashTicks = 0;
		this.triggerAnim("action", "attack");
		for (BlockPos pos : blocks) {
			level.destroyBlock(pos, true, this);
		}
	}

	@Override
	protected void onTargetSpotted(ServerLevel level, LivingEntity target) {
		if (level.getGameTime() >= this.nextRoar) {
			this.nextRoar = level.getGameTime() + 300;
			this.triggerAnim("action", "roar");
			this.playSound(this.voice(), 3.0F, 1.0F);
		}
	}

	@Override
	protected AABB getAttackBoundingBox(double horizontalExpansion) {
		return super.getAttackBoundingBox(horizontalExpansion + 1.0); // galva siekia toliau už kūną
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
		return JuraContent.REX_ROAR;
	}
}
