package lt.musumod.raides;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Kuris blokas lieka iskritus raidei. */
public final class LetterRule {
	private static final Map<Block, Character> LETTERS = new ConcurrentHashMap<>();

	private LetterRule() {
	}

	/** Pilno angliško pavadinimo pirma raidė. Serveryje pavadinimai visada angliški (en_us). */
	public static char letterOf(Block block) {
		return LETTERS.computeIfAbsent(block, b -> b.getName().getString().toUpperCase(Locale.ROOT).charAt(0));
	}

	/** Pagrindinė taisyklė: ar blokas lieka iškritus šiai raidei. Išimtis (pvz., bedrock) dėk čia. */
	public static boolean matches(Block block, char letter) {
		return letterOf(block) == letter;
	}

	/** Talpyklos nedingsta: skrynios, statinės, krosnys, piltuvai, lentynos, laužai ir pan., taip pat Ender skrynia. */
	public static boolean isContainer(BlockState state, @Nullable BlockEntity blockEntity) {
		return blockEntity instanceof Clearable || state.getBlock() instanceof EnderChestBlock;
	}
}
