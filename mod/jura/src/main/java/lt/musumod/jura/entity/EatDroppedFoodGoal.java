package lt.musumod.jura.entity;

import java.util.Comparator;
import java.util.EnumSet;
import lt.musumod.jura.JuraSettings;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import org.jspecify.annotations.Nullable;

/** Eina prie numesto maisto ir jį suėda. Svarbiau už puolimą, todėl numesta mėsa nukreipia plėšrūną. */
class EatDroppedFoodGoal extends Goal {
	private static final double RANGE = 12.0;
	private static final int GIVE_UP_TICKS = 160;
	private final Dinosaur dino;
	private @Nullable ItemEntity food;
	private int ticks;
	private long nextTry;

	EatDroppedFoodGoal(Dinosaur dino) {
		this.dino = dino;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (this.dino.getFood() > Dinosaur.MAX_FOOD - JuraSettings.FOOD_PER_ITEM || this.dino.level().getGameTime() < this.nextTry) {
			return false;
		}
		this.food = this.dino.level().getEntitiesOfClass(ItemEntity.class, this.dino.getBoundingBox().inflate(RANGE, 4.0, RANGE), this::isEdible)
				.stream().min(Comparator.comparingDouble(this.dino::distanceToSqr)).orElse(null);
		return this.food != null;
	}

	private boolean isEdible(ItemEntity item) {
		return item.isAlive() && this.dino.eats(item.getItem());
	}

	@Override
	public boolean canContinueToUse() {
		return this.food != null && this.isEdible(this.food) && this.ticks < GIVE_UP_TICKS;
	}

	@Override
	public void start() {
		this.ticks = 0;
	}

	@Override
	public void stop() {
		// Nepasiekiamas maistas (už tvoros) neturi amžinai laikyti dinozauro vietoje
		this.nextTry = this.dino.level().getGameTime() + (this.ticks >= GIVE_UP_TICKS ? 200 : 10);
		this.food = null;
		this.dino.getNavigation().stop();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		this.ticks++;
		// canContinueToUse tikrinamas tik kas antrą tiką, tad maisto čia jau gali nebebūti
		if (this.food == null || !this.isEdible(this.food)) {
			return;
		}
		this.dino.getLookControl().setLookAt(this.food);
		if (this.dino.getBoundingBox().inflate(1.0).intersects(this.food.getBoundingBox())) {
			this.food.getItem().shrink(1);
			if (this.food.getItem().isEmpty()) {
				this.food.discard();
			}
			this.dino.triggerAnim("action", "attack");
			this.dino.feed(JuraSettings.FOOD_PER_ITEM);
			this.food = null;
		} else if (this.ticks % 10 == 1) {
			this.dino.getNavigation().moveTo(this.food, 1.1);
		}
	}
}
