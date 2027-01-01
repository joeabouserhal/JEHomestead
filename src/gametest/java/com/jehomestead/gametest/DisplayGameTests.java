package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.BreadBasketBlock;
import com.jehomestead.block.CakeStandBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.DisplayBlockEntity;
import com.jehomestead.block.DisplayCaseBlock;
import com.jehomestead.block.DrinksRackBlock;
import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class DisplayGameTests {
	private static final BlockPos POS = new BlockPos(3, 2, 3);

	/** Every place is where the player points, whichever way the case is turned. */
	@GameTest
	public void casesHoldStacks(GameTestHelper helper) {
		List<Item> foods = List.of(Items.BREAD, ModItems.APPLE_PIE, Items.MUSHROOM_STEW, Items.CAKE);

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			DisplayBlockEntity display = displayCase(helper, facing);
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);

			for (int place = 0; place < DisplayCaseBlock.PLACES; place++) {
				int max = new ItemStack(foods.get(place)).getMaxStackSize();
				hold(player, foods.get(place), max);
				use(helper, player, facing, place);
				helper.assertTrue(player.getMainHandItem().isEmpty(), "the hand still holds " + player.getMainHandItem());
				assertStack(helper, display.getItem(place), foods.get(place), max);
			}

			for (int place = 0; place < DisplayCaseBlock.PLACES; place++) {
				use(helper, player, facing, place);
				helper.assertTrue(display.getItem(place).isEmpty() && display.count() == DisplayCaseBlock.PLACES - 1 - place, "place " + place + " was not emptied");
				assertStack(helper, player.getMainHandItem(), foods.get(place), new ItemStack(foods.get(place)).getMaxStackSize());
				player.getInventory().clearContent();
			}
		}

		helper.succeed();
	}

	@GameTest
	public void casesFillUpAndSwap(GameTestHelper helper) {
		DisplayBlockEntity display = displayCase(helper, Direction.SOUTH);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		hold(player, Items.BREAD, 40);
		use(helper, player, Direction.SOUTH, 0);
		hold(player, Items.BREAD, 40);
		use(helper, player, Direction.SOUTH, 0);
		assertStack(helper, display.getItem(0), Items.BREAD, 64);
		assertStack(helper, player.getMainHandItem(), Items.BREAD, 16);
		use(helper, player, Direction.SOUTH, 0);
		assertStack(helper, player.getMainHandItem(), Items.BREAD, 16);

		hold(player, ModItems.PRETZEL, 5);
		use(helper, player, Direction.SOUTH, 0);
		assertStack(helper, display.getItem(0), ModItems.PRETZEL, 5);
		assertStack(helper, player.getMainHandItem(), Items.BREAD, 64);

		for (Item item : List.of(Items.STICK, ModItems.KNIFE, ModItems.FLOUR)) {
			hold(player, item, 1);
			use(helper, player, Direction.SOUTH, 1);
			helper.assertTrue(display.getItem(1).isEmpty() && player.getMainHandItem().is(item), item + " is no food to show");
		}

		// In creative mode, the hand keeps its food, and what was shown isn't lost either.
		Player creative = helper.makeMockPlayer(GameType.CREATIVE);
		creative.getAbilities().instabuild = true;
		hold(creative, Items.COOKIE, 3);
		use(helper, creative, Direction.SOUTH, 0);
		assertStack(helper, display.getItem(0), Items.COOKIE, 3);
		assertStack(helper, creative.getMainHandItem(), Items.COOKIE, 3);
		helper.assertValueEqual(creative.getInventory().countItem(ModItems.PRETZEL), 5, "pretzels given back");
		helper.succeed();
	}

	@GameTest(maxTicks = 200)
	public void worksWithHoppers(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.HOPPER);
		DisplayBlockEntity display = displayCase(helper, Direction.SOUTH);
		helper.setBlock(POS.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		HopperBlockEntity from = helper.getBlockEntity(POS.west(), HopperBlockEntity.class);
		from.setItem(0, new ItemStack(Items.STONE, 2));
		from.setItem(1, new ItemStack(ModItems.DOUGHNUT, 3));
		HopperBlockEntity below = helper.getBlockEntity(POS.below(), HopperBlockEntity.class);
		helper.succeedWhen(() -> {
			helper.assertValueEqual(below.countItem(ModItems.DOUGHNUT), 3, "doughnuts that went through");
			helper.assertTrue(display.isEmpty() && from.countItem(Items.STONE) == 2, "stone doesn't belong in there");
		});
	}

	/** Each place takes one, so the seventh waits in the hopper. */
	@GameTest(maxTicks = 200)
	public void racksWorkWithHoppers(GameTestHelper helper) {
		DisplayBlockEntity rack = hang(helper, Counters.ALL.getFirst().drinksRack(), Direction.SOUTH);
		helper.setBlock(POS.above(), Blocks.HOPPER);
		HopperBlockEntity from = helper.getBlockEntity(POS.above(), HopperBlockEntity.class);
		from.setItem(0, new ItemStack(Items.BREAD));
		from.setItem(1, new ItemStack(ModItems.ORANGE_JUICE, 7));
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(rack.count() == DrinksRackBlock.PLACES && from.countItem(ModItems.ORANGE_JUICE) == 1 && from.countItem(Items.BREAD) == 1, "drinks on the rack: " + rack.count());
			helper.setBlock(POS.below(), Blocks.HOPPER);
		});
		helper.runAfterDelay(190, () -> {
			helper.assertValueEqual(helper.getBlockEntity(POS.below(), HopperBlockEntity.class).countItem(ModItems.ORANGE_JUICE), 7, "drinks that went through");
			helper.succeed();
		});
	}

	@GameTest
	public void comparatorsReadCases(GameTestHelper helper) {
		DisplayBlockEntity display = displayCase(helper, Direction.SOUTH);
		assertSignal(helper, 0);
		display.setItem(3, new ItemStack(Items.BREAD));
		assertSignal(helper, 1);

		for (int place = 0; place < DisplayCaseBlock.PLACES; place++) {
			display.setItem(place, new ItemStack(Items.BREAD, 64));
		}

		assertSignal(helper, 15);
		helper.succeed();
	}

	@GameTest
	public void casesJoin(GameTestHelper helper) {
		Block oak = Counters.ALL.getFirst().displayCase();
		Block birch = Counters.ALL.get(2).displayCase();

		for (int x = 1; x < 7; x++) {
			helper.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
		}

		// The player looks north, so left is west.
		place(helper, oak, 1, Direction.NORTH);
		assertJoined(helper, 1, false, false);
		place(helper, oak, 3, Direction.NORTH);
		place(helper, oak, 2, Direction.NORTH);
		assertJoined(helper, 1, false, true);
		assertJoined(helper, 2, true, true);
		assertJoined(helper, 3, true, false);
		place(helper, birch, 4, Direction.NORTH);
		assertJoined(helper, 3, true, false);
		assertJoined(helper, 4, false, false);
		place(helper, birch, 5, Direction.SOUTH);
		assertJoined(helper, 4, false, false);

		DisplayBlockEntity last = helper.getBlockEntity(new BlockPos(3, 2, 3), DisplayBlockEntity.class);
		last.setItem(2, new ItemStack(Items.BREAD, 9));
		helper.destroyBlock(new BlockPos(2, 2, 3));
		assertJoined(helper, 1, false, false);
		assertJoined(helper, 3, false, false);
		assertStack(helper, helper.getBlockEntity(new BlockPos(3, 2, 3), DisplayBlockEntity.class).getItem(2), Items.BREAD, 9);
		helper.succeed();
	}

	@GameTest
	public void basketsHoldAMix(GameTestHelper helper) {
		DisplayBlockEntity basket = basket(helper);
		assertSignal(helper, 0);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		List<Item> foods = List.of(Items.BREAD, ModItems.CROISSANT, Items.BREAD, ModItems.BANANA_BREAD, Items.COOKIE, Items.APPLE);

		for (Item item : List.of(Items.CAKE, ModItems.APPLE_PIE, ModItems.CORNBREAD, ModItems.PIZZA, Items.MUSHROOM_STEW, Items.STONE)) {
			hold(player, item, 1);
			helper.useBlock(POS, player);
			helper.assertTrue(basket.isEmpty(), item + " doesn't fit in a basket");
		}

		for (Item food : foods) {
			hold(player, food, 2);
			helper.useBlock(POS, player);
			assertStack(helper, player.getMainHandItem(), food, 1);
		}

		for (int place = 0; place < foods.size(); place++) {
			assertStack(helper, basket.getItem(place), foods.get(place), 1);
		}

		helper.useBlock(POS, player);
		helper.assertTrue(basket.count() == BreadBasketBlock.PLACES, "there is no room for a seventh");
		assertSignal(helper, 15);
		player.getInventory().clearContent();
		helper.useBlock(POS, player);
		assertStack(helper, player.getMainHandItem(), Items.APPLE, 1);
		player.getInventory().clearContent();
		player.setShiftKeyDown(true);
		helper.useBlock(POS, player);
		helper.assertTrue(basket.isEmpty() && player.getInventory().countItem(Items.BREAD) == 2 && player.getInventory().countItem(ModItems.CROISSANT) == 1
				&& player.getInventory().countItem(ModItems.BANANA_BREAD) == 1 && player.getInventory().countItem(Items.COOKIE) == 1, "everything should be taken");
		helper.succeed();
	}

	/** Three drinks or jars on each shelf, whichever way the rack is turned. */
	@GameTest
	public void racksHoldDrinks(GameTestHelper helper) {
		List<Item> drinks = List.of(ModItems.ORANGE_JUICE, ModItems.BANANA_SMOOTHIE, Items.HONEY_BOTTLE, ModItems.PLUM_JAM, ModItems.LIMONADA, ModItems.SWEET_BERRY_JAM);

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			DisplayBlockEntity rack = hang(helper, Counters.ALL.getFirst().drinksRack(), facing);
			fillAndEmpty(helper, rack, facing, 3, drinks);
		}

		DisplayBlockEntity rack = hang(helper, Counters.ALL.getFirst().drinksRack(), Direction.SOUTH);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (Item item : List.of(Items.BREAD, Items.MUSHROOM_STEW, Items.GLASS_BOTTLE, Items.POTION, ModItems.APPLE_PIE, Items.STICK)) {
			hold(player, item, 1);
			use(helper, player, Direction.SOUTH, 3, 2, 0);
			helper.assertTrue(rack.isEmpty() && player.getMainHandItem().is(item), item + " doesn't belong on a drinks rack");
		}

		helper.succeed();
	}

	@GameTest
	public void railsHoldAnything(GameTestHelper helper) {
		List<Item> things = List.of(ModItems.KNIFE, Items.IRON_SHOVEL, Items.BREAD, Items.LANTERN);

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			fillAndEmpty(helper, hang(helper, ModBlocks.UTENSIL_RAIL, facing), facing, 4, things);
		}

		DisplayBlockEntity rail = hang(helper, ModBlocks.UTENSIL_RAIL, Direction.SOUTH);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack knife = new ItemStack(ModItems.KNIFE);
		knife.setDamageValue(7);
		player.setItemInHand(InteractionHand.MAIN_HAND, knife.copy());
		use(helper, player, Direction.SOUTH, 4, 1, 0);
		hold(player, Items.CARROT, 5);
		use(helper, player, Direction.SOUTH, 4, 1, 0);
		assertStack(helper, rail.getItem(1), Items.CARROT, 1);
		assertStack(helper, player.getMainHandItem(), Items.CARROT, 4);
		helper.assertTrue(player.getInventory().contains(stack -> ItemStack.matches(stack, knife)), "the knife should come back as it was");
		assertSignal(helper, 4);
		helper.succeed();
	}

	private static void fillAndEmpty(GameTestHelper helper, DisplayBlockEntity display, Direction facing, int columns, List<Item> items) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (int place = 0; place < items.size(); place++) {
			hold(player, items.get(place), 1);
			use(helper, player, facing, columns, place % columns, place / columns);
			assertStack(helper, display.getItem(place), items.get(place), 1);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "the hand still holds " + player.getMainHandItem());
			// There is only room for one.
			hold(player, items.get(place), 1);
			use(helper, player, facing, columns, place % columns, place / columns);
			assertStack(helper, display.getItem(place), items.get(place), 1);
			assertStack(helper, player.getMainHandItem(), items.get(place), 1);
		}

		assertSignal(helper, 15);
		DisplayBlockEntity loaded = (DisplayBlockEntity) reload(helper, display);

		for (int place = 0; place < items.size(); place++) {
			assertStack(helper, loaded.getItem(place), items.get(place), 1);
			player.getInventory().clearContent();
			use(helper, player, facing, columns, place % columns, place / columns);
			assertStack(helper, player.getMainHandItem(), items.get(place), 1);
			helper.assertTrue(display.getItem(place).isEmpty(), "place " + place + " was not emptied");
		}

		display.setItem(0, new ItemStack(items.getFirst()));
		assertDrops(helper, display.getBlockState().getBlock(), 2, items.getFirst());
	}

	/** Side by side on a wall, also next to a cabinet. */
	@GameTest
	public void wallPiecesContinueARow(GameTestHelper helper) {
		Counters.Counter oak = Counters.ALL.getFirst();
		List<Block> pieces = List.of(oak.wallCabinet(), ModBlocks.RANGE_HOOD, oak.drinksRack(), ModBlocks.UTENSIL_RAIL);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setYRot(Direction.NORTH.toYRot());

		for (int first = 0; first < pieces.size(); first++) {
			helper.setBlock(new BlockPos(1, 3, 2), Blocks.STONE);
			hang(helper, player, pieces.get(first), new BlockPos(1, 3, 2), Direction.SOUTH);

			for (int next = 1; next < pieces.size(); next++) {
				hang(helper, player, pieces.get((first + next) % 4), new BlockPos(next, 3, 3), Direction.EAST);
			}

			for (int x = 1; x <= 4; x++) {
				BlockState state = helper.getBlockState(new BlockPos(x, 3, 3));
				helper.assertTrue(state.is(pieces.get((first + x - 1) % 4)) && state.getValue(DisplayCaseBlock.FACING) == Direction.SOUTH, "place " + x + " has " + state);
			}

			for (int x = 1; x <= 4; x++) {
				helper.setBlock(new BlockPos(x, 3, 3), Blocks.AIR);
			}
		}

		player.discard();
		helper.succeed();
	}

	private static void hang(GameTestHelper helper, ServerPlayer player, Block block, BlockPos clicked, Direction side) {
		BlockPos pos = helper.absolutePos(clicked);
		ItemStack stack = new ItemStack(block);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false)));
	}

	/** The same rules as on a plate. */
	@GameTest
	public void standsServeWholeGoods(GameTestHelper helper) {
		FoodBlockEntity stand = stand(helper);

		for (Sliceable good : Sliceable.ALL) {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			hold(player, good.whole(), 1);
			helper.useBlock(POS, player);
			assertStack(helper, stand.getFood(), good.whole(), 1);
			hold(player, good.whole(), 1);
			player.getFoodData().setFoodLevel(1);
			helper.useBlock(POS, player);
			helper.assertValueEqual(stand.getSlicesLeft(), good.slices() - 1, "slices left of " + good.whole());
			hold(player, ModItems.KNIFE, 1);
			helper.useBlock(POS, player);
			helper.assertValueEqual(player.getInventory().countItem(good.slice()), 1, "slices cut from " + good.whole());
			player.getInventory().clearContent();
			player.setShiftKeyDown(true);
			helper.useBlock(POS, player);
			assertStack(helper, player.getMainHandItem(), good.slice(), good.slices() - 2);
			helper.assertTrue(stand.getFood().isEmpty(), "the stand should be empty");
		}

		helper.succeed();
	}

	@GameTest
	public void standsHoldPiles(GameTestHelper helper) {
		FoodBlockEntity stand = stand(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		hold(player, ModItems.DOUGHNUT, 6);

		for (int i = 0; i < 6; i++) {
			helper.useBlock(POS, player);
		}

		assertStack(helper, stand.getFood(), ModItems.DOUGHNUT, CakeStandBlock.PILE);
		assertStack(helper, player.getMainHandItem(), ModItems.DOUGHNUT, 2);
		player.getInventory().clearContent();
		helper.useBlock(POS, player);
		assertStack(helper, stand.getFood(), ModItems.DOUGHNUT, 3);
		assertStack(helper, player.getMainHandItem(), ModItems.DOUGHNUT, 1);
		hold(player, Items.COOKIE, 1);
		helper.useBlock(POS, player);
		assertStack(helper, stand.getFood(), ModItems.DOUGHNUT, 3);
		assertStack(helper, player.getMainHandItem(), Items.COOKIE, 1);
		player.getInventory().clearContent();
		player.setShiftKeyDown(true);
		helper.useBlock(POS, player);
		helper.assertTrue(stand.getFood().isEmpty(), "sneaking should take all");
		assertStack(helper, player.getMainHandItem(), ModItems.DOUGHNUT, 3);
		helper.succeed();
	}

	/** Each time, the block and all food drop once. */
	@GameTest
	public void breakingDropsEverythingOnce(GameTestHelper helper) {
		DisplayBlockEntity display = displayCase(helper, Direction.SOUTH);
		display.setItem(0, new ItemStack(Items.BREAD, 64));
		display.setItem(3, new ItemStack(ModItems.APPLE_PIE, 2));
		assertDrops(helper, Counters.ALL.getFirst().displayCase(), 67, Items.BREAD, ModItems.APPLE_PIE);

		DisplayBlockEntity basket = basket(helper);
		basket.setItem(0, new ItemStack(Items.BREAD));
		basket.setItem(5, new ItemStack(Items.COOKIE));
		assertDrops(helper, ModBlocks.BREAD_BASKET, 3, Items.BREAD, Items.COOKIE);

		FoodBlockEntity stand = stand(helper);
		stand.setFood(new ItemStack(ModItems.BROWNIE, 4));
		assertDrops(helper, ModBlocks.CAKE_STAND, 5, ModItems.BROWNIE);
		helper.succeed();
	}

	@GameTest
	public void foodIsSaved(GameTestHelper helper) {
		DisplayBlockEntity display = displayCase(helper, Direction.SOUTH);
		display.setItem(1, new ItemStack(Items.BREAD, 64));
		DisplayBlockEntity loaded = (DisplayBlockEntity) reload(helper, display);
		assertStack(helper, loaded.getItem(1), Items.BREAD, 64);
		helper.assertValueEqual(loaded.count(), 1, "places in use after loading");

		DisplayBlockEntity basket = basket(helper);
		basket.setItem(4, new ItemStack(ModItems.PRETZEL));
		assertStack(helper, ((DisplayBlockEntity) reload(helper, basket)).getItem(4), ModItems.PRETZEL, 1);

		FoodBlockEntity stand = stand(helper);
		stand.setFood(new ItemStack(ModItems.PRETZEL, 3));
		assertStack(helper, ((FoodBlockEntity) reload(helper, stand)).getFood(), ModItems.PRETZEL, 3);
		helper.succeed();
	}

	private static BlockEntity reload(GameTestHelper helper, BlockEntity saved) {
		var registries = helper.getLevel().registryAccess();
		return BlockEntity.loadStatic(saved.getBlockPos(), saved.getBlockState(), saved.saveWithFullMetadata(registries), registries);
	}

	private static DisplayBlockEntity displayCase(GameTestHelper helper, Direction facing) {
		helper.setBlock(POS, Counters.ALL.getFirst().displayCase().defaultBlockState().setValue(DisplayCaseBlock.FACING, facing));
		return helper.getBlockEntity(POS, DisplayBlockEntity.class);
	}

	private static DisplayBlockEntity hang(GameTestHelper helper, Block block, Direction facing) {
		helper.setBlock(POS, block.defaultBlockState().setValue(DisplayCaseBlock.FACING, facing));
		return helper.getBlockEntity(POS, DisplayBlockEntity.class);
	}

	private static DisplayBlockEntity basket(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.STONE);
		helper.setBlock(POS, ModBlocks.BREAD_BASKET);
		return helper.getBlockEntity(POS, DisplayBlockEntity.class);
	}

	private static FoodBlockEntity stand(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.STONE);
		helper.setBlock(POS, ModBlocks.CAKE_STAND);
		return helper.getBlockEntity(POS, FoodBlockEntity.class);
	}

	private static void hold(Player player, Item item, int count) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, count));
	}

	/** Points at the middle of a place on the front glass. */
	private static void use(GameTestHelper helper, Player player, Direction facing, int place) {
		use(helper, player, facing, 2, place % 2, place / 2);
	}

	private static void use(GameTestHelper helper, Player player, Direction facing, int columns, int column, int row) {
		Direction right = facing.getCounterClockWise();
		double aside = (column + 0.5) / columns - 0.5;
		BlockPos pos = helper.absolutePos(POS);
		Vec3 point = Vec3.atCenterOf(pos).add(facing.getStepX() * 0.43 + right.getStepX() * aside, row == 0 ? 0.3 : -0.1, facing.getStepZ() * 0.43 + right.getStepZ() * aside);
		helper.useBlock(POS, player, new BlockHitResult(point, facing, pos, false));
	}

	private static void place(GameTestHelper helper, Block block, int x, Direction looking) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(looking.toYRot());
		ItemStack stack = new ItemStack(block);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos floor = helper.absolutePos(new BlockPos(x, 1, 3));
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
		helper.assertBlockPresent(block, new BlockPos(x, 2, 3));
	}

	private static void assertJoined(GameTestHelper helper, int x, boolean left, boolean right) {
		BlockState state = helper.getBlockState(new BlockPos(x, 2, 3));
		helper.assertTrue(state.getValue(DisplayCaseBlock.LEFT) == left && state.getValue(DisplayCaseBlock.RIGHT) == right, "case at " + x + " is " + state);
	}

	private static void assertSignal(GameTestHelper helper, int signal) {
		helper.assertValueEqual(helper.getBlockState(POS).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(POS), Direction.NORTH), signal, "signal");
	}

	private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count) {
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "expected " + count + " " + item + " but found " + stack);
	}

	private static void assertDrops(GameTestHelper helper, Block block, int total, Item... foods) {
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM);
		helper.assertValueEqual(drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum(), total, "items dropped by " + block);
		helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(block.asItem())), block + " should drop itself");

		for (Item food : foods) {
			helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(food)), food + " should drop");
		}

		drops.forEach(ItemEntity::discard);
	}
}
