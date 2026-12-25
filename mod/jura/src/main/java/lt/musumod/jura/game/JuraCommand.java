package lt.musumod.jura.game;

import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /jura rekordai, /jura laikas; administratoriui /jura banga <banda|raptoriai|tiranozauras>. */
public final class JuraCommand {
	private JuraCommand() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
			var waves = Commands.literal("banga").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
			for (var entry : List.of(java.util.Map.entry("banda", HuntDirector.Wave.HERD), java.util.Map.entry("raptoriai", HuntDirector.Wave.RAPTORS),
					java.util.Map.entry("tiranozauras", HuntDirector.Wave.REX))) {
				waves.then(Commands.literal(entry.getKey()).executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					int count = HuntDirector.sendWave(player.level(), player, entry.getValue(), 0);
					context.getSource().sendSuccess(() -> Component.translatable("jura.command.wave", count), true);
					return count;
				}));
			}
			dispatcher.register(Commands.literal("jura")
					.then(Commands.literal("rekordai").executes(context -> {
						List<SurvivalData.Entry> records = SurvivalData.get(context.getSource().getServer()).records();
						context.getSource().sendSuccess(() -> Component.translatable(records.isEmpty() ? "jura.command.no_records" : "jura.command.records"), false);
						int place = 0;
						for (SurvivalData.Entry record : records) {
							int number = ++place;
							context.getSource().sendSuccess(() -> Component.literal(number + ". " + record.name() + " – " + SurvivalData.format(record.best())), false);
						}
						return records.size();
					}))
					.then(Commands.literal("laikas").executes(context -> {
						ServerPlayer player = context.getSource().getPlayerOrException();
						SurvivalData.Entry entry = SurvivalData.get(context.getSource().getServer()).get(player);
						context.getSource().sendSuccess(() -> Component.translatable("jura.command.time", SurvivalData.format(entry.life()), SurvivalData.format(entry.best())), false);
						return 1;
					}))
					.then(waves));
		});
	}
}
