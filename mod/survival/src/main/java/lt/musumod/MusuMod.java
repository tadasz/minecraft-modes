package lt.musumod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Paprasčiausias modas - geras pavyzdys pradžiai.
 * Veikia serveryje, todėl žaidėjai gali jungtis su įprastu Minecraft be modų.
 */
public class MusuMod implements ModInitializer {
	public static final String MOD_ID = "musumod";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Minecraft šį metodą iškviečia vieną kartą, kai paleidžiamas serveris. */
	@Override
	public void onInitialize() {
		// Nauja komanda /labas. Žinutę gali pakeisti eilutėje su Component.literal(...)
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("labas").executes(context -> {
				context.getSource().sendSuccess(
					() -> Component.literal("Labas, " + context.getSource().getTextName() + "!"), false);
				return 1;
			})));

		// Žinutė, kurią žaidėjas pamato prisijungęs
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
			handler.getPlayer().sendSystemMessage(Component.literal("Sveiki atvykę į mūsų serverį! Pabandyk /labas")));

		LOGGER.info("Musu Mod uzkrautas");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
