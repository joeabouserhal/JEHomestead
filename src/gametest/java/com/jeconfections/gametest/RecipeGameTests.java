package com.jeconfections.gametest;

import java.util.ArrayList;
import java.util.List;

import com.jeconfections.JEConfections;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.item.ModItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.player.Player;

public class RecipeGameTests {
	@GameTest
	public void everyRecipeLoads(GameTestHelper helper) {
		long count = helper.getLevel().recipeAccess().getRecipes().stream()
				.filter(recipe -> recipe.id().identifier().getNamespace().equals(JEConfections.MOD_ID))
				.count();
		// 6 ingredients, 5 cooked foods at 3 stations, 3 toasts, 5 sandwiches, 1 plate
		helper.assertValueEqual(count, 30L, "number of JEConfections recipes");
		helper.succeed();
	}

	@GameTest
	public void ingredients(GameTestHelper helper) {
		craft(helper, ModItems.BREAD_SLICE, 2, List.of(), Items.BREAD);
		craft(helper, ModItems.BUTTER, 2, List.of(Items.BUCKET), Items.MILK_BUCKET);
		craft(helper, ModItems.CHEESE, 3, List.of(Items.BUCKET), Items.MILK_BUCKET, Items.BROWN_MUSHROOM);
		craft(helper, ModItems.SWEET_BERRY_JAM, 1, List.of(),
				Items.SWEET_BERRIES, Items.SWEET_BERRIES, Items.SWEET_BERRIES, Items.SUGAR, Items.GLASS_BOTTLE);
		craft(helper, ModItems.RAW_FRIES, 1, List.of(), Items.POTATO);
		craft(helper, ModItems.RAW_HASH_BROWN, 2, List.of(), Items.POTATO, Items.POTATO, ModItems.BUTTER);
		helper.succeed();
	}

	@GameTest
	public void toasts(GameTestHelper helper) {
		craft(helper, ModItems.BUTTERED_TOAST, 1, List.of(), ModItems.TOAST, ModItems.BUTTER);
		craft(helper, ModItems.JAM_ON_TOAST, 3, List.of(Items.GLASS_BOTTLE),
				ModItems.TOAST, ModItems.TOAST, ModItems.TOAST, ModItems.SWEET_BERRY_JAM);
		craft(helper, ModItems.EGG_ON_TOAST, 1, List.of(), ModItems.TOAST, ModItems.FRIED_EGG);
		helper.succeed();
	}

	@GameTest
	public void plate(GameTestHelper helper) {
		craft(helper, ModBlocks.PLATE_ITEM, 2, List.of(),
				Items.AIR, Items.BONE_MEAL, Items.AIR, Items.BRICK, Items.BRICK, Items.BRICK);
		helper.succeed();
	}

	@GameTest
	public void sandwiches(GameTestHelper helper) {
		sandwich(helper, ModItems.FRIED_EGG_SANDWICH, ModItems.FRIED_EGG);
		sandwich(helper, ModItems.CHICKEN_SANDWICH, Items.COOKED_CHICKEN);
		sandwich(helper, ModItems.STEAK_SANDWICH, Items.COOKED_BEEF);
		sandwich(helper, ModItems.PORK_SANDWICH, Items.COOKED_PORKCHOP);
		sandwich(helper, ModItems.CHEESE_SANDWICH, ModItems.CHEESE);
		helper.succeed();
	}

	@GameTest
	public void cooking(GameTestHelper helper) {
		cook(helper, Items.EGG, ModItems.FRIED_EGG);
		cook(helper, Items.BLUE_EGG, ModItems.FRIED_EGG);
		cook(helper, Items.BROWN_EGG, ModItems.FRIED_EGG);
		cook(helper, ModItems.BREAD_SLICE, ModItems.TOAST);
		cook(helper, ModItems.RAW_FRIES, ModItems.FRIES);
		cook(helper, ModItems.RAW_HASH_BROWN, ModItems.HASH_BROWN);
		cook(helper, ModItems.CHEESE_SANDWICH, ModItems.GRILLED_CHEESE);
		helper.succeed();
	}

	@GameTest
	public void everythingButButterIsEdible(GameTestHelper helper) {
		for (Item item : ModItems.ALL) {
			boolean edible = new ItemStack(item).has(DataComponents.FOOD);
			helper.assertTrue(edible != (item == ModItems.BUTTER), "unexpected edibility for " + item);
		}

		helper.succeed();
	}

	@GameTest
	public void eatingJamReturnsBottle(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getFoodData().setFoodLevel(10);
		ItemStack left = new ItemStack(ModItems.SWEET_BERRY_JAM).finishUsingItem(helper.getLevel(), player);
		helper.assertTrue(left.is(Items.GLASS_BOTTLE), "expected a glass bottle, got " + left);
		helper.assertValueEqual(player.getFoodData().getFoodLevel(), 14, "food level after eating jam");
		helper.succeed();
	}

	private static void sandwich(GameTestHelper helper, Item result, Item filling) {
		craft(helper, result, 1, List.of(), CraftingInput.of(1, 3, List.of(
				new ItemStack(ModItems.BREAD_SLICE), new ItemStack(filling), new ItemStack(ModItems.BREAD_SLICE))));
	}

	private static void craft(GameTestHelper helper, Item result, int count, List<Item> leftovers, Item... inputs) {
		List<ItemStack> grid = new ArrayList<>();

		for (int slot = 0; slot < 9; slot++) {
			grid.add(slot < inputs.length ? new ItemStack(inputs[slot]) : ItemStack.EMPTY);
		}

		craft(helper, result, count, leftovers, CraftingInput.of(3, 3, grid));
	}

	private static void craft(GameTestHelper helper, Item result, int count, List<Item> leftovers, CraftingInput input) {
		CraftingRecipe recipe = helper.getLevel().recipeAccess()
				.getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.orElseThrow(() -> helper.assertionException("no crafting recipe for " + result))
				.value();
		assertStack(helper, recipe.assemble(input), result, count);
		List<Item> remaining = recipe.getRemainingItems(input).stream()
				.filter(stack -> !stack.isEmpty())
				.map(ItemStack::getItem)
				.toList();
		helper.assertValueEqual(remaining, leftovers, "leftovers from crafting " + result);
	}

	private static void cook(GameTestHelper helper, Item input, Item result) {
		cookAt(helper, RecipeType.SMELTING, input, result, 200);
		cookAt(helper, RecipeType.SMOKING, input, result, 200);
		cookAt(helper, RecipeType.CAMPFIRE_COOKING, input, result, 600);
	}

	private static <T extends AbstractCookingRecipe> void cookAt(GameTestHelper helper, RecipeType<T> type, Item input, Item result, int time) {
		SingleRecipeInput recipeInput = new SingleRecipeInput(new ItemStack(input));
		T recipe = helper.getLevel().recipeAccess()
				.getRecipeFor(type, recipeInput, helper.getLevel())
				.orElseThrow(() -> helper.assertionException("no " + type + " recipe for " + input))
				.value();
		assertStack(helper, recipe.assemble(recipeInput), result, 1);
		helper.assertValueEqual(recipe.cookingTime(), time, type + " time for " + result);
	}

	private static void assertStack(GameTestHelper helper, ItemStack actual, Item item, int count) {
		helper.assertTrue(actual.is(item) && actual.getCount() == count, "expected " + count + " " + item + ", got " + actual);
	}
}
