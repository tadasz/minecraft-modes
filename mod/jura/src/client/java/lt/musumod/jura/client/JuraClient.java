package lt.musumod.jura.client;

import lt.musumod.jura.JuraContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class JuraClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(JuraContent.TYRANNOSAURUS, context -> new DinosaurRenderer<>(context, JuraContent.TYRANNOSAURUS, 1.3F));
		EntityRendererRegistry.register(JuraContent.VELOCIRAPTOR, context -> new DinosaurRenderer<>(context, JuraContent.VELOCIRAPTOR, 0.45F));
		EntityRendererRegistry.register(JuraContent.TRICERATOPS, context -> new DinosaurRenderer<>(context, JuraContent.TRICERATOPS, 1.0F));
	}
}
