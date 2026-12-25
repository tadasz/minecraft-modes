package lt.musumod.ldk;

import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.core.api.item.SimplePolymerItem;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Visi rezimo daiktai ir blokai. Vanilla klientas juos mato per Polymer ir serverio resource packa. */
public final class Turinys {
	public static final String ISPEJIMAS = "Tai žaidimo grybas, o ne vadovas tikram miškui.";
	public static final Map<Gerybe, Block> BLOKAI = new HashMap<>();
	public static final Map<Gerybe, Item> GERYBES = new HashMap<>();
	private static final List<String> DAIKTU_ID = new ArrayList<>();
	public static Item grasis;
	public static Item knyga;

	private Turinys() {
	}

	public static void registruok() {
		for (Gerybe g : Gerybe.visos()) {
			ResourceKey<Block> raktas = ResourceKey.create(Registries.BLOCK, LdkMod.id(g.id));
			BLOKAI.put(g, Registry.register(BuiltInRegistries.BLOCK, raktas, new GerybesBlokas(g, klientoBlokas(g),
				BlockBehaviour.Properties.of().setId(raktas).mapColor(MapColor.PLANT).noCollision().instabreak()
					.sound(SoundType.GRASS).pushReaction(PushReaction.POPPED))));
			GERYBES.put(g, daiktas(g.id, g.pavadinimas, lore(g), SimplePolymerItem::new, maistas(g)));
		}
		grasis = daiktas("grasis", "Grašis", List.of(
			pilka("Sidabrinė moneta. LDK turguose mokėta ir Prahos grašiais.")), SimplePolymerItem::new, new Item.Properties());
		knyga = daiktas("gamtininko_knyga", "Gamtininko knyga", List.of(
			pilka("Spausk dešinį klavišą ir pamatysi savo rinkinį."),
			Tekstas.t(ISPEJIMAS, ChatFormatting.YELLOW)), KnygaItem::new, new Item.Properties().stacksTo(1));

		Registry.register(BuiltInRegistries.FEATURE_TYPE, LdkMod.id("gerybes"), GerybiuFeature.CODEC);
		BiomeModifications.addFeature(b -> Gerybe.visos().stream().anyMatch(g -> g.biomai().contains(b.getBiomeKey())
			|| g.biomuGrupes().stream().anyMatch(b::hasTag)), GenerationStep.Decoration.VEGETAL_DECORATION,
			ResourceKey.create(Registries.PLACED_FEATURE, LdkMod.id("gerybes")));
		for (Veikejas v : Veikejas.visi()) reikiaPaveikslelio("entity/" + v.id);
		PolymerResourcePackUtils.RESOURCE_PACK_CREATION_EVENT.register(Turinys::modeliai);
	}

	/** Prie paveiksleliu prideda modeliu JSON failus, kad ju nereiketu rasyti ranka kiekvienam daiktui. */
	private static void modeliai(ResourcePackBuilder pakas) {
		for (Gerybe g : Gerybe.visos()) {
			// Uogos turi atskira krumelio paveiksleli (textures/block), grybai miske atrodo taip pat kaip rankoje
			String t = LdkMod.id(yraPaveikslelis("block/" + g.id) ? "block/" + g.id : "item/" + g.id).toString();
			pakas.addStringData("assets/ldk/models/block/" + g.id + ".json",
				"{\"parent\":\"minecraft:block/cross\",\"textures\":{\"cross\":\"" + t + "\",\"particle\":\"" + t + "\"}}");
		}
		for (String id : DAIKTU_ID) {
			pakas.addStringData("assets/ldk/items/" + id + ".json", "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"ldk:item/" + id + "\"}}");
			pakas.addStringData("assets/ldk/models/item/" + id + ".json",
				"{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"ldk:item/" + id + "\"}}");
		}
	}

	private static boolean yraPaveikslelis(String kelias) {
		return Turinys.class.getResource("/assets/ldk/textures/" + kelias + ".png") != null;
	}

	private static void reikiaPaveikslelio(String kelias) {
		if (!yraPaveikslelis(kelias)) throw new IllegalStateException("Nerastas paveikslėlis assets/ldk/textures/" + kelias + ".png");
	}

	private static BlockState klientoBlokas(Gerybe g) {
		PolymerBlockModel modelis = PolymerBlockModel.of(LdkMod.id("block/" + g.id));
		// Klientas naujo bloko nepazista, todel Polymer jam rodo nenaudojama vanilla sodinuko busena su musu modeliu.
		// Tokiu busenu yra tik 8 (PLANT) ir dar 15 (BIOME_PLANT)
		BlockState state = PolymerBlockResourceUtils.requestBlock(BlockModelType.PLANT, modelis);
		if (state == null) state = PolymerBlockResourceUtils.requestBlock(BlockModelType.BIOME_PLANT, modelis);
		if (state == null) throw new IllegalStateException("Per daug gėrybių, Polymer nebeturi laisvų augalų būsenų: " + g.id);
		return state;
	}

	private static Item daiktas(String id, String pavadinimas, List<Component> lore, Function<Item.Properties, Item> kurk, Item.Properties p) {
		reikiaPaveikslelio("item/" + id);
		DAIKTU_ID.add(id);
		ResourceKey<Item> raktas = ResourceKey.create(Registries.ITEM, LdkMod.id(id));
		Item item = Registry.register(BuiltInRegistries.ITEM, raktas,
			kurk.apply(p.setId(raktas).component(DataComponents.LORE, new ItemLore(lore))));
		// Item.Properties visada iraso vertimo rakta, todel lietuviska pavadinima uzdedame po to
		DefaultItemComponentEvents.MODIFY.register(context ->
			context.modify(item, builder -> builder.set(DataComponents.ITEM_NAME, Tekstas.t(pavadinimas))));
		return item;
	}

	private static Item.Properties maistas(Gerybe g) {
		FoodProperties.Builder maistas = new FoodProperties.Builder().nutrition(g.uoga ? 2 : 1).saturationModifier(0.2F);
		if (!g.nuodinga()) return new Item.Properties().food(maistas.build());
		int s = 20 * (g.nuodingumas == 1 ? 8 : 30);
		Consumable nuodai = Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
			new MobEffectInstance(MobEffects.POISON, s, g.nuodingumas - 1),
			new MobEffectInstance(MobEffects.NAUSEA, s, 0),
			new MobEffectInstance(MobEffects.HUNGER, s * 2, 0)))).build();
		return new Item.Properties().food(maistas.alwaysEdible().build(), nuodai);
	}

	private static List<Component> lore(Gerybe g) {
		List<Component> l = new ArrayList<>();
		l.add(Tekstas.t(g.lotyniskai, ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
		if (g.nuodinga()) l.add(Tekstas.t(g.nuodingumas == 1 ? "NUODINGA – nevalgyk" : "LABAI NUODINGA – nevalgyk", ChatFormatting.RED));
		if (!g.uoga) l.add(Tekstas.t(ISPEJIMAS, ChatFormatting.YELLOW));
		return l;
	}

	private static Component pilka(String s) {
		return Tekstas.t(s, ChatFormatting.GRAY);
	}
}
