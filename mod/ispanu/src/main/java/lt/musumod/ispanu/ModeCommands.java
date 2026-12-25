package lt.musumod.ispanu;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class ModeCommands {
	private ModeCommands() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		var book = Commands.literal("zodziai").executes(c -> open(c.getSource(), WordBook.Page.SUVESTINE));
		for (WordBook.Page page : WordBook.Page.values()) {
			book.then(Commands.literal(page.command).executes(c -> open(c.getSource(), page)));
		}
		book.then(Commands.literal("tekstu").executes(c -> asText(c.getSource())));
		dispatcher.register(book);

		dispatcher.register(Commands.literal("klausk").executes(c -> {
			ServerPlayer player = c.getSource().getPlayerOrException();
			Game game = Game.get();
			if (!game.ask(player, game.session(player).now())) {
				c.getSource().sendSuccess(() -> Component.literal("Dabar nėra ką kartoti. Dairykis naujų daiktų!"), false);
			}
			return 1;
		}));

		dispatcher.register(Commands.literal("ispanu").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("perkrauti").executes(c -> reload(c.getSource())))
				.then(Commands.literal("ataskaita").executes(c -> report(c.getSource(), null))
						.then(Commands.argument("vardas", StringArgumentType.word()).executes(c -> report(c.getSource(), StringArgumentType.getString(c, "vardas"))))));
	}

	private static int open(CommandSourceStack source, WordBook.Page page) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		Session s = Game.get().session(player);
		player.openDialog(WordBook.holder(WordBook.dialog(page, s.learner, Game.get().words(), s.now())));
		return 1;
	}

	/** Atsarginis variantas, jei dialogo langas neatsidaro. */
	private static int asText(CommandSourceStack source) throws CommandSyntaxException {
		Session s = Game.get().session(source.getPlayerOrException());
		for (WordBook.Page page : WordBook.Page.values()) {
			source.sendSuccess(() -> Component.literal("— " + page.title + " —"), false);
			source.sendSuccess(() -> WordBook.body(page, s.learner, Game.get().words(), s.now()), false);
		}
		return 1;
	}

	private static int reload(CommandSourceStack source) {
		Game game = Game.get();
		List<String> problems = game.reload();
		long school = game.words().all().stream().filter(Word::school).count();
		source.sendSuccess(() -> Component.literal("Žodžių: " + game.words().all().size() + ", iš jų mokyklos: " + school + ". Failas: " + game.schoolFile), true);
		problems.forEach(p -> source.sendFailure(Component.literal(p)));
		return problems.isEmpty() ? 1 : 0;
	}

	private static int report(CommandSourceStack source, String name) {
		Game game = Game.get();
		int shown = 0;
		for (Map.Entry<UUID, Learner> entry : game.store().loadAll().entrySet()) {
			Learner learner = entry.getValue();
			if (name != null && !name.equalsIgnoreCase(learner.name)) continue;
			WordBook.report(learner, game.words(), System.currentTimeMillis()).forEach(line -> source.sendSuccess(() -> Component.literal(line), false));
			shown++;
		}
		if (shown == 0) source.sendFailure(Component.literal("Tokio žaidėjo pažangos dar nėra."));
		return shown;
	}
}
