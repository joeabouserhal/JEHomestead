package com.jehomestead.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.guide.GuidebookPayload;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;
import com.jehomestead.plant.ModPlants;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.player.Player;

public class RecipeGameTests {
	private static final List<Item> MUSHROOMS = List.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, Items.SHELF_MUSHROOM);
	static final List<Item> NOT_EDIBLE = List.of(ModItems.FLOUR, ModItems.BUTTER, ModItems.RICE);

	@GameTest
	public void everyRecipeLoads(GameTestHelper helper) {
		long count = helper.getLevel().recipeAccess().getRecipes().stream()
				.filter(recipe -> recipe.id().identifier().getNamespace().equals(JEHomestead.MOD_ID))
				.count();
		// 10 ingredients, 19 cooked foods at 3 stations and 1 at 2, 4 toasts, 6 sandwiches, 45 meals, 3 sweets, 87 dishes at the cooking station, 40 baked goods, 14 drinks,
		// 19 cuts, 15 goods split into slices, plate, cutting board, knife, blender, glass cutter, cooking station, furniture workbench, guidebook,
		// 4 storage upgrades and 4 chests
		helper.assertValueEqual(count, 317L, "number of JEHomestead recipes");
		helper.succeed();
	}

	@GameTest
	public void ingredients(GameTestHelper helper) {
		craft(helper, ModItems.FLOUR, 1, List.of(), Items.WHEAT);
		craft(helper, ModItems.BREAD_SLICE, 2, List.of(), Items.BREAD);
		craft(helper, ModItems.BUTTER, 2, List.of(Items.BUCKET), Items.MILK_BUCKET);
		craft(helper, ModItems.CHEESE, 3, List.of(Items.BUCKET), Items.MILK_BUCKET, Items.BROWN_MUSHROOM);
		craft(helper, ModItems.SWEET_BERRY_JAM, 1, List.of(),
				Items.SWEET_BERRIES, Items.SWEET_BERRIES, Items.SWEET_BERRIES, Items.SUGAR, Items.GLASS_BOTTLE);
		craft(helper, ModItems.RAW_FRIES, 1, List.of(), Items.POTATO);
		craft(helper, ModItems.RAW_HASH_BROWN, 2, List.of(), Items.POTATO, Items.POTATO, ModItems.BUTTER);
		craft(helper, ModItems.NETHER_WART_JAM, 1, List.of(),
				Items.NETHER_WART, Items.NETHER_WART, Items.NETHER_WART, Items.SUGAR, Items.GLASS_BOTTLE);
		craft(helper, ModItems.PIE_CRUST, 2, List.of(), ModItems.FLOUR, ModItems.FLOUR, ModItems.FLOUR, ModItems.BUTTER);
		craft(helper, ModItems.PLUM_JAM, 1, List.of(), ModItems.PLUM, ModItems.PLUM, ModItems.PLUM, Items.SUGAR, Items.GLASS_BOTTLE);
		helper.succeed();
	}

	@GameTest
	public void toasts(GameTestHelper helper) {
		craft(helper, ModItems.BUTTERED_TOAST, 1, List.of(), ModItems.TOAST, ModItems.BUTTER);
		craft(helper, ModItems.JAM_ON_TOAST, 3, List.of(Items.GLASS_BOTTLE),
				ModItems.TOAST, ModItems.TOAST, ModItems.TOAST, ModItems.SWEET_BERRY_JAM);
		craft(helper, ModItems.JAM_ON_TOAST, 3, List.of(Items.GLASS_BOTTLE), ModItems.TOAST, ModItems.TOAST, ModItems.TOAST, ModItems.PLUM_JAM);
		craft(helper, ModItems.JAM_ON_TOAST, 3, List.of(Items.GLASS_BOTTLE), ModItems.TOAST, ModItems.TOAST, ModItems.TOAST, ModItems.NETHER_WART_JAM);
		craft(helper, ModItems.EGG_ON_TOAST, 1, List.of(), ModItems.TOAST, ModItems.FRIED_EGG);

		for (Item mushroom : MUSHROOMS) {
			craft(helper, ModItems.MUSHROOMS_ON_TOAST, 1, List.of(), ModItems.TOAST, ModItems.BUTTER, mushroom);
		}

		helper.succeed();
	}

	@GameTest
	public void mealsFromCuts(GameTestHelper helper) {
		craft(helper, ModItems.BACON_AND_EGGS, 1, List.of(), ModItems.BACON, ModItems.BACON, ModItems.FRIED_EGG);
		craft(helper, ModItems.FULL_BREAKFAST, 1, List.of(), ModItems.BACON, ModItems.FRIED_EGG, ModItems.TOAST, ModItems.HASH_BROWN);
		craft(helper, ModItems.LOADED_POTATO, 1, List.of(), Items.BAKED_POTATO, ModItems.BACON, ModItems.CHEESE);
		craft(helper, ModItems.HAMBURGER, 1, List.of(), ModItems.BURGER_BUN, ModItems.BEEF_PATTY, ModItems.LETTUCE, ModItems.TOMATO, ModItems.ONION);
		craft(helper, ModItems.BACON_CHEESEBURGER, 1, List.of(), ModItems.BURGER_BUN, ModItems.BEEF_PATTY, ModItems.BACON, ModItems.CHEESE);
		craft(helper, ModItems.CHICKEN_AND_FRIES, 1, List.of(), ModItems.CHICKEN_STRIP, ModItems.CHICKEN_STRIP, ModItems.FRIES);
		craft(helper, ModItems.MUTTON_CHOPS_AND_CORN, 1, List.of(), ModItems.MUTTON_CHOP, ModItems.MUTTON_CHOP, ModItems.GRILLED_CORN);
		craft(helper, ModItems.RABBIT_AND_CARROTS, 1, List.of(), ModItems.RABBIT_LEG, ModItems.ROASTED_CARROT);
		craft(helper, ModItems.CHICKEN_SALAD, 1, List.of(), ModItems.CHICKEN_STRIP, ModItems.CHICKEN_STRIP, ModItems.LETTUCE, ModItems.CUCUMBER, Items.BOWL);
		craft(helper, ModItems.CAESAR_SALAD, 1, List.of(), ModItems.LETTUCE, ModItems.TOAST, ModItems.CHEESE, Items.BOWL);
		craft(helper, ModItems.CHICKEN_CAESAR_SALAD, 1, List.of(), ModItems.CHICKEN_STRIP, ModItems.CHICKEN_STRIP, ModItems.LETTUCE, ModItems.TOAST, ModItems.CHEESE, Items.BOWL);
		helper.succeed();
	}

	/** The guidebook gets every recipe, and they survive the trip to the client. */
	@GameTest
	public void guidebookHasEveryRecipe(GameTestHelper helper) {
		craft(helper, ModItems.GUIDEBOOK, 1, List.of(), Items.BOOK, Items.WHEAT);
		GuidebookPayload sent = GuidebookPayload.of(helper.getLevel());
		RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		GuidebookPayload.CODEC.encode(buffer, sent);
		List<RecipeHolder<?>> received = GuidebookPayload.CODEC.decode(buffer).recipes();
		helper.assertValueEqual(received.size(), 230, "recipes in the guidebook");
		helper.assertValueEqual(received.stream().map(RecipeHolder::id).toList(), sent.recipes().stream().map(RecipeHolder::id).toList(), "recipes in the guidebook");
		helper.succeed();
	}

	@GameTest
	public void fishAndRice(GameTestHelper helper) {
		craft(helper, ModItems.SALMON_ROLL, 2, List.of(), ModItems.COOKED_RICE, Items.DRIED_KELP, ModItems.RAW_SALMON_SLICE, ModItems.CUCUMBER_SLICES);
		craft(helper, ModItems.GARDEN_ROLL, 2, List.of(), ModItems.COOKED_RICE, Items.DRIED_KELP, ModItems.CUCUMBER_SLICES, ModItems.CARROT_STICKS);
		craft(helper, ModItems.SALMON_NIGIRI, 1, List.of(), ModItems.COOKED_RICE, ModItems.RAW_SALMON_SLICE);
		craft(helper, ModItems.SALMON_RICE_BOWL, 1, List.of(), ModItems.COOKED_RICE, ModItems.SALMON_SLICE, ModItems.SALMON_SLICE, ModItems.CUCUMBER_SLICES, Items.BOWL);
		craft(helper, ModItems.FRIED_RICE, 1, List.of(), ModItems.COOKED_RICE, ModItems.FRIED_EGG, ModItems.CARROT_STICKS, ModItems.ONION_SLICES, Items.BOWL);
		craft(helper, ModItems.FISH_STEW, 1, List.of(), ModItems.COD_FILLET, ModItems.SALMON_SLICE, ModItems.TOMATO_SLICES, ModItems.ONION_SLICES, ModItems.CARROT_STICKS, Items.BOWL);
		craft(helper, ModItems.FISH_BURGER, 1, List.of(), ModItems.BURGER_BUN, ModItems.COD_FILLET, ModItems.TOMATO_SLICES, ModItems.LETTUCE);
		craft(helper, ModItems.FISH_TACOS, 1, List.of(), ModItems.CORN, ModItems.COD_FILLET, ModItems.TOMATO_SLICES, ModItems.ONION_SLICES);
		helper.succeed();
	}

	@GameTest
	public void slicesReplaceWholeVegetables(GameTestHelper helper) {
		craft(helper, ModItems.HAMBURGER, 1, List.of(), ModItems.BURGER_BUN, ModItems.BEEF_PATTY, ModItems.LETTUCE, ModItems.TOMATO_SLICES, ModItems.ONION_SLICES);
		craft(helper, ModItems.CHICKEN_SALAD, 1, List.of(), ModItems.CHICKEN_STRIP, ModItems.CHICKEN_STRIP, ModItems.LETTUCE, ModItems.CUCUMBER_SLICES, Items.BOWL);
		craft(helper, ModItems.BLT_SANDWICH, 1, List.of(),
				Items.AIR, ModItems.BREAD_SLICE, Items.AIR,
				ModItems.LETTUCE, ModItems.BACON, ModItems.TOMATO_SLICES,
				Items.AIR, ModItems.BREAD_SLICE, Items.AIR);
		craft(helper, ModItems.VEGETABLE_SKEWER, 1, List.of(), ModItems.BELL_PEPPER, ModItems.ONION_SLICES, ModItems.TOMATO_SLICES, Items.STICK);
		craft(helper, ModItems.FRESH_SALAD, 1, List.of(), ModItems.LETTUCE, ModItems.TOMATO_SLICES, ModItems.CUCUMBER, ModItems.ONION_SLICES, Items.BOWL);
		helper.succeed();
	}

	@GameTest
	public void pizzaTacosAndMore(GameTestHelper helper) {
		craft(helper, ModItems.OMELETTE, 1, List.of(), Items.BROWN_EGG, ModItems.CHEESE, ModItems.BELL_PEPPER);
		craft(helper, ModItems.BEEF_TACOS, 1, List.of(), ModItems.CORN, ModItems.BEEF_PATTY, ModItems.LETTUCE, ModItems.TOMATO_SLICES);
		craft(helper, ModItems.ORANGE_CHICKEN, 1, List.of(), ModItems.COOKED_RICE, ModItems.CHICKEN_STRIP, ModItems.CHICKEN_STRIP, ModItems.ORANGE, Items.BOWL);
		craft(helper, ModItems.RICE_PUDDING, 1, List.of(Items.BUCKET), ModItems.COOKED_RICE, Items.MILK_BUCKET, Items.SUGAR, Items.BOWL);
		helper.succeed();
	}

	@GameTest
	public void lebaneseDishes(GameTestHelper helper) {
		craft(helper, ModItems.HUMMUS, 1, List.of(), ModItems.CHICKPEAS, ModItems.CHICKPEAS, ModItems.LEMON, Items.BOWL);
		craft(helper, ModItems.MOUTABAL, 1, List.of(), ModItems.GRILLED_EGGPLANT, ModItems.LEMON, Items.BOWL);
		craft(helper, ModItems.TABBOULEH, 1, List.of(), ModItems.PARSLEY, ModItems.PARSLEY, ModItems.TOMATO_SLICES, ModItems.ONION_SLICES, ModItems.LEMON, Items.WHEAT, Items.BOWL);
		craft(helper, ModItems.RAW_FALAFEL, 3, List.of(), ModItems.CHICKPEAS, ModItems.CHICKPEAS, ModItems.PARSLEY, ModItems.ONION_SLICES);
		craft(helper, ModItems.FALAFEL_WRAP, 1, List.of(), ModItems.PITA_BREAD, ModItems.FALAFEL, ModItems.FALAFEL, ModItems.TOMATO_SLICES, ModItems.PARSLEY);
		craft(helper, ModItems.CHICKEN_SHAWARMA, 1, List.of(), ModItems.PITA_BREAD, ModItems.CHICKEN_STRIP, ModItems.CHICKEN_STRIP, ModItems.LETTUCE, ModItems.CUCUMBER_SLICES);
		craft(helper, ModItems.BEEF_SHAWARMA, 1, List.of(), ModItems.PITA_BREAD, ModItems.BEEF_PATTY, ModItems.TOMATO_SLICES, ModItems.ONION_SLICES, ModItems.PARSLEY);
		craft(helper, ModItems.KNAFEH_SANDWICH, 1, List.of(), ModItems.KAAK, ModItems.KNAFEH_SLICE);
		craft(helper, ModItems.SHISH_TAOUK, 1, List.of(), ModItems.CHICKEN_STRIP, ModItems.CHICKEN_STRIP, ModItems.LEMON, ModItems.BELL_PEPPER, Items.STICK);
		craft(helper, ModItems.KAFTA_SKEWER, 1, List.of(), ModItems.BEEF_PATTY, ModItems.PARSLEY, ModItems.ONION_SLICES, Items.STICK);
		helper.succeed();
	}

	@GameTest
	public void meals(GameTestHelper helper) {
		craft(helper, ModItems.FISH_AND_CHIPS, 1, List.of(), Items.COOKED_COD, ModItems.FRIES);
		craft(helper, ModItems.KELP_ROLL, 2, List.of(), Items.DRIED_KELP, Items.DRIED_KELP, Items.SALMON, Items.CARROT);
		craft(helper, ModItems.KELP_ROLL, 2, List.of(), Items.DRIED_KELP, Items.DRIED_KELP, Items.TROPICAL_FISH, Items.CARROT);
		craft(helper, ModItems.MUTTON_SKEWER, 1, List.of(), Items.COOKED_MUTTON, Items.CARROT, Items.STICK);
		craft(helper, ModItems.FUNGUS_SKEWER, 1, List.of(), Items.CRIMSON_FUNGUS, Items.WARPED_FUNGUS, Items.STICK);
		craft(helper, ModItems.GARDEN_SALAD, 1, List.of(), Items.CARROT, Items.BEETROOT, Items.BEETROOT, Items.DANDELION, Items.BOWL);
		craft(helper, ModItems.BLT_SANDWICH, 1, List.of(),
				Items.AIR, ModItems.BREAD_SLICE, Items.AIR,
				ModItems.LETTUCE, ModItems.BACON, ModItems.TOMATO,
				Items.AIR, ModItems.BREAD_SLICE, Items.AIR);
		craft(helper, ModItems.STUFFED_PEPPER, 1, List.of(), ModItems.BELL_PEPPER, Items.COOKED_BEEF, ModItems.CHEESE);
		craft(helper, ModItems.VEGETABLE_SKEWER, 1, List.of(), ModItems.BELL_PEPPER, ModItems.ONION, ModItems.TOMATO, Items.STICK);
		craft(helper, ModItems.FRESH_SALAD, 1, List.of(), ModItems.LETTUCE, ModItems.TOMATO, ModItems.CUCUMBER, ModItems.ONION, Items.BOWL);
		craft(helper, ModItems.FRUIT_SALAD, 1, List.of(), ModItems.PEAR, ModItems.ORANGE, ModItems.BANANA, ModItems.CHERRIES, Items.BOWL);
		craft(helper, ModItems.TOMATO_SOUP, 1, List.of(), ModItems.TOMATO, ModItems.TOMATO, ModItems.TOMATO, ModItems.ONION, Items.BOWL);
		craft(helper, ModItems.PUMPKIN_SOUP, 1, List.of(), Items.PUMPKIN, ModItems.BUTTER, Items.BOWL);
		helper.succeed();
	}

	@GameTest
	public void sweets(GameTestHelper helper) {
		craft(helper, ModItems.PANCAKES, 2, List.of(Items.BUCKET, Items.GLASS_BOTTLE),
				ModItems.FLOUR, ModItems.FLOUR, Items.EGG, Items.MILK_BUCKET, Items.HONEY_BOTTLE);
		craft(helper, ModItems.CHOCOLATE_BAR, 3, List.of(Items.BUCKET),
				Items.COCOA_BEANS, Items.COCOA_BEANS, Items.COCOA_BEANS, Items.SUGAR, Items.MILK_BUCKET);
		craft(helper, ModItems.MELON_POPSICLE, 1, List.of(), Items.MELON_SLICE, Items.MELON_SLICE, Items.SNOWBALL, Items.STICK);
		craft(helper, ModItems.MELON_POPSICLE, 1, List.of(), Items.MELON_SLICE, Items.MELON_SLICE, Items.ICE_BALL, Items.STICK);
		helper.succeed();
	}

	@GameTest
	public void sandwiches(GameTestHelper helper) {
		sandwich(helper, ModItems.FRIED_EGG_SANDWICH, ModItems.FRIED_EGG);
		sandwich(helper, ModItems.CHICKEN_SANDWICH, Items.COOKED_CHICKEN);
		sandwich(helper, ModItems.STEAK_SANDWICH, Items.COOKED_BEEF);
		sandwich(helper, ModItems.PORK_SANDWICH, Items.COOKED_PORKCHOP);
		sandwich(helper, ModItems.CHEESE_SANDWICH, ModItems.CHEESE);
		sandwich(helper, ModItems.FISH_SANDWICH, Items.COOKED_COD);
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
		cook(helper, Items.CARROT, ModItems.ROASTED_CARROT);
		cook(helper, ModItems.CORN, ModItems.GRILLED_CORN);
		cook(helper, ModItems.EGGPLANT, ModItems.GRILLED_EGGPLANT);
		cook(helper, ModPlants.VEGETABLES.stream().filter(vegetable -> vegetable.name().equals("corn")).findFirst().orElseThrow().seeds(), ModItems.POPCORN);
		cook(helper, ModItems.RICE, ModItems.COOKED_RICE);
		cook(helper, ModItems.PEAR, ModItems.BAKED_PEAR);
		cook(helper, ModItems.RAW_FALAFEL, ModItems.FALAFEL);
		cook(helper, ModItems.RAW_BACON, ModItems.BACON);
		cook(helper, ModItems.RAW_BEEF_PATTY, ModItems.BEEF_PATTY);
		cook(helper, ModItems.RAW_CHICKEN_STRIP, ModItems.CHICKEN_STRIP);
		cook(helper, ModItems.RAW_MUTTON_CHOP, ModItems.MUTTON_CHOP);
		cook(helper, ModItems.RAW_RABBIT_LEG, ModItems.RABBIT_LEG);
		cook(helper, ModItems.RAW_COD_FILLET, ModItems.COD_FILLET);
		cook(helper, ModItems.RAW_SALMON_SLICE, ModItems.SALMON_SLICE);
		cookAt(helper, RecipeType.SMELTING, Items.CACTUS, Items.DYE.pick(DyeColor.GREEN), 200);
		cookAt(helper, RecipeType.SMOKING, Items.CACTUS, ModItems.GRILLED_CACTUS, 200);
		cookAt(helper, RecipeType.CAMPFIRE_COOKING, Items.CACTUS, ModItems.GRILLED_CACTUS, 600);
		helper.succeed();
	}

	@GameTest
	public void onlyIngredientsAndWholeGoodsAreInedible(GameTestHelper helper) {
		for (Item item : ModItems.ALL) {
			boolean edible = new ItemStack(item).has(DataComponents.FOOD);
			helper.assertTrue(edible != (NOT_EDIBLE.contains(item) || Sliceable.of(new ItemStack(item)) != null), "unexpected edibility for " + item);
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

	@GameTest
	public void eatingLeavesContainersAndSticks(GameTestHelper helper) {
		Map<Item, Item> left = Map.ofEntries(
				Map.entry(ModItems.SWEET_BERRY_JAM, Items.GLASS_BOTTLE),
				Map.entry(ModItems.NETHER_WART_JAM, Items.GLASS_BOTTLE),
				Map.entry(ModItems.PLUM_JAM, Items.GLASS_BOTTLE),
				Map.entry(ModItems.ORANGE_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.LIMONADA, Items.GLASS_BOTTLE),
				Map.entry(ModItems.APPLE_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.PEAR_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.CHERRY_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.PLUM_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.MELON_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.SWEET_BERRY_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.GLOW_BERRY_JUICE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.BANANA_SMOOTHIE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.TROPICAL_SMOOTHIE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.BERRY_SMOOTHIE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.ORCHARD_SMOOTHIE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.MIXED_FRUIT_SMOOTHIE, Items.GLASS_BOTTLE),
				Map.entry(ModItems.PUMPKIN_SOUP, Items.BOWL),
				Map.entry(ModItems.TOMATO_SOUP, Items.BOWL),
				Map.entry(ModItems.GARDEN_SALAD, Items.BOWL),
				Map.entry(ModItems.FRESH_SALAD, Items.BOWL),
				Map.entry(ModItems.CHICKEN_SALAD, Items.BOWL),
				Map.entry(ModItems.CAESAR_SALAD, Items.BOWL),
				Map.entry(ModItems.CHICKEN_CAESAR_SALAD, Items.BOWL),
				Map.entry(ModItems.SALMON_RICE_BOWL, Items.BOWL),
				Map.entry(ModItems.FRIED_RICE, Items.BOWL),
				Map.entry(ModItems.FISH_STEW, Items.BOWL),
				Map.entry(ModItems.ORANGE_CHICKEN, Items.BOWL),
				Map.entry(ModItems.RICE_PUDDING, Items.BOWL),
				Map.entry(ModItems.FRUIT_SALAD, Items.BOWL),
				Map.entry(ModItems.HUMMUS, Items.BOWL),
				Map.entry(ModItems.MOUTABAL, Items.BOWL),
				Map.entry(ModItems.TABBOULEH, Items.BOWL),
				Map.entry(ModItems.SHISH_TAOUK, Items.STICK),
				Map.entry(ModItems.KAFTA_SKEWER, Items.STICK),
				Map.entry(ModItems.MUTTON_SKEWER, Items.STICK),
				Map.entry(ModItems.FUNGUS_SKEWER, Items.STICK),
				Map.entry(ModItems.VEGETABLE_SKEWER, Items.STICK),
				Map.entry(ModItems.MELON_POPSICLE, Items.STICK));

		for (Item food : ModItems.ALL) {
			if (new ItemStack(food).has(DataComponents.FOOD)) {
				ItemStack rest = new ItemStack(food).finishUsingItem(helper.getLevel(), helper.makeMockPlayer(GameType.SURVIVAL));
				helper.assertTrue(rest.is(left.getOrDefault(food, Items.AIR)), "eating " + food + " left " + rest);
			}
		}

		helper.succeed();
	}

	/** Every food is eaten, so one that gives an effect by mistake fails too. */
	@GameTest
	public void onlySpecialFoodsGiveEffects(GameTestHelper helper) {
		Map<Item, MobEffectInstance> effects = Map.of(
				ModItems.PUMPKIN_SOUP, new MobEffectInstance(MobEffects.REGENERATION, 100),
				ModItems.CHOCOLATE_BAR, new MobEffectInstance(MobEffects.SPEED, 200),
				ModItems.KNAFEH_SANDWICH, new MobEffectInstance(MobEffects.HASTE, 3600),
				ModItems.GLOW_BERRY_MUFFIN, new MobEffectInstance(MobEffects.GLOWING, 200),
				ModItems.FUNGUS_SKEWER, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200),
				ModItems.CHORUS_TART, new MobEffectInstance(MobEffects.SLOW_FALLING, 200));

		// Raw chicken only sometimes causes hunger, so it can't be checked by eating it.
		helper.assertValueEqual(new ItemStack(ModItems.RAW_CHICKEN_STRIP).get(DataComponents.CONSUMABLE),
				new ItemStack(Items.CHICKEN).get(DataComponents.CONSUMABLE), "effects of raw chicken strips");

		for (Item food : ModItems.ALL) {
			Player player = helper.makeMockPlayer(GameType.SURVIVAL);
			ItemStack stack = new ItemStack(food);

			if (food == ModItems.RAW_CHICKEN_STRIP) {
				continue;
			}

			if (stack.has(DataComponents.CONSUMABLE)) {
				stack.finishUsingItem(helper.getLevel(), player);
			}

			List<MobEffectInstance> expected = effects.containsKey(food) ? List.of(effects.get(food)) : List.of();
			helper.assertValueEqual(List.copyOf(player.getActiveEffects()), expected, "effects of " + food);
		}

		helper.succeed();
	}

	private static void sandwich(GameTestHelper helper, Item result, Item filling) {
		craft(helper, result, 1, List.of(), CraftingInput.of(1, 3, List.of(
				new ItemStack(ModItems.BREAD_SLICE), new ItemStack(filling), new ItemStack(ModItems.BREAD_SLICE))));
	}

	static void craft(GameTestHelper helper, Item result, int count, List<Item> leftovers, Item... inputs) {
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
