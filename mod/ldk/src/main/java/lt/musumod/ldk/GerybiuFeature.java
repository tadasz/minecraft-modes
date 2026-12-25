package lt.musumod.ldk;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Pasodina viena gerybiu bureli, kai generuojama nauja pasaulio dalis.
 * Kaip daznai tai vyksta, nurodo data/ldk/worldgen/placed_feature/gerybes.json (rarity_filter: 1 is N gabalu).
 */
public record GerybiuFeature() implements Feature {
	public static final MapCodec<GerybiuFeature> CODEC = MapCodec.unit(GerybiuFeature::new);
	private static final int BANDYMAI = 40;

	@Override
	public MapCodec<GerybiuFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos vieta) {
		Gerybe g = Dygimas.parink(level.getBiome(vieta), random);
		if (g == null) return false;
		BlockState augalas = g.blokas().defaultBlockState();
		boolean pasodinta = false;
		for (int i = 0; i < BANDYMAI; i++) {
			// Dvieju atsitiktiniu skaiciu skirtumas dazniau buna arti 0, todel burelio viduryje tankiau
			BlockPos pos = vieta.offset(random.nextInt(7) - random.nextInt(7), random.nextInt(3) - random.nextInt(3), random.nextInt(7) - random.nextInt(7));
			if (level.getBlockState(pos).isAir() && augalas.canSurvive(level, pos)) {
				level.setBlock(pos, augalas, Block.UPDATE_CLIENTS);
				pasodinta = true;
			}
		}
		return pasodinta;
	}
}
