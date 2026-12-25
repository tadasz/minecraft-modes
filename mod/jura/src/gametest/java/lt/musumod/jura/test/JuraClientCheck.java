package lt.musumod.jura.test;

import lt.musumod.jura.JuraSettings;
import lt.musumod.jura.entity.Dinosaur;
import lt.musumod.jura.game.SurvivalData;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.AABB;

/** Nufotografuoja modelius, animacijas ir blokus tikrame kliente. Vertina žmogus, žiūrėdamas nuotraukas. */
public class JuraClientCheck implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			run(world, "gamerule send_command_feedback false", "gamerule spawn_mobs false", "gamerule mob_drops false", "time set noon", "gamemode spectator @a", "kill @e[type=!player]");
			if (System.getenv("JURA_TIK_MEDZIOKLE") == null) {
				models(context, world);
			}
			hunt(context, world);
		}
	}

	private static void models(ClientGameTestContext context, TestSingleplayerContext world) {
		for (String[] shot : new String[][] {{"tyrannosaurus", "9", "2.5"}, {"velociraptor", "3.4", "2.2"}, {"triceratops", "6", "1.6"}}) {
			run(world, "summon jura:" + shot[0] + " 0 -60 0 {NoAI:1b,Rotation:[0f,0f]}");
			double d = Double.parseDouble(shot[1]);
			// Dinozauras žiūri į +Z: iš priekio kampu, iš šono, iš galo
			view(world, d * 0.7, shot[2], d * 0.7);
			context.waitTicks(30);
			context.takeScreenshot(shot[0] + "_priekis");
			view(world, d, shot[2], 0);
			context.waitTicks(5);
			context.takeScreenshot(shot[0] + "_sonas");
			world.getServer().runOnServer(server -> trigger(server, "roar"));
			context.waitTicks(12);
			context.takeScreenshot(shot[0] + "_riaumoja");
			run(world, "kill @e[type=!player]");
			context.waitTicks(25);
		}
		// Jauniklis ir gauja, einanti savo valia
		run(world, "summon jura:tyrannosaurus 0 -60 0 {NoAI:1b,Age:-24000,Raised:1b,Rotation:[0f,0f]}",
				"summon jura:velociraptor 3 -60 0 {Food:100}", "summon jura:velociraptor 4 -60 1 {Food:100}", "summon jura:triceratops -5 -60 -2 {Food:100}",
				"summon minecraft:pig 2 -60 3 {NoAI:1b,Rotation:[0f,0f]}");
		view(world, 1, "3", 9);
		context.waitTicks(60);
		context.takeScreenshot("grupe");
		run(world, "kill @e[type=!player]", "setblock 0 -60 0 jura:fossil_ore", "setblock 1 -60 0 jura:deepslate_fossil_ore",
				"setblock 2 -60 0 jura:dna_analyzer[facing=south]", "setblock 3 -60 0 jura:incubator[facing=south,working=true]",
				"fill 5 -60 0 7 -59 0 jura:steel_fence[east=true,west=true]", "setblock 8 -60 0 jura:steel_gate[facing=south]");
		int x = 0;
		for (String item : new String[] {"fossil", "triceratops_dna", "velociraptor_dna", "tyrannosaurus_dna", "triceratops_spawn_egg", "velociraptor_spawn_egg", "tyrannosaurus_spawn_egg"}) {
			run(world, "summon minecraft:item_display " + x++ + ".5 -58 0.5 {item:{id:\"jura:" + item + "\"},transformation:{scale:[0.8f,0.8f,0.8f],translation:[0f,0f,0f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}");
		}
		run(world, "execute as @a run tp @s 4 -59 6 facing 4 -59 0");
		context.waitTicks(30);
		context.takeScreenshot("blokai");
		run(world, "execute as @a run tp @s 4 -50 16 facing 17 -60 2");
		context.waitTicks(20);
		context.takeScreenshot("stotis");
		headTurn(context, world);
	}

	/** Kūnas žiūri į +Z, galva pasukta 40 laipsnių į +X pusę (yaw -40): nuotraukoje iš viršaus turi matytis tas pats. */
	private static void headTurn(ClientGameTestContext context, TestSingleplayerContext world) {
		run(world, "kill @e[type=!player]", "summon jura:tyrannosaurus -20 -60 0 {NoAI:1b,Rotation:[0f,0f]}");
		context.waitTicks(3);
		world.getServer().runOnServer(server -> dinosaurs(server).forEach(dino -> dino.setYHeadRot(-40)));
		run(world, "execute as @a run tp @s -20 -50 1 facing -20 -60 1.5");
		context.waitTicks(15);
		context.takeScreenshot("galva_is_virsaus");
	}

	/** Visa medžioklė be komandų: laikas ateina, banga atsiranda pati, gauja randa žaidėją, mirtis užrašo rekordą. */
	private static void hunt(ClientGameTestContext context, TestSingleplayerContext world) {
		run(world, "kill @e[type=!player]", "time set midnight", "difficulty normal", "tp @a -20 -60 20", "gamemode survival @a", "effect give @a minecraft:night_vision infinite 0 true");
		int wave = (JuraSettings.GRACE_TICKS / JuraSettings.WAVE_TICKS + 1) * JuraSettings.WAVE_TICKS;
		world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			SurvivalData data = SurvivalData.get(server);
			data.addTime(player, wave - 60 - data.get(player).life());
		});
		world.getServer().waitFor(server -> !dinosaurs(server).isEmpty(), 200);
		context.waitTicks(25);
		world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			var nearest = dinosaurs(server).stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElseThrow();
			player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), java.util.Set.of(),
					(float) Math.toDegrees(Math.atan2(player.getX() - nearest.getX(), nearest.getZ() - player.getZ())), 5, true);
		});
		context.waitTicks(20);
		context.takeScreenshot("gauja_atbega");
		world.getServer().waitFor(server -> SurvivalData.get(server).records().getFirst().best() >= wave && !server.getPlayerList().getPlayers().getFirst().isAlive(), 1200);
		context.waitTicks(10);
		context.takeScreenshot("mirtis");
	}

	private static java.util.List<Dinosaur> dinosaurs(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(Dinosaur.class, new AABB(-120, -64, -120, 120, 20, 120), Dinosaur::isAlive);
	}

	private static void view(TestSingleplayerContext world, double x, String y, double z) {
		run(world, "tp @a " + x + " " + (-60 + Double.parseDouble(y) - 1.0) + " " + z + " facing 0 " + (-60 + Double.parseDouble(y) * 0.6) + " 0");
	}

	private static void trigger(MinecraftServer server, String animation) {
		dinosaurs(server).forEach(dino -> dino.triggerAnim("action", animation));
	}

	private static void run(TestSingleplayerContext world, String... commands) {
		for (String command : commands) {
			world.getServer().runCommand(command);
		}
	}
}
