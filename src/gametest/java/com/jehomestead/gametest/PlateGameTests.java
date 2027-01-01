package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PlacedFoodBlock;
import com.jehomestead.block.PlateBlock;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.TrayBlock;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class PlateGameTests {
	private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
	private static final BlockPos PLATE = FLOOR.above();

	@GameTest
	public void everyFoodCanBeServedAndTaken(GameTestHelper helper) {
		FoodBlockEntity plate = placePlate(helper);
		List<Item> foods = BuiltInRegistries.ITEM.stream()
				.filter(item -> new ItemStack(item).has(DataComponents.FOOD) && new ItemStack(item).has(DataComponents.CONSUMABLE) || Sliceable.of(new ItemStack(item)) != null)
				.filter(item -> !PlacedFoodGameTests.FOODS.containsKey(item) && !OtherMod.has(item))
				.toList();
		helper.assertTrue(ModItems.ALL.stream().allMatch(item -> foods.contains(item) || RecipeGameTests.NOT_EDIBLE.contains(item) || PlacedFoodGameTests.FOODS.containsKey(item)), "every edible JEHomestead item without a bowl or jar should be plate food");
		long vanilla = foods.stream().filter(item -> !ModItems.ALL.contains(item)).count();
		helper.assertTrue(vanilla > 30, "vanilla foods are missing, found only " + vanilla);

		for (Item food : foods) {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food, 1));
			helper.useBlock(PLATE, player);
			helper.assertTrue(plate.getFood().is(food) && plate.getFood().getCount() == 1, food + " was not served, plate has " + plate.getFood());
			helper.assertTrue(player.getMainHandItem().isEmpty(), food + " was not used up");
			// Without sneaking, whole goods are eaten in slices.
			player.setShiftKeyDown(Sliceable.of(plate.getFood()) != null);
			helper.useBlock(PLATE, player);
			helper.assertTrue(plate.getFood().isEmpty(), food + " was not taken");
			helper.assertValueEqual(player.getInventory().countItem(food), 1, "count of returned " + food);
		}

		helper.succeed();
	}

	/** Foods without a model still work, but show up as a flat sprite. New vanilla foods will fail here. */
	@GameTest
	public void everyFoodHasA3dModel(GameTestHelper helper) {
		List<String> missing = BuiltInRegistries.ITEM.stream()
				.filter(item -> !OtherMod.has(item) && (PlateBlock.canHold(new ItemStack(item)) || PlacedFoodBlock.forItem(new ItemStack(item)) != null))
				.map(item -> (PlateBlock.canHold(new ItemStack(item)) ? "plated/" : "placed/")
						+ BuiltInRegistries.ITEM.getKey(item).toString().replace(':', '/'))
				.filter(food -> getClass().getResource("/assets/jehomestead/items/" + food + ".json") == null
						|| getClass().getResource("/assets/jehomestead/models/block/" + food + ".json") == null)
				.toList();
		helper.assertTrue(missing.isEmpty(), "no 3D model for " + missing);
		helper.succeed();
	}

	/** Every plate and tray serves food and drops itself with it, also after saving. */
	@GameTest
	public void allTablewareHoldsFood(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		List<Block> all = Tableware.blocks().toList();
		helper.assertValueEqual(all.size(), 16 + 15 + 4 + 2 * 13, "plates and trays");

		for (Block block : all) {
			helper.setBlock(PLATE, block);
			FoodBlockEntity holder = (FoodBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(PLATE));
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SALMON_NIGIRI));
			helper.useBlock(PLATE, player);
			helper.assertTrue(holder != null && holder.getFood().is(ModItems.SALMON_NIGIRI), block + " should hold nigiri");
			assertReloaded(helper, holder, ModItems.SALMON_NIGIRI);
			helper.getLevel().destroyBlock(helper.absolutePos(PLATE), true);
			assertDropped(helper, block.asItem(), ModItems.SALMON_NIGIRI);
			helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
		}

		helper.succeed();
	}

	/** Side by side, also when they face opposite ways, but not in front of each other, in another wood, or placed while sneaking. */
	@GameTest
	public void traysJoin(GameTestHelper helper) {
		Block oak = Tableware.WOODEN.getFirst().tray();
		Block birch = Tableware.WOODEN.get(2).tray();

		for (int x = 1; x <= 5; x++) {
			for (int z = 1; z <= 5; z++) {
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}

		place(helper, oak, 1, 2, Direction.NORTH, false);
		place(helper, oak, 2, 2, Direction.SOUTH, false);
		place(helper, oak, 3, 2, Direction.NORTH, false);
		assertJoined(helper, 1, 2, false, true);
		assertJoined(helper, 2, 2, true, true);
		assertJoined(helper, 3, 2, true, false);
		place(helper, birch, 4, 2, Direction.NORTH, false);
		place(helper, oak, 2, 3, Direction.NORTH, false);
		place(helper, oak, 3, 3, Direction.NORTH, true);
		place(helper, oak, 4, 3, Direction.EAST, false);
		assertJoined(helper, 3, 2, true, false);
		assertJoined(helper, 4, 2, false, false);
		assertJoined(helper, 2, 3, false, false);
		assertJoined(helper, 3, 3, false, false);
		assertJoined(helper, 4, 3, false, false);

		// The food stays where it is when the tray next to it is gone.
		((FoodBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 2, 2)))).setFood(new ItemStack(ModItems.SALMON_ROLL));
		helper.setBlock(new BlockPos(2, 2, 2), Blocks.AIR);
		assertJoined(helper, 1, 2, false, false);
		assertJoined(helper, 3, 2, false, false);
		helper.assertTrue(((FoodBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 2, 2)))).getFood().is(ModItems.SALMON_ROLL), "the roll should stay");
		helper.succeed();
	}

	private static void place(GameTestHelper helper, Block tray, int x, int z, Direction looking, boolean sneaking) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(looking.toYRot());
		player.setShiftKeyDown(sneaking);
		ItemStack stack = new ItemStack(tray);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos floor = helper.absolutePos(new BlockPos(x, 1, z));
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
		helper.assertBlockPresent(tray, new BlockPos(x, 2, z));
	}

	/** @param west whether it goes on to the west and to the east, whichever way it faces */
	private static void assertJoined(GameTestHelper helper, int x, int z, boolean west, boolean east) {
		BlockState state = helper.getBlockState(new BlockPos(x, 2, z));
		boolean turned = state.getValue(TrayBlock.FACING) == Direction.SOUTH;
		helper.assertTrue(state.getValue(turned ? TrayBlock.RIGHT : TrayBlock.LEFT) == west && state.getValue(turned ? TrayBlock.LEFT : TrayBlock.RIGHT) == east,
				"tray at " + x + ", " + z + " is " + state);
	}

	@GameTest
	public void onlyOneFoodAtATime(GameTestHelper helper) {
		FoodBlockEntity plate = placePlate(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TOAST, 5));
		helper.useBlock(PLATE, player);
		helper.useBlock(PLATE, player);
		helper.assertValueEqual(plate.getFood().getCount(), 1, "food on the plate");
		helper.assertValueEqual(player.getMainHandItem().getCount(), 4, "toast left in hand");
		helper.succeed();
	}

	@GameTest
	public void rejectsThingsThatAreNotFood(GameTestHelper helper) {
		for (Item item : List.of(Items.STICK, Items.STONE, Items.DIAMOND, ModBlocks.PLATE_ITEM, ModItems.BUTTER, ModItems.RICE, Items.MILK_BUCKET,
				Items.COD_BUCKET, Items.SALMON_BUCKET, Items.TROPICAL_FISH_BUCKET, Items.PUFFERFISH_BUCKET)) {
			helper.assertFalse(PlateBlock.canHold(new ItemStack(item)), item + " should not go on a plate");
		}

		helper.succeed();
	}

	@GameTest
	public void breakingDropsPlateAndFood(GameTestHelper helper) {
		placePlate(helper).setFood(new ItemStack(ModItems.FRIED_EGG));
		helper.getLevel().destroyBlock(helper.absolutePos(PLATE), true);
		assertDropped(helper, ModBlocks.PLATE_ITEM, ModItems.FRIED_EGG);
		helper.succeed();
	}

	@GameTest
	public void removingTheFloorDropsPlateAndFood(GameTestHelper helper) {
		placePlate(helper).setFood(new ItemStack(ModItems.FRIED_EGG));
		helper.setBlock(FLOOR, Blocks.AIR);
		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getBlockState(PLATE).isAir(), "the plate should have broken");
			assertDropped(helper, ModBlocks.PLATE_ITEM, ModItems.FRIED_EGG);
		});
	}

	@GameTest
	public void foodSurvivesSaving(GameTestHelper helper) {
		FoodBlockEntity plate = placePlate(helper);
		plate.setFood(new ItemStack(ModItems.STEAK_SANDWICH));
		assertReloaded(helper, plate, ModItems.STEAK_SANDWICH);
		plate.setFood(ItemStack.EMPTY);
		assertReloaded(helper, plate, Items.AIR);
		helper.succeed();
	}

	private static FoodBlockEntity placePlate(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		helper.setBlock(PLATE, ModBlocks.PLATE);
		return (FoodBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(PLATE));
	}

	private static void assertDropped(GameTestHelper helper, Item... expected) {
		List<Item> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream()
				.map(entity -> entity.getItem().getItem())
				.toList();
		helper.assertTrue(dropped.size() == expected.length && dropped.containsAll(List.of(expected)), "unexpected drops: " + dropped);
	}

	private static void assertReloaded(GameTestHelper helper, FoodBlockEntity plate, Item expected) {
		var registries = helper.getLevel().registryAccess();
		BlockEntity copy = BlockEntity.loadStatic(plate.getBlockPos(), plate.getBlockState(), plate.saveWithFullMetadata(registries), registries);
		helper.assertTrue(copy instanceof FoodBlockEntity loaded && loaded.getFood().is(expected), "expected " + expected + " after reloading");
	}
}
