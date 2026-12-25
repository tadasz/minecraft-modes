package lt.musumod.ldk;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Turgaus prekeive: superka gerybes ir parduoda reikmenis iprastame prekybos lange. */
public class Turgus implements Merchant {
	private record Preke(Item daiktas, int kiekis, int kaina) {
	}

	private static final List<Preke> PREKES = Irasas.sarasas("prekes.json").stream()
		.map(i -> new Preke(Uzduotis.daiktas(i), i.skaicius("kiekis", 1, 64), i.skaicius("kaina", 1, 64))).toList();

	private final ServerPlayer pirkejas;
	private final Entity prekeive;
	private MerchantOffers pasiulymai = pasiulymai();
	private boolean beGarso;

	public Turgus(ServerPlayer pirkejas, Entity prekeive) {
		this.pirkejas = pirkejas;
		this.prekeive = prekeive;
	}

	public static void atverk(ServerPlayer player, Entity prekeive) {
		Turgus turgus = new Turgus(player, prekeive);
		OptionalInt id = player.openMenu(new SimpleMenuProvider((n, inventory, p) -> new Langas(n, inventory, turgus), Tekstas.t("Turgus")));
		if (id.isPresent()) player.sendMerchantOffers(id.getAsInt(), turgus.getOffers(), 1, 0, false, false);
	}

	/**
	 * MerchantMenu perkant su Shift garsui pagroti prekiautoja pavercia Entity ir luztu, nes musu prekiautojas - ne esybe.
	 * Todel tuo metu apsimetame kliento puse ir garsa pagrojame patys.
	 */
	private static final class Langas extends MerchantMenu {
		private final Turgus turgus;

		private Langas(int id, Inventory inventory, Turgus turgus) {
			super(id, inventory, turgus);
			this.turgus = turgus;
		}

		@Override
		public ItemStack quickMoveStack(Player player, int slot) {
			turgus.beGarso = true;
			try {
				return super.quickMoveStack(player, slot);
			} finally {
				turgus.beGarso = false;
			}
		}
	}

	/** Pirma superkamos gerybes (kainos gerybes.json), po ju - parduodamos prekes (prekes.json). */
	public static MerchantOffers pasiulymai() {
		MerchantOffers p = new MerchantOffers();
		for (Gerybe g : Gerybe.visos()) {
			if (g.uzGrasi > 0) p.add(mainai(g.daiktas(), g.uzGrasi, new ItemStack(Turinys.grasis)));
		}
		for (Preke preke : PREKES) p.add(mainai(Turinys.grasis, preke.kaina, new ItemStack(preke.daiktas, preke.kiekis)));
		return p;
	}

	/** Perskaito prekes is karto paleidziant serveri, kad klaidos paaisketu iskart. */
	public static void patikrink() {
		if (PREKES.isEmpty()) LdkMod.LOGGER.warn("prekes.json tuscias");
	}

	private static MerchantOffer mainai(Item uz, int kiek, ItemStack prekes) {
		return new MerchantOffer(new ItemCost(uz, kiek), Optional.empty(), prekes, Integer.MAX_VALUE, 0, 0.0F);
	}

	@Override
	public void notifyTrade(MerchantOffer offer) {
		offer.increaseUses();
		pirkejas.level().playSound(null, prekeive.blockPosition(), getNotifyTradeSound(), SoundSource.NEUTRAL, 0.6F, 1.0F);
		if (offer.getResult().is(Turinys.grasis)) {
			Duomenys.zaidejas(pirkejas).uzdirbta += offer.getResult().getCount();
			Duomenys.pakeista(pirkejas);
		}
	}

	@Override
	public void setTradingPlayer(Player player) {
	}

	@Override
	public Player getTradingPlayer() {
		return pirkejas;
	}

	@Override
	public MerchantOffers getOffers() {
		return pasiulymai;
	}

	@Override
	public void overrideOffers(MerchantOffers offers) {
		pasiulymai = offers;
	}

	@Override
	public void notifyTradeUpdated(ItemStack stack) {
	}

	@Override
	public int getVillagerXp() {
		return 0;
	}

	@Override
	public void overrideXp(int xp) {
	}

	@Override
	public boolean showProgressBar() {
		return false;
	}

	@Override
	public SoundEvent getNotifyTradeSound() {
		return SoundEvents.VILLAGER_YES;
	}

	@Override
	public boolean isClientSide() {
		return beGarso;
	}

	@Override
	public boolean stillValid(Player player) {
		return player == pirkejas && prekeive.isAlive() && player.distanceToSqr(prekeive) < 64;
	}
}
