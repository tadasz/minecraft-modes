package lt.musumod.ispanu.test;

import com.mojang.serialization.JsonOps;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;
import lt.musumod.ispanu.Game;
import lt.musumod.ispanu.Learner;
import lt.musumod.ispanu.PlacedBlocks;
import lt.musumod.ispanu.Session;
import lt.musumod.ispanu.Settings;
import lt.musumod.ispanu.Word;
import lt.musumod.ispanu.WordBook;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Tikras blokas, tikras priesas, tikras grobis; laikrodis kiekvienam testui savas. */
public class PlayTest {
	private static final Item WHITE_WOOL = net.minecraft.core.registries.BuiltInRegistries.ITEM
			.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("white_wool"));
	private static final int BIG = Settings.BIG_MULTIPLIER;
	private static final int SMALL = Settings.SMALL_MULTIPLIER;
	private static final BlockPos SPOT = new BlockPos(2, 1, 2);

	/** Zaidejas su savo laikrodziu. */
	private record Tester(GameTestHelper helper, ServerPlayer player, Session session, AtomicLong clock) {
		static Tester create(GameTestHelper helper) {
			ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
			player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
			Session session = Game.get().session(player);
			AtomicLong clock = new AtomicLong(1_770_000_000_000L);
			session.clock = clock::get;
			return new Tester(helper, player, session, clock);
		}

		Word word(String id) {
			return Game.get().words().get(id);
		}

		boolean see(String id, Mob enemy) {
			return Game.get().see(player, session, word(id), enemy, session.now());
		}

		/** true, jei zinute liko privati. */
		boolean say(String text) {
			return !Game.get().chat(player, text);
		}

		void learn(String id) {
			helper.assertTrue(see(id, null), "nera uzuominos: " + id);
			helper.assertTrue(say(id), "atsakymas matomas visiems: " + id);
		}

		void pass(long millis) {
			clock.addAndGet(millis);
		}

		int mine(Block block, Item drop) {
			helper.setBlock(SPOT, block);
			return mineHere(drop);
		}

		int mineHere(Item drop) {
			player.gameMode.destroyBlock(helper.absolutePos(SPOT));
			return collect(helper, drop);
		}
	}

	private static int collect(GameTestHelper helper, Item item) {
		int count = 0;
		for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(SPOT)).inflate(3))) {
			if (e.getItem().is(item)) count += e.getItem().getCount();
			e.discard();
		}
		return count;
	}

	private static void place(Tester tester, Block block) {
		tester.helper.placeBlock(SPOT, block, Direction.UP);
		tester.helper.assertBlockPresent(block, SPOT);
	}

	@GameTest
	public void namedResourceIsMultipliedForThirtySeconds(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		helper.assertValueEqual(tester.mine(Blocks.STONE, Items.COBBLESTONE), 1, "be bonuso");
		tester.learn("piedra");
		helper.assertValueEqual(tester.mine(Blocks.STONE, Items.COBBLESTONE), BIG, "naujas zodis");
		helper.assertValueEqual(tester.mine(Blocks.OAK_LOG, Items.OAK_LOG), 1, "kitas daiktas");
		tester.pass(Settings.BONUS_TIME - 1);
		helper.assertValueEqual(tester.mine(Blocks.ANDESITE, Items.ANDESITE), BIG, "dar galioja");
		tester.pass(1);
		helper.assertValueEqual(tester.mine(Blocks.STONE, Items.COBBLESTONE), 1, "pasibaige");

		helper.assertFalse(tester.see("piedra", null), "iskart kartoti negalima");
		tester.pass(Settings.SMALL_BONUS_EVERY);
		tester.learn("piedra");
		helper.assertValueEqual(tester.mine(Blocks.STONE, Items.COBBLESTONE), SMALL, "mokamas zodis");
		tester.pass(Settings.FIRST_REVIEW);
		tester.learn("piedra");
		helper.assertValueEqual(tester.mine(Blocks.STONE, Items.COBBLESTONE), BIG, "kartotinas zodis");
		helper.succeed();
	}

	@GameTest
	public void placedBlocksGiveNothingExtra(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.learn("arbol");
		place(tester, Blocks.OAK_LOG);
		helper.assertValueEqual(tester.mineHere(Items.OAK_LOG), 1, "padetas rastas");
		helper.assertValueEqual(tester.mine(Blocks.OAK_LOG, Items.OAK_LOG), BIG, "tikras medis toje pacioje vietoje");
		// Nuzievintas padetas rastas vis tiek padetas
		place(tester, Blocks.OAK_LOG);
		helper.setBlock(SPOT, Blocks.STRIPPED_OAK_LOG);
		helper.assertValueEqual(tester.mineHere(Items.STRIPPED_OAK_LOG), 1, "nuzievintas");
		// Is pasodinto sodinuko uzauges medis tikras
		PlacedBlocks.placed(helper.getLevel(), helper.absolutePos(SPOT), Blocks.OAK_SAPLING.defaultBlockState());
		helper.assertValueEqual(tester.mine(Blocks.OAK_LOG, Items.OAK_LOG), BIG, "uzaugintas");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void pistonAndFallingDoNotLaunderBlocks(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		BlockPos start = new BlockPos(4, 1, 2);
		helper.setBlock(start.below(), Blocks.STONE);
		helper.setBlock(start, Blocks.OAK_LOG);
		PlacedBlocks.mark(helper.getLevel(), helper.absolutePos(start));
		helper.setBlock(new BlockPos(5, 1, 2), Blocks.PISTON.defaultBlockState()
				.setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.WEST));
		helper.setBlock(new BlockPos(5, 2, 2), Blocks.REDSTONE_BLOCK);

		BlockPos sand = new BlockPos(1, 5, 5);
		helper.setBlock(new BlockPos(1, 0, 5), Blocks.STONE);
		helper.setBlock(sand, Blocks.SAND);
		PlacedBlocks.mark(helper.getLevel(), helper.absolutePos(sand));
		helper.runAfterDelay(60, () -> {
			helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(3, 1, 2));
			helper.assertTrue(PlacedBlocks.isPlaced(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 2))), "zyme nenukeliavo su stumokliu");
			helper.assertFalse(PlacedBlocks.isPlaced(helper.getLevel(), helper.absolutePos(start)), "sena zyme liko");
			helper.assertBlockPresent(Blocks.SAND, new BlockPos(1, 1, 5));
			helper.assertTrue(PlacedBlocks.isPlaced(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 5))), "zyme nenukrito su smeliu");
			helper.succeed();
		});
	}

	@GameTest
	public void onlyRipeCropsAreMultiplied(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.learn("zanahoria");
		helper.setBlock(SPOT.below(), Blocks.FARMLAND);
		helper.setBlock(SPOT, Blocks.CARROTS);
		PlacedBlocks.mark(helper.getLevel(), helper.absolutePos(SPOT));
		helper.assertValueEqual(tester.mineHere(Items.CARROT), 1, "neprinokusi");
		helper.setBlock(SPOT, ((CropBlock) Blocks.CARROTS).getStateForAge(7));
		PlacedBlocks.mark(helper.getLevel(), helper.absolutePos(SPOT));
		int ripe = tester.mineHere(Items.CARROT);
		helper.assertTrue(ripe >= 2 * BIG && ripe % BIG == 0, "prinokusi: " + ripe);
		helper.succeed();
	}

	@GameTest
	public void containersAreNeverMultiplied(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		// Net jei bonusas dezei kaip nors atsirastu
		Game.get().startBonus(tester.player, tester.session, tester.word("caja"), BIG, tester.session.now());
		helper.setBlock(SPOT, Blocks.CHEST);
		((ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(SPOT))).setItem(0, new ItemStack(Items.DIAMOND, 5));
		helper.getLevel().getBlockEntity(helper.absolutePos(SPOT)).setChanged();
		tester.player.gameMode.destroyBlock(helper.absolutePos(SPOT));
		int chests = 0;
		int diamonds = 0;
		for (ItemEntity e : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(SPOT)).inflate(3))) {
			if (e.getItem().is(Items.CHEST)) chests += e.getItem().getCount();
			if (e.getItem().is(Items.DIAMOND)) diamonds += e.getItem().getCount();
		}
		helper.assertValueEqual(chests, 1, "skrynia");
		helper.assertValueEqual(diamonds, 5, "turinys");
		helper.succeed();
	}

	@GameTest
	public void sheepWoolIsMultipliedOnce(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.learn("oveja");
		var sheep = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, SPOT);
		sheep.setColor(net.minecraft.world.item.DyeColor.WHITE);
		sheep.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(tester.player), 100);
		helper.assertValueEqual(collect(helper, WHITE_WOOL), BIG, "ideta grobio lentele neturi dauginti dukart");

		var second = helper.spawnWithNoFreeWill(EntityTypes.SHEEP, SPOT);
		second.setColor(net.minecraft.world.item.DyeColor.WHITE);
		tester.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
		UseEntityCallback.EVENT.invoker().interact(tester.player, helper.getLevel(), InteractionHand.MAIN_HAND, second, null);
		second.mobInteract(tester.player, InteractionHand.MAIN_HAND);
		int wool = collect(helper, WHITE_WOOL);
		helper.assertTrue(wool >= BIG && wool <= 3 * BIG && wool % BIG == 0, "nukirpta: " + wool);
		helper.succeed();
	}

	@GameTest
	public void weaponIsStrongerOnlyAgainstNamedEnemy(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPOT);
		var spider = helper.spawnWithNoFreeWill(EntityTypes.SPIDER, SPOT);
		var attack = helper.getLevel().damageSources().playerAttack(tester.player);
		Game game = Game.get();
		helper.assertValueEqual(game.weaponDamage(zombie, attack, 1), 1F, "be bonuso");
		tester.learn("zombi");
		float before = zombie.getHealth();
		zombie.hurtServer(helper.getLevel(), attack, 1);
		helper.assertTrue(before - zombie.getHealth() > BIG / 2F, "10x zala, buvo " + (before - zombie.getHealth()));
		helper.assertValueEqual(game.weaponDamage(spider, attack, 1), 1F, "kitas priesas");
		helper.assertValueEqual(game.weaponDamage(zombie, helper.getLevel().damageSources().thorns(tester.player), 1), 1F, "spygliai ne ginklas");
		tester.pass(Settings.SMALL_BONUS_EVERY);
		helper.assertValueEqual(game.weaponDamage(zombie, attack, 1), 1F, "pasibaige");
		tester.learn("zombi");
		helper.assertValueEqual(game.weaponDamage(zombie, attack, 1), (float) SMALL, "mokamas");
		helper.succeed();
	}

	@GameTest
	public void enemyFreezesOnceAndNotForFreeHits(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		Creeper creeper = helper.spawn(EntityTypes.CREEPER, SPOT);
		creeper.setSwellDir(1);
		tester.see("monstruo", creeper);
		helper.assertTrue(creeper.isNoAi() && creeper.getSwellDir() < 0, "sustinges ir nesprogsta");
		tester.pass(Settings.FREEZE_TIME);
		Game.get().expire(tester.session, tester.session.now());
		helper.assertFalse(creeper.isNoAi(), "po 5 s juda");

		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, SPOT);
		tester.see("zombi", zombie);
		helper.assertFalse(zombie.isNoAi(), "dar ilsisi");
		tester.pass(Settings.FREEZE_COOLDOWN);
		Game.get().expire(tester.session, tester.session.now());
		var spider = helper.spawn(EntityTypes.SPIDER, SPOT);
		tester.see("araña", spider);
		helper.assertTrue(spider.isNoAi(), "vel galima sustingdyti");
		spider.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(tester.player), 1);
		helper.assertFalse(spider.isNoAi(), "smugis atsildo");
		creeper.discard();
		helper.succeed();
	}

	@GameTest
	public void chatStaysChat(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		helper.assertFalse(tester.say("labas, einam į kasyklą?"), "be uzuominos");
		helper.assertFalse(tester.say("?"), "klaustukas be uzuominos");
		tester.see("oveja", null);
		helper.assertFalse(tester.say("labas"), "paprasta zinute");
		helper.assertFalse(tester.say("einu namo"), "paprasta zinute 2");
		helper.assertFalse(tester.say("hola"), "pasisveikinimas");
		helper.assertTrue(tester.say("vaca"), "kito daikto zodis neisduodamas");
		helper.assertTrue(tester.say("ovja"), "teisingas su klaida");
		helper.assertTrue(tester.session.bonuses.containsKey("oveja"), "bonusas");
		helper.assertFalse(tester.say("mama"), "mokyklos zodis be klausimo yra pokalbis");
		helper.assertTrue(tester.say("el árbol"), "zodis be uzuominos irgi neisduodamas");

		// Per tikra Fabric ivyki
		boolean allowed = ServerMessageEvents.ALLOW_CHAT_MESSAGE.invoker().allowChatMessage(
				PlayerChatMessage.unsigned(tester.player.getUUID(), "la oveja"), tester.player, ChatType.bind(ChatType.CHAT, tester.player));
		helper.assertFalse(allowed, "ivykis turi sustabdyti zinute");
		helper.succeed();
	}

	@GameTest
	public void answerStillCountsWhenSomethingElseWalksBy(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.see("arbol", null);
		tester.pass(Settings.PROMPT_TIME / 2);
		tester.see("vaca", null);
		helper.assertTrue(tester.say("arbol"), "ankstesne uzuomina");
		helper.assertTrue(tester.session.bonuses.containsKey("arbol"), "medzio bonusas");
		tester.pass(Settings.PROMPT_TIME + 1);
		helper.assertTrue(tester.say("vaca"), "velyvas atsakymas neisduodamas");
		helper.assertFalse(tester.session.bonuses.containsKey("vaca"), "velyvas atsakymas be bonuso");
		helper.succeed();
	}

	@GameTest
	public void dueWordIsAskedAnywhereAndRewardWaits(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		Game game = Game.get();
		Predicate<Word> school = Word::school;
		helper.assertTrue(school.test(game.nextQuestion(tester.session, tester.session.now())), "pradzioje – mokyklos zodis");
		tester.learn("diamante");
		tester.pass(Settings.FIRST_REVIEW);
		helper.assertTrue(game.ask(tester.player, tester.session.now()), "klausimas");
		helper.assertTrue(tester.session.prompts.get("diamante") != null && tester.session.prompts.get("diamante").question, "kartotinas deimantas");
		helper.assertTrue(tester.say("diamante"), "atsakymas");
		helper.assertTrue(tester.session.learner.progress(tester.word("diamante")).banked, "bonusas laukia");
		tester.pass(3 * 24 * 60 * Settings.MINUTE);
		helper.assertValueEqual(game.nextQuestion(tester.session, tester.session.now()).id(), "diamante", "laukianti dovana netrukdo kartoti");
		helper.assertValueEqual(tester.mine(Blocks.DIAMOND_ORE, Items.DIAMOND), BIG, "pirmas blokas ijungia bonusa");
		helper.assertFalse(tester.session.learner.progress(tester.word("diamante")).banked, "panaudota");
		tester.pass(Settings.BONUS_TIME);
		helper.assertValueEqual(tester.mine(Blocks.DIAMOND_ORE, Items.DIAMOND), 1, "tik 30 s");
		helper.succeed();
	}

	@GameTest
	public void copyingShownAnswerIsNotRemembering(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.learn("piedra");
		tester.pass(Settings.FIRST_REVIEW);
		tester.see("piedra", null);
		helper.assertTrue(tester.say("?"), "pagalba privati");
		helper.assertTrue(tester.session.prompts.get("piedra").revealed, "atsakymas parodytas");
		helper.assertTrue(tester.say("piedra"), "perrasyta");
		helper.assertValueEqual(tester.mine(Blocks.STONE, Items.COBBLESTONE), SMALL, "3x, ne 10x");
		helper.assertValueEqual(tester.session.learner.progress(tester.word("piedra")).stage, 1, "etapas nepakilo");
		helper.succeed();
	}

	@GameTest
	public void answerIsSavedImmediately(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.learn("arbol");
		Learner stored = Game.get().store().load(tester.player.getUUID());
		helper.assertValueEqual(stored.progress(tester.word("arbol")).stage, 1, "faile iskart po atsakymo");
		helper.assertTrue(Game.get().session(tester.player) == tester.session, "busena nepriklauso nuo zaidejo gyvybes");
		helper.succeed();
	}

	@GameTest
	public void dialogAndCommandsWork(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.learn("arbol");
		var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		for (WordBook.Page page : WordBook.Page.values()) {
			Dialog dialog = WordBook.dialog(page, tester.session.learner, Game.get().words(), tester.session.now());
			Dialog.DIRECT_CODEC.encodeStart(ops, dialog).getOrThrow();
		}
		var commands = helper.getLevel().getServer().getCommands();
		var console = helper.getLevel().getServer().createCommandSourceStack();
		commands.performPrefixedCommand(console, "ispanu perkrauti");
		helper.assertTrue(commands.getDispatcher().getRoot().getChild("zodziai") != null, "zodziai");
		var guest = console.withPermission(net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS);
		helper.assertFalse(commands.getDispatcher().getRoot().getChild("ispanu").canUse(guest), "zaidejui be teisiu");
		helper.assertTrue(commands.getDispatcher().getRoot().getChild("zodziai").canUse(guest), "knyga visiems");
		helper.succeed();
	}

	@GameTest
	public void lookingFindsTheRightWord(GameTestHelper helper) {
		Tester tester = Tester.create(helper);
		tester.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
		BlockPos wall = new BlockPos(1, 2, 4);
		helper.setBlock(wall, Blocks.STONE);
		turn(tester.player, 0);
		helper.assertValueEqual(lt.musumod.ispanu.Look.at(tester.player, Game.get().targets()).word().id(), "piedra", "blokas");
		Entity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 3));
		var seen = lt.musumod.ispanu.Look.at(tester.player, Game.get().targets());
		helper.assertTrue(seen.word().id().equals("zombi") && seen.enemy() == zombie, "priesas pries bloka");
		zombie.discard();
		helper.setBlock(wall, Blocks.AIR);
		turn(tester.player, -90);
		helper.assertValueEqual(lt.musumod.ispanu.Look.at(tester.player, Game.get().targets()).word().id(), "pan", "daiktas rankoje");
		helper.succeed();
	}

	/** Klausimas pagal laika turi ateiti ir tada, kai zaidejas nuolat mato neatsakytas uzuominas. */
	@GameTest(maxTicks = 100, padding = 16) // salia neturi buti kitu testu priesu: pavojuje neklausiama
	@SuppressWarnings("removal")
	public void timedQuestionComesDespiteLookPrompts(GameTestHelper helper) {
		helper.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
		helper.setBlock(new BlockPos(1, 2, 4), Blocks.OAK_LOG);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Session session = Game.get().session(player);
		long real = System.currentTimeMillis();
		AtomicLong clock = new AtomicLong(real);
		session.clock = clock::get;
		helper.onEachTick(() -> {
			if (player.isRemoved()) return;
			player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));
			turn(player, 0);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(session.prompts.containsKey("arbol"), "uzuomina");
			helper.assertFalse(session.prompts.values().stream().anyMatch(p -> p.question), "klausimui dar anksti");
			clock.addAndGet(Settings.QUESTION_EVERY + Settings.MINUTE);
		});
		helper.runAfterDelay(80, () -> {
			boolean asked = session.prompts.values().stream().anyMatch(p -> p.question);
			boolean looking = session.prompts.containsKey("arbol");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertTrue(looking, "uzuomina tebera");
			helper.assertTrue(asked, "klausimas neatejo");
			helper.succeed();
		});
	}

	@GameTest
	public void placedMarksSurviveChunkSaving(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos pos = helper.absolutePos(SPOT);
		PlacedBlocks.mark(level, pos);
		var chunk = level.getChunkAt(pos);
		var tag = SerializableChunkData.copyOf(level, chunk).write();
		var loaded = SerializableChunkData.parse(level, level.palettedContainerFactory(), tag)
				.read(level, level.getPoiManager(), new RegionStorageInfo("test", level.dimension(), "chunk"), chunk.getPos());
		var full = ((net.minecraft.world.level.chunk.ImposterProtoChunk) loaded).getWrapped();
		helper.assertTrue(PlacedBlocks.isPlaced(full, pos), "zyme dingo issaugant chunk'a");
		helper.assertFalse(PlacedBlocks.isPlaced(full, pos.above()), "kitas blokas nepazymetas");
		helper.succeed();
	}

	private static void turn(ServerPlayer player, float pitch) {
		player.setYRot(0);
		player.setYHeadRot(0);
		player.setXRot(pitch);
	}

	/** Prijunges zaidejas: prisijungimas, tikras ziurejimas, juosta, knyga ir atsijungimas. */
	@GameTest(maxTicks = 100)
	@SuppressWarnings("removal")
	public void connectedPlayerGetsPromptAndBonus(GameTestHelper helper) {
		BlockPos wall = new BlockPos(1, 2, 4);
		helper.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
		helper.setBlock(wall, Blocks.OAK_LOG);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Session session = Game.get().session(player);
		helper.assertTrue(session.learner.welcomed, "pasveikintas");
		helper.onEachTick(() -> {
			if (player.isRemoved()) return;
			player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));
			turn(player, 0);
		});
		helper.runAfterDelay(50, () -> {
			helper.assertTrue(session.prompts.containsKey("arbol"), "ziurint i medi atsirado uzuomina");
			helper.assertFalse(Game.get().chat(player, "el árbol"), "atsakymas privatus");
			helper.assertTrue(session.bonuses.containsKey("arbol"), "bonusas");
			var source = player.createCommandSourceStack();
			var commands = helper.getLevel().getServer().getCommands();
			commands.performPrefixedCommand(source, "zodziai mokausi");
			commands.performPrefixedCommand(source, "zodziai tekstu");
			commands.performPrefixedCommand(source, "klausk");
			helper.assertTrue(session.prompts.values().stream().anyMatch(p -> p.question), "klausimas pagal komanda");
		});
		helper.runAfterDelay(80, () -> {
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.assertTrue(session.prompts.isEmpty(), "atsijungus uzuominu nelieka");
			helper.succeed();
		});
	}

	@GameTest
	public void enemyLeftFrozenByCrashRecovers(GameTestHelper helper) {
		Zombie zombie = EntityTypes.ZOMBIE.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD);
		zombie.setPos(Vec3.atBottomCenterOf(helper.absolutePos(SPOT)));
		zombie.setNoAi(true);
		zombie.addTag("ispanu_sustinges");
		helper.getLevel().addFreshEntity(zombie);
		helper.assertFalse(zombie.isNoAi(), "ikeltas priesas turi judeti");
		helper.succeed();
	}
}
