package com.jehomestead.block;

import java.util.function.Function;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;

import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ModBlocks {
	private static final ResourceKey<Block> PLATE_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("plate"));
	private static final ResourceKey<Item> PLATE_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("plate"));

	public static final Block PLATE = Registry.register(BuiltInRegistries.BLOCK, PLATE_KEY, new PlateBlock(BlockBehaviour.Properties.of()
			.setId(PLATE_KEY)
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.DECORATED_POT)
			.instabreak()
			.noOcclusion()
			.pushReaction(PushReaction.POPPED)));

	public static final Item PLATE_ITEM = Registry.register(BuiltInRegistries.ITEM, PLATE_ITEM_KEY,
			new BlockItem(PLATE, new Item.Properties().setId(PLATE_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<FoodBlockEntity> PLATE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("plate"), FabricBlockEntityTypeBuilder.create((pos, state) -> new FoodBlockEntity(ModBlocks.PLATE_ENTITY, pos, state), PLATE).build());

	/** Stews and soups. */
	public static final Block PLACED_BOWL = placedFood("placed_bowl", Block.box(3.5, 0, 3.5, 12.5, 3, 12.5), MapColor.WOOD, BlockSoundSets.WOOD);
	/** Honey and jam. */
	public static final Block PLACED_JAR = placedFood("placed_jar", Block.box(5, 0, 5, 11, 6, 11), MapColor.NONE, BlockSoundSets.GLASS);

	/** Pies, pizza, cakes and loaves. */
	public static final Block PLACED_GOOD = placedFood("placed_good", PlacedGoodBlock::new, MapColor.COLOR_ORANGE, BlockSoundSets.WOOL);

	public static final BlockEntityType<FoodBlockEntity> PLACED_FOOD_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("placed_food"), FabricBlockEntityTypeBuilder.create(
					(pos, state) -> new FoodBlockEntity(ModBlocks.PLACED_FOOD_ENTITY, pos, state), PLACED_BOWL, PLACED_JAR, PLACED_GOOD).build());

	private static final ResourceKey<Block> CUTTING_BOARD_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("cutting_board"));
	private static final ResourceKey<Item> CUTTING_BOARD_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("cutting_board"));

	public static final Block CUTTING_BOARD = Registry.register(BuiltInRegistries.BLOCK, CUTTING_BOARD_KEY, new CuttingBoardBlock(BlockBehaviour.Properties.of()
			.setId(CUTTING_BOARD_KEY)
			.mapColor(MapColor.WOOD)
			.sound(BlockSoundSets.WOOD)
			.strength(0.5F)
			.noOcclusion()
			.pushReaction(PushReaction.POPPED)));

	public static final Item CUTTING_BOARD_ITEM = Registry.register(BuiltInRegistries.ITEM, CUTTING_BOARD_ITEM_KEY,
			new BlockItem(CUTTING_BOARD, new Item.Properties().setId(CUTTING_BOARD_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<FoodBlockEntity> CUTTING_BOARD_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("cutting_board"), FabricBlockEntityTypeBuilder.create(
					(pos, state) -> new FoodBlockEntity(ModBlocks.CUTTING_BOARD_ENTITY, pos, state), CUTTING_BOARD).build());

	private static final ResourceKey<Block> BLENDER_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("blender"));
	private static final ResourceKey<Item> BLENDER_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("blender"));

	public static final Block BLENDER = Registry.register(BuiltInRegistries.BLOCK, BLENDER_KEY, new BlenderBlock(BlockBehaviour.Properties.of()
			.setId(BLENDER_KEY)
			.mapColor(MapColor.STONE)
			.sound(BlockSoundSets.COPPER)
			.strength(1.5F)
			.noOcclusion()));

	public static final Item BLENDER_ITEM = Registry.register(BuiltInRegistries.ITEM, BLENDER_ITEM_KEY,
			new BlockItem(BLENDER, new Item.Properties().setId(BLENDER_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<BlenderBlockEntity> BLENDER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("blender"), FabricBlockEntityTypeBuilder.create(BlenderBlockEntity::new, BLENDER).build());

	public static final MenuType<BlenderMenu> BLENDER_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("blender"),
			new MenuType<>(BlenderMenu::new, FeatureFlags.VANILLA_SET));

	/** Vanilla's beehive sound, played faster: see sounds.json. */
	public static final SoundEvent BLENDER_SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT, JEHomestead.id("block.blender.blend"),
			SoundEvent.createVariableRangeEvent(JEHomestead.id("block.blender.blend")));

	private static final ResourceKey<Block> FRIDGE_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("fridge"));
	private static final ResourceKey<Item> FRIDGE_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("fridge"));

	public static final Block FRIDGE = Registry.register(BuiltInRegistries.BLOCK, FRIDGE_KEY, new FridgeBlock(BlockBehaviour.Properties.of()
			.setId(FRIDGE_KEY)
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F)
			.pushReaction(PushReaction.IMMOVEABLE)));

	public static final Item FRIDGE_ITEM = Registry.register(BuiltInRegistries.ITEM, FRIDGE_ITEM_KEY,
			new DoubleHighBlockItem(FRIDGE, new Item.Properties().setId(FRIDGE_ITEM_KEY).useBlockDescriptionPrefix()));

	private static final ResourceKey<Block> FREEZER_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("chest_freezer"));
	private static final ResourceKey<Item> FREEZER_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("chest_freezer"));

	public static final FreezerBlock FREEZER = Registry.register(BuiltInRegistries.BLOCK, FREEZER_KEY, new FreezerBlock(BlockBehaviour.Properties.of()
			.setId(FREEZER_KEY)
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F)));

	public static final Item FREEZER_ITEM = Registry.register(BuiltInRegistries.ITEM, FREEZER_ITEM_KEY,
			new BlockItem(FREEZER, new Item.Properties().setId(FREEZER_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<LiddedBlockEntity> FREEZER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("chest_freezer"), FabricBlockEntityTypeBuilder.create((pos, state) -> new LiddedBlockEntity(ModBlocks.FREEZER_ENTITY, pos, state), FREEZER).build());

	public static final BlockEntityType<LiddedBlockEntity> CHEST_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("chest"), FabricBlockEntityTypeBuilder.create(
					(pos, state) -> new LiddedBlockEntity(ModBlocks.CHEST_ENTITY, pos, state), Chests.blocks().toArray(Block[]::new)).build());

	public static final BlockEntityType<CabinetBlockEntity> CABINET_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("cabinet"), FabricBlockEntityTypeBuilder.create(CabinetBlockEntity::new, Stream.of(Counters.storageBlocks(), Counters.wallCabinets(), Stream.of(FRIDGE)).flatMap(Function.identity()).toArray(Block[]::new)).build());

	public static final MenuType<StorageMenu> STORAGE_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("storage"),
			new ExtendedMenuType<>(StorageMenu::new, StorageMenu.Data.CODEC));

	private static final ResourceKey<Block> STOVE_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("stove"));
	private static final ResourceKey<Item> STOVE_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("stove"));

	public static final Block STOVE = Registry.register(BuiltInRegistries.BLOCK, STOVE_KEY, new StoveBlock(BlockBehaviour.Properties.of()
			.setId(STOVE_KEY)
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F)
			.lightLevel(state -> state.getValue(StoveBlock.LIT) ? 13 : 0)));

	public static final Item STOVE_ITEM = Registry.register(BuiltInRegistries.ITEM, STOVE_ITEM_KEY,
			new BlockItem(STOVE, new Item.Properties().setId(STOVE_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<StoveBlockEntity> STOVE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("stove"), FabricBlockEntityTypeBuilder.create(StoveBlockEntity::new, STOVE).build());

	public static final MenuType<StoveMenu> STOVE_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("stove"),
			new MenuType<>(StoveMenu::new, FeatureFlags.VANILLA_SET));

	private static final ResourceKey<Block> BAKERS_OVEN_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("bakers_oven"));
	private static final ResourceKey<Item> BAKERS_OVEN_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("bakers_oven"));

	public static final Block BAKERS_OVEN = Registry.register(BuiltInRegistries.BLOCK, BAKERS_OVEN_KEY, new BakersOvenBlock(BlockBehaviour.Properties.of()
			.setId(BAKERS_OVEN_KEY)
			.mapColor(MapColor.COLOR_RED)
			.sound(BlockSoundSets.STONE)
			.strength(2.5F)
			.noOcclusion()
			.lightLevel(state -> state.getValue(BakersOvenBlock.LIT) ? 13 : 0)));

	public static final Item BAKERS_OVEN_ITEM = Registry.register(BuiltInRegistries.ITEM, BAKERS_OVEN_ITEM_KEY,
			new BlockItem(BAKERS_OVEN, new Item.Properties().setId(BAKERS_OVEN_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<BakersOvenBlockEntity> BAKERS_OVEN_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("bakers_oven"), FabricBlockEntityTypeBuilder.create(BakersOvenBlockEntity::new, BAKERS_OVEN).build());

	public static final MenuType<BakersOvenMenu> BAKERS_OVEN_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("bakers_oven"),
			new MenuType<>(BakersOvenMenu::new, FeatureFlags.VANILLA_SET));

	private static final ResourceKey<Block> CAKE_STAND_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("cake_stand"));
	private static final ResourceKey<Item> CAKE_STAND_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("cake_stand"));

	public static final Block CAKE_STAND = Registry.register(BuiltInRegistries.BLOCK, CAKE_STAND_KEY, new CakeStandBlock(BlockBehaviour.Properties.of()
			.setId(CAKE_STAND_KEY)
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.DECORATED_POT)
			.strength(0.3F)
			.noOcclusion()
			.pushReaction(PushReaction.POPPED)));

	public static final Item CAKE_STAND_ITEM = Registry.register(BuiltInRegistries.ITEM, CAKE_STAND_ITEM_KEY,
			new BlockItem(CAKE_STAND, new Item.Properties().setId(CAKE_STAND_ITEM_KEY).useBlockDescriptionPrefix()));

	private static final ResourceKey<Block> BREAD_BASKET_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("bread_basket"));
	private static final ResourceKey<Item> BREAD_BASKET_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("bread_basket"));

	public static final Block BREAD_BASKET = Registry.register(BuiltInRegistries.BLOCK, BREAD_BASKET_KEY, new BreadBasketBlock(BlockBehaviour.Properties.of()
			.setId(BREAD_BASKET_KEY)
			.mapColor(MapColor.WOOD)
			.sound(BlockSoundSets.SCAFFOLDING)
			.strength(0.3F)
			.ignitedByLava()
			.noOcclusion()
			.pushReaction(PushReaction.POPPED)));

	public static final Item BREAD_BASKET_ITEM = Registry.register(BuiltInRegistries.ITEM, BREAD_BASKET_ITEM_KEY,
			new BlockItem(BREAD_BASKET, new Item.Properties().setId(BREAD_BASKET_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<DisplayBlockEntity> BREAD_BASKET_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("bread_basket"), displayEntity(BREAD_BASKET));
	public static final BlockEntityType<DisplayBlockEntity> DISPLAY_CASE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("display_case"), displayEntity(Counters.displayCases().toArray(Block[]::new)));

	private static final ResourceKey<Block> GLASS_CUTTER_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("glass_cutter"));
	private static final ResourceKey<Item> GLASS_CUTTER_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("glass_cutter"));

	public static final Block GLASS_CUTTER = Registry.register(BuiltInRegistries.BLOCK, GLASS_CUTTER_KEY, new WorkstationBlock(
			Shapes.or(Block.box(0, 0, 0, 16, 12, 16), Block.box(0, 12, 7, 16, 15, 9)), GlassCutterMenu::new, BlockBehaviour.Properties.of()
			.setId(GLASS_CUTTER_KEY)
			.mapColor(MapColor.PODZOL)
			.sound(BlockSoundSets.WOOD)
			.strength(2.5F)
			.noOcclusion()));

	public static final Item GLASS_CUTTER_ITEM = Registry.register(BuiltInRegistries.ITEM, GLASS_CUTTER_ITEM_KEY,
			new BlockItem(GLASS_CUTTER, new Item.Properties().setId(GLASS_CUTTER_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final MenuType<GlassCutterMenu> GLASS_CUTTER_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("glass_cutter"),
			new MenuType<>(GlassCutterMenu::new, FeatureFlags.VANILLA_SET));

	private static final ResourceKey<Block> FURNITURE_WORKBENCH_KEY = ResourceKey.create(Registries.BLOCK, JEHomestead.id("furniture_workbench"));
	private static final ResourceKey<Item> FURNITURE_WORKBENCH_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEHomestead.id("furniture_workbench"));

	public static final Block FURNITURE_WORKBENCH = Registry.register(BuiltInRegistries.BLOCK, FURNITURE_WORKBENCH_KEY, new WorkstationBlock(
			Shapes.or(Block.box(0, 11, 0, 16, 14, 16), Block.box(1, 0, 2, 15, 11, 15)), FurnitureWorkbenchMenu::new, BlockBehaviour.Properties.of()
			.setId(FURNITURE_WORKBENCH_KEY)
			.mapColor(MapColor.WOOD)
			.sound(BlockSoundSets.WOOD)
			.strength(2.5F)
			.ignitedByLava()));

	public static final Item FURNITURE_WORKBENCH_ITEM = Registry.register(BuiltInRegistries.ITEM, FURNITURE_WORKBENCH_ITEM_KEY,
			new BlockItem(FURNITURE_WORKBENCH, new Item.Properties().setId(FURNITURE_WORKBENCH_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final MenuType<FurnitureWorkbenchMenu> FURNITURE_WORKBENCH_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("furniture_workbench"),
			new MenuType<>(FurnitureWorkbenchMenu::new, FeatureFlags.VANILLA_SET));

	/** On upgraded furniture, so that it is still upgraded when it is placed again. */
	public static final DataComponentType<StorageTier> STORAGE_TIER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, JEHomestead.id(UpgradeableStorage.TIER_KEY),
			DataComponentType.<StorageTier>builder().persistent(StorageTier.CODEC).networkSynchronized(StorageTier.STREAM_CODEC).build());

	private static final ResourceKey<EntityType<?>> SEAT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, JEHomestead.id("seat"));

	public static final EntityType<SeatEntity> SEAT = Registry.register(BuiltInRegistries.ENTITY_TYPE, SEAT_KEY,
			EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).noLootTable().noSummon().sized(0, 0).clientTrackingRange(10).build(SEAT_KEY));

	private ModBlocks() {
	}

	/** The blocks know what fits in them. */
	private static BlockEntityType<DisplayBlockEntity> displayEntity(Block... blocks) {
		return FabricBlockEntityTypeBuilder.create((pos, state) -> (DisplayBlockEntity) ((EntityBlock) state.getBlock()).newBlockEntity(pos, state), blocks).build();
	}

	private static Block placedFood(String name, VoxelShape shape, MapColor color, ResourceKey<BlockSoundSet> sounds) {
		return placedFood(name, properties -> new PlacedFoodBlock(shape, properties), color, sounds);
	}

	private static Block placedFood(String name, Function<BlockBehaviour.Properties, Block> block, MapColor color, ResourceKey<BlockSoundSet> sounds) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, JEHomestead.id(name));
		// No loot table: the block entity drops the food.
		return Registry.register(BuiltInRegistries.BLOCK, key, block.apply(BlockBehaviour.Properties.of()
				.setId(key)
				.mapColor(color)
				.sound(sounds)
				.instabreak()
				.noOcclusion()
				.dynamicShape()
				.noLootTable()
				.pushReaction(PushReaction.POPPED)));
	}

	/** Loads this class, which registers everything above, and lets players place bowls and jars. */
	public static void initialize() {
		Windows.initialize();
		Dining.initialize();
		Tableware.initialize();
		PLATE_ENTITY.addValidBlock(CAKE_STAND);
		UseBlockCallback.EVENT.register(PlacedFoodBlock::place);
		UseBlockCallback.EVENT.register(PlacedFoodBlock::cutCake);
		ItemComponentTooltipProviderRegistry.addLast(STORAGE_TIER);
	}
}
