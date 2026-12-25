package lt.musumod.ldk.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import eu.pb4.polymer.core.api.block.PolymerBlockUtils;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lt.musumod.ldk.Duomenys;
import lt.musumod.ldk.Dygimas;
import lt.musumod.ldk.Gerybe;
import lt.musumod.ldk.GerybiuFeature;
import lt.musumod.ldk.Gyvenviete;
import lt.musumod.ldk.Istorija;
import lt.musumod.ldk.LdkMod;
import lt.musumod.ldk.Nustatymai;
import lt.musumod.ldk.Pinigai;
import lt.musumod.ldk.Rinkinys;
import lt.musumod.ldk.Tekstas;
import lt.musumod.ldk.Turgus;
import lt.musumod.ldk.Turinys;
import lt.musumod.ldk.Uzduotis;
import lt.musumod.ldk.Veikejas;
import lt.musumod.ldk.Zaidejas;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

public class LdkGameTest {
	private static final Gerybe BARAVYKAS = Gerybe.pagal("baravykas");
	private static final Gerybe MELYNE = Gerybe.pagal("melyne");
	private static final Gerybe BRUKNE = Gerybe.pagal("brukne");
	private static final Gerybe VOVERAITE = Gerybe.pagal("voveraite");
	private static final BlockPos ZEME = new BlockPos(3, 1, 3);
	private static final BlockPos AUGALAS = ZEME.above();

	private static void tikrink(GameTestHelper helper, boolean salyga, String zinute) {
		helper.assertTrue(salyga, Component.literal(zinute));
	}

	private static void paspausk(TestoZaidejas p, Entity e) {
		InteractionResult r = UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, e, new EntityHitResult(e));
		if (r != InteractionResult.SUCCESS) throw new IllegalStateException("Veikejas nereaguoja: " + r);
	}

	private static int komanda(TestoZaidejas p, String komanda) throws CommandSyntaxException {
		return p.level().getServer().getCommands().getDispatcher().execute(komanda, p.createCommandSourceStack());
	}

	private static void duok(TestoZaidejas p, Gerybe g, int kiek) {
		Pinigai.duok(p, new ItemStack(g.daiktas(), kiek));
	}

	private static int turi(TestoZaidejas p, net.minecraft.world.item.Item item) {
		return Pinigai.kiekTuri(p, s -> s.is(item));
	}

	@GameTest
	public void nuimamaDesiniuKlavisu(GameTestHelper helper) {
		TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
		helper.setBlock(ZEME, Blocks.GRASS_BLOCK);
		for (Gerybe g : Gerybe.visos()) {
			helper.setBlock(AUGALAS, g.blokas());
			helper.assertBlockPresent(g.blokas(), AUGALAS);
			helper.useBlock(AUGALAS, p);
			helper.assertBlockPresent(Blocks.AIR, AUGALAS);
			int n = turi(p, g.daiktas());
			tikrink(helper, n >= g.minDerlius && n <= g.maxDerlius, g.id + ": gauta " + n);
			tikrink(helper, Duomenys.zaidejas(p).surinkta(g) == n, g.id + ": rinkinys nesutampa");
		}
		Zaidejas z = Duomenys.zaidejas(p);
		tikrink(helper, z.rusys() == Gerybe.visos().size() && z.rinkinysBaigtas, "Rinkinys turi buti baigtas");
		tikrink(helper, turi(p, Turinys.grasis) == Nustatymai.RINKINIO_PRIZAS, "Uz visa rinkini - vienas prizas");
		Rinkinys.surinkta(p, MELYNE, 1);
		tikrink(helper, turi(p, Turinys.grasis) == Nustatymai.RINKINIO_PRIZAS, "Prizas duodamas tik karta");
		p.atsijunk();
		helper.succeed();
	}

	@GameTest
	public void nulauzusIskrentaIrIrasoma(GameTestHelper helper) {
		TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
		helper.setBlock(ZEME, Blocks.PODZOL);
		helper.setBlock(AUGALAS, BARAVYKAS.blokas());
		p.gameMode.destroyBlock(helper.absolutePos(AUGALAS));
		helper.assertBlockPresent(Blocks.AIR, AUGALAS);
		tikrink(helper, helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(AUGALAS)).inflate(2),
			e -> e.getItem().is(BARAVYKAS.daiktas())).size() == 1, "Turi iskristi baravykas");
		tikrink(helper, Duomenys.zaidejas(p).surinkta(BARAVYKAS) == 1, "Baravykas turi buti rinkinyje");
		p.atsijunk();
		helper.succeed();
	}

	@GameTest
	public void nuodingosNuodija(GameTestHelper helper) {
		for (Gerybe g : Gerybe.visos()) {
			TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
			ItemStack stack = new ItemStack(g.daiktas(), 2);
			ItemStack liko = stack.finishUsingItem(p.level(), p);
			tikrink(helper, liko.getCount() == 1, g.id + ": turi buti suvalgytas vienas");
			tikrink(helper, p.hasEffect(MobEffects.POISON) == g.nuodinga(), g.id + ": netinkamas nuodingumas");
			if (g.nuodinga()) {
				tikrink(helper, p.getEffect(MobEffects.POISON).getAmplifier() == g.nuodingumas - 1, g.id + ": nuodu stiprumas");
			}
			p.atsijunk();
		}
		helper.succeed();
	}

	@GameTest
	public void turgusSuperka(GameTestHelper helper) {
		TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
		Veikejas prekeive = Veikejas.visi().stream().filter(v -> v.prekiauja).findFirst().orElseThrow();
		Entity ona = prekeive.pastatyk(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 3)));
		var pasiulymai = Turgus.pasiulymai();
		for (var o : pasiulymai) {
			for (Gerybe g : Gerybe.visos()) {
				if (g.uzGrasi == 0) tikrink(helper, !o.getCostA().is(g.daiktas()), g.id + ": neturi buti superkama");
			}
		}
		// Parduodame dvi pirmos superkamos gerybes porcijas ir paliekame viena vieneta
		int uz = pasiulymai.get(0).getCostA().getCount();
		var preke = pasiulymai.get(0).getCostA().getItem();
		Pinigai.duok(p, new ItemStack(preke, 2 * uz + 1));
		prekiauk(helper, p, ona, 0);
		tikrink(helper, turi(p, Turinys.grasis) == 2, "Uz dvi porcijas - 2 grasiai, yra " + turi(p, Turinys.grasis));
		tikrink(helper, turi(p, preke) == 1, "Turi likti 1 vienetas");
		tikrink(helper, Duomenys.zaidejas(p).uzdirbta == 2, "Turi buti uzskaityta 2 grasiai");
		// Pirkimas uz grasius neuzskaitomas kaip uzdarbis
		int nr = 0;
		while (!pasiulymai.get(nr).getCostA().is(Turinys.grasis)) nr++;
		ItemStack perku = pasiulymai.get(nr).getResult();
		p.getInventory().clearContent();
		Pinigai.duok(p, pasiulymai.get(nr).getCostA().getCount());
		prekiauk(helper, p, ona, nr);
		tikrink(helper, turi(p, perku.getItem()) == perku.getCount() && turi(p, Turinys.grasis) == 0, "Pirkinys ir kaina");
		tikrink(helper, Duomenys.zaidejas(p).uzdirbta == 2, "Pirkimas nera uzdarbis");
		ona.discard();
		p.atsijunk();
		helper.succeed();
	}

	/** Atidaro langa, pasirenka pasiulyma ir perka su Shift, kol uztenka prekiu. */
	private static void prekiauk(GameTestHelper helper, TestoZaidejas p, Entity ona, int nr) {
		paspausk(p, ona);
		tikrink(helper, p.containerMenu instanceof MerchantMenu, "Turi atsiverti prekybos langas");
		MerchantMenu langas = (MerchantMenu) p.containerMenu;
		langas.setSelectionHint(nr);
		langas.tryMoveItems(nr);
		langas.clicked(2, 0, ContainerInput.QUICK_MOVE, p);
		p.closeContainer();
	}

	/** Pereina visas uzduotys.json uzduotis tokia eile, kaip zaidejas. */
	@GameTest
	public void visaIstorijosGrandine(GameTestHelper helper) throws CommandSyntaxException {
		TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
		Zaidejas z = Duomenys.zaidejas(p);
		tikrink(helper, komanda(p, "ldk priimti") == 0, "Be veikejo salia uzduoties priimti negalima");
		boolean klysta = true;
		for (Uzduotis u : Uzduotis.visos()) {
			p.getInventory().clearContent();
			Entity v = u.veikejas.pastatyk(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 3)));
			tikrink(helper, Uzduotis.dabartine(z) == u, u + ": turi buti jos eile");
			for (Veikejas kitas : Veikejas.visi()) {
				if (kitas != u.veikejas && !kitas.prekiauja) Istorija.kalbek(p, kitas, v);
			}
			tikrink(helper, Uzduotis.dabartine(z) == u && z.busena(u) == Zaidejas.NEPRADETA, u + ": eiles praleisti negalima");
			paspausk(p, v);
			dialogasKoduojamas(helper, p);
			tikrink(helper, komanda(p, "ldk atsakyti " + u.teisingas) == 0, u + ": atsakyti dar negalima");
			tikrink(helper, komanda(p, "ldk priimti") == 1 && z.busena(u) == Zaidejas.VYKDOMA, u + ": turi buti priimta");
			if (u.tipas == Uzduotis.Tipas.ATNESK) {
				paspausk(p, v);
				dialogasKoduojamas(helper, p);
				tikrink(helper, z.busena(u) == Zaidejas.VYKDOMA, u + ": neivykdzius klausimo nera");
			}
			switch (u.tipas) {
				case ATNESK -> duok(p, u.kas.getFirst(), u.kiek + 1);
				case UZDIRBK -> z.uzdirbta = u.kiek;
				case RASK_RUSIU -> {
					for (int i = 0; i < u.kiek; i++) Rinkinys.surinkta(p, Gerybe.visos().get(i), 1);
				}
			}
			p.dialogas = null;
			paspausk(p, v);
			dialogasKoduojamas(helper, p);
			tikrink(helper, z.busena(u) == Zaidejas.KLAUSIMAS, u + ": ivykdzius turi buti klausimas");
			if (u.tipas == Uzduotis.Tipas.ATNESK) tikrink(helper, turi(p, u.kas.getFirst().daiktas()) == 1, u + ": paimama tik tiek, kiek prasoma");
			tikrink(helper, komanda(p, "ldk pasakojimas") == 1 && komanda(p, "ldk klausimas") == 1, "Pasakojima galima pakartoti");
			p.getInventory().clearContent();
			if (klysta) {
				tikrink(helper, komanda(p, "ldk atsakyti " + (u.teisingas % u.atsakymai.size() + 1)) == 0, "Neteisingas atsakymas");
				tikrink(helper, z.busena(u) == Zaidejas.KLAUSIMAS && z.klaidos == 1, "Po klaidos galima bandyti dar karta");
				tikrink(helper, p.getInventory().isEmpty(), "Uz klaida atlygio nera");
			}
			tikrink(helper, komanda(p, "ldk atsakyti " + u.teisingas) == 1, u + ": teisingas atsakymas");
			int laukta = u.grasiai + (klysta ? 0 : Nustatymai.PRIEDAS_UZ_PIRMA_KARTA);
			tikrink(helper, turi(p, Turinys.grasis) == laukta, u + ": laukta grasiu " + laukta + ", yra " + turi(p, Turinys.grasis));
			tikrink(helper, turi(p, u.dovana().getItem()) > 0, u + ": nera dovanos");
			tikrink(helper, komanda(p, "ldk atsakyti " + u.teisingas) == 0, "Atlygis tik viena karta");
			klysta = false;
			v.discard();
		}
		tikrink(helper, Uzduotis.dabartine(z) == null, "Grandine turi buti baigta");
		tikrink(helper, komanda(p, "ldk") == 1 && komanda(p, "ldk rinkinys") == 1, "Pagalba ir rinkinys");
		dialogasKoduojamas(helper, p);
		p.atsijunk();
		helper.succeed();
	}

	/** Dialogas turi praeiti ta pati kodavima, kuriuo siunciamas klientui, ir buti be modo daiktu. */
	private static void dialogasKoduojamas(GameTestHelper helper, TestoZaidejas p) {
		tikrink(helper, p.dialogas != null, "Turi buti parodytas dialogas");
		var json = Dialog.DIRECT_CODEC.encodeStart(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), p.dialogas);
		tikrink(helper, json.isSuccess(), "Dialogas nekoduojamas: " + json.error());
		tikrink(helper, !json.getOrThrow().toString().contains("\"ldk:"), "Dialoge neturi buti modo id");
		p.dialogas = null;
	}

	/** Irasome i diska ir perskaitome nauja, tuscia saugykla - kaip isjungus ir ijungus serveri. */
	@GameTest
	public void pazangaIslieka(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		UUID kas = UUID.randomUUID();
		Path aplankas = server.getWorldPath(LevelResource.ROOT).resolve("ldk-testas-" + kas);
		BlockPos vieta = new BlockPos(12, 70, -5);
		Uzduotis pirma = Uzduotis.visos().getFirst();
		Uzduotis antra = Uzduotis.visos().get(1);
		try (SavedDataStorage rasymas = new SavedDataStorage(aplankas, server.getFixerUpper(), server.registryAccess())) {
			Duomenys d = rasymas.computeIfAbsent(Duomenys.TIPAS);
			d.gyvenviete(vieta);
			Zaidejas z = d.zaidejas(kas);
			z.pridek(BRUKNE, 7);
			z.atlik(pirma);
			z.busena(antra, Zaidejas.KLAUSIMAS);
			z.klaidos = 1;
			z.uzdirbta = 9;
			z.pradziosDaiktai = true;
			rasymas.scheduleSave().join();
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		try (SavedDataStorage skaitymas = new SavedDataStorage(aplankas, server.getFixerUpper(), server.registryAccess())) {
			Duomenys d = skaitymas.get(Duomenys.TIPAS);
			tikrink(helper, d != null, "Duomenys turi buti perskaityti");
			Zaidejas z = d.zaidejas(kas);
			tikrink(helper, vieta.equals(d.gyvenviete()), "Gyvenvietes vieta");
			tikrink(helper, z.surinkta(BRUKNE) == 7 && Uzduotis.dabartine(z) == antra && z.busena(antra) == Zaidejas.KLAUSIMAS && z.klaidos == 1
				&& z.uzdirbta == 9 && z.pradziosDaiktai && !z.rinkinysBaigtas, "Zaidejo pazanga nesutampa");
			z.pridek(MELYNE, 1);
			tikrink(helper, z.rusys() == 2, "Ikelta pazanga turi buti keiciama");
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		helper.succeed();
	}

	/** Pirmoje versijoje buvo saugomas tik uzduoties numeris - tokie pasauliai turi veikti ir toliau. */
	@GameTest
	public void senaPazangaTinka(GameTestHelper helper) {
		var senas = JsonParser.parseString("{\"rinkinys\":{\"melyne\":3},\"uzduotis\":2,\"busena\":2,\"uzdirbta\":7}");
		Zaidejas z = Zaidejas.CODEC.parse(JsonOps.INSTANCE, senas).getOrThrow();
		Zaidejas dar = Zaidejas.CODEC.parse(JsonOps.INSTANCE, Zaidejas.CODEC.encodeStart(JsonOps.INSTANCE, z).getOrThrow()).getOrThrow();
		for (Zaidejas x : new Zaidejas[] {z, dar}) {
			String[] atliktos = {"mindaugas", "gediminas"};
			for (Uzduotis u : Uzduotis.visos()) {
				tikrink(helper, x.atlikta(u) == List.of(atliktos).contains(u.id), u + ": ar atlikta");
				if (u.id.equals("vytautas")) tikrink(helper, x.busena(u) == Zaidejas.KLAUSIMAS, "Busena turi islikti");
			}
			tikrink(helper, x.surinkta(MELYNE) == 3 && x.uzdirbta == 7, "Rinkinys ir uzdarbis");
		}
		helper.succeed();
	}

	@GameTest
	public void pradziosDaiktaiTikKarta(GameTestHelper helper) {
		TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
		tikrink(helper, Duomenys.zaidejas(p).pradziosDaiktai, "Prisijungus turi buti duoti pradzios daiktai");
		LdkMod.pasitik(p);
		tikrink(helper, turi(p, Turinys.knyga) == 0, "Antra karta daiktai neduodami");
		Duomenys.zaidejas(p).pradziosDaiktai = false;
		LdkMod.pasitik(p);
		tikrink(helper, turi(p, Turinys.knyga) == 1 && turi(p, Items.COMPASS) == 1, "Turi buti knyga ir kompasas");
		p.atsijunk();
		helper.succeed();
	}

	@GameTest
	public void klientasGaunaTikVanilla(GameTestHelper helper) {
		TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
		var kontekstas = p.connection.getPacketContext();
		Set<Object> busenos = new java.util.HashSet<>();
		for (Gerybe g : Gerybe.visos()) {
			var blokas = PolymerBlockUtils.getPolymerBlockState(g.blokas().defaultBlockState(), kontekstas);
			tikrink(helper, BuiltInRegistries.BLOCK.getKey(blokas.getBlock()).getNamespace().equals("minecraft"), g.id + ": blokas ne vanilla");
			tikrink(helper, busenos.add(blokas), g.id + ": busena jau naudojama");
			daiktasVanilla(helper, kontekstas, new ItemStack(g.daiktas()), g.pavadinimas, g.id);
			ItemStack k = PolymerItemUtils.getPolymerItemStack(new ItemStack(g.daiktas()), kontekstas, helper.getLevel().registryAccess());
			tikrink(helper, k.has(DataComponents.FOOD) && k.has(DataComponents.CONSUMABLE), g.id + ": klientas negales valgyti");
		}
		daiktasVanilla(helper, kontekstas, new ItemStack(Turinys.grasis), "Grašis", "grasis");
		daiktasVanilla(helper, kontekstas, new ItemStack(Turinys.knyga), "Gamtininko knyga", "gamtininko_knyga");
		p.atsijunk();
		helper.succeed();
	}

	/** Tikras prekybos paketo kodavimas: klientas turi gauti tik vanilla daiktus su musu modeliais. */
	@GameTest
	public void turgausPaketasTinkaKlientui(GameTestHelper helper) {
		TestoZaidejas p = TestoZaidejas.prijunk(helper, new BlockPos(1, 2, 1));
		var siunciama = Turgus.pasiulymai();
		var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		PacketContext.runWithContext(p, () -> MerchantOffers.STREAM_CODEC.encode(buf, siunciama));
		MerchantOffers gauta = MerchantOffers.STREAM_CODEC.decode(buf);
		tikrink(helper, gauta.size() == siunciama.size() && buf.readableBytes() == 0, "Pasiulymu skaicius");
		for (int i = 0; i < gauta.size(); i++) {
			for (ItemStack k : new ItemStack[] {gauta.get(i).getCostA(), gauta.get(i).getResult()}) {
				tikrink(helper, BuiltInRegistries.ITEM.getKey(k.getItem()).getNamespace().equals("minecraft"), "Pasiulymas " + i + ": " + k);
			}
			tikrink(helper, gauta.get(i).getCostA().getCount() == siunciama.get(i).getCostA().getCount(), "Pasiulymas " + i + ": kiekis");
		}
		p.atsijunk();
		helper.succeed();
	}

	private static void daiktasVanilla(GameTestHelper helper, PacketContext kontekstas,
			ItemStack stack, String pavadinimas, String id) {
		ItemStack k = PolymerItemUtils.getPolymerItemStack(stack, kontekstas, helper.getLevel().registryAccess());
		tikrink(helper, BuiltInRegistries.ITEM.getKey(k.getItem()).getNamespace().equals("minecraft"), id + ": daiktas ne vanilla");
		tikrink(helper, k.getHoverName().getString().equals(pavadinimas), id + ": pavadinimas " + k.getHoverName().getString());
		tikrink(helper, LdkMod.id(id).equals(k.get(DataComponents.ITEM_MODEL)), id + ": modelis");
	}

	@GameTest
	public void gerybesAugaSavoBiomuose(GameTestHelper helper) {
		var random = helper.getLevel().getRandom();
		var biomai = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Holder<Biome> miskas = biomai.getOrThrow(Biomes.FOREST);
		int miske = 0;
		for (Gerybe g : Gerybe.visos()) {
			if (g.auga(miskas)) miske++;
			// Neteisingai parasytas biomas nesukeltu klaidos, bet gerybe niekur neaugtu
			for (var b : g.biomai()) tikrink(helper, biomai.get(b).isPresent(), g.id + ": nera biomo " + b.identifier());
			for (var b : g.biomuGrupes()) tikrink(helper, biomai.get(b).isPresent(), g.id + ": nera biomu grupes #" + b.location());
		}
		for (Uzduotis u : Uzduotis.visos()) {
			if (u.tipas == Uzduotis.Tipas.RASK_RUSIU) tikrink(helper, miske >= u.kiek, u + ": miske auga tik " + miske + " rusys");
		}
		tikrink(helper, Dygimas.parink(biomai.getOrThrow(Biomes.DESERT), random) == null, "Dykumoje nieko neauga");
		for (int i = 0; i < 50; i++) {
			tikrink(helper, Dygimas.parink(miskas, random).auga(miskas), "Parinkta netinkama gerybe");
		}
		helper.succeed();
	}

	@GameTest
	public void dygimasTikAntZemesIrNeperTankiai(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
		helper.setBlock(0, 1, 0, Blocks.STONE);
		tikrink(helper, !Dygimas.sodink(level, helper.absolutePos(new BlockPos(0, 2, 0)), VOVERAITE), "Ant akmens nedygsta");
		helper.setBlock(1, 2, 0, Blocks.SHORT_GRASS);
		tikrink(helper, Dygimas.sodink(level, helper.absolutePos(new BlockPos(1, 2, 0)), VOVERAITE), "Zoleje dygsta");
		int n = 1;
		for (int x = 0; x < 8; x++) for (int z = 1; z < 8; z++) {
			if (Dygimas.sodink(level, helper.absolutePos(new BlockPos(x, 2, z)), VOVERAITE)) n++;
		}
		tikrink(helper, n == Math.min(57, Nustatymai.DAUGIAUSIA_ARTI), "Arti turi buti ne daugiau, nei nurodyta nustatymai.json, yra " + n);
		helper.succeed();
	}

	@GameTest
	public void pasaulioGeneravimasPridetasBiomams(GameTestHelper helper) {
		var prieiga = helper.getLevel().registryAccess();
		tikrink(helper, prieiga.lookupOrThrow(Registries.FEATURE).getOrThrow(ResourceKey.create(Registries.FEATURE, LdkMod.id("gerybes"))).value()
			instanceof GerybiuFeature, "Turi buti musu feature");
		var vieta = prieiga.lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, LdkMod.id("gerybes")));
		prieiga.lookupOrThrow(Registries.BIOME).listElements().forEach(b -> {
			boolean auga = Gerybe.visos().stream().anyMatch(g -> g.auga(b));
			boolean yra = b.value().getGenerationSettings().features().stream().anyMatch(s -> s.contains(vieta));
			tikrink(helper, auga == yra, b.key().identifier() + ": auga " + auga + ", generuojama " + yra);
		});
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void gyvenvietePastatoma(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos c = new BlockPos(helper.absolutePos(BlockPos.ZERO).getX() + 3000, 100, helper.absolutePos(BlockPos.ZERO).getZ() + 3000);
		Gyvenviete.pastatyk(level, c);
		for (Veikejas v : Veikejas.visi()) {
			BlockPos p = v.vieta(c);
			tikrink(helper, level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir(), v + ": stovi bloke");
			tikrink(helper, level.getBlockState(p.below()).isSolid(), v + ": nera ant ko stoveti");
			tikrink(helper, v.arti(level, p, 1).size() == 1, v + ": turi buti vienas");
		}
		BlockPos pradzia = c.offset(0, 1, 11);
		tikrink(helper, level.getBlockState(pradzia).isAir() && level.getBlockState(pradzia.above()).isAir()
			&& level.canSeeSky(pradzia), "Pradinis taskas turi buti laisvas ir po atviru dangumi");
		int durys = 0;
		int uzrasai = 0;
		for (BlockPos p : BlockPos.betweenClosed(c.offset(-18, 0, -18), c.offset(18, 17, 18))) {
			if (level.getBlockState(p).getBlock() instanceof DoorBlock) durys++;
			if (level.getBlockEntity(p) instanceof SignBlockEntity s) {
				uzrasai++;
				tikrink(helper, s.isWaxed() && !s.getText(SignTextSlot.FRONT).getMessages(false).getFirst().getString().isEmpty(), "Tuscias uzrasas");
			}
		}
		tikrink(helper, durys >= 2 && durys % 2 == 0, "Durys turi buti sveikos, bloku yra " + durys);
		tikrink(helper, uzrasai >= Veikejas.visi().size(), "Prie kiekvieno veikejo turi buti lentele, yra " + uzrasai);
		tikrink(helper, Gyvenviete.veikejuSkaicius(level, c) == Veikejas.visi().size(), "Veikeju skaicius");
		helper.succeed();
	}

	@GameTest
	public void lietuviskaDaugiskaita(GameTestHelper helper) {
		String[] laukiama = {"1 grašį", "2 grašius", "9 grašius", "10 grašių", "11 grašių", "15 grašių", "21 grašį", "22 grašius"};
		int[] n = {1, 2, 9, 10, 11, 15, 21, 22};
		for (int i = 0; i < n.length; i++) tikrink(helper, Tekstas.grasius(n[i]).equals(laukiama[i]), Tekstas.grasius(n[i]));
		helper.succeed();
	}
}
