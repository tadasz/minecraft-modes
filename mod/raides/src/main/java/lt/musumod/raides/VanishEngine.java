package lt.musumod.raides;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.SavedTick;

/**
 * Chunko dingimas ir tikslus atkūrimas.
 *
 * <p>Tvarka diske: kopija įrašoma PRIEŠ šalinant blokus ir ištrinama tik tada, kai atkurtas chunkas jau
 * įrašytas į pasaulį. Todėl nulūžus bet kuriuo momentu skylė pasaulyje nelieka.
 */
public final class VanishEngine {
	/** Be kaimynų atnaujinimų, onPlace, grobio ir talpyklų išbarstymo. */
	private static final int SILENT = Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
	private static final int TICKET_RADIUS = 2;
	private static final TicketType TICKET = new TicketType(0L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private final MinecraftServer server;
	private final Path folder;
	private final Map<ResourceKey<Level>, Long2ObjectOpenHashMap<ChunkSnapshot>> active = new HashMap<>();
	final HarvestedBlocks harvested = new HarvestedBlocks();
	private long lastFileId;

	public VanishEngine(MinecraftServer server, Path folder) {
		this.server = server;
		this.folder = folder;
	}

	public record Target(ServerLevel level, ChunkPos pos) {
	}

	public record Stats(int chunks, int blocks, double millis, double fileMillis) {
	}

	public boolean isVanished(Level level, long chunk) {
		if (this.active.isEmpty()) {
			return false;
		}

		Long2ObjectOpenHashMap<ChunkSnapshot> inDimension = this.active.get(level.dimension());
		return inDimension != null && inDimension.containsKey(chunk);
	}

	public boolean isVanished(Level level, BlockPos pos) {
		return !this.active.isEmpty() && this.isVanished(level, ChunkPos.pack(pos));
	}

	public boolean hasVanished() {
		return !this.active.isEmpty();
	}

	public boolean isHarvested(Level level, BlockPos pos, BlockState state) {
		return this.harvested.isMarked(level.dimension(), pos, state.getBlock());
	}

	// ---------------------------------------------------------------- dingimas

	/** Jau dingę chunkai praleidžiami: antra kopija užfiksuotų skylę. */
	public Stats vanish(Collection<Target> targets, char letter) throws IOException {
		long start = System.nanoTime();
		List<Target> fresh = targets.stream().distinct().filter(t -> !this.isVanished(t.level(), t.pos().pack())).toList();
		List<ChunkSnapshot> snapshots = new ArrayList<>();
		for (Target target : fresh) {
			ServerLevel level = target.level();
			level.getChunkSource().addTicketWithRadius(TICKET, target.pos(), TICKET_RADIUS);
			LevelChunk chunk = level.getChunk(target.pos().x(), target.pos().z());
			Map<BlockPos, BlockState> flow = new HashMap<>();
			forEachBorderNeighbour(level, target.pos(), (inside, outside) -> {
				BlockState state = level.getBlockState(outside);
				if (state.getBlock() instanceof LiquidBlock && !state.getFluidState().isSource()) {
					flow.put(outside.immutable(), state);
				}
			});
			snapshots.add(ChunkSnapshot.capture(level, chunk, letter, flow));
		}

		long fileStart = System.nanoTime();
		try {
			for (int i = 0; i < snapshots.size(); i++) {
				this.writeFile(fresh.get(i).level(), snapshots.get(i));
			}
		} catch (IOException e) {
			for (int i = 0; i < snapshots.size(); i++) {
				if (snapshots.get(i).file != null) {
					Files.deleteIfExists(snapshots.get(i).file);
				}

				fresh.get(i).level().getChunkSource().removeTicketWithRadius(TICKET, fresh.get(i).pos(), TICKET_RADIUS);
			}

			throw e;
		}

		double fileMillis = millisSince(fileStart);
		for (ChunkSnapshot snapshot : snapshots) {
			this.active.computeIfAbsent(snapshot.dimension, d -> new Long2ObjectOpenHashMap<>()).put(snapshot.pos.pack(), snapshot);
		}

		int removed = 0;
		for (Target target : fresh) {
			removed += this.removeBlocks(target.level(), target.pos(), letter);
		}

		for (Target target : fresh) {
			this.startFluids(target.level(), target.pos());
			this.resend(target.level(), target.pos());
		}

		return new Stats(fresh.size(), removed, millisSince(start), fileMillis);
	}

	private int removeBlocks(ServerLevel level, ChunkPos chunkPos, char letter) {
		LevelChunk chunk = level.getChunk(chunkPos.x(), chunkPos.z());
		ChunkSnapshot snapshot = this.active.get(level.dimension()).get(chunkPos.pack());
		BulkEdit edit = new BulkEdit(level, chunk);
		Map<Block, Boolean> stays = new IdentityHashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int removed = 0;
		LevelChunkSection[] sections = chunk.getSections();
		for (int i = sections.length - 1; i >= 0; i--) {
			if (sections[i].hasOnlyAir()) {
				continue;
			}

			int minY = chunk.getSectionYFromSectionIndex(i) << 4;
			for (int y = 15; y >= 0; y--) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						BlockState state = sections[i].getBlockState(x, y, z);
						if (state.isAir() || stays.computeIfAbsent(state.getBlock(), b -> LetterRule.matches(b, letter))) {
							continue;
						}

						pos.set(chunkPos.getMinBlockX() + x, minY + y, chunkPos.getMinBlockZ() + z);
						if (state.hasBlockEntity() && snapshot.containers.contains(pos.asLong())) {
							continue;
						}

						edit.set(i, pos, AIR);
						removed++;
					}
				}
			}
		}

		edit.finish();
		return removed;
	}

	/** Kaimynų atnaujinimų nebuvo, todėl skysčius prie naujų tuštumų reikia pažadinti pačiam. */
	private void startFluids(ServerLevel level, ChunkPos chunkPos) {
		LevelChunk chunk = level.getChunk(chunkPos.x(), chunkPos.z());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
		LevelChunkSection[] sections = chunk.getSections();
		for (int i = 0; i < sections.length; i++) {
			if (!sections[i].hasFluid()) {
				continue;
			}

			int minY = chunk.getSectionYFromSectionIndex(i) << 4;
			// Vienas skaičius vietoj trijų ciklų: 4 bitai x, 4 bitai z, 4 bitai y (16 x 16 x 16 = 4096).
			for (int index = 0; index < 4096; index++) {
				FluidState fluid = sections[i].getFluidState(index & 15, index >> 8, index >> 4 & 15);
				if (fluid.isEmpty()) {
					continue;
				}

				pos.set(chunkPos.getMinBlockX() + (index & 15), minY + (index >> 8), chunkPos.getMinBlockZ() + (index >> 4 & 15));
				for (Direction direction : Direction.values()) {
					if (direction != Direction.UP && level.getBlockState(next.setWithOffset(pos, direction)).isAir()) {
						level.scheduleTick(pos.immutable(), fluid.getType(), fluid.getType().getTickDelay(level));
						break;
					}
				}
			}
		}

		forEachBorderNeighbour(level, chunkPos, (inside, outside) -> {
			FluidState fluid = level.getFluidState(outside);
			if (!fluid.isEmpty() && level.getBlockState(inside).isAir()) {
				level.scheduleTick(outside.immutable(), fluid.getType(), fluid.getType().getTickDelay(level));
			}
		});
	}

	// ---------------------------------------------------------------- atkūrimas

	public Stats restoreAll(boolean wait) {
		long start = System.nanoTime();
		List<ChunkSnapshot> snapshots = this.active.values().stream().flatMap(m -> m.values().stream()).toList();
		return this.restore(snapshots, start, wait);
	}

	public Stats restore(Collection<Target> targets) {
		long start = System.nanoTime();
		List<ChunkSnapshot> snapshots = targets.stream()
			.filter(t -> this.isVanished(t.level(), t.pos().pack()))
			.map(t -> this.active.get(t.level().dimension()).get(t.pos().pack()))
			.toList();
		return this.restore(snapshots, start, false);
	}

	private Stats restore(List<ChunkSnapshot> snapshots, long start, boolean wait) {
		int changed = 0;
		for (ChunkSnapshot snapshot : snapshots) {
			changed += this.restoreBlocks(this.server.getLevel(snapshot.dimension), snapshot);
		}

		for (ChunkSnapshot snapshot : snapshots) {
			Long2ObjectOpenHashMap<ChunkSnapshot> inDimension = this.active.get(snapshot.dimension);
			if (inDimension != null) {
				inDimension.remove(snapshot.pos.pack());
				if (inDimension.isEmpty()) {
					this.active.remove(snapshot.dimension);
				}
			}
		}

		for (ChunkSnapshot snapshot : snapshots) {
			ServerLevel level = this.server.getLevel(snapshot.dimension);
			this.restoreBorderFlow(level, snapshot);
			this.resend(level, snapshot.pos);
		}

		long fileStart = System.nanoTime();
		// Žymos turi atsirasti diske anksčiau, nei dings kopija.
		RaidesMod.saveState(this.server);
		List<CompletableFuture<Void>> writes = new ArrayList<>();
		for (ChunkSnapshot snapshot : snapshots) {
			writes.add(this.saveChunkThenDeleteFile(snapshot, wait));
			this.server.getLevel(snapshot.dimension).getChunkSource().removeTicketWithRadius(TICKET, snapshot.pos, TICKET_RADIUS);
		}

		if (wait) {
			writes.forEach(CompletableFuture::join);
		}

		return new Stats(snapshots.size(), changed, millisSince(start), millisSince(fileStart));
	}

	/**
	 * Eina per visas chunko vietas ir taiso tik tas, kurios skiriasi nuo kopijos. Taip dingsta ir tai, ko
	 * anksčiau nebuvo: subėgęs vanduo, žaidėjų pastatyti blokai.
	 */
	private int restoreBlocks(ServerLevel level, ChunkSnapshot snapshot) {
		ChunkPos chunkPos = snapshot.pos;
		LevelChunk chunk = level.getChunk(chunkPos.x(), chunkPos.z());
		LevelChunkSection[] sections = chunk.getSections();
		BulkEdit edit = new BulkEdit(level, chunk);
		Set<BlockPos> rebuilt = new HashSet<>();
		List<ItemStack> spilled = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int changed = 0;
		for (int i = 0; i < sections.length; i++) {
			int minY = chunk.getSectionYFromSectionIndex(i) << 4;
			boolean emptyBefore = !snapshot.sections.get(i).maybeHas(s -> !s.isAir());
			if (emptyBefore && sections[i].hasOnlyAir()) {
				continue;
			}

			for (int y = 0; y < 16; y++) {
				for (int z = 0; z < 16; z++) {
					for (int x = 0; x < 16; x++) {
						BlockState wanted = snapshot.stateAt(i, x, y, z);
						BlockState current = sections[i].getBlockState(x, y, z);
						if (wanted == current) {
							continue;
						}

						pos.set(chunkPos.getMinBlockX() + x, minY + y, chunkPos.getMinBlockZ() + z);
						boolean sameBlock = current.is(wanted.getBlock());
						if (!sameBlock) {
							if (current.hasBlockEntity() && chunk.getBlockEntity(pos) instanceof Container container) {
								takeAll(container, spilled);
							}

							// Blokas turėjo likti, bet jo nebėra: kažkas jį iškasė ir grobį jau gavo.
							boolean stayed = LetterRule.matches(wanted.getBlock(), snapshot.letter) || snapshot.containers.contains(pos.asLong());
							if (stayed && !wanted.isAir() && !(wanted.getBlock() instanceof LiquidBlock)) {
								this.harvested.mark(snapshot.dimension, pos, wanted.getBlock());
							}

							rebuilt.add(pos.immutable());
						}

						edit.set(i, pos, wanted);
						if (PoiTypes.hasPoi(wanted) || PoiTypes.hasPoi(current)) {
							syncPoi(level.getPoiManager(), pos.immutable(), wanted);
						}

						changed++;
					}
				}
			}
		}

		edit.finish();
		this.fixPairsAcrossBorder(level, chunk);
		snapshot.blockEntities.forEach((blockPos, tag) -> {
			// Nepaliestas gyvas blokas (pvz., likęs ženklas) turi naujesnius duomenis nei kopija.
			if (!rebuilt.contains(blockPos) && chunk.getBlockEntity(blockPos) != null) {
				return;
			}

			BlockEntity blockEntity = BlockEntity.loadStatic(blockPos, chunk.getBlockState(blockPos), tag, level.registryAccess());
			if (blockEntity != null) {
				chunk.removeBlockEntity(blockPos);
				chunk.addAndRegisterBlockEntity(blockEntity);
			}
		});
		restoreTicks((LevelChunkTicks<Block>)chunk.getBlockTicks(), snapshot.ticks.blocks(), level);
		restoreTicks((LevelChunkTicks<net.minecraft.world.level.material.Fluid>)chunk.getFluidTicks(), snapshot.ticks.fluids(), level);
		chunk.markUnsaved();
		if (!spilled.isEmpty()) {
			int x = chunkPos.getMiddleBlockX();
			int z = chunkPos.getMiddleBlockZ();
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			spilled.forEach(stack -> level.addFreshEntity(new ItemEntity(level, x + 0.5, y + 0.5, z + 0.5, stack)));
		}

		return changed;
	}

	private static void takeAll(Container container, List<ItemStack> into) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.removeItemNoUpdate(slot);
			if (!stack.isEmpty()) {
				into.add(stack);
			}
		}
	}

	private static void syncPoi(PoiManager poi, BlockPos pos, BlockState state) {
		Optional<Holder<PoiType>> wanted = PoiTypes.forState(state);
		Optional<Holder<PoiType>> current = poi.getType(pos);
		if (!wanted.equals(current)) {
			if (current.isPresent()) {
				poi.remove(pos);
			}

			wanted.ifPresent(type -> poi.add(pos, type));
		}
	}

	/** Jei kita lovos ar dvigubos skrynios pusė stovi gretimame chunke ir per tą laiką buvo nugriauta, mūsų pusė prisitaiko. */
	private void fixPairsAcrossBorder(ServerLevel level, LevelChunk chunk) {
		forEachBorderNeighbour(level, chunk.getPos(), (inside, outside) -> {
			BlockState state = chunk.getBlockState(inside);
			if ((state.getBlock() instanceof BedBlock || state.getBlock() instanceof ChestBlock) && !this.isVanished(level, outside)) {
				Direction direction = Direction.getNearest(outside.getX() - inside.getX(), 0, outside.getZ() - inside.getZ(), Direction.NORTH);
				BlockState fixed = state.updateShape(level, level, inside, direction, outside, level.getBlockState(outside), level.getRandom());
				if (fixed != state) {
					chunk.setBlockState(inside, fixed, SILENT);
				}
			}
		});
	}

	private static <T> void restoreTicks(LevelChunkTicks<T> ticks, List<SavedTick<T>> saved, ServerLevel level) {
		ticks.removeIf(tick -> true);
		for (SavedTick<T> tick : saved) {
			ticks.schedule(tick.unpack(level.getGameTime(), level.nextSubTickCount()));
		}
	}

	private void restoreBorderFlow(ServerLevel level, ChunkSnapshot snapshot) {
		snapshot.borderFlow.forEach((pos, state) -> {
			BlockState current = level.getBlockState(pos);
			if (current != state && (current.isAir() || current.is(state.getBlock())) && !this.isVanished(level, pos)) {
				// Tyliai, kad atkurto chunko augalai ir pan. negautų atnaujinimų; toliau skystis pateka pats.
				level.setBlock(pos, state, Block.UPDATE_CLIENTS | SILENT);
				level.scheduleTick(pos, state.getFluidState().getType(), state.getFluidState().getType().getTickDelay(level));
			}
		});
	}

	// ---------------------------------------------------------------- klientai

	/** Visas chunkas vienu paketu, o šviesa – kai ją perskaičiuoja atskira gija. */
	private void resend(ServerLevel level, ChunkPos chunkPos) {
		LevelChunk chunk = level.getChunk(chunkPos.x(), chunkPos.z());
		ThreadedLevelLightEngine light = level.getChunkSource().getLightEngine();
		List<ServerPlayer> viewers = level.getChunkSource().chunkMap.getPlayers(chunkPos, false);
		if (!viewers.isEmpty()) {
			ClientboundLevelChunkWithLightPacket packet = new ClientboundLevelChunkWithLightPacket(chunk, light, null, null);
			viewers.forEach(player -> player.connection.send(packet));
		}

		light.waitForPendingTasks(chunkPos.x(), chunkPos.z()).thenRunAsync(() -> {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					ChunkPos near = new ChunkPos(chunkPos.x() + dx, chunkPos.z() + dz);
					List<ServerPlayer> nearViewers = level.getChunkSource().chunkMap.getPlayers(near, false);
					if (!nearViewers.isEmpty() && level.getChunkSource().getChunkNow(near.x(), near.z()) != null) {
						ClientboundLightUpdatePacket packet = new ClientboundLightUpdatePacket(near, light, null, null);
						nearViewers.forEach(player -> player.connection.send(packet));
					}
				}
			}
		}, this.server);
	}

	// ---------------------------------------------------------------- diskas

	private void writeFile(ServerLevel level, ChunkSnapshot snapshot) throws IOException {
		Files.createDirectories(this.folder);
		// Vardas didėja: jei liktų dvi to paties chunko kopijos, galioja vėliausia.
		this.lastFileId = Math.max(this.lastFileId + 1, System.currentTimeMillis());
		Path file = this.folder.resolve("%015d.nbt".formatted(this.lastFileId));
		Path temporary = this.folder.resolve(file.getFileName() + ".tmp");
		NbtIo.writeCompressed(snapshot.save(level), temporary);
		Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
		snapshot.file = file;
	}

	private CompletableFuture<Void> saveChunkThenDeleteFile(ChunkSnapshot snapshot, boolean relight) {
		ServerLevel level = this.server.getLevel(snapshot.dimension);
		LevelChunk chunk = level.getChunk(snapshot.pos.x(), snapshot.pos.z());
		if (relight) {
			// Serveris stoja arba ką tik startavo: šviesa dar neperskaičiuota, tegul perskaičiuoja užkraunant.
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					LevelChunk near = level.getChunkSource().getChunkNow(snapshot.pos.x() + dx, snapshot.pos.z() + dz);
					if (near != null) {
						near.setLightCorrect(false);
						near.markUnsaved();
					}
				}
			}
		}

		if (!level.getChunkSource().chunkMap.save(chunk)) {
			RaidesMod.LOGGER.error("Nepavyko issaugoti atkurto chunko {}, kopija paliekama: {}", snapshot.pos, snapshot.file);
			return CompletableFuture.completedFuture(null);
		}

		// Vėliau įrašoma dar kartą, jau su nauja šviesa.
		chunk.markUnsaved();
		Path file = snapshot.file;
		return level.getChunkSource().chunkMap.synchronize(false).thenRun(() -> {
			try {
				Files.deleteIfExists(file);
			} catch (IOException e) {
				RaidesMod.LOGGER.error("Nepavyko istrinti kopijos {}", file, e);
			}
		});
	}

	/** Po nulūžimo likusios kopijos. Grąžina atkurtų chunkų skaičių. */
	public int recover() {
		if (!Files.isDirectory(this.folder)) {
			return 0;
		}

		List<Path> files;
		try (Stream<Path> stream = Files.list(this.folder)) {
			files = new ArrayList<>(stream.filter(f -> f.toString().endsWith(".nbt")).sorted().toList());
		} catch (IOException e) {
			RaidesMod.LOGGER.error("Nepavyko perskaityti {}", this.folder, e);
			return 0;
		}

		Collections.reverse(files);
		Set<Target> done = new HashSet<>();
		List<ChunkSnapshot> snapshots = new ArrayList<>();
		for (Path file : files) {
			try {
				CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
				ServerLevel level = this.server.getLevel(ChunkSnapshot.dimensionOf(tag));
				if (level == null) {
					throw new IllegalStateException("Nera dimensijos");
				}

				ChunkSnapshot snapshot = ChunkSnapshot.load(level, tag);
				snapshot.file = file;
				if (done.add(new Target(level, snapshot.pos))) {
					level.getChunkSource().addTicketWithRadius(TICKET, snapshot.pos, TICKET_RADIUS);
					for (int dx = -1; dx <= 1; dx++) {
						for (int dz = -1; dz <= 1; dz++) {
							level.getChunk(snapshot.pos.x() + dx, snapshot.pos.z() + dz);
						}
					}

					snapshots.add(snapshot);
				} else {
					Files.delete(file);
				}
			} catch (Exception e) {
				RaidesMod.LOGGER.error("Sugadinta chunko kopija {}, palieku kaip .bad", file, e);
				try {
					Files.move(file, file.resolveSibling(file.getFileName() + ".bad"), StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException ignored) {
					// Failas lieka vietoje, kitą kartą bus bandoma vėl.
				}
			}
		}

		if (!snapshots.isEmpty()) {
			Stats stats = this.restore(snapshots, System.nanoTime(), true);
			RaidesMod.LOGGER.info("Po nuluzimo atkurta: chunku {}, bloku {}", stats.chunks(), stats.blocks());
		}

		return snapshots.size();
	}

	// ---------------------------------------------------------------- bendra

	private static void forEachBorderNeighbour(ServerLevel level, ChunkPos chunk, BiConsumer<BlockPos, BlockPos> action) {
		BlockPos.MutableBlockPos inside = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos outside = new BlockPos.MutableBlockPos();
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			for (int i = 0; i < 16; i++) {
				int x = switch (direction) {
					case WEST -> chunk.getMinBlockX();
					case EAST -> chunk.getMaxBlockX();
					default -> chunk.getMinBlockX() + i;
				};
				int z = switch (direction) {
					case NORTH -> chunk.getMinBlockZ();
					case SOUTH -> chunk.getMaxBlockZ();
					default -> chunk.getMinBlockZ() + i;
				};
				for (int y = level.getMinY(); y <= level.getMaxY(); y++) {
					inside.set(x, y, z);
					action.accept(inside, outside.setWithOffset(inside, direction));
				}
			}
		}
	}

	private static double millisSince(long start) {
		return (System.nanoTime() - start) / 1_000_000.0;
	}
}
