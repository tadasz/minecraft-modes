package lt.musumod.jura;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import lt.musumod.jura.block.DnaAnalyzerBlock;
import lt.musumod.jura.block.DnaAnalyzerBlockEntity;
import lt.musumod.jura.block.IncubatorBlock;
import lt.musumod.jura.block.IncubatorBlockEntity;
import lt.musumod.jura.entity.Dinosaur;
import lt.musumod.jura.entity.Triceratops;
import lt.musumod.jura.entity.Tyrannosaurus;
import lt.musumod.jura.entity.Velociraptor;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;

/** Visi režimo blokai, daiktai, gyviai ir garsai. */
public final class JuraContent {
	public static final TagKey<Item> CARNIVORE_FOOD = TagKey.create(Registries.ITEM, JuraMod.id("carnivore_food"));
	public static final TagKey<Item> HERBIVORE_FOOD = TagKey.create(Registries.ITEM, JuraMod.id("herbivore_food"));
	/** Ko tiranozauras nepralaužia. */
	public static final TagKey<Block> REX_PROOF = TagKey.create(Registries.BLOCK, JuraMod.id("rex_proof"));
	/** Ką alkanas uždarytas tiranozauras laužia, net jei nieko nemato. */
	public static final TagKey<Block> PEN_WALLS = TagKey.create(Registries.BLOCK, JuraMod.id("pen_walls"));
	/** Kas šildo inkubatorių iš apačios. */
	public static final TagKey<Block> INCUBATOR_HEAT = TagKey.create(Registries.BLOCK, JuraMod.id("incubator_heat"));

	public static final SoundEvent REX_ROAR = sound("tyrannosaurus_roar");
	public static final SoundEvent RAPTOR_CALL = sound("velociraptor_call");
	public static final SoundEvent TRICERATOPS_CALL = sound("triceratops_call");

	public static final EntityType<Tyrannosaurus> TYRANNOSAURUS = entity("tyrannosaurus",
			EntityType.Builder.of(Tyrannosaurus::new, MobCategory.CREATURE).sized(2.4F, 3.8F).eyeHeight(3.4F).clientTrackingRange(10));
	public static final EntityType<Velociraptor> VELOCIRAPTOR = entity("velociraptor",
			EntityType.Builder.of(Velociraptor::new, MobCategory.CREATURE).sized(0.8F, 1.7F).eyeHeight(1.5F).clientTrackingRange(10));
	public static final EntityType<Triceratops> TRICERATOPS = entity("triceratops",
			EntityType.Builder.of(Triceratops::new, MobCategory.CREATURE).sized(1.9F, 2.4F).eyeHeight(1.7F).clientTrackingRange(10));

	public static final Block FOSSIL_ORE = block("fossil_ore", p -> new DropExperienceBlock(UniformInt.of(1, 3), p),
			BlockBehaviour.Properties.of().mapColor(MapColor.STONE).requiresCorrectToolForDrops().strength(3.0F, 3.0F));
	public static final Block DEEPSLATE_FOSSIL_ORE = block("deepslate_fossil_ore", p -> new DropExperienceBlock(UniformInt.of(1, 3), p),
			BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().strength(4.5F, 3.0F).sound(SoundType.DEEPSLATE));
	public static final Block DNA_ANALYZER = block("dna_analyzer", DnaAnalyzerBlock::new, machine());
	public static final Block INCUBATOR = block("incubator", IncubatorBlock::new, machine());
	public static final Block STEEL_FENCE = block("steel_fence", FenceBlock::new, steel());
	public static final Block STEEL_GATE = block("steel_gate", p -> new FenceGateBlock(steelType(), p), steel());

	public static final BlockEntityType<DnaAnalyzerBlockEntity> DNA_ANALYZER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JuraMod.id("dna_analyzer"), FabricBlockEntityTypeBuilder.create(DnaAnalyzerBlockEntity::new, DNA_ANALYZER).build());
	public static final BlockEntityType<IncubatorBlockEntity> INCUBATOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JuraMod.id("incubator"), FabricBlockEntityTypeBuilder.create(IncubatorBlockEntity::new, INCUBATOR).build());

	public static final Item FOSSIL = item("fossil", Item::new, new Item.Properties());
	/** DNR mėginys -> rūšis. Eilės tvarka svarbi tik kūrybiniam skirtukui. */
	public static final Map<Item, EntityType<? extends Dinosaur>> DNA = new LinkedHashMap<>();
	public static final Item TRICERATOPS_DNA = dna("triceratops_dna", TRICERATOPS);
	public static final Item VELOCIRAPTOR_DNA = dna("velociraptor_dna", VELOCIRAPTOR);
	public static final Item TYRANNOSAURUS_DNA = dna("tyrannosaurus_dna", TYRANNOSAURUS);

	private static final List<Item> SPAWN_EGGS = List.of(
			item("triceratops_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(TRICERATOPS)),
			item("velociraptor_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(VELOCIRAPTOR)),
			item("tyrannosaurus_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(TYRANNOSAURUS)));

	private JuraContent() {
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(TYRANNOSAURUS, Tyrannosaurus.createAttributes());
		FabricDefaultAttributeRegistry.register(VELOCIRAPTOR, Velociraptor.createAttributes());
		FabricDefaultAttributeRegistry.register(TRICERATOPS, Triceratops.createAttributes());

		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
				ResourceKey.create(Registries.PLACED_FEATURE, JuraMod.id("fossil_ore")));

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, JuraMod.id("jura"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.jura"))
				.icon(() -> new ItemStack(FOSSIL))
				.displayItems((params, output) -> {
					for (Block block : List.of(FOSSIL_ORE, DEEPSLATE_FOSSIL_ORE, DNA_ANALYZER, INCUBATOR, STEEL_FENCE, STEEL_GATE)) {
						output.accept(block);
					}
					output.accept(FOSSIL);
					DNA.keySet().forEach(output::accept);
					SPAWN_EGGS.forEach(output::accept);
				}).build());
	}

	private static BlockBehaviour.Properties machine() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.5F, 6.0F).sound(SoundType.METAL)
				.lightLevel(state -> state.getValue(DnaAnalyzerBlock.WORKING) ? 9 : 0);
	}

	private static BlockBehaviour.Properties steel() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().requiresCorrectToolForDrops().strength(5.0F, 12.0F).sound(SoundType.METAL);
	}

	private static WoodType steelType() {
		return new WoodTypeBuilder().soundType(SoundType.METAL).fenceGateOpenSound(SoundEvents.IRON_DOOR_OPEN)
				.fenceGateCloseSound(SoundEvents.IRON_DOOR_CLOSE).build(JuraMod.id("steel"), BlockSetType.IRON);
	}

	private static Item dna(String name, EntityType<? extends Dinosaur> type) {
		Item item = item(name, Item::new, new Item.Properties().stacksTo(16));
		DNA.put(item, type);
		return item;
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Block block = Registry.register(BuiltInRegistries.BLOCK, JuraMod.id(name),
				factory.apply(properties.setId(ResourceKey.create(Registries.BLOCK, JuraMod.id(name)))));
		item(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		return block;
	}

	private static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		return Registry.register(BuiltInRegistries.ITEM, JuraMod.id(name),
				factory.apply(properties.setId(ResourceKey.create(Registries.ITEM, JuraMod.id(name)))));
	}

	private static <T extends Dinosaur> EntityType<T> entity(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, JuraMod.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	private static SoundEvent sound(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, JuraMod.id(name), SoundEvent.createVariableRangeEvent(JuraMod.id(name)));
	}
}
