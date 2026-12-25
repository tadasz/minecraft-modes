package lt.musumod.ldk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Gerybes ataugia netoli zaideju, per lietu - dazniau (skaiciai: nustatymai.json). Pirmaji derliu pasodina GerybiuFeature. */
public final class Dygimas {
	private static final int TANKIO_SPINDULYS = 8;

	private Dygimas() {
	}

	public static void tick(ServerLevel level) {
		if (level.getGameTime() % Nustatymai.DYGIMAS_KAS_TICKU != 0) return;
		RandomSource random = level.getRandom();
		int bandymai = level.isRaining() ? Nustatymai.DYGIMO_BANDYMAI_LYJANT : Nustatymai.DYGIMO_BANDYMAI;
		for (ServerPlayer player : level.players()) {
			for (int i = 0; i < bandymai; i++) {
				double kampas = random.nextDouble() * Math.PI * 2;
				double toli = 12 + random.nextInt(36);
				BlockPos xz = player.blockPosition().offset((int) (Math.cos(kampas) * toli), 0, (int) (Math.sin(kampas) * toli));
				if (level.isLoaded(xz)) sudygink(level, xz, random);
			}
		}
	}

	/** Bando sudyginti biomui tinkama gerybe ant zemes pavirsiaus tame stulpelyje. */
	public static boolean sudygink(ServerLevel level, BlockPos xz, RandomSource random) {
		BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, xz);
		BlockPos centras = Duomenys.gauk(level.getServer()).gyvenviete();
		if (centras != null && Gyvenviete.viduje(centras, pos)) return false;
		Gerybe g = parink(level.getBiome(pos), random);
		return g != null && sodink(level, pos, g);
	}

	public static boolean sodink(ServerLevel level, BlockPos pos, Gerybe g) {
		BlockState dabar = level.getBlockState(pos);
		boolean laisva = dabar.isAir() || dabar.canBeReplaced() && dabar.getFluidState().isEmpty();
		if (!laisva || !g.blokas().defaultBlockState().canSurvive(level, pos)) return false;
		int arti = 0;
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-TANKIO_SPINDULYS, -3, -TANKIO_SPINDULYS), pos.offset(TANKIO_SPINDULYS, 3, TANKIO_SPINDULYS))) {
			if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof GerybesBlokas && ++arti >= Nustatymai.DAUGIAUSIA_ARTI) return false;
		}
		return level.setBlockAndUpdate(pos, g.blokas().defaultBlockState());
	}

	/** Atsitiktine tame biome auganti gerybe (pagal svorius) arba null. */
	public static Gerybe parink(Holder<Biome> biomas, RandomSource random) {
		int suma = 0;
		for (Gerybe g : Gerybe.visos()) if (g.auga(biomas)) suma += g.svoris;
		if (suma == 0) return null;
		int r = random.nextInt(suma);
		for (Gerybe g : Gerybe.visos()) {
			if (g.auga(biomas) && (r -= g.svoris) < 0) return g;
		}
		return null;
	}
}
