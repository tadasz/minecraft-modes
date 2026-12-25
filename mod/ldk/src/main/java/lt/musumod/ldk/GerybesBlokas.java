package lt.musumod.ldk;

import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Miske auganti gerybe: nuimama desiniu klavisu arba nulauziant. */
public class GerybesBlokas extends VegetationBlock implements PolymerTexturedBlock {
	private static final VoxelShape FORMA = Block.column(12.0, 0.0, 12.0);
	public final Gerybe gerybe;
	private final BlockState klientui;

	public GerybesBlokas(Gerybe gerybe, BlockState klientui, Properties properties) {
		super(properties);
		this.gerybe = gerybe;
		this.klientui = klientui;
	}

	@Override
	public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
		return klientui;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return FORMA;
	}

	public ItemStack derlius(RandomSource random) {
		return new ItemStack(gerybe.daiktas(), random.nextIntBetweenInclusive(gerybe.minDerlius, gerybe.maxDerlius));
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
		return List.of(derlius(params.getLevel().getRandom()));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer zmogus && zmogus.mayBuild()) {
			serverLevel.removeBlock(pos, false);
			serverLevel.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 1.0F);
			ItemStack rasta = derlius(serverLevel.getRandom());
			int kiek = rasta.getCount();
			zmogus.getInventory().placeItemBackInInventory(rasta, Prediction.SERVER_ONLY);
			Rinkinys.surinkta(zmogus, gerybe, kiek);
		}
		return InteractionResult.SUCCESS;
	}
}
