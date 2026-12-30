package com.jeconfections.block;

import com.jeconfections.JEConfections;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ModBlocks {
	private static final ResourceKey<Block> PLATE_KEY = ResourceKey.create(Registries.BLOCK, JEConfections.id("plate"));
	private static final ResourceKey<Item> PLATE_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEConfections.id("plate"));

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
			JEConfections.id("plate"), FabricBlockEntityTypeBuilder.create((pos, state) -> new FoodBlockEntity(ModBlocks.PLATE_ENTITY, pos, state), PLATE).build());

	/** Stews and soups. */
	public static final Block PLACED_BOWL = placedFood("placed_bowl", Block.box(3.5, 0, 3.5, 12.5, 3, 12.5), MapColor.WOOD, BlockSoundSets.WOOD);
	/** Honey and jam. */
	public static final Block PLACED_JAR = placedFood("placed_jar", Block.box(5, 0, 5, 11, 6, 11), MapColor.NONE, BlockSoundSets.GLASS);

	public static final BlockEntityType<FoodBlockEntity> PLACED_FOOD_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEConfections.id("placed_food"), FabricBlockEntityTypeBuilder.create(
					(pos, state) -> new FoodBlockEntity(ModBlocks.PLACED_FOOD_ENTITY, pos, state), PLACED_BOWL, PLACED_JAR).build());

	private static final ResourceKey<Block> CUTTING_BOARD_KEY = ResourceKey.create(Registries.BLOCK, JEConfections.id("cutting_board"));
	private static final ResourceKey<Item> CUTTING_BOARD_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEConfections.id("cutting_board"));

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
			JEConfections.id("cutting_board"), FabricBlockEntityTypeBuilder.create(
					(pos, state) -> new FoodBlockEntity(ModBlocks.CUTTING_BOARD_ENTITY, pos, state), CUTTING_BOARD).build());

	private static final ResourceKey<Block> BLENDER_KEY = ResourceKey.create(Registries.BLOCK, JEConfections.id("blender"));
	private static final ResourceKey<Item> BLENDER_ITEM_KEY = ResourceKey.create(Registries.ITEM, JEConfections.id("blender"));

	public static final Block BLENDER = Registry.register(BuiltInRegistries.BLOCK, BLENDER_KEY, new BlenderBlock(BlockBehaviour.Properties.of()
			.setId(BLENDER_KEY)
			.mapColor(MapColor.STONE)
			.sound(BlockSoundSets.COPPER)
			.strength(1.5F)
			.noOcclusion()));

	public static final Item BLENDER_ITEM = Registry.register(BuiltInRegistries.ITEM, BLENDER_ITEM_KEY,
			new BlockItem(BLENDER, new Item.Properties().setId(BLENDER_ITEM_KEY).useBlockDescriptionPrefix()));

	public static final BlockEntityType<BlenderBlockEntity> BLENDER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEConfections.id("blender"), FabricBlockEntityTypeBuilder.create(BlenderBlockEntity::new, BLENDER).build());

	public static final MenuType<BlenderMenu> BLENDER_MENU = Registry.register(BuiltInRegistries.MENU, JEConfections.id("blender"),
			new MenuType<>(BlenderMenu::new, FeatureFlags.VANILLA_SET));

	/** Vanilla's beehive sound, played faster: see sounds.json. */
	public static final SoundEvent BLENDER_SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT, JEConfections.id("block.blender.blend"),
			SoundEvent.createVariableRangeEvent(JEConfections.id("block.blender.blend")));

	public static final BlockEntityType<CabinetBlockEntity> CABINET_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
			JEConfections.id("cabinet"), FabricBlockEntityTypeBuilder.create(CabinetBlockEntity::new, Counters.storageBlocks().toArray(Block[]::new)).build());

	public static final MenuType<StorageMenu> STORAGE_MENU = Registry.register(BuiltInRegistries.MENU, JEConfections.id("storage"),
			new ExtendedMenuType<>(StorageMenu::new, ByteBufCodecs.registry(Registries.BLOCK)));

	private ModBlocks() {
	}

	private static Block placedFood(String name, VoxelShape shape, MapColor color, ResourceKey<BlockSoundSet> sounds) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, JEConfections.id(name));
		// No loot table: the block entity drops the food.
		return Registry.register(BuiltInRegistries.BLOCK, key, new PlacedFoodBlock(shape, BlockBehaviour.Properties.of()
				.setId(key)
				.mapColor(color)
				.sound(sounds)
				.instabreak()
				.noOcclusion()
				.noLootTable()
				.pushReaction(PushReaction.POPPED)));
	}

	/** Loads this class, which registers everything above, and lets players place bowls and jars. */
	public static void initialize() {
		UseBlockCallback.EVENT.register(PlacedFoodBlock::place);
	}
}
