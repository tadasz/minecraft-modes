package lt.musumod.raides;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

/**
 * Raundų eiga: laukimas -> ratas sukasi -> atskaita -> blokų nėra -> vėl laukimas.
 *
 * <p>Serveris {@link #tick()} iškviečia 20 kartų per sekundę (vienas kartas vadinamas tiku), todėl
 * sekundės visur dauginamos iš {@link #SECOND}. Skaičiai, spalvos ir tekstai yra {@link Nustatymai}.
 */
public final class Game {
	public enum Phase {
		WAITING, SPINNING, COUNTDOWN, GONE
	}

	/** Tikų per sekundę. */
	private static final int SECOND = 20;

	private final MinecraftServer server;
	private final VanishEngine engine;
	public final Config config;
	private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
	/** Kiek deimantų žaidėjas turėjo prasidėjus žaidimui: jie nesiskaito. */
	private final Map<UUID, Integer> baseline = new HashMap<>();
	private final Map<UUID, Integer> lastScore = new HashMap<>();
	/** Kokiame aukštyje kas stovėjo dingstant blokams: taip atskiriam nukritusius nuo išstovėjusių. */
	private final Map<UUID, Double> standingY = new HashMap<>();
	/** Papildomas chunkas iš komandos /raides raide X x z: kad būtų galima bandyti be žaidėjų. */
	private final Set<VanishEngine.Target> extraTargets = new LinkedHashSet<>();
	private boolean running;
	private int ticksToWheel;
	private Phase phase = Phase.WAITING;
	/** Kiek tikų praėjo nuo dabartinės fazės pradžios. */
	private int phaseTick;
	private char letter = 'A';
	private Wheel wheel = new Wheel('A', 1);

	Game(MinecraftServer server, VanishEngine engine, Config config) {
		this.server = server;
		this.engine = engine;
		this.config = config;
	}

	public boolean isRunning() {
		return this.running;
	}

	public Phase phase() {
		return this.phase;
	}

	public void start() {
		this.running = true;
		this.ticksToWheel = this.config.period * SECOND;
		this.baseline.clear();
		this.lastScore.clear();
		this.players().forEach(player -> this.baseline.put(player.getUUID(), countDiamonds(player)));
		this.title(
			Component.literal(Nustatymai.TEKSTAS_PRADZIA).withStyle(Nustatymai.SPALVA_ATSKAITOS),
			Component.literal(Nustatymai.TEKSTAS_TIKSLAS.formatted(this.config.diamonds)), 10, 70, 20
		);
		this.sound(Nustatymai.GARSAS_GRIZO, 1.0F);
		RaidesMod.saveState(this.server);
	}

	public void stop() {
		this.running = false;
		this.finishNow(false);
		RaidesMod.saveState(this.server);
	}

	/** Nutraukia raundą; dingę chunkai grįžta iškart. */
	void finishNow(boolean serverStopping) {
		if (this.engine.hasVanished()) {
			this.restore(serverStopping);
		}

		this.phase = Phase.WAITING;
		this.extraTargets.clear();
		this.bar.removeAllPlayers();
	}

	/** Pradeda raundą su nurodyta raide. False, jei raundas jau vyksta. */
	public boolean spin(char letter, VanishEngine.@Nullable Target extra) {
		if (this.phase != Phase.WAITING || this.engine.hasVanished()) {
			return false;
		}

		this.letter = letter;
		this.wheel = new Wheel(letter, this.config.spin * SECOND);
		this.extraTargets.clear();
		if (extra != null) {
			this.extraTargets.add(extra);
		}

		this.ticksToWheel = this.config.period * SECOND;
		this.enter(Phase.SPINNING);
		return true;
	}

	public char randomLetter() {
		return Nustatymai.RAIDES.charAt(this.server.overworld().getRandom().nextInt(Nustatymai.RAIDES.length()));
	}

	private void enter(Phase next) {
		this.phase = next;
		this.phaseTick = 0;
	}

	void tick() {
		// Kol nieko nėra, laikas nebėga. Bet jau pradėtas raundas visada pabaigiamas.
		if (this.running && (this.phase != Phase.WAITING || !this.players().isEmpty())) {
			if (this.ticksToWheel > 0) {
				this.ticksToWheel--;
			}

			if (this.ticksToWheel == 0 && this.phase == Phase.WAITING) {
				this.spin(this.randomLetter(), null);
			}
		}

		switch (this.phase) {
			case SPINNING -> this.tickSpinning();
			case COUNTDOWN -> this.tickCountdown();
			case GONE -> this.tickGone();
			case WAITING -> {
			}
		}

		this.phaseTick++;
		if (this.server.getTickCount() % 5 == 0) {
			this.checkDiamonds();
		}

		if (this.server.getTickCount() % SECOND == 0) {
			this.updateBar();
			this.engine.harvested.sweep(this.server, this.engine);
		}
	}

	private void tickSpinning() {
		char shown = this.wheel.letterAt(this.phaseTick);
		boolean last = this.phaseTick >= this.config.spin * SECOND;
		if (last) {
			this.enter(Phase.COUNTDOWN);
			this.sound(Nustatymai.GARSAS_ISKRITO, 1.0F);
			this.players().forEach(player -> player.sendSystemMessage(
				Component.literal(Nustatymai.TEKSTAS_ISKRITO.formatted(this.letter)).withStyle(Nustatymai.SPALVA_ATSKAITOS)
			));
			// Šis tikas jau priklauso atskaitai, todėl pirmas skaičius parodomas iškart.
			this.tickCountdown();
		} else if (shown != 0) {
			MutableComponent neighbours = Component.literal(
				Wheel.offset(shown, -2) + "  " + Wheel.offset(shown, -1) + "  [" + shown + "]  " + Wheel.offset(shown, 1) + "  " + Wheel.offset(shown, 2)
			).withStyle(ChatFormatting.GRAY);
			this.title(Component.literal(String.valueOf(shown)).withStyle(Nustatymai.SPALVA_SUKANTIS, ChatFormatting.BOLD), neighbours, 0, 30, 0);
			// Kuo tolimesnė raidė, tuo aukštesnis garsas (1.0 – 2.0).
			this.sound(Nustatymai.GARSAS_SUKANTIS, 1.0F + (shown - 'A') / 26.0F);
		}
	}

	private void tickCountdown() {
		int left = this.config.countdown * SECOND - this.phaseTick;
		if (left <= 0) {
			this.vanish();
		} else if (left % SECOND == 0) {
			int seconds = left / SECOND;
			ChatFormatting color = seconds <= Nustatymai.PAVOJUS ? Nustatymai.SPALVA_PAVOJAUS : Nustatymai.SPALVA_ATSKAITOS;
			this.title(
				Component.literal(String.valueOf(this.letter)).withStyle(color, ChatFormatting.BOLD),
				Component.literal(Nustatymai.TEKSTAS_DINGS.formatted(seconds)), 0, 30, 0
			);
			this.sound(Nustatymai.GARSAS_ATSKAITOS, seconds <= Nustatymai.PAVOJUS ? 2.0F : 1.0F);
		}
	}

	private void vanish() {
		Set<VanishEngine.Target> targets = new LinkedHashSet<>(this.extraTargets);
		this.extraTargets.clear();
		this.standingY.clear();
		for (ServerPlayer player : this.players()) {
			if (!player.isSpectator() && player.isAlive()) {
				targets.add(new VanishEngine.Target(player.level(), player.chunkPosition()));
				this.standingY.put(player.getUUID(), player.getY());
			}
		}

		this.enter(Phase.GONE);
		try {
			VanishEngine.Stats stats = this.engine.vanish(targets, this.letter);
			RaidesMod.LOGGER.info("Raide {}: dingo {} bloku, chunku {}, {} ms (is ju kopija diske {} ms)",
				this.letter, stats.blocks(), stats.chunks(), "%.1f".formatted(stats.millis()), "%.1f".formatted(stats.fileMillis()));
			this.title(
				Component.literal(String.valueOf(this.letter)).withStyle(Nustatymai.SPALVA_PAVOJAUS, ChatFormatting.BOLD),
				Component.literal(Nustatymai.TEKSTAS_DINGO.formatted(this.config.gone)), 0, 40, 10
			);
			this.sound(Nustatymai.GARSAS_DINGO, 1.0F);
		} catch (IOException e) {
			// Be kopijos diske blokų nešaliname.
			RaidesMod.LOGGER.error("Nepavyko issaugoti chunku kopijos, raundas praleidziamas", e);
			this.enter(Phase.WAITING);
		}
	}

	private void tickGone() {
		if (this.phaseTick >= this.config.gone * SECOND) {
			this.restore(false);
			this.enter(Phase.WAITING);
		}
	}

	private void restore(boolean wait) {
		// Kas yra dingusiuose chunkuose, reikia sužinoti prieš atkuriant: po to jų sąrašas jau tuščias.
		List<ServerPlayer> inside = new ArrayList<>();
		for (ServerPlayer player : this.players()) {
			if (this.engine.isVanished(player.level(), player.chunkPosition().pack())) {
				inside.add(player);
			}
		}

		VanishEngine.Stats stats = this.engine.restoreAll(wait);
		RaidesMod.LOGGER.info("Atkurta {} bloku, chunku {}, {} ms (is ju issaugojimas {} ms)",
			stats.blocks(), stats.chunks(), "%.1f".formatted(stats.millis()), "%.1f".formatted(stats.fileMillis()));
		inside.forEach(player -> SurfaceLift.liftIfInHole(player, this.standingY.get(player.getUUID())));
		this.standingY.clear();
		this.sound(Nustatymai.GARSAS_GRIZO, 1.0F);
	}

	// ---------------------------------------------------------------- deimantai

	/** Deimantai (ar kitas renkamas daiktas) žaidėjo inventoriuje; blokas = 9. */
	public static int countDiamonds(ServerPlayer player) {
		// Ir daiktas, kurį žaidėjas dabar laiko „pelės žymekliu“ atidaręs inventorių.
		int count = value(player.containerMenu.getCarried());
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			count += value(player.getInventory().getItem(slot));
		}

		return count;
	}

	private static int value(ItemStack stack) {
		if (stack.is(Nustatymai.RENKAMAS_DAIKTAS)) {
			return stack.getCount();
		}

		return stack.is(Nustatymai.RENKAMAS_BLOKAS) ? stack.getCount() * 9 : 0;
	}

	public int score(ServerPlayer player) {
		return Math.max(0, countDiamonds(player) - this.baseline.getOrDefault(player.getUUID(), 0));
	}

	private void checkDiamonds() {
		if (!this.running) {
			return;
		}

		for (ServerPlayer player : this.players()) {
			if (player.isCreative() || player.isSpectator()) {
				continue;
			}

			int score = this.score(player);
			Integer previous = this.lastScore.put(player.getUUID(), score);
			if (score >= this.config.diamonds) {
				this.win(player);
				return;
			}

			if (previous != null && score > previous) {
				player.sendSystemMessage(Component.literal("Surinkta " + Nustatymai.KO + ": " + score + "/" + this.config.diamonds).withStyle(Nustatymai.SPALVA_PERGALES), true);
			}
		}
	}

	private void win(ServerPlayer winner) {
		String name = winner.getGameProfile().name();
		this.running = false;
		if (this.phase == Phase.SPINNING || this.phase == Phase.COUNTDOWN) {
			this.enter(Phase.WAITING);
		}

		this.title(
			Component.literal(Nustatymai.TEKSTAS_LAIMEJO.formatted(name)).withStyle(Nustatymai.SPALVA_PERGALES, ChatFormatting.BOLD),
			Component.literal("Surinkta " + Nustatymai.KO + ": " + this.score(winner)), 10, 100, 20
		);
		this.server.getPlayerList().broadcastSystemMessage(
			Component.literal(name + " pirmas surado " + this.config.diamonds + " " + Nustatymai.KO + " ir laimėjo!").withStyle(Nustatymai.SPALVA_PERGALES), false
		);
		this.sound(Nustatymai.GARSAS_PERGALES, 1.0F);
		this.updateBar();
		RaidesMod.saveState(this.server);
	}

	void onJoin(ServerPlayer player) {
		if (this.running) {
			this.baseline.putIfAbsent(player.getUUID(), countDiamonds(player));
		}
	}

	// ---------------------------------------------------------------- rodymas

	private List<ServerPlayer> players() {
		return this.server.getPlayerList().getPlayers();
	}

	private void title(Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
		for (ServerPlayer player : this.players()) {
			player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
			player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
			player.connection.send(new ClientboundSetTitleTextPacket(title));
		}
	}

	private void sound(Holder<SoundEvent> sound, float pitch) {
		for (ServerPlayer player : this.players()) {
			player.connection.send(new ClientboundSoundPacket(
				sound, SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), 1.0F, pitch, player.getRandom().nextLong()
			));
		}
	}

	private void updateBar() {
		if (!this.running && this.phase == Phase.WAITING) {
			this.bar.removeAllPlayers();
			return;
		}

		// Po mirties žaidėjas yra naujas objektas, todėl sąrašą tikriname nuolat.
		List<ServerPlayer> online = this.players();
		for (ServerPlayer shown : List.copyOf(this.bar.getPlayers())) {
			if (!online.contains(shown)) {
				this.bar.removePlayer(shown);
			}
		}

		online.forEach(this.bar::addPlayer);
		int total;
		int left;
		switch (this.phase) {
			case SPINNING -> {
				total = left = 1;
				this.bar.setName(Component.literal("Ratas sukasi..."));
				this.bar.setColor(BossEvent.BossBarColor.YELLOW);
			}
			case COUNTDOWN -> {
				total = this.config.countdown * SECOND;
				left = total - this.phaseTick;
				this.bar.setName(Component.literal("Raidė " + this.letter + ": blokai dings po " + seconds(left) + " s"));
				this.bar.setColor(BossEvent.BossBarColor.YELLOW);
			}
			case GONE -> {
				total = this.config.gone * SECOND;
				left = total - this.phaseTick;
				this.bar.setName(Component.literal("Raidė " + this.letter + ": blokai grįš po " + seconds(left) + " s"));
				this.bar.setColor(BossEvent.BossBarColor.RED);
			}
			default -> {
				total = this.config.period * SECOND;
				left = this.ticksToWheel;
				this.bar.setName(Component.literal("Kitas ratas po %d:%02d".formatted(seconds(left) / 60, seconds(left) % 60)));
				this.bar.setColor(BossEvent.BossBarColor.WHITE);
			}
		}

		this.bar.setProgress(Math.clamp((float)left / total, 0.0F, 1.0F));
	}

	private static int seconds(int ticks) {
		return (ticks + SECOND - 1) / SECOND;
	}

	public Component status() {
		StringBuilder text = new StringBuilder(this.running ? "Žaidimas vyksta" : "Žaidimas sustabdytas");
		text.append(switch (this.phase) {
			case WAITING -> this.running ? ", kitas ratas po " + seconds(this.ticksToWheel) + " s" : "";
			case SPINNING -> ", ratas sukasi";
			case COUNTDOWN -> ", raidė " + this.letter + ", blokai dings po " + seconds(this.config.countdown * SECOND - this.phaseTick) + " s";
			case GONE -> ", raidė " + this.letter + ", blokai grįš po " + seconds(this.config.gone * SECOND - this.phaseTick) + " s";
		});
		if (this.running) {
			for (ServerPlayer player : this.players()) {
				text.append("\n").append(player.getGameProfile().name()).append(": ").append(this.score(player)).append("/").append(this.config.diamonds);
			}
		}

		return Component.literal(text.toString());
	}

	// ---------------------------------------------------------------- išsaugojimas

	CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("running", this.running);
		tag.putInt("ticks_to_wheel", this.ticksToWheel);
		CompoundTag baselineTag = new CompoundTag();
		this.baseline.forEach((id, count) -> baselineTag.putInt(id.toString(), count));
		tag.put("baseline", baselineTag);
		return tag;
	}

	void load(CompoundTag tag) {
		this.running = tag.getBooleanOr("running", false);
		this.ticksToWheel = Math.max(SECOND, tag.getIntOr("ticks_to_wheel", this.config.period * SECOND));
		CompoundTag baselineTag = tag.getCompoundOrEmpty("baseline");
		baselineTag.keySet().forEach(id -> this.baseline.put(UUID.fromString(id), baselineTag.getIntOr(id, 0)));
	}
}
