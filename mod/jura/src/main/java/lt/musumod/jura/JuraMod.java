package lt.musumod.jura;

import lt.musumod.jura.game.HuntDirector;
import lt.musumod.jura.game.JuraCommand;
import lt.musumod.jura.game.ParkStation;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JuraMod implements ModInitializer {
	public static final String MOD_ID = "jura";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		JuraContent.init();
		HuntDirector.init();
		ParkStation.init();
		JuraCommand.init();
		LOGGER.info("Juros parkas uzkrautas");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
