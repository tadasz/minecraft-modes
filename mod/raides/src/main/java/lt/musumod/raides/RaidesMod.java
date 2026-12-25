package lt.musumod.raides;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Pradžia: čia režimas prijungiamas prie serverio įvykių (paleidimas, tikai, prisijungimas, stabdymas). */
public class RaidesMod implements ModInitializer {
	public static final String MOD_ID = "raides";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static volatile @Nullable VanishEngine engine;
	private static volatile @Nullable Game game;

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> RaidesCommand.register(dispatcher));
		ServerLifecycleEvents.SERVER_STARTED.register(RaidesMod::start);
		ServerLifecycleEvents.SERVER_STOPPING.register(RaidesMod::stop);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			engine = null;
			game = null;
		});
		ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) -> saveState(server));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			Game current = game;
			if (current != null) {
				current.tick();
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			SurfaceLift.liftIfStuck(handler.getPlayer());
			Game current = game;
			if (current != null) {
				current.onJoin(handler.getPlayer());
			}
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			VanishEngine current = engine;
			if (current != null && player instanceof ServerPlayer serverPlayer && current.isHarvested(level, pos, state)) {
				serverPlayer.sendSystemMessage(Component.literal(Nustatymai.TEKSTAS_JAU_ISKASTAS), true);
			}
		});
		LOGGER.info("Raidziu ratas uzkrautas");
	}

	public static @Nullable VanishEngine engine() {
		return engine;
	}

	public static @Nullable Game game() {
		return game;
	}

	private static Path folder(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve(MOD_ID).normalize();
	}

	private static void start(MinecraftServer server) {
		VanishEngine newEngine = new VanishEngine(server, folder(server).resolve("dinge_chunkai"));
		Game newGame = new Game(server, newEngine, Config.load());
		Path file = folder(server).resolve("state.nbt");
		if (Files.exists(file)) {
			try {
				CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
				newEngine.harvested.load(tag.getListOrEmpty("harvested"));
				newGame.load(tag.getCompoundOrEmpty("game"));
			} catch (Exception e) {
				LOGGER.error("Nepavyko perskaityti {}", file, e);
			}
		}

		// Pavadinimai suskaičiuojami iš anksto, kad pirmas raundas nestrigtų.
		BuiltInRegistries.BLOCK.forEach(LetterRule::letterOf);
		engine = newEngine;
		game = newGame;
		newEngine.recover();
	}

	private static void stop(MinecraftServer server) {
		Game current = game;
		if (current != null) {
			current.finishNow(true);
			saveState(server);
		}
	}

	/** Žaidimo būsena ir „jau iškasti“ blokai: world/raides/state.nbt. Pirma rašoma į laikiną failą, kad nulūžus neliktų pusės. */
	static void saveState(MinecraftServer server) {
		VanishEngine currentEngine = engine;
		Game currentGame = game;
		if (currentEngine == null || currentGame == null) {
			return;
		}

		CompoundTag tag = new CompoundTag();
		tag.put("harvested", currentEngine.harvested.save());
		tag.put("game", currentGame.save());
		try {
			Files.createDirectories(folder(server));
			Path temporary = folder(server).resolve("state.nbt.tmp");
			NbtIo.writeCompressed(tag, temporary);
			Files.move(temporary, folder(server).resolve("state.nbt"), StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			LOGGER.error("Nepavyko issaugoti rezimo busenos", e);
		}
	}
}
