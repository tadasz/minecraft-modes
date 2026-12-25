package lt.musumod.ispanu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.core.BlockPos;

/** Rezimo eiga: uzuominos, atsakymai, bonusai, sustingdymas ir klausimai. */
public final class Game {
	static final String FROZEN_TAG = "ispanu_sustinges";
	static final String WAS_FROZEN_TAG = "ispanu_jau_stinges";
	private static final int LOOK_EVERY = 3;

	private static Game current;

	public final MinecraftServer server;
	public final Path schoolFile;
	private final ProgressStore store;
	private final Map<UUID, Session> sessions = new HashMap<>();
	/** Kas si tick'a kerpa avi: kirpimo grobis pats zaidejo nezino. */
	private final Map<UUID, ServerPlayer> shearing = new HashMap<>();
	private WordList words;
	private Targets targets;

	public static Game get() {
		return current;
	}

	static void start(MinecraftServer server, Path schoolFile) {
		Game game = new Game(server, schoolFile);
		game.reload();
		current = game;
	}

	static void stop() {
		if (current == null) return;
		current.sessions.values().forEach(current::thaw);
		current.sessions.forEach((id, s) -> current.store.save(id, s.learner));
		current = null;
	}

	private Game(MinecraftServer server, Path schoolFile) {
		this.server = server;
		this.schoolFile = schoolFile;
		this.store = new ProgressStore(server.getWorldPath(LevelResource.ROOT).resolve("ispanu"));
	}

	public WordList words() {
		return words;
	}

	public Targets targets() {
		return targets;
	}

	public ProgressStore store() {
		return store;
	}

	/** Perskaito abu zodziu failus is naujo. Grazina klaidas suaugusiajam. */
	public List<String> reload() {
		List<String> problems = new ArrayList<>();
		String world = bundled("zodziai.txt");
		String school = "";
		try {
			if (!Files.exists(schoolFile)) {
				Files.createDirectories(schoolFile.getParent());
				Files.writeString(schoolFile, bundled("mokyklos-zodziai-pavyzdys.txt"));
			}
			school = Files.readString(schoolFile);
		} catch (CharacterCodingException e) {
			problems.add("mokyklos-zodziai.txt išsaugotas ne UTF-8 koduote. Išsaugok jį pasirinkęs UTF-8.");
		} catch (IOException e) {
			problems.add("Nepavyko perskaityti " + schoolFile + ": " + e.getMessage());
		}
		if (!problems.isEmpty() && words != null) return problems; // lieka ankstesni zodziai
		words = WordList.parse(world, school);
		targets = new Targets(words);
		problems.addAll(words.problems());
		problems.addAll(targets.problems());
		for (Session s : sessions.values()) {
			s.prompts.clear();
			s.shown = null;
			s.lookedAt = null;
		}
		problems.forEach(p -> IspanuMod.LOGGER.warn("Zodziai: {}", p));
		IspanuMod.LOGGER.info("Ispanu zodziai: {}", words.all().size());
		return problems;
	}

	static String bundled(String name) {
		try (InputStream in = Game.class.getResourceAsStream("/ispanu/" + name)) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	public Session session(ServerPlayer player) {
		return sessions.computeIfAbsent(player.getUUID(), id -> {
			Session s = new Session(id, store.load(id));
			s.nextQuestion = s.now() + Settings.QUESTION_EVERY;
			return s;
		});
	}

	public void save(Session s) {
		store.save(s.player, s.learner);
	}

	// ---------- Prisijungimas ----------

	void joined(ServerPlayer player) {
		Session s = session(player);
		s.learner.name = player.getGameProfile().name();
		s.bonuses.values().forEach(b -> b.bar.addPlayer(player));
		if (!s.learner.welcomed) {
			s.learner.welcomed = true;
			Texts.welcome().forEach(line -> tell(player, line));
		}
		save(s);
	}

	void left(ServerPlayer player) {
		Session s = sessions.get(player.getUUID());
		if (s == null) return;
		thaw(s);
		s.bonuses.values().forEach(b -> b.bar.removePlayer(player));
		s.prompts.clear();
		s.shown = null;
		save(s);
	}

	// ---------- Kas tick ----------

	void tick() {
		shearing.clear();
		server.getPlayerList().getPlayers().forEach(this::tick);
	}

	void tick(ServerPlayer player) {
		Session s = session(player);
		long now = s.now();
		expire(s, now);
		if (player.tickCount % LOOK_EVERY == 0) look(player, s, now);
		if (player.tickCount % 10 == 0) {
			s.bonuses.forEach((id, b) -> {
				b.bar.setProgress(Math.clamp((b.ends - now) / (float) Settings.BONUS_TIME, 0, 1));
				b.bar.setName(Texts.bonus(words.get(id), b.multiplier, b.ends - now));
			});
			showPrompt(player, s, now);
		}
		if (player.tickCount % 20 == 0) maybeAsk(player, s, now);
	}

	/** Pasalina pasibaigusius bonusus, uzuominas ir sustingdyma. */
	public void expire(Session s, long now) {
		s.bonuses.entrySet().removeIf(e -> {
			boolean over = now >= e.getValue().ends || words.get(e.getKey()) == null;
			if (over) e.getValue().bar.removeAllPlayers();
			return over;
		});
		s.prompts.values().removeIf(p -> {
			if (now < p.expires) return false;
			if (p.question) {
				s.ignoredQuestions++;
				scheduleQuestion(s, now);
			}
			return true;
		});
		if (s.shown != null && !s.prompts.containsValue(s.shown)) s.shown = null;
		if (s.frozen != null && (now >= s.frozen.until() || !s.frozen.mob().isAlive())) thaw(s);
	}

	private void look(ServerPlayer player, Session s, long now) {
		if (player.isSpectator() || !player.isAlive()) return;
		Look.Seen seen = Look.at(player, targets);
		Word word = seen == null ? null : seen.word();
		s.lookTicks = word != null && word == s.lookedAt ? s.lookTicks + LOOK_EVERY : 0;
		s.lookedAt = word;
		if (word == null) return;
		// Priesas pastebimas greiciau, o praeinant pro blokus uzuominos nemirksi
		int needed = seen.enemy() != null ? 3 : 9;
		if (s.lookTicks >= needed) see(player, s, word, seen.enemy(), now);
	}

	/** Zaidejas ziuri i zodzio daikta. Grazina true, jei uzuomina aktyvi. */
	public boolean see(ServerPlayer player, Session s, Word word, Mob enemy, long now) {
		Session.Prompt old = s.prompts.get(word.id());
		if (old == null) {
			// Laukianti dovana netrukdo kartoti, bet del 3x papildomai neklausiame
			if (s.learner.progress(word).banked && s.learner.status(word, now) == Learner.Status.READY) return false;
			if (activeBonus(s, word) != null || !s.learner.promptable(word, now)) return false;
			old = new Session.Prompt(word, false);
			s.prompts.put(word.id(), old);
			if (enemy != null) freeze(player, s, enemy, now);
		}
		if (!old.question) old.expires = now + Settings.PROMPT_TIME;
		s.shown = old;
		return true;
	}

	private void showPrompt(ServerPlayer player, Session s, long now) {
		if (s.shown == null || player.connection == null) return;
		player.sendOverlayMessage(Texts.prompt(s.learner, s.shown, now));
	}

	// ---------- Sustingdymas ----------

	private void freeze(ServerPlayer player, Session s, Mob mob, long now) {
		if (now < s.nextFreeze || mob.isNoAi() || !(mob instanceof Enemy) || mob.entityTags().contains(WAS_FROZEN_TAG)) return;
		thaw(s);
		s.nextFreeze = now + Settings.FREEZE_COOLDOWN;
		s.frozen = new Session.Frozen(mob, now + Settings.FREEZE_TIME);
		mob.addTag(FROZEN_TAG); // jei serveris sustotu netiketai, ikeltas priesas bus atsildytas
		mob.addTag(WAS_FROZEN_TAG);
		mob.setNoAi(true);
		if (mob instanceof Creeper creeper) creeper.setSwellDir(-1); // sprogimas skaiciuojamas ir be AI
		((ServerLevel) mob.level()).sendParticles(ParticleTypes.SNOWFLAKE, mob.getX(), mob.getEyeY(), mob.getZ(), 20, 0.4, 0.5, 0.4, 0.02);
	}

	void thaw(Session s) {
		if (s.frozen == null) return;
		release(s.frozen.mob());
		s.frozen = null;
	}

	static void release(Entity entity) {
		if (entity instanceof Mob mob && mob.removeTag(FROZEN_TAG)) mob.setNoAi(false);
	}

	/** Ikeltas priesas, likes sustinges nuo ankstesnio paleidimo. */
	void loaded(Entity entity) {
		if (entity.entityTags().contains(FROZEN_TAG) && sessions.values().stream().noneMatch(s -> s.frozen != null && s.frozen.mob() == entity)) {
			release(entity);
		}
	}

	// ---------- Pokalbis ----------

	/** Grazina true, jei zinute gali matyti visi. */
	public boolean chat(ServerPlayer player, String message) {
		Session s = session(player);
		long now = s.now();
		expire(s, now);
		String typed = message.strip();

		if (typed.equals("?") || AnswerCheck.fold(AnswerCheck.normalize(typed)).equals("nezinau")) {
			Session.Prompt prompt = latest(s);
			if (prompt == null) return true;
			help(player, s, prompt, now, Component.empty());
			return false;
		}

		// Atsakymas tinka bet kuriai dar galiojanciai uzuominai: rasant pro sali gali praeiti karve
		Session.Prompt match = null;
		AnswerCheck.Result best = null;
		for (Session.Prompt p : s.prompts.values()) {
			AnswerCheck.Result r = AnswerCheck.check(p.word, typed, words);
			if (best == null || r.match().compareTo(best.match()) < 0) {
				best = r;
				match = p;
			}
		}
		if (match != null && best.accepted()) {
			correct(player, s, match, best, now);
			return false;
		}

		Word other = words.findExact(typed).orElse(null);
		if (match != null && best.match() == AnswerCheck.Match.CLOSE) {
			help(player, s, match, now, Component.literal("Beveik! ").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		// Mokyklos zodziai ("hola", "mama") yra ir paprastas pokalbis, nebent kaip tik klausiama
		if (other != null && (!other.school() || question(s) != null)) {
			Component meaning = learnt(s, other)
					? Component.literal("„" + other.full() + "“ yra " + other.lithuanian() + ". ").withStyle(ChatFormatting.YELLOW)
					: Component.literal("Tai kito daikto žodis. ").withStyle(ChatFormatting.YELLOW);
			Session.Prompt prompt = latest(s);
			if (prompt != null) help(player, s, prompt, now, meaning);
			else tell(player, meaning.copy().append(Component.literal("Pažiūrėk į daiktą ir parašyk jo pavadinimą.").withStyle(ChatFormatting.GRAY)));
			return false;
		}
		return true;
	}

	/** Kito, dar nemokamo ar kartotino zodzio reiksmes neisduodame. */
	private boolean learnt(Session s, Word word) {
		Learner.Status status = s.learner.status(word, s.now());
		return status == Learner.Status.READY || status == Learner.Status.RESTING;
	}

	private static Session.Prompt question(Session s) {
		return s.prompts.values().stream().filter(p -> p.question).findFirst().orElse(null);
	}

	/** Kam skirta pagalba: sustingusiam priesui, tada klausimui, tada tam, i ka ziurima. */
	private static Session.Prompt latest(Session s) {
		Session.Prompt question = question(s);
		if (question != null && s.frozen == null) return question;
		if (s.shown != null) return s.shown;
		return s.prompts.isEmpty() ? null : s.prompts.values().stream().reduce((a, b) -> b).orElseThrow();
	}

	private void help(ServerPlayer player, Session s, Session.Prompt prompt, long now, Component prefix) {
		if (!prompt.revealed) prompt.revealed = s.learner.help(prompt.word, now);
		prompt.expires = Math.max(prompt.expires, now + Settings.PROMPT_TIME);
		tell(player, prefix.copy().append(Texts.hintLine(s.learner, prompt)));
		save(s);
	}

	private void correct(ServerPlayer player, Session s, Session.Prompt prompt, AnswerCheck.Result result, long now) {
		Word word = prompt.word;
		boolean wasLearned = s.learner.learned(word);
		int multiplier = s.learner.success(word, prompt.revealed, now, ZoneId.systemDefault());
		s.prompts.remove(word.id());
		if (s.shown == prompt) s.shown = null;

		tell(player, Texts.correct(word, result));
		int xp = multiplier == Settings.BIG_MULTIPLIER ? Settings.XP_BIG : Settings.XP_SMALL;
		if (result.article() == AnswerCheck.ArticleUse.RIGHT) xp += Settings.XP_ARTICLE;
		player.giveExperiencePoints(xp);

		if (prompt.question) {
			s.ignoredQuestions = 0;
			scheduleQuestion(s, now);
			if (multiplier == Settings.BIG_MULTIPLIER) {
				if (word.hasPower()) {
					s.learner.bank(word);
					tell(player, Texts.banked(word));
				} else {
					give(player, new ItemStack(Items.GOLD_NUGGET));
				}
			}
		} else if (word.hasPower()) {
			startBonus(player, s, word, multiplier, now);
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
		save(s);
		if (!wasLearned && s.learner.learned(word)) milestone(player, s);
	}

	private void milestone(ServerPlayer player, Session s) {
		long count = words.all().stream().filter(s.learner::learned).count();
		if (count > 0 && count % 10 == 0) {
			server.getPlayerList().broadcastSystemMessage(Texts.milestone(player.getGameProfile().name(), count), false);
		}
	}

	private static void give(ServerPlayer player, ItemStack stack) {
		if (player.connection != null) player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
	}

	static void tell(ServerPlayer player, Component message) {
		if (player.connection != null) player.sendSystemMessage(message);
	}

	// ---------- Bonusai ----------

	public void startBonus(ServerPlayer player, Session s, Word word, int multiplier, long now) {
		Session.Bonus old = s.bonuses.remove(word.id());
		if (old != null) old.bar.removeAllPlayers();
		ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Texts.bonus(word, multiplier, Settings.BONUS_TIME),
				multiplier == Settings.BIG_MULTIPLIER ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_6);
		if (player.connection != null) bar.addPlayer(player);
		s.bonuses.put(word.id(), new Session.Bonus(multiplier, now + Settings.BONUS_TIME, bar));
	}

	private static Session.Bonus activeBonus(Session s, Word word) {
		Session.Bonus bonus = s.bonuses.get(word.id());
		return bonus != null && s.now() < bonus.ends ? bonus : null;
	}

	/** Dabartinis daugiklis; uz klausima sukauptas bonusas prasideda pirma karta panaudojus. */
	private int use(ServerPlayer player, Word word) {
		Session s = session(player);
		Session.Bonus bonus = activeBonus(s, word);
		if (bonus != null) return bonus.multiplier;
		if (!s.learner.takeBanked(word)) return 1;
		startBonus(player, s, word, Settings.BIG_MULTIPLIER, s.now());
		save(s);
		return Settings.BIG_MULTIPLIER;
	}

	/** Prieso gaunama zala: stiprinama tik ginklo, o ne ugnies ar spygliu zala. */
	public float weaponDamage(LivingEntity victim, DamageSource source, float damage) {
		if (!(source.getEntity() instanceof ServerPlayer player)) return damage;
		if (!source.is(DamageTypeTags.IS_PLAYER_ATTACK) && !source.is(DamageTypeTags.IS_PROJECTILE)) return damage;
		Session s = session(player);
		if (victim instanceof Mob mob && s.isFrozen(mob)) thaw(s); // sustingusio nemokamai musti negalima
		Word word = targets.enemy(victim);
		return word == null ? damage : damage * use(player, word);
	}

	void aboutToShear(ServerPlayer player, Entity sheep) {
		shearing.put(sheep.getUUID(), player);
	}

	/** Kvieciama kiekvienai grobio lentelei, taip pat ir ideti i kita: dauginama tik pagrindine. */
	void multiplyLoot(Holder<LootTable> table, LootContext context, List<ItemStack> drops) {
		Entity self = context.getOptional(LootContextParams.THIS_ENTITY);
		BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
		ServerPlayer player = null;
		Word word = null;

		if (state != null) {
			if (!(self instanceof ServerPlayer breaker) || !isTable(table, state.getBlock().getLootTable())) return;
			if (context.hasParameter(LootContextParams.EXPLOSION_RADIUS) || context.getOptional(LootContextParams.BLOCK_ENTITY) != null) return;
			BlockPos pos = BlockPos.containing(context.getOptional(LootContextParams.ORIGIN));
			boolean allowed = PlacedBlocks.mayMultiply(context.getLevel(), pos, state);
			PlacedBlocks.unmark(context.getLevel(), pos);
			if (!allowed) return;
			player = breaker;
			word = targets.mined(state.getBlock());
		} else if (self instanceof Mob mob) {
			if (context.hasParameter(LootContextParams.DAMAGE_SOURCE)) {
				if (!isTable(table, mob.getLootTable())) return;
				if (context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER) instanceof ServerPlayer killer) player = killer;
			} else if (table.is(BuiltInLootTables.SHEAR_SHEEP)) {
				player = shearing.remove(mob.getUUID());
			}
			word = targets.looted(mob);
		}
		if (player == null || word == null || drops.isEmpty()) return;
		int multiplier = use(player, word);
		if (multiplier > 1) drops.forEach(stack -> stack.setCount(stack.getCount() * multiplier));
	}

	private static boolean isTable(Holder<LootTable> table, java.util.Optional<net.minecraft.resources.ResourceKey<LootTable>> expected) {
		return expected.isPresent() && table.is(expected.get());
	}

	// ---------- Klausimai ----------

	private static void scheduleQuestion(Session s, long now) {
		s.nextQuestion = now + (s.ignoredQuestions >= 2 ? 3 : 1) * Settings.QUESTION_EVERY;
	}

	void hurt(ServerPlayer player) {
		Session s = session(player);
		s.lastHurt = s.now();
	}

	private void maybeAsk(ServerPlayer player, Session s, long now) {
		if (now < s.nextQuestion || s.frozen != null || question(s) != null || !s.bonuses.isEmpty() || now - s.lastHurt < 15_000) return;
		if (player.isSpectator() || !player.isAlive() || player.isSleeping()) return;
		boolean danger = !player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12), m -> m instanceof Enemy && m.isAlive()).isEmpty();
		if (danger) return;
		if (!ask(player, now)) s.nextQuestion = now + Settings.MINUTE;
	}

	/** Uzduoda klausima. Grazina false, jei nera nei kartotinu, nei nauju mokyklos zodziu. */
	public boolean ask(ServerPlayer player, long now) {
		Session s = session(player);
		Session.Prompt active = question(s);
		if (active == null) {
			Word word = nextQuestion(s, now);
			if (word == null) return false;
			active = new Session.Prompt(word, true);
			s.prompts.put(word.id(), active);
		}
		active.expires = now + Settings.QUESTION_TIME;
		s.shown = active;
		tell(player, Texts.question(s.learner, active));
		return true;
	}

	/** Pirma seniausiai kartotinas zodis, tada naujas zodis, kurio pasaulyje pamatyti negalima. */
	public Word nextQuestion(Session s, long now) {
		Word due = words.all().stream()
				.filter(w -> s.learner.status(w, now) == Learner.Status.DUE && !s.prompts.containsKey(w.id()))
				.min(Comparator.comparingLong(w -> s.learner.progress(w).due)).orElse(null);
		if (due != null) return due;
		List<Word> fresh = words.all().stream()
				.filter(w -> w.targets().isEmpty() && s.learner.status(w, now) == Learner.Status.NEW).toList();
		// Mokyklos zodziai pirmiau uz saule ar lietu
		return fresh.stream().filter(Word::school).findFirst().orElse(fresh.isEmpty() ? null : fresh.getFirst());
	}
}
