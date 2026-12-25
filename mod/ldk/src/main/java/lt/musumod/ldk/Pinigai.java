package lt.musumod.ldk;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Daiktu davimas ir paemimas is inventoriaus. */
public final class Pinigai {
	private Pinigai() {
	}

	public static void duok(ServerPlayer player, int grasiai) {
		if (grasiai > 0) duok(player, new ItemStack(Turinys.grasis, grasiai));
	}

	public static void duok(ServerPlayer player, ItemStack stack) {
		player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
	}

	public static int kiekTuri(ServerPlayer player, Predicate<ItemStack> tinka) {
		Inventory inv = player.getInventory();
		int n = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (tinka.test(inv.getItem(i))) n += inv.getItem(i).getCount();
		}
		return n;
	}

	/** Paima tiksliai tiek, kiek prasoma, arba nieko. */
	public static boolean paimk(ServerPlayer player, Predicate<ItemStack> tinka, int kiek) {
		if (kiekTuri(player, tinka) < kiek) return false;
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize() && kiek > 0; i++) {
			ItemStack stack = inv.getItem(i);
			if (!tinka.test(stack)) continue;
			int n = Math.min(kiek, stack.getCount());
			stack.shrink(n);
			kiek -= n;
		}
		inv.setChanged();
		return true;
	}
}
