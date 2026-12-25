package lt.musumod.ldk;

import eu.pb4.polymer.core.api.item.SimplePolymerItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Gamtininko knyga: atveria rinkini. */
public class KnygaItem extends SimplePolymerItem {
	public KnygaItem(Properties settings) {
		super(settings);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer zmogus) Dialogai.rinkinys(zmogus);
		return InteractionResult.SUCCESS;
	}
}
