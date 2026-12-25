package lt.musumod.raides.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lt.musumod.raides.Game;
import lt.musumod.raides.Config;
import lt.musumod.raides.LetterRule;
import lt.musumod.raides.Nustatymai;
import lt.musumod.raides.RaidesMod;
import lt.musumod.raides.SurfaceLift;
import lt.musumod.raides.VanishEngine;
import lt.musumod.raides.Wheel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Kiekvienas testas turi savo tolimą chunką, nes dingimas apima visą stulpelį ir sugadintų kitų testų vietą. */
public class RaidesGameTest {
	/** Testų pasaulis (ir žymos jame) išlieka tarp paleidimų, todėl kaskart kita vieta. */
	private static final int RUN_Z = (int)(System.currentTimeMillis() / 1000 % 100_000) * 8;
	private static final int SILENT = Block.UPDATE_SKIP_ALL_SIDEEFFECTS | Block.UPDATE_CLIENTS;

	// ---------------------------------------------------------------- taisyklė

	@GameTest
	public void letterIsFirstOfFullEnglishName(GameTestHelper helper) {
		Map<Block, Character> expected = Map.of(
			Blocks.IRON_ORE, 'I',
			Blocks.DEEPSLATE_IRON_ORE, 'D',
			Blocks.DIAMOND_ORE, 'D',
			Blocks.BEDROCK, 'B',
			Blocks.IRON_BLOCK, 'B',
			Blocks.GRASS_BLOCK, 'G',
			Blocks.WATER, 'W',
			Blocks.LAVA, 'L'
		);
		expected.forEach((block, letter) -> check(helper, LetterRule.letterOf(block) == letter, block + " -> " + LetterRule.letterOf(block)));
		helper.succeed();
	}

	@GameTest
	public void everyBlockHasLetter(GameTestHelper helper) {
		for (Block block : BuiltInRegistries.BLOCK) {
			char letter = LetterRule.letterOf(block);
			check(helper, letter >= 'A' && letter <= 'Z', block + " -> " + letter);
			check(helper, !block.getName().getString().startsWith("block."), block + " neturi pavadinimo");
		}

		helper.succeed();
	}

	@GameTest
	public void wheelStopsOnTarget(GameTestHelper helper) {
		for (char target = 'A'; target <= 'Z'; target++) {
			Wheel wheel = new Wheel(target, 100);
			char last = 0;
			for (int tick = 0; tick <= 100; tick++) {
				char shown = wheel.letterAt(tick);
				if (shown != 0) {
					check(helper, last == 0 || shown == Wheel.offset(last, 1), "raidės turi eiti iš eilės");
					last = shown;
				}
			}

			check(helper, last == target, "ratas turi sustoti ties " + target + ", o ne " + last);
		}

		helper.succeed();
	}

	// ---------------------------------------------------------------- dingimas ir atkūrimas

	@GameTest
	public void removesByLetterIncludingBedrock(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 1);
		arena.set(3, -64, 3, Blocks.BEDROCK);
		arena.set(3, 0, 3, Blocks.IRON_ORE);
		arena.set(4, 0, 3, Blocks.DEEPSLATE_IRON_ORE);
		arena.set(5, 0, 3, Blocks.DIAMOND_ORE);
		arena.set(3, 319, 3, Blocks.STONE);
		arena.vanish('I');
		arena.expect(3, 0, 3, Blocks.IRON_ORE);
		arena.expect(4, 0, 3, Blocks.AIR);
		arena.expect(5, 0, 3, Blocks.AIR);
		arena.expect(3, -64, 3, Blocks.AIR);
		arena.expect(3, 319, 3, Blocks.AIR);
		arena.restore();
		arena.vanish('D');
		arena.expect(3, 0, 3, Blocks.AIR);
		arena.expect(4, 0, 3, Blocks.DEEPSLATE_IRON_ORE);
		arena.expect(5, 0, 3, Blocks.DIAMOND_ORE);
		arena.restore();
		arena.vanish('B');
		arena.expect(3, -64, 3, Blocks.BEDROCK);
		arena.restore();
		helper.succeed();
	}

	/** Chunke po vieną kiekvienos įmanomos būsenos bloką: grįžti turi absoliučiai visi. */
	@GameTest(maxTicks = 200)
	public void everyStateComesBackExactly(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 2);
		int count = 0;
		int total = Block.BLOCK_STATE_REGISTRY.size();
		for (BlockPos pos : arena.positions()) {
			BlockState state = Block.BLOCK_STATE_REGISTRY.byId(count++ % total);
			// Prie krašto lova ar dviguba skrynia be poros pagrįstai prisitaikytų.
			boolean border = Math.floorMod(pos.getX(), 16) % 15 == 0 || Math.floorMod(pos.getZ(), 16) % 15 == 0;
			boolean pair = state != null && (state.getBlock() instanceof BedBlock || state.getBlock() instanceof ChestBlock);
			if (state != null && !state.isAir() && !(border && pair)) {
				arena.chunk().setBlockState(pos, state, Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
			}
		}

		Map<BlockPos, BlockState> states = arena.states();
		Map<BlockPos, CompoundTag> data = arena.blockEntityData();
		check(helper, data.size() > 500, "per mažai blokų su duomenimis: " + data.size());
		arena.vanish('X');
		int left = 0;
		for (BlockPos pos : arena.positions()) {
			BlockState state = arena.chunk().getBlockState(pos);
			if (!state.isAir()) {
				boolean mayStay = LetterRule.matches(state.getBlock(), 'X') || LetterRule.isContainer(state, arena.chunk().getBlockEntity(pos));
				check(helper, mayStay, "X raundo metu liko " + state);
				left++;
			}
		}

		check(helper, left > 100, "talpyklos turi likti");
		helper.runAfterDelay(60, () -> {
			try {
				arena.restore();
				arena.assertSame(states, data);
			} finally {
				// Toks chunkas gyvas labai lėtina serverį.
				arena.clear();
			}

			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void playerChangesAndDoubleBlocksAreUndone(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 3);
		arena.floor(0, Blocks.STONE);
		arena.set(4, 1, 4, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		arena.set(4, 2, 4, Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		BlockState bed = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
		arena.set(8, 1, 8, bed.setValue(BedBlock.PART, BedPart.FOOT));
		arena.set(9, 1, 8, bed.setValue(BedBlock.PART, BedPart.HEAD));
		arena.set(6, 1, 6, Blocks.OAK_SIGN);
		SignBlockEntity sign = (SignBlockEntity)arena.level.getBlockEntity(arena.at(6, 1, 6));
		sign.setText(labas(), SignTextSlot.FRONT);
		Map<BlockPos, BlockState> states = arena.states();
		Map<BlockPos, CompoundTag> data = arena.blockEntityData();
		arena.vanish('Z');
		arena.expect(4, 1, 4, Blocks.AIR);
		arena.expect(9, 1, 8, Blocks.AIR);
		arena.level.setBlockAndUpdate(arena.at(2, 5, 2), Blocks.COBBLESTONE.defaultBlockState());
		arena.level.setBlockAndUpdate(arena.at(3, 0, 3), Blocks.DIRT.defaultBlockState());
		arena.level.setBlockAndUpdate(arena.at(10, 5, 10), Blocks.WATER.defaultBlockState());
		helper.runAfterDelay(40, () -> {
			arena.restore();
			arena.assertSame(states, data);
			check(helper, arena.items().isEmpty(), "neturi likti iškritusių daiktų: " + arena.items());
			helper.succeed();
		});
	}

	@GameTest
	public void containersStayWithLiveContents(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 4);
		arena.floor(0, Blocks.STONE);
		for (Block block : List.of(Blocks.CHEST, Blocks.BARREL, Blocks.FURNACE, Blocks.HOPPER)) {
			arena.set(2, 1, 2, block);
			((Container)arena.level.getBlockEntity(arena.at(2, 1, 2))).setItem(0, new ItemStack(Items.DIAMOND, 5));
			arena.vanish('Z');
			arena.expect(2, 1, 2, block);
			arena.expect(2, 0, 2, Blocks.AIR);
			// Kas paimta per 20 s, tas paimta: daiktai nei dvigubėja, nei dingsta.
			((Container)arena.level.getBlockEntity(arena.at(2, 1, 2))).removeItem(0, 2);
			arena.restore();
			Container after = (Container)arena.level.getBlockEntity(arena.at(2, 1, 2));
			check(helper, after.getItem(0).getCount() == 3, block + ": liko " + after.getItem(0).getCount());
			after.clearContent();
		}

		arena.set(5, 1, 5, Blocks.ENDER_CHEST);
		arena.vanish('Z');
		arena.expect(5, 1, 5, Blocks.ENDER_CHEST);
		arena.restore();
		helper.succeed();
	}

	@GameTest(maxTicks = 400)
	public void brokenChestComesBackEmpty(GameTestHelper helper) {
		new Arena(helper, 5).whenEntitiesLoaded(arena -> {
			arena.floor(0, Blocks.STONE);
			arena.set(2, 1, 2, Blocks.CHEST);
			((Container)arena.level.getBlockEntity(arena.at(2, 1, 2))).setItem(0, new ItemStack(Items.DIAMOND, 5));
			arena.vanish('Z');
			arena.level.destroyBlock(arena.at(2, 1, 2), true);
			check(helper, arena.countItems(Items.DIAMOND) == 5, "deimantai turi iškristi vieną kartą");
			arena.restore();
			arena.expect(2, 1, 2, Blocks.CHEST);
			check(helper, ((Container)arena.level.getBlockEntity(arena.at(2, 1, 2))).isEmpty(), "atkurta skrynia turi būti tuščia");
			arena.level.destroyBlock(arena.at(2, 1, 2), true);
			check(helper, arena.countItems(Items.DIAMOND) == 5 && arena.countItems(Items.CHEST) == 1, "niekas neturi padvigubėti: " + arena.items());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void playerContainerPlacedInHoleKeepsItems(GameTestHelper helper) {
		new Arena(helper, 6).whenEntitiesLoaded(arena -> {
			arena.floor(0, Blocks.STONE);
			arena.vanish('Z');
			arena.set(2, 0, 2, Blocks.CHEST);
			((Container)arena.level.getBlockEntity(arena.at(2, 0, 2))).setItem(0, new ItemStack(Items.DIAMOND, 7));
			arena.restore();
			arena.expect(2, 0, 2, Blocks.STONE);
			check(helper, arena.countItems(Items.DIAMOND) == 7, "padėtos skrynios turinys turi iškristi paviršiuje: " + arena.items());
			helper.succeed();
		});
	}

	// ---------------------------------------------------------------- dublikavimas

	@GameTest(maxTicks = 400)
	public void oreMinedInHoleGivesNothingSecondTime(GameTestHelper helper) {
		new Arena(helper, 7).whenEntitiesLoaded(arena -> {
			arena.floor(0, Blocks.STONE);
			arena.set(2, 0, 2, Blocks.DIAMOND_ORE);
			arena.set(3, 0, 2, Blocks.DIAMOND_ORE);
			arena.vanish('D');
			arena.level.destroyBlock(arena.at(2, 0, 2), true);
			int first = arena.countItems(Items.DIAMOND);
			check(helper, first > 0, "rūda dingimo metu turi duoti deimantų");
			arena.restore();
			arena.expect(2, 0, 2, Blocks.DIAMOND_ORE);
			arena.vanish('D');
			arena.level.destroyBlock(arena.at(2, 0, 2), true);
			arena.restore();
			check(helper, arena.countItems(Items.DIAMOND) == first, "antrame raunde ta pati rūda neturi duoti nieko");
			arena.level.destroyBlock(arena.at(2, 0, 2), true);
			check(helper, arena.countItems(Items.DIAMOND) == first, "atkurta rūda neturi duoti nieko");
			arena.level.destroyBlock(arena.at(3, 0, 2), true);
			check(helper, arena.countItems(Items.DIAMOND) > first, "neliesta rūda turi likti pilna");
			int second = arena.countItems(Items.DIAMOND);
			// Kai pažymėto bloko nebėra, toje vietoje padėtas naujas blokas vėl normalus.
			helper.runAfterDelay(45, () -> {
				arena.set(2, 0, 2, Blocks.DIAMOND_ORE);
				arena.level.destroyBlock(arena.at(2, 0, 2), true);
				check(helper, arena.countItems(Items.DIAMOND) > second, "naujai padėta rūda turi veikti");
				helper.succeed();
			});
		});
	}

	// ---------------------------------------------------------------- fizika

	@GameTest(maxTicks = 100)
	public void sandHangsAndStays(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 8);
		arena.floor(0, Blocks.STONE);
		arena.set(2, 1, 2, Blocks.SAND);
		arena.vanish('S');
		arena.expect(2, 0, 2, Blocks.STONE);
		arena.restore();
		arena.floor(0, Blocks.DIRT);
		arena.set(2, 1, 2, Blocks.SAND);
		arena.vanish('S');
		arena.expect(2, 0, 2, Blocks.AIR);
		arena.level.scheduleTick(arena.at(2, 1, 2), Blocks.SAND, 2);
		helper.runAfterDelay(30, () -> {
			arena.expect(2, 1, 2, Blocks.SAND);
			arena.restore();
			arena.expect(2, 1, 2, Blocks.SAND);
			arena.expect(2, 0, 2, Blocks.DIRT);
			helper.succeed();
		});
	}

	/** Vanduo iš gretimo chunko bėga į duobę, po atkūrimo jo ten nelieka, o gretimi chunkai nepasikeičia. */
	@GameTest(maxTicks = 200)
	public void fluidsRunInAndLeaveNoTrace(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 9);
		for (int x = -8; x < 24; x++) {
			for (int z = -8; z < 24; z++) {
				arena.set(x, 0, z, Blocks.STONE);
				arena.set(x, 1, z, x < 0 ? Blocks.WATER : Blocks.STONE);
				arena.set(x, 2, z, Blocks.AIR);
			}
		}

		arena.set(16, 1, 5, Blocks.LAVA);
		arena.set(16, 1, 6, Blocks.AIR);
		arena.set(16, 1, 7, Blocks.AIR);
		Map<BlockPos, BlockState> around = new HashMap<>();
		BlockPos.betweenClosed(arena.at(-8, 0, -8), arena.at(23, 3, 23)).forEach(pos -> around.put(pos.immutable(), arena.level.getBlockState(pos)));
		arena.vanish('Z');
		helper.runAfterDelay(100, () -> {
			boolean water = false;
			boolean lava = false;
			for (BlockPos pos : arena.positions()) {
				BlockState state = arena.level.getBlockState(pos);
				water |= state.is(Blocks.WATER);
				lava |= state.is(Blocks.LAVA);
			}

			check(helper, water, "vanduo turi bėgti į duobę");
			check(helper, lava, "lava turi bėgti į duobę");
			arena.restore();
		});
		helper.runAfterDelay(160, () -> {
			around.forEach((pos, state) -> {
				if (!(pos.getX() == arena.at(16, 0, 0).getX() && state.isAir())) {
					check(helper, arena.level.getBlockState(pos) == state, pos + " turi būti " + state + ", o yra " + arena.level.getBlockState(pos));
				}
			});
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void keptWaterDoesNotLeakOut(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 10);
		arena.set(15, 5, 8, Blocks.WATER);
		arena.set(16, 5, 8, Blocks.AIR);
		arena.vanish('W');
		arena.expect(15, 5, 8, Blocks.WATER);
		helper.runAfterDelay(60, () -> {
			check(helper, !arena.level.getBlockState(arena.at(14, 5, 8)).getFluidState().isEmpty()
				|| !arena.level.getBlockState(arena.at(15, 4, 8)).getFluidState().isEmpty(), "vanduo duobėje turi tekėti");
			for (int y = -64; y < 10; y++) {
				check(helper, !(arena.level.getBlockState(arena.at(16, y, 8)).getBlock() instanceof LiquidBlock), "vanduo ištekėjo į gretimą chunką");
			}

			arena.restore();
			arena.expect(15, 4, 8, Blocks.AIR);
			helper.succeed();
		});
	}

	// ---------------------------------------------------------------- atsparumas

	@GameTest(maxTicks = 100)
	public void crashSnapshotRestoresFromDisk(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 11);
		arena.floor(0, Blocks.STONE);
		arena.floor(-64, Blocks.BEDROCK);
		arena.set(6, 1, 6, Blocks.OAK_SIGN);
		SignBlockEntity sign = (SignBlockEntity)arena.level.getBlockEntity(arena.at(6, 1, 6));
		sign.setText(labas(), SignTextSlot.FRONT);
		Map<BlockPos, BlockState> states = arena.states();
		Map<BlockPos, CompoundTag> data = arena.blockEntityData();
		// Atskiras aplankas, kad nepaliestume kitų testų kopijų.
		Path folder = Files.createTempDirectory("raides-test");
		new VanishEngine(arena.level.getServer(), folder).vanish(List.of(arena.target()), 'Z');
		arena.expect(3, 0, 3, Blocks.AIR);
		// Naujas variklis nieko nežino, lyg serveris būtų paleistas po nulūžimo: kopiją skaito iš disko.
		VanishEngine afterCrash = new VanishEngine(arena.level.getServer(), folder);
		check(helper, afterCrash.recover() == 1, "diske turi būti viena kopija");
		arena.assertSame(states, data);
		check(helper, afterCrash.recover() == 0, "atkurta kopija turi būti ištrinta");
		helper.succeed();
	}

	@GameTest
	public void secondVanishDoesNotOverwriteSnapshot(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 12);
		arena.floor(0, Blocks.STONE);
		VanishEngine.Stats first = arena.engine.vanish(List.of(arena.target(), arena.target()), 'Z');
		VanishEngine.Stats second = arena.engine.vanish(List.of(arena.target()), 'Z');
		check(helper, first.chunks() == 1 && second.chunks() == 0, "du žaidėjai viename chunke = viena kopija");
		arena.restore();
		arena.expect(3, 0, 3, Blocks.STONE);
		helper.succeed();
	}

	// ---------------------------------------------------------------- žaidėjai

	@GameTest
	public void playerInHoleIsLiftedToSurface(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 13);
		for (int y = -64; y <= 10; y++) {
			arena.floor(y, Blocks.STONE);
		}

		withPlayer(helper, player -> {
			arena.vanish('Z');
			player.snapTo(Vec3.atBottomCenterOf(arena.at(5, -20, 5)));
			arena.restore();
			check(helper, SurfaceLift.liftIfInHole(player, 11.0), "žaidėjas turi būti iškeltas");
			check(helper, player.getY() == 11.0, "turi stovėti ant paviršiaus, o yra " + player.position());
			check(helper, arena.level.noCollision(player), "neturi būti įstrigęs");

			player.snapTo(Vec3.atBottomCenterOf(arena.at(5, 11, 5)));
			check(helper, !SurfaceLift.liftIfInHole(player, 11.0), "stovintis paviršiuje nejuda");
			player.snapTo(Vec3.atBottomCenterOf(arena.at(5, -70, 5)));
			check(helper, !SurfaceLift.liftIfInHole(player, 11.0), "kritusiam į void nepadedama");

			arena.set(5, -20, 5, Blocks.AIR);
			arena.set(5, -19, 5, Blocks.AIR);
			player.snapTo(Vec3.atBottomCenterOf(arena.at(5, -20, 5)));
			check(helper, !SurfaceLift.liftIfInHole(player, -20.0), "išstovėjęs ant savo bloko lieka oloje");
			check(helper, SurfaceLift.liftIfInHole(player, 11.0), "nukritęs į olą iškeliamas");
			player.snapTo(Vec3.atBottomCenterOf(arena.at(5, -30, 5)));
			check(helper, SurfaceLift.liftIfStuck(player), "prisijungęs sienoje iškeliamas");
		});
		helper.succeed();
	}

	@GameTest
	public void liftAvoidsLavaAndTreeTops(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 14);
		for (int y = -64; y <= 10; y++) {
			arena.floor(y, Blocks.STONE);
		}

		arena.floor(10, Blocks.LAVA);
		arena.set(12, 10, 12, Blocks.STONE);
		arena.set(12, 14, 12, Blocks.OAK_LEAVES);
		withPlayer(helper, player -> {
			player.snapTo(Vec3.atBottomCenterOf(arena.at(5, -20, 5)));
			check(helper, SurfaceLift.liftIfInHole(player, null), "turi būti iškeltas");
			check(helper, player.blockPosition().equals(arena.at(12, 11, 12)), "turi atsidurti ant vienintelio saugaus bloko, o yra " + player.position());
		});
		helper.succeed();
	}

	/** Į failą patenka tik pakeistos reikšmės, kad senas failas neužgožtų naujų skaičių kode. */
	@GameTest
	public void configKeepsOnlyChanges(GameTestHelper helper) {
		Config config = RaidesMod.game().config;
		Map<String, Integer> before = config.changes();
		config.reset();
		config.apply(Map.of("diamonds", Nustatymai.TIKSLAS + 7));
		Map<String, Integer> after = config.changes();
		config.reset();
		config.apply(before);
		check(helper, after.equals(Map.of("diamonds", Nustatymai.TIKSLAS + 7)), "išsaugota " + after);
		helper.succeed();
	}

	@GameTest
	public void diamondsAreCountedInInventory(GameTestHelper helper) {
		withPlayer(helper, player -> {
			player.getInventory().setItem(3, new ItemStack(Nustatymai.RENKAMAS_DAIKTAS, 4));
			player.getInventory().setItem(9, new ItemStack(Nustatymai.RENKAMAS_BLOKAS, 1));
			player.getInventory().setItem(10, new ItemStack(Items.STONE, 5));
			check(helper, Game.countDiamonds(player) == 13, "suskaičiuota " + Game.countDiamonds(player));
		});
		helper.succeed();
	}

	/** Visa eiga per komandas su survival žaidėju: ratas, atskaita, dingimas, grįžimas, iškėlimas, pergalė. */
	// Atskira aplinka = atskira grupė: žaidimas serveryje vienas ir atkurtų kitų testų chunkus.
	@GameTest(maxTicks = 600, environment = "raides-test:solo")
	public void fullRoundWithPlayerAndWin(GameTestHelper helper) {
		Arena arena = new Arena(helper, 16);
		for (int y = -64; y <= 10; y++) {
			arena.floor(y, Blocks.STONE);
		}

		// Jei kitas testas nepraėjo pusiaukelėje, jo chunkas liko dingęs ir trukdytų raundui.
		RaidesMod.engine().restoreAll(false);
		Game game = RaidesMod.game();
		int[] before = {game.config.spin, game.config.countdown, game.config.gone, game.config.diamonds};
		game.config.spin = game.config.countdown = game.config.gone = 1;
		// Savas tikslas, kad testas nelūžtų pakeitus Nustatymai.TIKSLAS.
		game.config.diamonds = 15;
		ServerPlayer player = survivalPlayer(helper);
		player.snapTo(Vec3.atBottomCenterOf(arena.at(5, 11, 5)));
		player.getInventory().setItem(0, new ItemStack(Nustatymai.RENKAMAS_DAIKTAS, 3));
		command(helper, "raides start");
		check(helper, game.isRunning(), "žaidimas turi vykti");
		command(helper, "raides raide z");
		check(helper, game.phase() == Game.Phase.SPINNING, "ratas turi suktis");
		check(helper, !game.spin('A', null), "antras raundas tuo pačiu metu negalimas");
		waitUntil(helper, () -> game.phase() == Game.Phase.COUNTDOWN, () -> {
			arena.expect(5, 10, 5, Blocks.STONE);
			waitUntil(helper, () -> game.phase() == Game.Phase.GONE, () -> {
				arena.expect(5, 10, 5, Blocks.AIR);
				arena.expect(5, -64, 5, Blocks.AIR);
				player.snapTo(Vec3.atBottomCenterOf(arena.at(5, -20, 5)));
				waitUntil(helper, () -> game.phase() == Game.Phase.WAITING, () -> {
					arena.expect(5, 10, 5, Blocks.STONE);
					check(helper, player.getY() == 11.0, "žaidėjas turi būti paviršiuje, o yra " + player.position());
					check(helper, game.score(player) == 0, "prieš žaidimą turėti deimantai nesiskaito");
					player.getInventory().setItem(1, new ItemStack(Nustatymai.RENKAMAS_DAIKTAS, 14));
					helper.runAfterDelay(12, () -> {
						check(helper, game.isRunning() && game.score(player) == 14, "14 dar ne pergalė");
						player.getInventory().setItem(2, new ItemStack(Nustatymai.RENKAMAS_DAIKTAS, 1));
						waitUntil(helper, () -> !game.isRunning(), () -> {
							game.config.spin = before[0];
							game.config.countdown = before[1];
							game.config.gone = before[2];
							game.config.diamonds = before[3];
							helper.getLevel().getServer().getPlayerList().remove(player);
							helper.succeed();
						});
					});
				});
			});
		});
	}

	/** Pilnas akmens stulpelis: 98 304 blokai. Matuojamas serverio gijos procesoriaus laikas, kad netrukdytų kitos programos. */
	@GameTest
	public void costOfFullChunk(GameTestHelper helper) throws IOException {
		Arena arena = new Arena(helper, 15);
		for (BlockPos pos : arena.positions()) {
			arena.chunk().setBlockState(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
		}

		var threads = java.lang.management.ManagementFactory.getThreadMXBean();
		for (int round = 0; round < 6; round++) {
			long start = threads.getCurrentThreadCpuTime();
			VanishEngine.Stats vanish = arena.engine.vanish(List.of(arena.target()), 'Z');
			long middle = threads.getCurrentThreadCpuTime();
			VanishEngine.Stats restore = arena.engine.restore(List.of(arena.target()));
			long end = threads.getCurrentThreadCpuTime();
			check(helper, vanish.blocks() == 98304 && restore.blocks() == 98304, "turi pasikeisti visi blokai");
			RaidesMod.LOGGER.info("KAINA dingimas {} ms (is viso {}), atkurimas {} ms (is viso {})",
				(middle - start) / 1_000_000, "%.0f".formatted(vanish.millis()), (end - middle) / 1_000_000, "%.0f".formatted(restore.millis()));
		}

		helper.succeed();
	}

	// ---------------------------------------------------------------- pagalbiniai

	private static SignText labas() {
		List<Component> lines = List.of(Component.literal("Labas"), Component.empty(), Component.empty(), Component.empty());
		return new SignText(lines, lines, DyeColor.BLACK, false);
	}

	private static void waitUntil(GameTestHelper helper, java.util.function.BooleanSupplier condition, Runnable then) {
		if (condition.getAsBoolean()) {
			then.run();
		} else {
			helper.runAfterDelay(1, () -> waitUntil(helper, condition, then));
		}
	}

	private static void command(GameTestHelper helper, String command) {
		var server = helper.getLevel().getServer();
		try {
			check(helper, server.getCommands().getDispatcher().execute(command, server.createCommandSourceStack()) == 1, command);
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw helper.assertionException(Component.literal(command + ": " + e.getMessage()));
		}
	}

	/** Kaip GameTestHelper.makeMockServerPlayerInLevel, tik ne kūrybos režimu. */
	private static ServerPlayer survivalPlayer(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
			new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "bandytojas"), false
		);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public net.minecraft.world.level.GameType gameMode() {
				return net.minecraft.world.level.GameType.SURVIVAL;
			}
		};
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}

	private interface ArenaAction {
		void run(Arena arena) throws IOException;
	}

	private interface PlayerAction {
		void run(ServerPlayer player) throws IOException;
	}

	@SuppressWarnings("removal")
	private static void withPlayer(GameTestHelper helper, PlayerAction action) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		try {
			action.run(player);
		} catch (IOException e) {
			throw new java.io.UncheckedIOException(e);
		} finally {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		helper.assertTrue(condition, Component.literal(message));
	}

	private static final class Arena {
		final GameTestHelper helper;
		final ServerLevel level;
		final VanishEngine engine = RaidesMod.engine();
		final ChunkPos pos;

		Arena(GameTestHelper helper, int index) {
			this.helper = helper;
			this.level = helper.getLevel();
			this.pos = new ChunkPos(300 + index * 8, RUN_Z);
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					this.level.setChunkForced(this.pos.x() + dx, this.pos.z() + dz, true);
					this.level.getChunk(this.pos.x() + dx, this.pos.z() + dz);
				}
			}

			this.clear();
		}

		void clear() {
			for (BlockPos blockPos : this.positions()) {
				this.chunk().setBlockState(blockPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
			}
		}

		/** Tolimo chunko daiktai matomi tik užkrovus jo esybes, o tai vyksta kitoje gijoje. */
		void whenEntitiesLoaded(ArenaAction action) {
			if (!this.level.areEntitiesLoaded(this.pos.pack())) {
				this.helper.runAfterDelay(1, () -> this.whenEntitiesLoaded(action));
				return;
			}

			try {
				action.run(this);
			} catch (IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		}

		LevelChunk chunk() {
			return this.level.getChunk(this.pos.x(), this.pos.z());
		}

		VanishEngine.Target target() {
			return new VanishEngine.Target(this.level, this.pos);
		}

		BlockPos at(int x, int y, int z) {
			return new BlockPos(this.pos.getMinBlockX() + x, y, this.pos.getMinBlockZ() + z);
		}

		Iterable<BlockPos> positions() {
			return BlockPos.betweenClosed(this.at(0, this.level.getMinY(), 0), this.at(15, this.level.getMaxY(), 15));
		}

		void set(int x, int y, int z, Block block) {
			this.set(x, y, z, block.defaultBlockState());
		}

		void set(int x, int y, int z, BlockState state) {
			this.level.setBlock(this.at(x, y, z), state, SILENT);
		}

		void floor(int y, Block block) {
			for (int x = 0; x < 16; x++) {
				for (int z = 0; z < 16; z++) {
					this.set(x, y, z, block);
				}
			}
		}

		void vanish(char letter) throws IOException {
			this.engine.vanish(List.of(this.target()), letter);
		}

		void restore() {
			this.engine.restore(List.of(this.target()));
		}

		void expect(int x, int y, int z, Block block) {
			BlockState state = this.level.getBlockState(this.at(x, y, z));
			check(this.helper, state.is(block), "(" + x + " " + y + " " + z + ") turi būti " + block + ", o yra " + state);
		}

		Map<BlockPos, BlockState> states() {
			Map<BlockPos, BlockState> states = new HashMap<>();
			this.positions().forEach(blockPos -> states.put(blockPos.immutable(), this.chunk().getBlockState(blockPos)));
			return states;
		}

		/** Blokų su duomenimis NBT, be talpyklų: jų turinys gyvas ir gali keistis. */
		Map<BlockPos, CompoundTag> blockEntityData() {
			Map<BlockPos, CompoundTag> data = new HashMap<>();
			for (BlockPos blockPos : List.copyOf(this.chunk().getBlockEntitiesPos())) {
				BlockEntity blockEntity = this.chunk().getBlockEntity(blockPos);
				if (blockEntity != null && !LetterRule.isContainer(blockEntity.getBlockState(), blockEntity)) {
					data.put(blockPos.immutable(), blockEntity.saveWithFullMetadata(this.level.registryAccess()));
				}
			}

			return data;
		}

		void assertSame(Map<BlockPos, BlockState> states, Map<BlockPos, CompoundTag> data) {
			List<String> wrong = new ArrayList<>();
			states.forEach((blockPos, state) -> {
				if (this.chunk().getBlockState(blockPos) != state) {
					wrong.add(blockPos.toShortString() + " buvo " + state + ", yra " + this.chunk().getBlockState(blockPos));
				}
			});
			Map<BlockPos, CompoundTag> now = this.blockEntityData();
			data.forEach((blockPos, tag) -> {
				if (!tag.equals(now.get(blockPos))) {
					wrong.add(blockPos.toShortString() + " duomenys buvo " + tag + ", yra " + now.get(blockPos));
				}
			});
			check(this.helper, wrong.isEmpty(), wrong.size() + " skirtumų: " + wrong.subList(0, Math.min(5, wrong.size())));
			check(this.helper, now.size() == data.size(), "blokų su duomenimis buvo " + data.size() + ", yra " + now.size());
			for (int x = 0; x < 16; x++) {
				for (int z = 0; z < 16; z++) {
					int y = this.level.getMaxY();
					while (y >= this.level.getMinY() && states.get(this.at(x, y, z)).isAir()) {
						y--;
					}

					check(this.helper, this.chunk().getHeight(Heightmap.Types.WORLD_SURFACE, x, z) == y, "aukščių žemėlapis netikslus");
				}
			}
		}

		List<net.minecraft.world.entity.item.ItemEntity> itemEntities() {
			return this.level.getEntitiesOfClass(
				net.minecraft.world.entity.item.ItemEntity.class,
				new net.minecraft.world.phys.AABB(Vec3.atCenterOf(this.at(-2, -64, -2)), Vec3.atCenterOf(this.at(18, 320, 18)))
			);
		}

		List<ItemStack> items() {
			return this.itemEntities().stream().map(e -> e.getItem()).toList();
		}

		int countItems(net.minecraft.world.item.Item item) {
			return this.items().stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
		}
	}
}
