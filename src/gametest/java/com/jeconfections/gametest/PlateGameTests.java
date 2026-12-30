package com.jeconfections.gametest;

import java.util.List;

import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.block.PlacedFoodBlock;
import com.jeconfections.block.PlateBlock;
import com.jeconfections.item.ModItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

public class PlateGameTests {
	private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
	private static final BlockPos PLATE = FLOOR.above();

	@GameTest
	public void everyFoodCanBeServedAndTaken(GameTestHelper helper) {
		FoodBlockEntity plate = placePlate(helper);
		List<Item> foods = BuiltInRegistries.ITEM.stream()
				.filter(item -> new ItemStack(item).has(DataComponents.FOOD) && new ItemStack(item).has(DataComponents.CONSUMABLE) || item == Items.CAKE)
				.filter(item -> !PlacedFoodGameTests.FOODS.containsKey(item))
				.toList();
		helper.assertTrue(ModItems.ALL.stream().allMatch(item -> foods.contains(item) || RecipeGameTests.NOT_EDIBLE.contains(item) || PlacedFoodGameTests.FOODS.containsKey(item)), "every edible JEConfections item without a bowl or jar should be plate food");
		long vanilla = foods.stream().filter(item -> !ModItems.ALL.contains(item)).count();
		helper.assertTrue(vanilla > 30, "vanilla foods are missing, found only " + vanilla);

		for (Item food : foods) {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food, 1));
			helper.useBlock(PLATE, player);
			helper.assertTrue(plate.getFood().is(food) && plate.getFood().getCount() == 1, food + " was not served, plate has " + plate.getFood());
			helper.assertTrue(player.getMainHandItem().isEmpty(), food + " was not used up");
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
				.filter(item -> PlateBlock.canHold(new ItemStack(item)) || PlacedFoodBlock.forItem(new ItemStack(item)) != null)
				.map(item -> (PlateBlock.canHold(new ItemStack(item)) ? "plated/" : "placed/")
						+ BuiltInRegistries.ITEM.getKey(item).toString().replace(':', '/'))
				.filter(food -> getClass().getResource("/assets/jeconfections/items/" + food + ".json") == null
						|| getClass().getResource("/assets/jeconfections/models/block/" + food + ".json") == null)
				.toList();
		helper.assertTrue(missing.isEmpty(), "no 3D model for " + missing);
		helper.succeed();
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
