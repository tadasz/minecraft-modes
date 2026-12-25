package lt.musumod.raides;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Locale;
import java.util.function.ObjIntConsumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ColumnPos;
import org.jspecify.annotations.Nullable;

/** /raides start | stop | status | ratas | raide X [x z] | set nustatymas skaičius | set pradiniai */
final class RaidesCommand {
	private static final SimpleCommandExceptionType BUSY = error("Raundas jau vyksta, palauk, kol blokai grįš");
	private static final SimpleCommandExceptionType BAD_LETTER = error("Reikia vienos raidės nuo A iki Z");
	private static final SimpleCommandExceptionType NOT_READY = error("Serveris dar nepasiruošęs");

	private RaidesCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> set = operator("set");
		addSetting(set, "period", (config, value) -> config.period = value);
		addSetting(set, "spin", (config, value) -> config.spin = value);
		addSetting(set, "countdown", (config, value) -> config.countdown = value);
		addSetting(set, "gone", (config, value) -> config.gone = value);
		addSetting(set, "diamonds", (config, value) -> config.diamonds = value);
		set.then(Commands.literal("pradiniai").executes(context -> {
			if (game().phase() != Game.Phase.WAITING) {
				throw BUSY.create();
			}

			game().config.reset();
			game().config.save();
			return reply(context, game().config.all().toString());
		}));
		dispatcher.register(Commands.literal("raides")
			.executes(RaidesCommand::status)
			.then(Commands.literal("status").executes(RaidesCommand::status))
			.then(operator("start").executes(context -> {
				game().start();
				return reply(context, "Žaidimas pradėtas, pirmas ratas po " + game().config.period + " s");
			}))
			.then(operator("stop").executes(context -> {
				game().stop();
				return reply(context, "Žaidimas sustabdytas");
			}))
			.then(operator("ratas").executes(context -> spin(context, game().randomLetter(), null)))
			.then(operator("raide").then(Commands.argument("raide", StringArgumentType.word())
				.executes(context -> spin(context, letter(context), null))
				.then(Commands.argument("vieta", ColumnPosArgument.columnPos()).executes(context -> {
					ColumnPos column = ColumnPosArgument.getColumnPos(context, "vieta");
					return spin(context, letter(context), new VanishEngine.Target(context.getSource().getLevel(), column.toChunkPos()));
				}))))
			.then(set));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> operator(String name) {
		return Commands.literal(name).requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
	}

	private static void addSetting(LiteralArgumentBuilder<CommandSourceStack> set, String name, ObjIntConsumer<Config> setter) {
		set.then(Commands.literal(name).then(Commands.argument("reiksme", IntegerArgumentType.integer(1, 86400)).executes(context -> {
			Config config = game().config;
			if (game().phase() != Game.Phase.WAITING) {
				throw BUSY.create();
			}

			setter.accept(config, IntegerArgumentType.getInteger(context, "reiksme"));
			config.clamp();
			config.save();
			return reply(context, config.all().toString());
		})));
	}

	private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Component status = game().status();
		context.getSource().sendSuccess(() -> status, false);
		return 1;
	}

	private static int spin(CommandContext<CommandSourceStack> context, char letter, VanishEngine.@Nullable Target extra) throws CommandSyntaxException {
		if (!game().spin(letter, extra)) {
			throw BUSY.create();
		}

		return reply(context, "Ratas sukasi");
	}

	private static char letter(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		String text = StringArgumentType.getString(context, "raide").toUpperCase(Locale.ROOT);
		if (text.length() != 1 || text.charAt(0) < 'A' || text.charAt(0) > 'Z') {
			throw BAD_LETTER.create();
		}

		return text.charAt(0);
	}

	private static Game game() throws CommandSyntaxException {
		Game game = RaidesMod.game();
		if (game == null) {
			throw NOT_READY.create();
		}

		return game;
	}

	private static int reply(CommandContext<CommandSourceStack> context, String text) {
		context.getSource().sendSuccess(() -> Component.literal(text), true);
		return 1;
	}

	private static SimpleCommandExceptionType error(String text) {
		return new SimpleCommandExceptionType(Component.literal(text));
	}
}
