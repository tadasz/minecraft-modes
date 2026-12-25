package lt.musumod.ldk;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelData;

/**
 * Pradine gyvenviete: aptverta medine siena, su mene, bokstu, turgumi, palapine, tvenkiniu ir dviem namais.
 * Pastatoma viena karta, pirmo pasaulio paleidimo metu. Koordinates - nuo centro: x i rytus, z i pietus, y=0 yra zeme.
 */
public final class Gyvenviete {
	/** Nuo centro iki sienos. */
	public static final int SIENA = 17;
	private static final int AIKSTE = 18;
	private static final int PAKRASTYS = 26;
	private static final int BE_KAIMYNU = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private final ServerLevel level;
	private final BlockPos c;
	private final Set<BlockPos> pastatyta = new LinkedHashSet<>();

	private Gyvenviete(ServerLevel level, BlockPos centras) {
		this.level = level;
		this.c = centras;
	}

	public static boolean viduje(BlockPos centras, BlockPos pos) {
		return Math.abs(pos.getX() - centras.getX()) <= AIKSTE && Math.abs(pos.getZ() - centras.getZ()) <= AIKSTE;
	}

	public static int veikejuSkaicius(ServerLevel level, BlockPos centras) {
		int n = 0;
		for (Veikejas v : Veikejas.visi()) n += v.arti(level, centras, SIENA + 8).size();
		return n;
	}

	/** Pastato gyvenviete, jei sis pasaulis jos dar neturi. */
	public static void uztikrink(MinecraftServer server) {
		Duomenys d = Duomenys.gauk(server);
		if (d.gyvenviete() != null) return;
		long pradzia = System.currentTimeMillis();
		ServerLevel level = server.overworld();
		BlockPos centras = parinkVieta(level, server.getRespawnData().pos());
		pastatyk(level, centras);
		d.gyvenviete(centras);
		server.setRespawnData(LevelData.RespawnData.of(level.dimension(), centras.offset(0, 1, 11), 180, 0));
		server.getGameRules().set(GameRules.RESPAWN_RADIUS, 0, server);
		int gerybes = pasek(level, centras);
		// Issaugome is karto, kad po avarijos gyvenviete nebutu statoma antra karta
		server.saveEverything(true, false, true);
		LdkMod.LOGGER.info("Gyvenviete pastatyta: {} ({} ms), aplink pasodinta gerybiu: {}",
			centras.toShortString(), System.currentTimeMillis() - pradzia, gerybes);
	}

	/** Lygiausia sausa vieta artimiausiame miske. Aukstis skaiciuojamas negeneruojant gabalu. */
	private static BlockPos parinkVieta(ServerLevel level, BlockPos nuo) {
		Pair<BlockPos, Holder<Biome>> miskas = level.findClosestBiome3d(
			b -> b.is(Biomes.FOREST) || b.is(Biomes.BIRCH_FOREST), nuo, 6400, 32, 64);
		BlockPos o = miskas == null ? nuo : miskas.getFirst();
		if (miskas == null) LdkMod.LOGGER.warn("Misko netoliese nerasta, gyvenviete statoma prie pradinio tasko");
		Map<Long, Integer> atmintis = new HashMap<>();
		int jura = level.getSeaLevel();
		BlockPos geriausia = null;
		int geriausias = Integer.MAX_VALUE;
		for (int dx = -96; dx <= 96; dx += 8) {
			for (int dz = -96; dz <= 96; dz += 8) {
				List<Integer> auksciai = new ArrayList<>();
				for (int x = -24; x <= 24; x += 8) {
					for (int z = -24; z <= 24; z += 8) {
						int ax = o.getX() + dx + x;
						int az = o.getZ() + dz + z;
						auksciai.add(atmintis.computeIfAbsent(BlockPos.asLong(ax, 0, az), k -> level.getChunkSource().getGenerator()
							.getBaseHeight(ax, az, Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState()) - 1));
					}
				}
				Collections.sort(auksciai);
				int skirtumas = auksciai.getLast() - auksciai.getFirst();
				int slapia = 0;
				for (int a : auksciai) if (a <= jura) slapia++;
				BlockPos vieta = new BlockPos(o.getX() + dx, auksciai.get(auksciai.size() / 2), o.getZ() + dz);
				boolean miske = level.getBiome(vieta.above()).is(BiomeTags.IS_FOREST);
				int balas = skirtumas * 10 + slapia * 100 + (miske ? 0 : 300) + (Math.abs(dx) + Math.abs(dz)) / 8;
				if (balas < geriausias) {
					geriausias = balas;
					geriausia = vieta;
				}
			}
		}
		return geriausia;
	}

	/** Pasodina pirmasias gerybes aplink, kad zaidimas prasidetu is karto. */
	private static int pasek(ServerLevel level, BlockPos centras) {
		RandomSource random = level.getRandom();
		int n = 0;
		for (int i = 0; i < 250; i++) {
			double kampas = random.nextDouble() * Math.PI * 2;
			double toli = PAKRASTYS + random.nextInt(34);
			BlockPos xz = centras.offset((int) (Math.cos(kampas) * toli), 0, (int) (Math.sin(kampas) * toli));
			level.getChunk(xz);
			if (Dygimas.sudygink(level, xz, random)) n++;
		}
		return n;
	}

	public static void pastatyk(ServerLevel level, BlockPos centras) {
		Gyvenviete g = new Gyvenviete(level, centras);
		g.zeme();
		g.siena();
		g.takai();
		g.sulinys();
		g.namas(4, -14, 14, -7, 4, Blocks.OAK_LOG, Blocks.SPRUCE_PLANKS, new BlockPos(9, 1, -7), Direction.NORTH);
		g.namas(-13, 9, -7, 14, 3, Blocks.SPRUCE_LOG, Blocks.OAK_PLANKS, new BlockPos(-7, 1, 11), Direction.WEST);
		g.namas(7, 10, 13, 14, 3, Blocks.SPRUCE_LOG, Blocks.OAK_PLANKS, new BlockPos(7, 1, 12), Direction.EAST);
		g.menesBaldai();
		g.namuBaldai();
		g.bokstas(-10, -11);
		g.palapine();
		g.turgus();
		g.tvenkinys();
		g.sviesa();
		g.uzrasai();
		g.sujunk();
		for (Veikejas v : Veikejas.visi()) v.pastatyk(level, v.vieta(centras));
	}

	// ---- pagalbininkai ----

	private void s(int x, int y, int z, BlockState state) {
		BlockPos p = c.offset(x, y, z);
		level.setBlock(p, state, BE_KAIMYNU);
		pastatyta.add(p);
	}

	private void s(int x, int y, int z, Block block) {
		s(x, y, z, block.defaultBlockState());
	}

	private void pripildyk(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) s(x, y, z, block);
	}

	private void durys(BlockPos p, Direction kryptis) {
		BlockState d = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, kryptis);
		s(p.getX(), p.getY(), p.getZ(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
		s(p.getX(), p.getY() + 1, p.getZ(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	/** Tvoros, stiklai ir laiptai susijungia tik dabar, kai viskas stovi. */
	private void sujunk() {
		for (BlockPos p : pastatyta) {
			BlockState senas = level.getBlockState(p);
			BlockState naujas = Block.updateFromNeighbourShapes(senas, level, p);
			if (naujas != senas) level.setBlock(p, naujas, BE_KAIMYNU);
		}
	}

	// ---- zeme ----

	private void zeme() {
		for (int x = -PAKRASTYS; x <= PAKRASTYS; x++) {
			for (int z = -PAKRASTYS; z <= PAKRASTYS; z++) {
				int d = Math.max(Math.abs(x), Math.abs(z));
				int buvo = grunto(x, z);
				BlockPos virsus = c.offset(x, buvo, z);
				boolean vanduo = !level.getFluidState(virsus).isEmpty();
				if (d > AIKSTE && vanduo) continue;
				int turi = d <= AIKSTE ? 0 : Math.round(buvo * (d - AIKSTE) / (float) (PAKRASTYS - AIKSTE + 1));
				int iki = Math.max(Math.max(buvo, turi), 0) + 32;
				for (int y = turi + 1; y <= iki; y++) {
					BlockPos p = c.offset(x, y, z);
					if (!level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), BE_KAIMYNU);
				}
				level.setBlock(c.offset(x, turi, z), Blocks.GRASS_BLOCK.defaultBlockState(), BE_KAIMYNU);
				for (int y = turi - 1; y > turi - 40; y--) {
					BlockPos p = c.offset(x, y, z);
					boolean tvirta = level.getBlockState(p).isSolidRender();
					if (tvirta && y < turi - 3) break;
					if (!tvirta || y >= turi - 3) level.setBlock(p, (y >= turi - 3 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), BE_KAIMYNU);
				}
			}
		}
	}

	/** Tikras zemes pavirsius (be medziu ir augalu), santykinis aukstis. */
	private int grunto(int x, int z) {
		BlockPos.MutableBlockPos p = c.offset(x, 0, z).mutable();
		level.getChunk(p);
		p.setY(level.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()));
		while (p.getY() > level.getMinY()) {
			BlockState b = level.getBlockState(p);
			boolean augalas = b.isAir() || b.is(BlockTags.LOGS) || b.is(BlockTags.LEAVES)
				|| b.getFluidState().isEmpty() && !b.isSolidRender();
			if (!augalas && !b.is(Blocks.RED_MUSHROOM_BLOCK) && !b.is(Blocks.BROWN_MUSHROOM_BLOCK) && !b.is(Blocks.MUSHROOM_STEM)) break;
			p.move(Direction.DOWN);
		}
		return p.getY() - c.getY();
	}

	private void takai() {
		for (int z = 1; z <= SIENA; z++) for (int x = -1; x <= 1; x++) s(x, 0, z, Blocks.DIRT_PATH);
		for (int x = -6; x <= 9; x++) for (int z = -4; z <= -3; z++) s(x, 0, z, Blocks.DIRT_PATH);
		for (int z = -9; z <= 0; z++) for (int x = -1; x <= 1; x++) s(x, 0, z, Blocks.DIRT_PATH);
		for (int x = -6; x <= 6; x++) for (int z = 5; z <= 6; z++) s(x, 0, z, Blocks.DIRT_PATH);
		for (int x = -6; x <= 6; x++) for (int z = 11; z <= 12; z++) s(x, 0, z, Blocks.DIRT_PATH);
		for (int x = -11; x <= -9; x++) for (int z = -6; z <= -3; z++) s(x, 0, z, Blocks.DIRT_PATH);
		for (int z = -6; z <= -5; z++) s(9, 0, z, Blocks.DIRT_PATH);
	}

	// ---- pastatai ----

	private void siena() {
		for (int i = -SIENA; i <= SIENA; i++) {
			int h = Math.floorMod(i, 2) == 0 ? 4 : 3;
			for (int y = 1; y <= h; y++) {
				s(i, y, -SIENA, Blocks.SPRUCE_LOG);
				s(-SIENA, y, i, Blocks.SPRUCE_LOG);
				s(SIENA, y, i, Blocks.SPRUCE_LOG);
				if (Math.abs(i) > 1) s(i, y, SIENA, Blocks.SPRUCE_LOG);
			}
		}
		// vartai pietuose
		for (int x : new int[] {-2, 2}) for (int y = 1; y <= 5; y++) s(x, y, SIENA, Blocks.STRIPPED_SPRUCE_LOG);
		for (int x = -2; x <= 2; x++) {
			s(x, 5, SIENA, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		}
		for (int x = -1; x <= 1; x++) s(x, 1, SIENA, Blocks.SPRUCE_FENCE_GATE);
		s(0, 4, SIENA, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
	}

	private void sulinys() {
		for (int x = 3; x <= 5; x++) for (int z = -1; z <= 1; z++) {
			boolean vidurys = x == 4 && z == 0;
			s(x, 1, z, vidurys ? Blocks.AIR : Blocks.COBBLESTONE_WALL);
			s(x, 0, z, vidurys ? Blocks.WATER : Blocks.COBBLESTONE);
			s(x, -1, z, Blocks.COBBLESTONE);
			s(x, 4, z, Blocks.SPRUCE_SLAB);
		}
		for (int x : new int[] {3, 5}) for (int z : new int[] {-1, 1}) for (int y = 2; y <= 3; y++) s(x, y, z, Blocks.SPRUCE_FENCE);
	}

	private void namas(int x0, int z0, int x1, int z1, int h, Block kampai, Block sienos, BlockPos durys, Direction duruKryptis) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				boolean kx = x == x0 || x == x1;
				boolean kz = z == z0 || z == z1;
				s(x, 0, z, kx || kz ? Blocks.COBBLESTONE : Blocks.SPRUCE_PLANKS);
				if (!kx && !kz) continue;
				boolean langas = !(kx && kz) && (kz ? (x - x0) % 3 == 2 : (z - z0) % 3 == 2);
				for (int y = 1; y <= h; y++) s(x, y, z, kx && kz ? kampai : langas && y == 2 ? Blocks.GLASS_PANE : sienos);
			}
		}
		// dvislaitis stogas, kraigas pagal x asi
		int a = z0 - 1;
		int b = z1 + 1;
		int y = h;
		while (a < b) {
			for (int x = x0 - 1; x <= x1 + 1; x++) {
				s(x, y, a, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
				s(x, y, b, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
			}
			if (y > h) {
				for (int z = a + 1; z < b; z++) {
					s(x0, y, z, sienos);
					s(x1, y, z, sienos);
				}
			}
			a++;
			b--;
			y++;
		}
		if (a == b) for (int x = x0 - 1; x <= x1 + 1; x++) s(x, y, a, Blocks.DARK_OAK_SLAB);
		durys(durys, duruKryptis);
		s((x0 + x1) / 2, h, (z0 + z1) / 2, Blocks.LANTERN.defaultBlockState());
		s((x0 + x1) / 2, h - 1, (z0 + z1) / 2, Blocks.AIR);
		// zibintas kabo ant sijos
		for (int x = x0 + 1; x < x1; x++) {
			s(x, h + 1, (z0 + z1) / 2, kampai.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		}
		s((x0 + x1) / 2, h, (z0 + z1) / 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
	}

	private void menesBaldai() {
		for (int z = -12; z <= -8; z++) s(9, 1, z, Blocks.CARPET.red());
		s(9, 1, -13, Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		s(8, 1, -13, Blocks.BANNER.red());
		s(10, 1, -13, Blocks.BANNER.red());
		for (int x : new int[] {6, 12}) {
			for (int z = -11; z <= -9; z++) {
				s(x, 1, z, Blocks.OAK_FENCE);
				s(x, 2, z, Blocks.OAK_PRESSURE_PLATE);
			}
		}
	}

	private void namuBaldai() {
		lova(-12, 10, Direction.NORTH);
		lova(-10, 10, Direction.NORTH);
		s(-12, 1, 13, Blocks.CRAFTING_TABLE);
		s(-11, 1, 13, Blocks.FURNACE);
		s(-10, 1, 13, Blocks.CHEST);
		s(12, 1, 11, Blocks.CRAFTING_TABLE);
		s(12, 1, 12, Blocks.BARREL);
		s(12, 1, 13, Blocks.CHEST);
		s(10, 1, 13, Blocks.FURNACE);
	}

	/** Lovos galva ties (x, z), kojos - i priesinga puse. */
	private void lova(int x, int z, Direction galva) {
		BlockState b = Blocks.BED.red().defaultBlockState().setValue(BedBlock.FACING, galva);
		s(x, 1, z, b.setValue(BedBlock.PART, BedPart.HEAD));
		s(x - galva.getStepX(), 1, z - galva.getStepZ(), b.setValue(BedBlock.PART, BedPart.FOOT));
	}

	/** Apvalus bokstas: apacia akmenine, virsus plytinis - kaip primena Gedimino bokstas. */
	private void bokstas(int cx, int cz) {
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				int d2 = x * x + z * z;
				if (d2 > 20) continue;
				boolean ziedas = d2 > 10;
				s(cx + x, 0, cz + z, Blocks.COBBLESTONE);
				for (int y = 1; y <= 11; y++) {
					if (ziedas) {
						boolean langas = (x == 0 || z == 0) && (y == 4 || y == 9);
						s(cx + x, y, cz + z, langas ? Blocks.AIR : y <= 5 ? Blocks.STONE_BRICKS : Blocks.BRICKS);
					} else if (y == 6 || y == 11) {
						s(cx + x, y, cz + z, Blocks.SPRUCE_PLANKS);
					}
				}
				if (ziedas) {
					s(cx + x, 12, cz + z, Blocks.BRICKS);
					if (Math.floorMod(x + z, 2) == 0) s(cx + x, 13, cz + z, Blocks.BRICKS);
				}
			}
		}
		for (int y = 1; y <= 11; y++) {
			if (y == 4 || y == 9) s(cx, y, cz - 4, y <= 5 ? Blocks.STONE_BRICKS : Blocks.BRICKS);
			s(cx, y, cz - 3, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
		}
		durys(new BlockPos(cx, 1, cz + 4), Direction.NORTH);
		for (int y = 1; y <= 4; y++) s(cx, 11 + y, cz, Blocks.SPRUCE_FENCE);
		s(cx, 16, cz, Blocks.BANNER.red());
		s(cx + 2, 1, cz, Blocks.LANTERN);
		s(cx + 2, 7, cz, Blocks.LANTERN);
		s(cx + 2, 12, cz, Blocks.LANTERN);
	}

	/** Jogailos palapine siaureje. */
	private void palapine() {
		for (int z = -15; z <= -12; z++) {
			for (int i = 0; i <= 3; i++) {
				Block audinys = i % 2 == 0 ? Blocks.WOOL.white() : Blocks.WOOL.red();
				s(-3 + i, 1 + i, z, audinys);
				s(3 - i, 1 + i, z, audinys);
			}
		}
		for (int x = -2; x <= 2; x++) for (int y = 1; y <= 3 - Math.abs(x); y++) s(x, y, -15, Blocks.WOOL.white());
		s(0, 1, -14, Blocks.CARTOGRAPHY_TABLE);
		s(1, 1, -14, Blocks.LANTERN);
		s(-3, 1, -11, Blocks.BANNER.red());
		s(3, 1, -11, Blocks.BANNER.white());
	}

	private void turgus() {
		for (int x = 7; x <= 11; x++) {
			for (int z = 3; z <= 7; z++) {
				s(x, 0, z, Blocks.SPRUCE_PLANKS);
				s(x, 4, z, (x + z) % 2 == 0 ? Blocks.WOOL.white() : Blocks.WOOL.yellow());
			}
		}
		for (int x : new int[] {7, 11}) for (int z : new int[] {3, 7}) for (int y = 1; y <= 3; y++) s(x, y, z, Blocks.OAK_FENCE);
		for (int z : new int[] {4, 6}) s(7, 1, z, Blocks.BARREL);
		s(11, 1, 4, Blocks.HAY_BLOCK);
		s(11, 1, 5, Blocks.BARREL);
		s(11, 1, 6, Blocks.COMPOSTER);
		s(11, 2, 5, Blocks.LANTERN);
	}

	private void tvenkinys() {
		for (int x = -13; x <= -9; x++) {
			for (int z = 1; z <= 5; z++) {
				boolean kampas = Math.abs(x + 11) == 2 && Math.abs(z - 3) == 2;
				if (kampas) continue;
				s(x, -1, z, Blocks.CLAY);
				s(x, 0, z, Blocks.WATER);
			}
		}
		s(-11, 0, 3, Blocks.STONE_BRICKS);
		s(-11, 1, 3, Blocks.STONE_BRICKS);
		s(-11, 2, 3, Blocks.BRICK_WALL);
		s(-11, 3, 3, Blocks.LANTERN);
		s(-10, 1, 2, Blocks.LILY_PAD);
		s(-12, 1, 4, Blocks.LILY_PAD);
	}

	private void sviesa() {
		int[][] stulpai = {{-3, 8}, {3, 8}, {-3, 14}, {3, 14}, {-4, -6}, {4, -5}, {-15, 0}, {15, 0}, {-15, 7}, {15, 8},
			{-15, -15}, {15, -15}, {-15, 15}, {15, 15}, {-5, -15}, {-4, 2}};
		for (int[] p : stulpai) {
			s(p[0], 1, p[1], Blocks.SPRUCE_FENCE);
			s(p[0], 2, p[1], Blocks.SPRUCE_FENCE);
			s(p[0], 3, p[1], Blocks.LANTERN);
		}
		s(0, 1, 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		s(0, 0, 1, Blocks.COBBLESTONE);
	}

	private void uzrasai() {
		for (Veikejas v : Veikejas.visi()) uzrasas(v.lentele.x(), v.lentele.z(), v.lentele.posukis(), v.lentele.eilutes().toArray(String[]::new));
		// Posukis 0 - tekstas i pietus. Eiluteje telpa apie 14 raidziu
		uzrasas(2, 9, 0, "Sveiki atvykę!", "Spausk veikėją", "dešiniu klavišu", "Pagalba: /ldk");
		uzrasas(-2, 15, 0, "Dėmesio!", "Žaidimo grybai", "nėra vadovas", "tikram miškui");
	}

	private void uzrasas(int x, int z, int posukis, String... eilutes) {
		s(x, 1, z, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, posukis));
		if (level.getBlockEntity(c.offset(x, 1, z)) instanceof SignBlockEntity sign) {
			for (SignTextSlot puse : SignTextSlot.values()) {
				sign.updateText(t -> {
					var m = t.asMutable();
					for (int i = 0; i < eilutes.length; i++) {
						m.setLine(i, i == 0 ? Tekstas.t(eilutes[i], ChatFormatting.BOLD) : Tekstas.t(eilutes[i]));
					}
					return m.asImmutable();
				}, puse);
			}
			sign.setWaxed(true);
		}
	}
}
