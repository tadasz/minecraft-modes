package lt.musumod.ispanu;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IspanuMod implements ModInitializer {
	public static final String MOD_ID = "ispanu";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PlacedBlocks.init();
		ServerLifecycleEvents.SERVER_STARTING.register(server ->
				Game.start(server, FabricLoader.getInstance().getConfigDir().resolve("ispanu").resolve("mokyklos-zodziai.txt")));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> Game.stop());
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
			if (Game.get() != null) Game.get().reload();
		});
		ServerPlayerEvents.JOIN.register(player -> Game.get().joined(player));
		ServerPlayerEvents.LEAVE.register(player -> {
			if (Game.get() != null) Game.get().left(player);
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (Game.get() != null) Game.get().tick();
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (Game.get() != null) Game.get().loaded(entity);
		});
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, player, type) -> Game.get().chat(player, message.signedContent()));
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			if (Game.get() != null) Game.get().multiplyLoot(table, context, drops);
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player instanceof ServerPlayer shearer && entity instanceof Sheep && player.getItemInHand(hand).is(Items.SHEARS)) {
				Game.get().aboutToShear(shearer, entity);
			}
			return InteractionResult.PASS;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, dealt, taken, blocked) -> {
			if (entity instanceof ServerPlayer player && Game.get() != null) Game.get().hurt(player);
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> ModeCommands.register(dispatcher));
		LOGGER.info("Ispanu kalba uzkrautas");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
