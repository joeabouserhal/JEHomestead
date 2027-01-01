package com.jehomestead.block;

import java.util.function.Function;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;

import net.fabricmc.fabric.api.item.v1.ItemComponentTooltipProviderRegistry;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ModBlocks {

	public static final Block PLATE = Registering.block("plate", PlateBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.DECORATED_POT)
			.instabreak()
			.noOcclusion()
			.pushReaction(PushReaction.POPPED));

	public static final Item PLATE_ITEM = Registering.item(PLATE);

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

	public static final Block CUTTING_BOARD = Registering.block("cutting_board", CuttingBoardBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.sound(BlockSoundSets.WOOD)
			.strength(0.5F)
			.ignitedByLava()
			.noOcclusion()
			.pushReaction(PushReaction.POPPED));

	public static final Item CUTTING_BOARD_ITEM = Registering.item(CUTTING_BOARD, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS));

	public static final BlockEntityType<FoodBlockEntity> CUTTING_BOARD_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("cutting_board"), FabricBlockEntityTypeBuilder.create(
					(pos, state) -> new FoodBlockEntity(ModBlocks.CUTTING_BOARD_ENTITY, pos, state), CUTTING_BOARD).build());

	public static final Block BLENDER = Registering.block("blender", BlenderBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.STONE)
			.sound(BlockSoundSets.COPPER)
			.strength(1.5F)
			.noOcclusion());

	public static final Item BLENDER_ITEM = Registering.item(BLENDER);

	public static final BlockEntityType<BlenderBlockEntity> BLENDER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("blender"), FabricBlockEntityTypeBuilder.create(BlenderBlockEntity::new, BLENDER).build());

	public static final MenuType<BlenderMenu> BLENDER_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("blender"),
			new MenuType<>(BlenderMenu::new, FeatureFlags.VANILLA_SET));

	/** Rings when everything on a stove or in an oven is done. It is vanilla's note block: see sounds.json. */
	public static final SoundEvent DONE_SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT, JEHomestead.id("block.kitchen.done"),
			SoundEvent.createVariableRangeEvent(JEHomestead.id("block.kitchen.done")));
	/** Vanilla's beehive sound, played faster: see sounds.json. */
	public static final SoundEvent BLENDER_SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT, JEHomestead.id("block.blender.blend"),
			SoundEvent.createVariableRangeEvent(JEHomestead.id("block.blender.blend")));

	public static final Block FRIDGE = Registering.block("fridge", properties -> new TallCabinetBlock(
			StorageLayout.FRIDGE, SoundEvents.COPPER_CHEST_OPEN, SoundEvents.COPPER_CHEST_CLOSE, properties), BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F));

	public static final Item FRIDGE_ITEM = Registering.item(FRIDGE, DoubleHighBlockItem::new, new Item.Properties());

	public static final FreezerBlock FREEZER = Registering.block("chest_freezer", FreezerBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F));

	public static final Item FREEZER_ITEM = Registering.item(FREEZER);

	public static final BlockEntityType<LiddedBlockEntity> FREEZER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("chest_freezer"), FabricBlockEntityTypeBuilder.create((pos, state) -> new LiddedBlockEntity(ModBlocks.FREEZER_ENTITY, pos, state), FREEZER).build());

	public static final BlockEntityType<LiddedBlockEntity> CHEST_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("chest"), FabricBlockEntityTypeBuilder.create(
					(pos, state) -> new LiddedBlockEntity(ModBlocks.CHEST_ENTITY, pos, state), Chests.blocks().toArray(Block[]::new)).build());

	public static final BlockEntityType<CabinetBlockEntity> CABINET_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("cabinet"), FabricBlockEntityTypeBuilder.create(CabinetBlockEntity::new, Stream.of(Counters.storageBlocks(), Counters.wallCabinets(), Counters.pantries(), Stream.of(FRIDGE)).flatMap(Function.identity()).toArray(Block[]::new)).build());

	public static final MenuType<StorageMenu> STORAGE_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("storage"),
			new ExtendedMenuType<>(StorageMenu::new, StorageMenu.Data.CODEC));

	public static final Block STOVE = Registering.block("stove", StoveBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F)
			.lightLevel(state -> state.getValue(StoveBlock.LIT) ? 13 : 0));

	public static final Item STOVE_ITEM = Registering.item(STOVE);

	public static final BlockEntityType<StoveBlockEntity> STOVE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("stove"), FabricBlockEntityTypeBuilder.create(StoveBlockEntity::new, STOVE).build());

	public static final MenuType<StoveMenu> STOVE_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("stove"),
			new MenuType<>(StoveMenu::new, FeatureFlags.VANILLA_SET));

	public static final Block BAKERS_OVEN = Registering.block("bakers_oven", BakersOvenBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_RED)
			.sound(BlockSoundSets.STONE)
			.strength(2.5F)
			.noOcclusion()
			.lightLevel(state -> state.getValue(BakersOvenBlock.LIT) ? 13 : 0));

	public static final Item BAKERS_OVEN_ITEM = Registering.item(BAKERS_OVEN);

	public static final BlockEntityType<BakersOvenBlockEntity> BAKERS_OVEN_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("bakers_oven"), FabricBlockEntityTypeBuilder.create(BakersOvenBlockEntity::new, BAKERS_OVEN).build());

	public static final MenuType<BakersOvenMenu> BAKERS_OVEN_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("bakers_oven"),
			new MenuType<>(BakersOvenMenu::new, FeatureFlags.VANILLA_SET));

	public static final Block COOKING_STATION = Registering.block("cooking_station", properties -> new WorkstationBlock(
			CounterBlock.SHAPES.get(Direction.NORTH), CookingStationMenu::new, properties), BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_ORANGE)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F));

	public static final Item COOKING_STATION_ITEM = Registering.item(COOKING_STATION);

	public static final MenuType<CookingStationMenu> COOKING_STATION_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("cooking_station"),
			new MenuType<>(CookingStationMenu::new, FeatureFlags.VANILLA_SET));

	public static final Block CAKE_STAND = Registering.block("cake_stand", CakeStandBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ)
			.sound(BlockSoundSets.DECORATED_POT)
			.strength(0.3F)
			.noOcclusion()
			.pushReaction(PushReaction.POPPED));

	public static final Item CAKE_STAND_ITEM = Registering.item(CAKE_STAND);

	public static final Block CHURCH_CANDLE = Registering.block("church_candle", ChurchCandleBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_YELLOW)
			.sound(BlockSoundSets.CANDLE)
			.strength(0.1F)
			.noOcclusion()
			.lightLevel(ChurchCandleBlock::light)
			.pushReaction(PushReaction.POPPED));

	public static final Item CHURCH_CANDLE_ITEM = Registering.item(CHURCH_CANDLE);

	public static final Block BREAD_BASKET = Registering.block("bread_basket", BreadBasketBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.sound(BlockSoundSets.SCAFFOLDING)
			.strength(0.3F)
			.ignitedByLava()
			.noOcclusion()
			.pushReaction(PushReaction.POPPED));

	public static final Item BREAD_BASKET_ITEM = Registering.item(BREAD_BASKET);

	public static final BlockEntityType<DisplayBlockEntity> BREAD_BASKET_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("bread_basket"), displayEntity(BREAD_BASKET));
	public static final BlockEntityType<DisplayBlockEntity> DISPLAY_CASE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("display_case"), displayEntity(Counters.displayCases().toArray(Block[]::new)));

	public static final BlockEntityType<DisplayBlockEntity> DRINKS_RACK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("drinks_rack"), displayEntity(Counters.drinksRacks().toArray(Block[]::new)));

	public static final Block UTENSIL_RAIL = Registering.block("utensil_rail", UtensilRailBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.sound(BlockSoundSets.LANTERN)
			.strength(1.5F));

	public static final Item UTENSIL_RAIL_ITEM = Registering.item(UTENSIL_RAIL);

	public static final BlockEntityType<DisplayBlockEntity> UTENSIL_RAIL_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("utensil_rail"), displayEntity(UTENSIL_RAIL));

	public static final Block RANGE_HOOD = Registering.block("range_hood", RangeHoodBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.sound(BlockSoundSets.METAL)
			.strength(2.5F)
			.lightLevel(state -> state.getValue(RangeHoodBlock.LIT) ? 14 : 0)
			.noOcclusion());

	public static final Item RANGE_HOOD_ITEM = Registering.item(RANGE_HOOD);

	public static final Block GLASS_CUTTER = Registering.block("glass_cutter", properties -> new WorkstationBlock(
			Shapes.or(Block.box(0, 0, 0, 16, 12, 16), Block.box(0, 12, 7, 16, 15, 9)), GlassCutterMenu::new, properties), BlockBehaviour.Properties.of()
			.mapColor(MapColor.PODZOL)
			.instrument(NoteBlockInstrument.BASS)
			.sound(BlockSoundSets.WOOD)
			.strength(2.5F)
			.ignitedByLava()
			.noOcclusion());

	public static final Item GLASS_CUTTER_ITEM = Registering.item(GLASS_CUTTER, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));

	public static final MenuType<GlassCutterMenu> GLASS_CUTTER_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("glass_cutter"),
			new MenuType<>(GlassCutterMenu::new, FeatureFlags.VANILLA_SET));

	public static final Block FURNITURE_WORKBENCH = Registering.block("furniture_workbench", properties -> new WorkstationBlock(
			Shapes.or(Block.box(0, 11, 0, 16, 14, 16), Block.box(1, 0, 2, 15, 11, 15)), FurnitureWorkbenchMenu::new, properties), BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD)
			.instrument(NoteBlockInstrument.BASS)
			.sound(BlockSoundSets.WOOD)
			.strength(2.5F)
			.ignitedByLava());

	public static final Item FURNITURE_WORKBENCH_ITEM = Registering.item(FURNITURE_WORKBENCH, new Item.Properties().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS));

	public static final MenuType<FurnitureWorkbenchMenu> FURNITURE_WORKBENCH_MENU = Registry.register(BuiltInRegistries.MENU, JEHomestead.id("furniture_workbench"),
			new MenuType<>(FurnitureWorkbenchMenu::new, FeatureFlags.VANILLA_SET));

	/** On upgraded furniture, so that it is still upgraded when it is placed again. */
	public static final DataComponentType<StorageTier> STORAGE_TIER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, JEHomestead.id(UpgradeableStorage.TIER_KEY),
			DataComponentType.<StorageTier>builder().persistent(StorageTier.CODEC).networkSynchronized(StorageTier.STREAM_CODEC).build());

	public static final BlockEntityType<TableclothBlockEntity> TABLECLOTH_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEHomestead.id("tablecloth"), FabricBlockEntityTypeBuilder.create(TableclothBlockEntity::new, Dining.ALL.stream().map(Dining.Set::table).toArray(Block[]::new)).build());

	public static final Block PENDANT_LAMP = Registering.block("pendant_lamp", PendantLampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.METAL)
			.sound(BlockSoundSets.LANTERN)
			.strength(1.5F)
			.lightLevel(state -> state.getValue(PendantLampBlock.LIT) ? 15 : 0)
			.noOcclusion()
			.pushReaction(PushReaction.POPPED));

	public static final Item PENDANT_LAMP_ITEM = Registering.item(PENDANT_LAMP,
			(block, properties) -> new TrimItem(PendantLampBlock.TRIM, block, properties), new Item.Properties());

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
		// No loot table: the block entity drops the food.
		return Registering.block(name, block, BlockBehaviour.Properties.of()
				.mapColor(color)
				.sound(sounds)
				.instabreak()
				.noOcclusion()
				.dynamicShape()
				.noLootTable()
				.pushReaction(PushReaction.POPPED));
	}

	/** Loads this class, which registers everything above, and lets players place bowls and jars. */
	public static void initialize() {
		Windows.initialize();
		Dining.initialize();
		Curtains.initialize();
		Icons.initialize();
		Tableware.initialize();
		PLATE_ENTITY.addValidBlock(CAKE_STAND);
		UseBlockCallback.EVENT.register(PlacedFoodBlock::place);
		UseBlockCallback.EVENT.register(PlacedFoodBlock::cutCake);
		ItemComponentTooltipProviderRegistry.addLast(STORAGE_TIER);
	}
}
