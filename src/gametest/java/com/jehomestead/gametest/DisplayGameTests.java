package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.BreadBasketBlock;
import com.jehomestead.block.CakeStandBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.DisplayBlockEntity;
import com.jehomestead.block.DisplayCaseBlock;
import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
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
		Direction right = facing.getCounterClockWise();
		double aside = place % 2 == 0 ? -0.25 : 0.25;
		BlockPos pos = helper.absolutePos(POS);
		Vec3 point = Vec3.atCenterOf(pos).add(facing.getStepX() * 0.43 + right.getStepX() * aside, place < 2 ? 0.3 : -0.1, facing.getStepZ() * 0.43 + right.getStepZ() * aside);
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
