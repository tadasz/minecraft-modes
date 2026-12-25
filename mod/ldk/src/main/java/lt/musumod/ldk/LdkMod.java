package lt.musumod.ldk;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LdkMod implements ModInitializer {
	public static final String MOD_ID = "ldk";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Turinys.registruok();
		Turgus.patikrink();
		LOGGER.info("Istorijos uzduociu: {}", Uzduotis.visos().size());
		PolymerResourcePackUtils.addModAssets(MOD_ID);
		ijunkResourcePacka();

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> Komandos.registruok(dispatcher));

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			Veikejas v = Veikejas.pagal(entity);
			if (v == null || player.isSpectator()) return InteractionResult.PASS;
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer zmogus) Istorija.kalbek(zmogus, v, entity);
			return InteractionResult.SUCCESS;
		});

		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			// Kurybiniame rezime niekas neiskrenta, todel ir rinkinys nepildomas
			if (player instanceof ServerPlayer zmogus && !zmogus.isCreative() && state.getBlock() instanceof GerybesBlokas b) {
				Rinkinys.surinkta(zmogus, b.gerybe, 1);
			}
		});

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (server instanceof GameTestServer) return;
			Gyvenviete.uztikrink(server);
		});

		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != Level.OVERWORLD) return;
			Dygimas.tick(level);
			if (level.getGameTime() % 100 == 0) priziurekVeikejus(level);
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> pasitik(handler.getPlayer()));

		LOGGER.info("LDK ir grybavimas uzkrautas");
	}

	private static void priziurekVeikejus(ServerLevel level) {
		BlockPos c = Duomenys.gauk(level.getServer()).gyvenviete();
		if (c == null) return;
		for (ServerPlayer p : level.players()) {
			if (p.blockPosition().distSqr(c) < 48 * 48) {
				Veikejas.atkurk(level, c);
				return;
			}
		}
	}

	public static void pasitik(ServerPlayer player) {
		Zaidejas z = Duomenys.zaidejas(player);
		if (!z.pradziosDaiktai) {
			z.pradziosDaiktai = true;
			Duomenys.pakeista(player);
			Pinigai.duok(player, new ItemStack(Turinys.knyga));
			Pinigai.duok(player, new ItemStack(Items.COMPASS));
			Pinigai.duok(player, new ItemStack(Items.BREAD, 4));
		}
		player.sendSystemMessage(Tekstas.t("Sveiki atvykę į Lietuvos Didžiąją Kunigaikštystę! ", ChatFormatting.GOLD)
			.append(Tekstas.t("Rink miško gėrybes, prekiauk ir klausykis istorijų. Pagalba: /ldk", ChatFormatting.WHITE)));
		player.sendSystemMessage(Tekstas.t("Svarbu: žaidimo grybai nėra vadovas tikram miškui. Tikrame miške nežinomų grybų nerink ir nevalgyk.", ChatFormatting.YELLOW));
		if (!PolymerResourcePackUtils.hasMainPack(player)) {
			player.sendSystemMessage(Tekstas.t("Neįkeltas serverio resource packas, todėl grybai ir veikėjai atrodys netinkamai. "
				+ "Serverių sąraše spausk „Edit“ ir įjunk „Server Resource Packs“.", ChatFormatting.RED));
		}
	}

	/** Polymer AutoHost pagal nutylejima isjungtas. Pakas siunciamas tuo paciu zaidimo portu. Esamo failo nekeiciame. */
	private static void ijunkResourcePacka() {
		Path failas = FabricLoader.getInstance().getConfigDir().resolve("polymer/auto-host.json");
		if (Files.exists(failas)) return;
		JsonObject json = new JsonObject();
		json.addProperty("enabled", true);
		json.addProperty("message", "Šis serveris naudoja savo tekstūras: be jų nematysi grybų, uogų ir veikėjų išvaizdos.");
		json.addProperty("dialog_title", "Serverio tekstūros dar ruošiamos");
		json.addProperty("dialog_default_body", "Palauk...");
		json.addProperty("dialog_body_header", "Serveris dar ruošia tekstūras. Tai truks neilgai.");
		try {
			Files.createDirectories(failas.getParent());
			Files.writeString(failas, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json));
		} catch (IOException e) {
			LOGGER.error("Nepavyko irasyti {}", failas, e);
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
