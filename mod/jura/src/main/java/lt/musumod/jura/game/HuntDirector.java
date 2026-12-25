package lt.musumod.jura.game;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraSettings;
import lt.musumod.jura.entity.Dinosaur;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** Išgyvenimo variklis: skaičiuoja laiką, siunčia vis pavojingesnius dinozaurus, seka, kas stovi nejudėdamas. */
public final class HuntDirector {
	private static final int DAY = 24000;
	private static final int NEAR = 96;
	private static final String OBJECTIVE = "jura_isgyventa";

	private record Motion(Vec3 pos, long since) {
	}

	private static final Map<UUID, Motion> MOTION = new ConcurrentHashMap<>();

	public enum Wave {
		HERD, RAPTORS, REX
	}

	private HuntDirector() {
	}

	public static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(HuntDirector::tick);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				onDeath(player);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> MOTION.remove(player.getUUID()));
	}

	private static void tick(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			trackMotion(player, level.getGameTime());
			if (!player.isAlive() || !player.gameMode().isSurvival()) {
				continue;
			}
			int life = SurvivalData.get(level.getServer()).addTime(player, 1);
			if (life % 200 == 1) {
				showTime(player, life);
			}
			if (life >= JuraSettings.GRACE_TICKS && life % JuraSettings.WAVE_TICKS == 0 && level.dimension() == Level.OVERWORLD) {
				Wave wave = chooseWave(life / DAY, level.isDarkOutside(), level.getRandom());
				sendWave(level, player, wave, life / DAY);
			}
		}
	}

	// ---- Judesys ----

	public static void trackMotion(Player player, long time) {
		Motion last = MOTION.get(player.getUUID());
		// Pasisukti galima, bet žingsnis ar smūgis ranka išduoda
		if (last == null || last.pos.distanceToSqr(player.position()) > 0.0004 || player.isSwinging()) {
			MOTION.put(player.getUUID(), new Motion(player.position(), time));
		}
	}

	public static boolean isStandingStill(Player player) {
		Motion last = MOTION.get(player.getUUID());
		return last != null && player.level().getGameTime() - last.since >= JuraSettings.REX_STILL_TICKS;
	}

	// ---- Bangos ----

	/** Pirmą dieną – pavieniai raptoriai ir žolėdžiai, naktį – gaujos, nuo antros dienos – ir tiranozauras. */
	public static Wave chooseWave(int daysSurvived, boolean dark, RandomSource random) {
		if (daysSurvived >= 1 && random.nextInt(100) < Math.min(JuraSettings.REX_CHANCE_MAX, JuraSettings.REX_CHANCE + JuraSettings.REX_CHANCE_PER_DAY * daysSurvived)) {
			return Wave.REX;
		}
		return dark || random.nextInt(100) < Math.min(80, 40 + 10 * daysSurvived) ? Wave.RAPTORS : Wave.HERD;
	}

	/** Grąžina, kiek dinozaurų atsirado. */
	public static int sendWave(ServerLevel level, ServerPlayer player, Wave wave, int daysSurvived) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return 0;
		}
		var near = level.getEntitiesOfClass(Dinosaur.class, player.getBoundingBox().inflate(NEAR), dino -> !dino.isRaised());
		if (near.size() >= Math.min(JuraSettings.NEARBY_MAX, JuraSettings.NEARBY_FIRST_DAY + JuraSettings.NEARBY_PER_DAY * daysSurvived)) {
			return 0;
		}
		return switch (wave) {
			case HERD -> spawnGroup(level, player, JuraContent.TRICERATOPS, 2 + level.getRandom().nextInt(2), false);
			case RAPTORS -> spawnGroup(level, player, JuraContent.VELOCIRAPTOR, Math.min(6, 2 + daysSurvived + (level.isDarkOutside() ? 1 : 0)), true);
			case REX -> {
				if (near.stream().anyMatch(dino -> dino.getType() == JuraContent.TYRANNOSAURUS)) {
					yield 0;
				}
				int spawned = spawnGroup(level, player, JuraContent.TYRANNOSAURUS, 1, true);
				if (spawned > 0) {
					player.sendSystemMessage(Component.translatable("jura.hunt.rex"));
					level.playSound(null, player.blockPosition(), JuraContent.REX_ROAR, SoundSource.HOSTILE, 0.8F, 0.6F);
				}
				yield spawned;
			}
		};
	}

	private static int spawnGroup(ServerLevel level, ServerPlayer player, EntityType<? extends Dinosaur> type, int count, boolean hunting) {
		BlockPos center = findSpot(level, player, type);
		if (center == null) {
			return 0;
		}
		int spawned = 0;
		for (int i = 0; i < count; i++) {
			BlockPos spot = i == 0 ? center : surface(level, center.offset(level.getRandom().nextInt(7) - 3, 0, level.getRandom().nextInt(7) - 3), type);
			Dinosaur dino = spot == null ? null : type.spawn(level, spot, EntitySpawnReason.EVENT);
			if (dino != null) {
				spawned++;
				if (hunting) {
					dino.setTarget(player); // užuodžia auką iš toli
				}
			}
		}
		return spawned;
	}

	private static BlockPos findSpot(ServerLevel level, ServerPlayer player, EntityType<?> type) {
		for (int i = 0; i < 16; i++) {
			float angle = level.getRandom().nextFloat() * Mth.TWO_PI;
			int distance = 28 + level.getRandom().nextInt(17);
			BlockPos spot = surface(level, player.blockPosition().offset((int) (Mth.cos(angle) * distance), 0, (int) (Mth.sin(angle) * distance)), type);
			if (spot != null) {
				return spot;
			}
		}
		return null;
	}

	private static BlockPos surface(ServerLevel level, BlockPos column, EntityType<?> type) {
		if (!level.isLoaded(column)) {
			return null;
		}
		BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		boolean dry = level.getFluidState(pos.below()).isEmpty() && level.getFluidState(pos).isEmpty();
		return dry && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)) ? pos : null;
	}

	// ---- Laikas ir rekordai ----

	private static void onDeath(ServerPlayer player) {
		SurvivalData data = SurvivalData.get(player.level().getServer());
		SurvivalData.Entry entry = data.get(player);
		int life = data.endLife(player);
		boolean record = life > 0 && life >= entry.best();
		player.level().getServer().getPlayerList().broadcastSystemMessage(Component.translatable(record ? "jura.survival.died_record" : "jura.survival.died",
				player.getDisplayName(), SurvivalData.format(life), SurvivalData.format(entry.best())), false);
		showTime(player, 0);
	}

	private static void showTime(ServerPlayer player, int life) {
		Scoreboard board = player.level().getScoreboard();
		Objective objective = board.getObjective(OBJECTIVE);
		if (objective == null) {
			objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY, Component.translatable("jura.survival.board"), ObjectiveCriteria.RenderType.INTEGER, false, null);
			board.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
		}
		board.getOrCreatePlayerScore(player, objective).set(life / 1200);
	}
}
