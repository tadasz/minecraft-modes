package lt.musumod.jura.game;

import java.util.List;
import java.util.stream.IntStream;
import lt.musumod.jura.JuraContent;
import lt.musumod.jura.JuraMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Apgriuvusi parko stotis prie pradžios taško: įrenginiai, dienoraštis su taisyklėmis ir pralaužtas aptvaras. */
public final class ParkStation {
	private static final int LAB = 7;
	private static final int PEN = 11;
	private static final int BOOK_PAGES = 6;

	private ParkStation() {
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			SurvivalData data = SurvivalData.get(server);
			ServerLevel level = server.overworld();
			if (data.isStationBuilt() || server instanceof GameTestServer) {
				return;
			}
			BlockPos spawn = level.getRespawnData().pos();
			BlockPos column = spawn.offset(8, 0, -LAB / 2);
			// Neužkrauto gabalo aukščių žemėlapis tuščias ir stotis atsidurtų pasaulio dugne
			for (int x = 0; x <= LAB + PEN; x += 6) {
				for (int z = 0; z <= PEN + 1; z += 6) {
					level.getChunkAt(column.offset(x, 0, z));
				}
			}
			BlockPos corner = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
			build(level, corner);
			data.markStationBuilt();
			JuraMod.LOGGER.info("Parko stotis pastatyta: {}", corner.toShortString());
		});
	}

	/** corner – laboratorijos grindų lygio šiaurės vakarų kampas; aptvaras stovi į rytus nuo jos. */
	public static void build(ServerLevel level, BlockPos corner) {
		// Pastovi „sėkla“: toje pačioje vietoje stotis visada apgriuvusi vienodai
		RandomSource random = RandomSource.create(corner.asLong());
		clear(level, corner, LAB + PEN, PEN);
		for (int x = 0; x < LAB; x++) {
			for (int z = 0; z < LAB; z++) {
				BlockPos floor = corner.offset(x, -1, z);
				set(level, floor, Blocks.SMOOTH_STONE);
				boolean wall = x == 0 || z == 0 || x == LAB - 1 || z == LAB - 1;
				boolean door = x == 0 && z == LAB / 2;
				int height = wall ? (door ? 0 : 1 + random.nextInt(3)) : 0; // nelygiai apgriuvusios sienos
				for (int y = 0; y < height; y++) {
					set(level, floor.above(y + 1), random.nextInt(3) == 0 ? Blocks.CRACKED_STONE_BRICKS : random.nextInt(4) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS);
				}
			}
		}
		set(level, corner.offset(2, 0, 1), JuraContent.DNA_ANALYZER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
		set(level, corner.offset(4, -1, 1), Blocks.MAGMA_BLOCK);
		set(level, corner.offset(4, 0, 1), JuraContent.INCUBATOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
		set(level, corner.offset(1, 0, LAB - 2), Blocks.LANTERN);
		set(level, corner.offset(3, 0, LAB - 2), Blocks.BARREL);
		if (level.getBlockEntity(corner.offset(3, 0, LAB - 2)) instanceof Container barrel) {
			barrel.setItem(0, diary());
			barrel.setItem(2, new ItemStack(JuraContent.FOSSIL, 3));
			barrel.setItem(3, new ItemStack(Items.EGG, 2));
			barrel.setItem(4, new ItemStack(Items.BEEF, 8));
			barrel.setItem(5, new ItemStack(Items.BREAD, 6));
			barrel.setItem(6, new ItemStack(JuraContent.STEEL_FENCE, 8));
			barrel.setItem(7, new ItemStack(Items.STONE_PICKAXE));
		}
		buildPen(level, corner.offset(LAB, 0, 0));
	}

	private static void buildPen(ServerLevel level, BlockPos corner) {
		for (int y = 0; y < 2; y++) {
			for (int i = 0; i < PEN; i++) {
				boolean hole = i >= 4 && i <= 6; // pro čia pabėgo
				set(level, corner.offset(i, y, 0), JuraContent.STEEL_FENCE);
				set(level, corner.offset(i, y, PEN - 1), JuraContent.STEEL_FENCE);
				if (!hole) {
					set(level, corner.offset(PEN - 1, y, i), JuraContent.STEEL_FENCE);
				}
				if (i != LAB + 1) {
					set(level, corner.offset(0, y, i), JuraContent.STEEL_FENCE);
				}
			}
			set(level, corner.offset(0, y, LAB + 1), JuraContent.STEEL_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.WEST));
		}
	}

	/** Išlygina vietą: viršuje oras, apačioje pamatai, kad stotis nekabotų ant šlaito ar vandens. */
	private static void clear(ServerLevel level, BlockPos corner, int sizeX, int sizeZ) {
		for (int x = 0; x < sizeX; x++) {
			for (int z = 0; z < sizeZ; z++) {
				for (int y = 0; y < 8; y++) {
					set(level, corner.offset(x, y, z), Blocks.AIR);
				}
				set(level, corner.offset(x, -1, z), Blocks.GRASS_BLOCK);
				for (int y = 2; y < 8; y++) {
					BlockPos below = corner.offset(x, -y, z);
					if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
						set(level, below, Blocks.DIRT);
					}
				}
			}
		}
	}

	public static ItemStack diary() {
		List<Filterable<Component>> pages = IntStream.rangeClosed(1, BOOK_PAGES)
				.mapToObj(i -> Filterable.<Component>passThrough(Component.translatable("jura.diary." + i))).toList();
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Prižiūrėtojo dienoraštis"), "Parko prižiūrėtojas", 0, pages, true));
		return book;
	}

	private static void set(ServerLevel level, BlockPos pos, Block block) {
		set(level, pos, block.defaultBlockState());
	}

	private static void set(ServerLevel level, BlockPos pos, BlockState state) {
		// UPDATE_ALL leidžia tvoroms pačioms susijungti
		level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), Block.UPDATE_ALL);
	}
}
