package lt.musumod.ldk.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;

/** Prijungtas isgyvenimo rezimo zaidejas be tikro kliento. Isimena paskutini parodyta dialoga. */
class TestoZaidejas extends ServerPlayer {
	Dialog dialogas;

	private TestoZaidejas(ServerLevel level, CommonListenerCookie cookie) {
		super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
	}

	static TestoZaidejas prijunk(GameTestHelper helper, BlockPos vieta) {
		ServerLevel level = helper.getLevel();
		UUID id = UUID.randomUUID();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(id, "t" + id.toString().substring(0, 8)), false);
		TestoZaidejas p = new TestoZaidejas(level, cookie);
		// Pilnas vardas butinas: ServerPlayer paveldi kita klase tokiu paciu vardu
		var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
		p.setGameMode(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(vieta);
		p.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		p.getInventory().clearContent();
		return p;
	}

	@Override
	public void openDialog(Holder<Dialog> dialog) {
		dialogas = dialog.value();
		super.openDialog(dialog);
	}

	void atsijunk() {
		level().getServer().getPlayerList().remove(this);
	}
}
