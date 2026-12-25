package lt.musumod.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;

public class MusuModGameTest {
	@GameTest
	public void labasCommandWorks(GameTestHelper helper) throws CommandSyntaxException {
		var server = helper.getLevel().getServer();
		int result = server.getCommands().getDispatcher().execute("labas", server.createCommandSourceStack());
		helper.assertTrue(result == 1, Component.literal("/labas turi grazinti 1"));
		helper.succeed();
	}
}
