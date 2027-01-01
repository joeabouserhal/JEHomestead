package com.jehomestead.gametest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.BlenderMenu;
import com.jehomestead.block.Chests;
import com.jehomestead.block.Counters;
import com.jehomestead.block.FoodHolderBlock;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageTier;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.ItemUsedOnLocationTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What vanilla does with its own blocks and items also works with those of this mod. */
public class VanillaRulesGameTests {
	private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
	private static final BlockPos ABOVE = FLOOR.above();

	@GameTest
	public void bakedGoodsCompostLikeVanillas(GameTestHelper helper) {
		Stream.of(ModItems.BREAD_SLICE, ModItems.TOAST, ModItems.BAGUETTE, ModItems.CROISSANT, ModItems.JAM_COOKIE, ModItems.CHORUS_TART, ModItems.GLOW_BERRY_MUFFIN,
				ModItems.CAKE_SLICE, ModItems.APPLE_PIE_SLICE, ModItems.FRIES, ModItems.POPCORN, ModItems.COOKED_RICE)
				.forEach(item -> sameCompost(helper, item, Items.BREAD));
		Stream.of(ModItems.RAW_FRIES, ModItems.RAW_HASH_BROWN, ModItems.TOMATO).forEach(item -> sameCompost(helper, item, Items.POTATO));
		Sliceable.ALL.stream().filter(good -> good.whole() != ModItems.RABBIT_POT_PIE).forEach(good -> {
			sameCompost(helper, good.whole(), Items.CAKE);
			sameCompost(helper, good.slice(), Items.BREAD);
		});

		for (Item item : List.of(ModItems.RABBIT_POT_PIE, ModItems.RABBIT_POT_PIE_SLICE, ModItems.BACON, ModItems.COD_FILLET, ModItems.CHEESE, ModItems.BUTTER,
				ModItems.PLUM_JAM, ModItems.ORANGE_JUICE, ModItems.HAMBURGER, ModItems.TOMATO_SOUP)) {
			helper.assertTrue(!new ItemStack(item).has(DataComponents.COMPOSTABLE), item + " should not be composted");
		}

		helper.succeed();
	}

	private static void sameCompost(GameTestHelper helper, Item item, Item vanilla) {
		helper.assertValueEqual(new ItemStack(item).get(DataComponents.COMPOSTABLE), new ItemStack(vanilla).get(DataComponents.COMPOSTABLE), "compost from " + item);
	}

	@GameTest
	public void woodenBlocksBurn(GameTestHelper helper) {
		sameFuel(helper, ModBlocks.FURNITURE_WORKBENCH, Items.CRAFTING_TABLE);
		sameFuel(helper, ModBlocks.GLASS_CUTTER, Items.CRAFTING_TABLE);
		sameFuel(helper, ModBlocks.CUTTING_BOARD, Items.OAK_SLAB);
		wooden(helper, ModBlocks.BREAD_BASKET, true);
		List.of(ModBlocks.FURNITURE_WORKBENCH, ModBlocks.GLASS_CUTTER, ModBlocks.CUTTING_BOARD).forEach(block -> wooden(helper, block, true));

		for (Tableware.Wooden wood : Tableware.WOODEN) {
			boolean burns = wood.counter().planks().defaultBlockState().ignitedByLava();

			for (Block block : List.of(wood.plate(), wood.tray())) {
				wooden(helper, block, burns);
				sameFuel(helper, block, burns ? Items.OAK_SLAB : Items.CRIMSON_SLAB);
			}
		}

		Counters.blocks().forEach(block -> helper.assertValueEqual(block.defaultBlockState().instrument(), NoteBlockInstrument.BASS, "sound under " + block));

		for (Chests.Chest chest : Chests.ALL) {
			wooden(helper, chest.block(), chest.tier() != StorageTier.NETHERITE);
			helper.assertTrue(!new ItemStack(chest.block()).has(DataComponents.COOKING_FUEL), chest.block() + " should not be fuel");
		}

		helper.succeed();
	}

	private static void wooden(GameTestHelper helper, Block block, boolean burns) {
		BlockState state = block.defaultBlockState();
		helper.assertValueEqual(state.ignitedByLava(), burns, block + " next to lava");
		helper.assertValueEqual(state.instrument(), NoteBlockInstrument.BASS, "sound under " + block);
	}

	private static void sameFuel(GameTestHelper helper, Block block, Item vanilla) {
		// Neither has any if it doesn't burn.
		helper.assertTrue(Objects.equals(new ItemStack(block).get(DataComponents.COOKING_FUEL), new ItemStack(vanilla).get(DataComponents.COOKING_FUEL)), "fuel from " + block);
	}

	@GameTest
	public void tagsHoldFoods(GameTestHelper helper) {
		Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, ABOVE);

		for (Item fish : List.of(ModItems.RAW_COD_FILLET, ModItems.COD_FILLET, ModItems.RAW_SALMON_SLICE, ModItems.SALMON_SLICE)) {
			helper.assertTrue(wolf.isFood(new ItemStack(fish)), "wolves should eat " + fish);
			helper.assertTrue(new ItemStack(fish).is(ItemTags.NAUTILUS_FOOD), "nautiluses should eat " + fish);
		}

		helper.assertTrue(new ItemStack(ModItems.BAGUETTE).is(ConventionalItemTags.BREAD_FOODS) && new ItemStack(ModItems.JAM_COOKIE).is(ConventionalItemTags.COOKIE_FOODS)
				&& new ItemStack(ModItems.APPLE_PIE).is(ConventionalItemTags.PIE_FOODS) && new ItemStack(ModItems.TOMATO_SOUP).is(ConventionalItemTags.SOUP_FOODS)
				&& new ItemStack(ModItems.PIZZA).is(ConventionalItemTags.EDIBLE_WHEN_PLACED_FOODS)
				&& new ItemStack(ModItems.ORANGE_JUICE).is(ConventionalItemTags.DRINK_CONTAINING_BOTTLE), "the shared tags should have foods of this mod");
		BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(JEHomestead.MOD_ID)).map(ItemStack::new)
				.forEach(stack -> helper.assertValueEqual(stack.is(ConventionalItemTags.FOODS) || stack.is(ConventionalItemTags.DRINKS),
						FoodHolderBlock.isEdible(stack) || Sliceable.of(stack) != null, stack + " in the shared tags"));
		helper.succeed();
	}

	/** The game looks up in tags what stops rain and water. They have to agree with the size of each block, as they do for vanilla's. */
	@GameTest
	@SuppressWarnings("deprecation")
	public void solidBlocksHaveTags(GameTestHelper helper) {
		List<Block> blocks = BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(JEHomestead.MOD_ID)).toList();
		helper.assertTrue(blocks.size() > 500, "only " + blocks.size() + " blocks");

		for (Block block : blocks) {
			BlockState state = block.defaultBlockState();
			boolean solid = state.isSolid();

			for (TagKey<Block> tag : List.of(BlockTags.BLOCKS_MOTION, BlockTags.BLOCKS_FLUID_FLOW, BlockTags.BLOCKS_MOTION_IN_HEIGHTMAP, BlockTags.ENTITIES_CAN_TELEPORT_TO)) {
				helper.assertValueEqual(state.is(tag), solid, block + " in " + tag.location());
			}

			// Like ladders, the rail stays where it is.
			helper.assertValueEqual(state.is(BlockTags.WASHED_AWAY_BY_FLUIDS), !solid && !(block instanceof LiquidBlockContainer) && block != ModBlocks.UTENSIL_RAIL || block == ModBlocks.CHURCH_CANDLE, block + " washed away by water");
		}

		Windows.ALL.forEach(window -> helper.assertTrue(!window.block().defaultBlockState().isSuffocating(helper.getLevel(), helper.absolutePos(ABOVE)), "nobody should suffocate in " + window.block()));

		helper.succeed();
	}

	@GameTest
	public void roofsKeepRainOut(GameTestHelper helper) {
		for (Block block : List.of(Windows.of(Windows.Shape.BLOCK, WindowDesign.values()[0]).getFirst().block(), Counters.ALL.getFirst().plain(), ModBlocks.FRIDGE, ModPlants.FRUITS.getFirst().leaves())) {
			helper.assertTrue(Heightmap.Types.MOTION_BLOCKING.isOpaque().test(block.defaultBlockState()), "rain falls through " + block);
		}

		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void waterWashesPlantsAway(GameTestHelper helper) {
		Vegetable vegetable = ModPlants.VEGETABLES.getFirst();
		BlockPos wild = ABOVE.east(2);
		helper.setBlock(FLOOR, Blocks.FARMLAND);
		helper.setBlock(FLOOR.east(), Blocks.STONE);
		helper.setBlock(FLOOR.east(2), Blocks.GRASS_BLOCK);
		// Otherwise all of the water runs down the sides.
		helper.setBlock(ABOVE.east().north(), Blocks.STONE);
		helper.setBlock(ABOVE.east().south(), Blocks.STONE);
		helper.setBlock(ABOVE, vegetable.crop());
		helper.setBlock(wild, vegetable.wild());
		helper.setBlock(ABOVE.east(), Blocks.WATER);
		helper.succeedWhen(() -> {
			helper.assertBlockPresent(Blocks.WATER, ABOVE);
			helper.assertBlockPresent(Blocks.WATER, wild);
			helper.assertItemEntityPresent(vegetable.seeds(), ABOVE, 5);
		});
	}

	@GameTest
	public void beesLikeCherryTrees(GameTestHelper helper) {
		for (Fruit fruit : ModPlants.FRUITS) {
			helper.assertValueEqual(fruit.leaves().defaultBlockState().is(BlockTags.BEE_ATTRACTIVE), fruit.treeLeaves() == Blocks.CHERRY_LEAVES, "bees like " + fruit.leaves());
			helper.assertValueEqual(new ItemStack(fruit.leaves()).is(ItemTags.BEE_FOOD), fruit.treeLeaves() == Blocks.CHERRY_LEAVES, "bees eat " + fruit.leaves());
		}

		helper.succeed();
	}

	@GameTest
	public void jukeboxesPlayFromChests(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.JUKEBOX);

		for (Chests.Chest chest : Chests.ALL) {
			helper.setBlock(ABOVE, chest.block());
			helper.assertTrue(JukeboxBlockEntity.isInPlaylistMode(helper.getLevel(), helper.absolutePos(FLOOR)), chest.block() + " above a jukebox");
			helper.assertTrue(chest.block().defaultBlockState().is(BlockTags.CATS_CAN_SIT_ON), "cats should sit on " + chest.block());
			helper.setBlock(ABOVE, Blocks.AIR);
		}

		helper.succeed();
	}

	/** One farmer for each vegetable that grows on farmland. Its own behavior harvests, and what falls is picked up. */
	@GameTest(maxTicks = 200)
	public void farmersHarvestVegetables(GameTestHelper helper) {
		List<Vegetable> vegetables = ModPlants.VEGETABLES.stream().filter(vegetable -> !vegetable.growsInWater()).toList();
		List<Villager> farmers = vegetables.stream().map(vegetable -> {
			int index = vegetables.indexOf(vegetable);
			BlockPos soil = new BlockPos(1 + index % 3 * 3, 1, 1 + index / 3 * 3);
			helper.setBlock(soil, Blocks.FARMLAND);
			helper.setBlock(soil.above(), vegetable.crop().defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
			Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, soil.above());
			villager.setVillagerData(villager.getVillagerData().withProfession(helper.getLevel().registryAccess(), VillagerProfession.FARMER));
			villager.getBrain().setMemory(MemoryModuleType.SECONDARY_JOB_SITE, List.of(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(soil))));
			HarvestFarmland work = new HarvestFarmland();
			long time = helper.getLevel().getGameTime();
			helper.assertTrue(work.tryStart(helper.getLevel(), villager, time), "nothing to harvest for the farmer of " + vegetable.name());
			work.tickOrStop(helper.getLevel(), villager, time + 1);
			helper.assertTrue(helper.getBlockState(soil.above()).isAir(), vegetable.name() + " was not harvested");
			return villager;
		}).toList();

		helper.succeedWhen(() -> {
			for (int i = 0; i < farmers.size(); i++) {
				Item food = vegetables.get(i).food();
				helper.assertTrue(farmers.get(i).getInventory().countItem(food) > 0, "the farmer left " + food);
				helper.assertValueEqual(new ItemStack(food).get(DataComponents.VILLAGER_FOOD), new ItemStack(Items.CARROT).get(DataComponents.VILLAGER_FOOD), "food for villagers");
			}

			helper.assertTrue(farmers.getFirst().wantsToPickUp(helper.getLevel(), new ItemStack(ModItems.RICE)), "farmers should pick up rice");
		});
	}

	@GameTest
	public void drinksCountAsCrafted(GameTestHelper helper) {
		helper.setBlock(ABOVE, ModBlocks.BLENDER);
		BlenderBlockEntity blender = helper.getBlockEntity(ABOVE, BlenderBlockEntity.class);
		ServerPlayer player = player(helper);
		BlenderMenu menu = new BlenderMenu(1, player.getInventory(), blender, new SimpleContainerData(1));
		Stat<Item> crafted = Stats.ITEM_CRAFTED.get(ModItems.ORANGE_JUICE);
		int before = player.getStats().getValue(crafted);
		blender.setItem(BlenderBlockEntity.RESULT, new ItemStack(ModItems.ORANGE_JUICE, 5));
		menu.clicked(BlenderBlockEntity.RESULT, 1, ContainerInput.PICKUP, player);
		helper.assertValueEqual(player.getStats().getValue(crafted) - before, 3, "crafted after taking half of five");
		menu.setCarried(ItemStack.EMPTY);

		// Only one of the two fits.
		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, slot == 0 ? new ItemStack(ModItems.ORANGE_JUICE, 15) : new ItemStack(Items.DIRT, 64));
		}

		menu.quickMoveStack(player, BlenderBlockEntity.RESULT);
		helper.assertValueEqual(player.getStats().getValue(crafted) - before, 4, "crafted after moving one more");
		helper.assertValueEqual(blender.getItem(BlenderBlockEntity.RESULT).getCount(), 1, "drinks left");
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void placingFoodCounts(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		ServerPlayer player = player(helper);
		player.setShiftKeyDown(true);
		// Any placed block reaches this goal now.
		AdvancementHolder goal = helper.getLevel().getServer().getAdvancements().get(Identifier.withDefaultNamespace("husbandry/plant_seed"));
		player.getAdvancements().getTriggerMapForType(CriteriaTriggers.PLACED_BLOCK).put(new PlayerAdvancements.TriggerInstanceKey(goal, "wheat"),
				new ItemUsedOnLocationTrigger.TriggerInstance(Optional.empty(), Optional.empty()));

		for (Item food : List.of(ModItems.TOMATO_SOUP, ModItems.PLUM_JAM, ModItems.APPLE_PIE)) {
			int before = player.getStats().getValue(Stats.ITEM_USED.get(food));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food));
			use(helper, player, FLOOR);
			helper.assertTrue(!helper.getBlockState(ABOVE).isAir(), food + " was not placed");
			helper.assertValueEqual(player.getStats().getValue(Stats.ITEM_USED.get(food)) - before, 1, "times used of " + food);
			helper.setBlock(ABOVE, Blocks.AIR);
		}

		helper.assertTrue(player.getAdvancements().getOrStartProgress(goal).isDone(), "placing food should count for goals");
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void saplingsGoInPots(GameTestHelper helper) {
		for (Fruit fruit : ModPlants.FRUITS) {
			helper.setBlock(ABOVE, Blocks.FLOWER_POT);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(fruit.sapling()));
			helper.useBlock(ABOVE, player);
			helper.assertBlockPresent(fruit.pottedSapling(), ABOVE);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "the sapling was not used up");
			BlockState potted = helper.getBlockState(ABOVE);
			helper.assertTrue(potted.is(BlockTags.FLOWER_POTS) && ((FlowerPotBlock) potted.getBlock()).getPotted() == fruit.sapling(), "pot of " + fruit.name());
			helper.assertTrue(!potted.getBlock().getName().getString().startsWith("block."), "the pot of " + fruit.name() + " has no name");
			List<Item> drops = Block.getDrops(potted, helper.getLevel(), helper.absolutePos(ABOVE), null, null, ItemStack.EMPTY).stream().map(ItemStack::getItem).toList();
			helper.assertValueEqual(drops, List.of(Items.FLOWER_POT, fruit.sapling().asItem()), "drops");
			helper.useBlock(ABOVE, player);
			helper.assertBlockPresent(Blocks.FLOWER_POT, ABOVE);
			helper.assertTrue(player.getInventory().countItem(fruit.sapling().asItem()) == 1, "the sapling should come back out");
		}

		helper.succeed();
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
		return player;
	}

	private static void use(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos clicked = helper.absolutePos(pos);
		UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atBottomCenterOf(clicked.above()), Direction.UP, clicked, false));
	}
}
