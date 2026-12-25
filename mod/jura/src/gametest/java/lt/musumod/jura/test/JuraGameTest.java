package lt.musumod.jura.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraMod;
import lt.musumod.jura.JuraSettings;
import lt.musumod.jura.block.DnaAnalyzerBlockEntity;
import lt.musumod.jura.entity.Dinosaur;
import lt.musumod.jura.entity.Enclosure;
import lt.musumod.jura.entity.Triceratops;
import lt.musumod.jura.entity.Tyrannosaurus;
import lt.musumod.jura.entity.Velociraptor;
import lt.musumod.jura.game.HuntDirector;
import lt.musumod.jura.game.ParkStation;
import lt.musumod.jura.game.SurvivalData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class JuraGameTest {
	private static final BlockPos MIDDLE = new BlockPos(4, 1, 4);

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, Component.literal(message));
	}

	private static void floor(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
	}

	/** 8x8 aptvaras aplink bandymo aikštelę. */
	private static void pen(GameTestHelper helper, Block block, int height) {
		floor(helper);
		for (int y = 1; y <= height; y++) {
			for (int i = 0; i < 8; i++) {
				helper.setBlock(i, y, 0, block);
				helper.setBlock(i, y, 7, block);
				helper.setBlock(0, y, i, block);
				helper.setBlock(7, y, i, block);
			}
		}
	}

	/** Aikštelės aplink aptvertos barjerais, todėl „laisvė“ bandoma ant platformos virš jų. */
	private static final int SKY = 30;

	private static <T extends Dinosaur> T dino(GameTestHelper helper, EntityType<T> type, BlockPos pos, boolean raised, int food) {
		T dino = helper.spawn(type, pos);
		dino.setRaised(raised);
		dino.setFood(food);
		return dino;
	}

	/** Kaip GameTestHelper.makeMockServerPlayerInLevel, bet išgyvenimo režime ir pažeidžiamas. */
	private static ServerPlayer player(GameTestHelper helper, BlockPos pos) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bandytojas"), false);
		ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(pos)));
		return player;
	}

	// ---- Fosilija -> DNR -> jauniklis ----

	@GameTest
	public void fossilOreDropsFossil(GameTestHelper helper) {
		helper.setBlock(MIDDLE, JuraContent.FOSSIL_ORE);
		List<ItemStack> drops = Block.getDrops(helper.getBlockState(MIDDLE), helper.getLevel(), helper.absolutePos(MIDDLE), null, null, new ItemStack(Items.STONE_PICKAXE));
		check(helper, drops.size() == 1 && drops.getFirst().is(JuraContent.FOSSIL), "iš klodo turi iškristi fosilija, iškrito " + drops);
		helper.succeed();
	}

	/** Kad klodai patenka į tikrus biomus, tikrinama serveryje: testų pasaulis jų negeneruoja. */
	@GameTest
	public void fossilVeinPlacesOre(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		var vein = helper.getLevel().registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(ResourceKey.create(Registries.FEATURE, JuraMod.id("fossil_ore")));
		vein.value().place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), RandomSource.create(5), helper.absolutePos(MIDDLE));
		boolean found = BlockPos.betweenClosedStream(BlockPos.ZERO, new BlockPos(7, 7, 7)).anyMatch(pos -> helper.getBlockState(pos).is(JuraContent.FOSSIL_ORE));
		check(helper, found, "gysla nepadėjo nė vieno fosilijų klodo");
		helper.succeed();
	}

	@GameTest
	public void everyAnalyzerRollGivesResult(GameTestHelper helper) {
		int[] counts = new int[4];
		for (int roll = 0; roll < 100; roll++) {
			Item item = DnaAnalyzerBlockEntity.result(roll);
			counts[item == Items.BONE_MEAL ? 0 : item == JuraContent.TRICERATOPS_DNA ? 1 : item == JuraContent.VELOCIRAPTOR_DNA ? 2 : 3]++;
		}
		check(helper, counts[1] == JuraSettings.TRICERATOPS_DNA_CHANCE && counts[2] == JuraSettings.VELOCIRAPTOR_DNA_CHANCE && counts[3] == JuraSettings.TYRANNOSAURUS_DNA_CHANCE, "neteisingos tikimybės");
		helper.succeed();
	}

	@GameTest(maxTicks = JuraSettings.ANALYZER_TICKS + 60)
	public void analyzerTurnsFossilIntoResult(GameTestHelper helper) {
		helper.setBlock(MIDDLE, JuraContent.DNA_ANALYZER);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(JuraContent.FOSSIL));
		helper.useBlock(MIDDLE, player);
		check(helper, player.getMainHandItem().isEmpty(), "fosilija turi būti sunaudota");
		helper.succeedWhen(() -> check(helper, !helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(2),
				e -> e.getItem().is(Items.BONE_MEAL) || JuraContent.DNA.containsKey(e.getItem().getItem())).isEmpty(), "analizatorius nieko neišdavė"));
	}

	@GameTest(maxTicks = JuraSettings.INCUBATOR_TICKS + 100)
	public void incubatorHatchesRaisedBaby(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(MIDDLE.below(), Blocks.MAGMA_BLOCK);
		helper.setBlock(MIDDLE, JuraContent.INCUBATOR);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Item item : List.of(JuraContent.VELOCIRAPTOR_DNA, Items.EGG)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
			helper.useBlock(MIDDLE, player);
			check(helper, player.getMainHandItem().isEmpty(), "inkubatorius nepaėmė " + item);
		}
		helper.succeedWhen(() -> {
			List<Velociraptor> babies = helper.getEntities(JuraContent.VELOCIRAPTOR);
			check(helper, babies.size() == 1, "dar neišsirito");
			Velociraptor baby = babies.getFirst();
			check(helper, baby.isBaby() && baby.isRaised() && !baby.isDangerous(), "jauniklis turi būti išaugintas ir nepavojingas");
		});
	}

	@GameTest(maxTicks = 80)
	public void coldIncubatorDoesNotWork(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(MIDDLE, JuraContent.INCUBATOR);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Item item : List.of(JuraContent.TRICERATOPS_DNA, Items.EGG)) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
			helper.useBlock(MIDDLE, player);
		}
		helper.runAfterDelay(40, () -> {
			check(helper, !helper.getBlockState(MIDDLE).getValue(lt.musumod.jura.block.MachineBlock.WORKING), "be šilumos neturi veikti");
			helper.succeed();
		});
	}

	// ---- Rūšys ----

	@GameTest
	public void speciesHaveDistinctAttributes(GameTestHelper helper) {
		Tyrannosaurus rex = helper.spawnWithNoFreeWill(JuraContent.TYRANNOSAURUS, new BlockPos(2, 1, 2));
		Velociraptor raptor = helper.spawnWithNoFreeWill(JuraContent.VELOCIRAPTOR, new BlockPos(6, 1, 2));
		Triceratops trike = helper.spawnWithNoFreeWill(JuraContent.TRICERATOPS, new BlockPos(4, 1, 6));
		check(helper, rex.getMaxHealth() == JuraSettings.REX_HEALTH && raptor.getMaxHealth() == JuraSettings.RAPTOR_HEALTH && trike.getMaxHealth() == JuraSettings.TRICERATOPS_HEALTH, "gyvybės");
		check(helper, rex.getAttributeValue(Attributes.ATTACK_DAMAGE) == JuraSettings.REX_DAMAGE, "tiranozauro žala");
		check(helper, raptor.getAttributeValue(Attributes.MOVEMENT_SPEED) == JuraSettings.RAPTOR_SPEED, "raptoriaus greitis");
		check(helper, rex.isPredator() && raptor.isPredator() && !trike.isPredator(), "mityba");
		check(helper, !rex.isRaised() && rex.isDangerous(), "iškviestas tiranozauras turi būti laukinis ir alkanas");
		helper.succeed();
	}

	// ---- Medžioklė ----

	@GameTest(maxTicks = 200)
	public void raptorPackHuntsPlayer(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		dino(helper, JuraContent.VELOCIRAPTOR, new BlockPos(6, 1, 6), false, 10);
		dino(helper, JuraContent.VELOCIRAPTOR, new BlockPos(6, 1, 5), false, 10);
		finishWhen(helper, player, () -> player.getHealth() < player.getMaxHealth(), "gauja neįkando žaidėjui");
	}

	@GameTest(maxTicks = 100)
	public void loneRaptorDoesNotDare(GameTestHelper helper) {
		// Aukštai: gretimų bandymų raptoriai kitaip būtų palaikyti gauja
		int y = 60;
		for (BlockPos pos : BlockPos.betweenClosed(0, y - 1, 0, 7, y + 2, 7)) {
			boolean wall = pos.getX() == 0 || pos.getZ() == 0 || pos.getX() == 7 || pos.getZ() == 7;
			if (wall || pos.getY() == y - 1) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
		ServerPlayer player = player(helper, new BlockPos(1, y, 1));
		Velociraptor raptor = dino(helper, JuraContent.VELOCIRAPTOR, new BlockPos(6, y, 6), false, 20);
		helper.runAfterDelay(80, () -> {
			int pack = raptor.getPackSize();
			boolean calm = raptor.getTarget() == null && player.getHealth() == player.getMaxHealth();
			player.setHealth(6);
			boolean daresWeak = raptor.dares(player);
			leave(player);
			check(helper, calm, "vienas raptorius neturi pulti sveiko žaidėjo, gauja: " + pack);
			check(helper, daresWeak, "nusilpusį žaidėją puola ir vienas");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void rexLosesPlayerWhoStandsStill(GameTestHelper helper) {
		pen(helper, JuraContent.STEEL_FENCE, 2);
		ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
		Tyrannosaurus rex = helper.spawnWithNoFreeWill(JuraContent.TYRANNOSAURUS, new BlockPos(5, 1, 5));
		long now = helper.getLevel().getGameTime();
		HuntDirector.trackMotion(player, now);
		check(helper, rex.notices(player), "ką tik judėjusį žaidėją turi matyti");
		helper.runAfterDelay(JuraSettings.REX_STILL_TICKS + 20, () -> {
			boolean hidden = !rex.notices(player);
			player.snapTo(rex.position().add(2, 0, 0));
			boolean smelled = rex.notices(player);
			leave(player);
			check(helper, hidden, "nejudančio žaidėjo neturi matyti");
			check(helper, smelled, "visai šalia užuodžia ir nejudantį");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void droppedMeatCalmsPredator(GameTestHelper helper) {
		pen(helper, Blocks.STONE, 3);
		Velociraptor raptor = dino(helper, JuraContent.VELOCIRAPTOR, new BlockPos(6, 1, 6), false, 10);
		helper.spawnItem(Items.BEEF, new BlockPos(2, 1, 2));
		helper.succeedWhen(() -> check(helper, !raptor.isDangerous(), "mėsa turi numalšinti alkį, sotumas " + raptor.getFood()));
	}

	/** Mėsa prie pat snukio suėdama tuo pačiu tiku, kai tikslas prasideda; kitas tikas anksčiau nulauždavo serverį. */
	@GameTest(maxTicks = 100)
	public void eatingMeatWithinReachDoesNotCrash(GameTestHelper helper) {
		pen(helper, Blocks.STONE, 3);
		Velociraptor raptor = dino(helper, JuraContent.VELOCIRAPTOR, MIDDLE, false, 5);
		helper.runAfterDelay(20, () -> helper.spawnItem(Items.BEEF, helper.relativeVec(raptor.position())));
		helper.runAfterDelay(60, () -> {
			check(helper, raptor.isAlive() && raptor.getFood() > 20, "mėsa turi būti suėsta, sotumas " + raptor.getFood());
			helper.succeed();
		});
	}

	@GameTest
	public void wavesGrowAndRespectLimit(GameTestHelper helper) {
		RandomSource random = RandomSource.create(1);
		boolean rexOnFirstDay = false;
		boolean rexLater = false;
		for (int i = 0; i < 200; i++) {
			rexOnFirstDay |= HuntDirector.chooseWave(0, true, random) == HuntDirector.Wave.REX;
			rexLater |= HuntDirector.chooseWave(3, false, random) == HuntDirector.Wave.REX;
		}
		check(helper, !rexOnFirstDay && rexLater, "tiranozauras medžioja tik nuo antros dienos");
		helper.succeed();
	}

	@GameTest
	public void survivalTimeKeepsRecord(GameTestHelper helper) {
		ServerPlayer player = player(helper, MIDDLE);
		SurvivalData data = new SurvivalData();
		data.addTime(player, 5000);
		boolean first = data.endLife(player) == 5000;
		data.addTime(player, 100);
		boolean kept = data.get(player).life() == 100 && data.get(player).best() == 5000;
		leave(player);
		check(helper, first && kept, "rekordas turi likti po mirties");
		check(helper, SurvivalData.format(65 * 20).equals("1 min. 5 sek.") && SurvivalData.format(3700 * 20).equals("1 val. 1 min."), "laiko formatas");
		helper.succeed();
	}

	// ---- Laikymas: šėrimas, aptvarai, pabėgimas ----

	@GameTest
	public void feedingByHandWorks(GameTestHelper helper) {
		Triceratops trike = dino(helper, JuraContent.TRICERATOPS, MIDDLE, true, 20);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF));
		trike.mobInteract(player, InteractionHand.MAIN_HAND);
		check(helper, trike.getFood() == 20, "žolėdis neturi ėsti mėsos");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 2));
		trike.mobInteract(player, InteractionHand.MAIN_HAND);
		check(helper, trike.getFood() == 20 + JuraSettings.FOOD_PER_ITEM && player.getMainHandItem().getCount() == 1, "kviečiai turi pasotinti");
		helper.succeed();
	}

	@GameTest
	public void hungerMakesRaisedPredatorDangerous(GameTestHelper helper) {
		Tyrannosaurus rex = helper.spawnWithNoFreeWill(JuraContent.TYRANNOSAURUS, MIDDLE);
		rex.setRaised(true);
		rex.setFood(60);
		check(helper, !rex.isDangerous(), "sotus išaugintas – ramus");
		rex.setFood(JuraSettings.HUNGRY_BELOW - 1);
		check(helper, rex.isDangerous(), "alkanas – pavojingas");
		rex.setBaby(true);
		check(helper, !rex.isDangerous(), "jauniklis nepavojingas");
		helper.succeed();
	}

	@GameTest(maxTicks = JuraSettings.RAISED_HUNGER_TICKS + 60)
	public void hungerDropsOverTime(GameTestHelper helper) {
		pen(helper, Blocks.STONE, 3);
		Velociraptor raptor = dino(helper, JuraContent.VELOCIRAPTOR, MIDDLE, true, 60);
		helper.runAfterDelay(JuraSettings.RAISED_HUNGER_TICKS + 10, () -> {
			check(helper, raptor.getFood() == 59, "sotumas turi mažėti, yra " + raptor.getFood());
			helper.succeed();
		});
	}

	@GameTest
	public void enclosureNeedsClosedGate(GameTestHelper helper) {
		for (int x = 0; x < 6; x++) {
			for (int z = 0; z < 6; z++) {
				helper.setBlock(x, SKY - 1, z, Blocks.STONE);
				if (x == 0 || z == 0 || x == 5 || z == 5) {
					helper.setBlock(x, SKY, z, JuraContent.STEEL_FENCE);
				}
			}
		}
		BlockPos gate = new BlockPos(3, SKY, 0);
		BlockPos inside = helper.absolutePos(new BlockPos(3, SKY, 3));
		helper.setBlock(gate, JuraContent.STEEL_GATE.defaultBlockState());
		boolean closed = Enclosure.isEnclosed(helper.getLevel(), inside);
		helper.setBlock(gate, JuraContent.STEEL_GATE.defaultBlockState().setValue(FenceGateBlock.OPEN, true));
		boolean opened = !Enclosure.isEnclosed(helper.getLevel(), inside);
		check(helper, closed, "uždaryti vartai turi laikyti");
		check(helper, opened, "pro atvirus vartus galima išeiti");
		helper.succeed();
	}

	@GameTest(maxTicks = JuraSettings.LOOSE_LIMIT_TICKS + 400)
	public void looseRaisedPredatorTurnsDangerous(GameTestHelper helper) {
		BlockPos spot = new BlockPos(4, SKY, 4);
		helper.setBlock(spot.below(), Blocks.STONE);
		Velociraptor raptor = dino(helper, JuraContent.VELOCIRAPTOR, spot, true, 100);
		raptor.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
		check(helper, !raptor.isDangerous(), "iš pradžių ramus");
		helper.succeedWhen(() -> check(helper, raptor.isLoose() && raptor.isDangerous() && !raptor.isHungry(), "per ilgai laisvėje turi tapti pavojingas"));
	}

	@GameTest(maxTicks = 400)
	public void hungryRexBreaksWoodenFence(GameTestHelper helper) {
		pen(helper, Blocks.OAK_FENCE, 2);
		dino(helper, JuraContent.TYRANNOSAURUS, new BlockPos(2, 1, 4), true, 5);
		helper.succeedWhen(() -> check(helper, countFence(helper, Blocks.OAK_FENCE) < 56, "medinė tvora turi neatlaikyti"));
	}

	@GameTest(maxTicks = 500)
	public void steelFenceHoldsHungryRex(GameTestHelper helper) {
		pen(helper, JuraContent.STEEL_FENCE, 2);
		Tyrannosaurus rex = dino(helper, JuraContent.TYRANNOSAURUS, new BlockPos(3, 1, 4), true, 5);
		helper.runAfterDelay(450, () -> {
			check(helper, countFence(helper, JuraContent.STEEL_FENCE) == 56, "plieninė tvora turi likti sveika");
			check(helper, helper.getBounds().inflate(1).contains(rex.position()), "tiranozauras neturi pabėgti");
			helper.succeed();
		});
	}

	/** Trys alkani raptoriai 6x6 aptvare, auka už tvoros. */
	private static List<Velociraptor> besiegedPen(GameTestHelper helper, Block fence, int height, ServerPlayer player) {
		floor(helper);
		for (int y = 1; y <= height; y++) {
			for (int i = 2; i < 8; i++) {
				helper.setBlock(i, y, 2, fence);
				helper.setBlock(i, y, 7, fence);
				helper.setBlock(2, y, i, fence);
				helper.setBlock(7, y, i, fence);
			}
		}
		player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		player.setHealth(1000);
		List<Velociraptor> pack = List.of(dino(helper, JuraContent.VELOCIRAPTOR, new BlockPos(4, 1, 4), false, 5),
				dino(helper, JuraContent.VELOCIRAPTOR, new BlockPos(5, 1, 5), false, 5), dino(helper, JuraContent.VELOCIRAPTOR, new BlockPos(5, 1, 4), false, 5));
		helper.onEachTick(() -> pack.forEach(raptor -> raptor.setTarget(player))); // mato auką visą laiką
		return pack;
	}

	private static boolean escaped(GameTestHelper helper, Velociraptor raptor) {
		Vec3 pos = helper.relativeVec(raptor.position());
		return pos.x < 2.2 || pos.z < 2.2;
	}

	@GameTest(maxTicks = 500)
	public void raptorsCannotLeapTwoHighFence(GameTestHelper helper) {
		ServerPlayer player = player(helper, new BlockPos(0, 1, 0));
		List<Velociraptor> pack = besiegedPen(helper, JuraContent.STEEL_FENCE, 2, player);
		helper.runAfterDelay(450, () -> {
			leave(player);
			check(helper, pack.stream().noneMatch(raptor -> escaped(helper, raptor)), "dviejų blokų tvora turi sulaikyti gaują");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 500)
	public void raptorsLeapOneHighFence(GameTestHelper helper) {
		ServerPlayer player = player(helper, new BlockPos(0, 1, 0));
		List<Velociraptor> pack = besiegedPen(helper, Blocks.OAK_FENCE, 1, player);
		finishWhen(helper, player, () -> pack.stream().anyMatch(raptor -> escaped(helper, raptor)), "vieno bloko tvorą raptoriai turi peršokti");
	}

	@GameTest(maxTicks = 400)
	public void rexSmashesWallWhileChasing(GameTestHelper helper) {
		floor(helper);
		for (int z = 0; z < 8; z++) {
			for (int y = 1; y <= 5; y++) {
				helper.setBlock(2, y, z, Blocks.COBBLESTONE);
			}
		}
		ServerPlayer player = player(helper, new BlockPos(0, 1, 4));
		Tyrannosaurus rex = dino(helper, JuraContent.TYRANNOSAURUS, new BlockPos(5, 1, 4), false, 5);
		helper.onEachTick(() -> {
			HuntDirector.trackMotion(player, helper.getLevel().getGameTime());
			player.snapTo(helper.absoluteVec(new Vec3(0.5, 1, helper.getTick() % 2 == 0 ? 4.3 : 4.7))); // auka juda
			rex.setTarget(player);
		});
		finishWhen(helper, player, () -> BlockPos.betweenClosedStream(new BlockPos(2, 1, 0), new BlockPos(2, 5, 7)).anyMatch(pos -> helper.getBlockState(pos).isAir()), "skaldos siena turi neatlaikyti");
	}

	@GameTest
	public void parkStationIsComplete(GameTestHelper helper) {
		// Statoma aukštai virš bandymų, kad netrukdytų kitiems
		BlockPos corner = helper.absolutePos(new BlockPos(0, 100, 0));
		ParkStation.build(helper.getLevel(), corner);
		check(helper, helper.getLevel().getBlockState(corner.offset(2, 0, 1)).is(JuraContent.DNA_ANALYZER), "trūksta analizatoriaus");
		check(helper, helper.getLevel().getBlockState(corner.offset(4, 0, 1)).is(JuraContent.INCUBATOR), "trūksta inkubatoriaus");
		check(helper, helper.getLevel().getBlockState(corner.offset(9, 0, 0)).getValue(net.minecraft.world.level.block.FenceBlock.EAST), "tvora turi būti sujungta");
		for (BlockPos pos : BlockPos.betweenClosed(corner.offset(0, -8, 0), corner.offset(18, 8, 11))) {
			helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
		}
		helper.succeed();
	}

	private static int countFence(GameTestHelper helper, Block block) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 2, 7)) {
			if (helper.getBlockState(pos).is(block)) {
				count++;
			}
		}
		return count;
	}

	private static void leave(ServerPlayer player) {
		player.level().getServer().getPlayerList().remove(player);
	}

	private static void finishWhen(GameTestHelper helper, ServerPlayer player, BooleanSupplier done, String message) {
		helper.succeedWhen(() -> {
			check(helper, done.getAsBoolean(), message);
			leave(player);
		});
	}
}
