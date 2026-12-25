package lt.musumod.ldk;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** /ldk komandos. Ir dialogu mygtukai naudoja jas. */
public final class Komandos {
	public static final int DAUGIAUSIA_ATSAKYMU = 6;

	private Komandos() {
	}

	private interface Veiksmas {
		boolean vykdyk(ServerPlayer player);
	}

	public static void registruok(CommandDispatcher<CommandSourceStack> d) {
		d.register(Commands.literal("ldk")
			.executes(c -> vykdyk(c.getSource(), p -> {
				Dialogai.pagalba(p);
				return true;
			}))
			.then(Commands.literal("rinkinys").executes(c -> vykdyk(c.getSource(), p -> {
				Dialogai.rinkinys(p);
				return true;
			})))
			.then(Commands.literal("priimti").executes(c -> vykdyk(c.getSource(), Istorija::priimk)))
			.then(Commands.literal("pasakojimas").executes(c -> vykdyk(c.getSource(), p -> {
				Zaidejas z = Duomenys.zaidejas(p);
				Uzduotis u = Istorija.salia(p, z);
				if (u != null) Dialogai.pakartojimas(p, u, z.busena(u) == Zaidejas.KLAUSIMAS);
				return u != null;
			})))
			.then(Commands.literal("klausimas").executes(c -> vykdyk(c.getSource(), p -> {
				Zaidejas z = Duomenys.zaidejas(p);
				Uzduotis u = Istorija.salia(p, z);
				if (u == null || z.busena(u) != Zaidejas.KLAUSIMAS) return false;
				Dialogai.klausimas(p, u);
				return true;
			})))
			.then(Commands.literal("atsakyti").then(Commands.argument("numeris", IntegerArgumentType.integer(1, DAUGIAUSIA_ATSAKYMU))
				.executes(c -> vykdyk(c.getSource(), p -> Istorija.atsakyk(p, IntegerArgumentType.getInteger(c, "numeris"))))))
			.then(Commands.literal("busena").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> busena(c.getSource())))
			.then(Commands.literal("atkurti").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> atkurk(c.getSource()))));
	}

	private static int vykdyk(CommandSourceStack source, Veiksmas veiksmas) throws CommandSyntaxException {
		return veiksmas.vykdyk(source.getPlayerOrException()) ? 1 : 0;
	}

	private static int busena(CommandSourceStack source) {
		BlockPos c = Duomenys.gauk(source.getServer()).gyvenviete();
		source.sendSuccess(() -> Tekstas.t(c == null ? "Gyvenvietė nepastatyta." : "Gyvenvietė: " + c.toShortString()
			+ ". Veikėjų: " + Gyvenviete.veikejuSkaicius(source.getServer().overworld(), c)), false);
		return c == null ? 0 : 1;
	}

	/** Is naujo pastato veikejus (pastatu neliecia). Naudinga pakeitus veikejai.json. */
	private static int atkurk(CommandSourceStack source) {
		BlockPos c = Duomenys.gauk(source.getServer()).gyvenviete();
		if (c == null) return 0;
		int n = Veikejas.perstatyk(source.getServer().overworld(), c);
		source.sendSuccess(() -> Tekstas.t(n < 0 ? "Gyvenvietė neįkelta: pirma nueik į ją." : "Pastatyta veikėjų: " + n), true);
		return 1;
	}
}
