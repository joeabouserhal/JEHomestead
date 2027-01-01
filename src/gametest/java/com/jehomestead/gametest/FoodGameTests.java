package com.jehomestead.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.item.IceCream;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;
import com.jehomestead.recipe.BatchRecipe;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;

/** What foods restore and give. */
public class FoodGameTests {
	private static final List<Item> DRINKS = Stream.concat(Stream.of(ModItems.ORANGE_JUICE, ModItems.LIMONADA, ModItems.MELON_JUICE, ModItems.APPLE_JUICE, ModItems.PEAR_JUICE,
			ModItems.CHERRY_JUICE, ModItems.PLUM_JUICE, ModItems.SWEET_BERRY_JUICE, ModItems.GLOW_BERRY_JUICE, ModItems.BANANA_SMOOTHIE, ModItems.MIXED_FRUIT_SMOOTHIE,
			ModItems.TROPICAL_SMOOTHIE, ModItems.BERRY_SMOOTHIE, ModItems.ORCHARD_SMOOTHIE, ModItems.SWIRL_MILKSHAKE), ModItems.ICE_CREAMS.stream().map(IceCream::milkshake)).toList();
	/** Cut bread, a raw mix, and a stew that is vanilla's own. */
	private static final List<Item> NOT_BETTER = List.of(ModItems.BREAD_SLICE, ModItems.RAW_FALAFEL, Items.RABBIT_STEW);
	private static final Map<Item, Map<Holder<MobEffect>, Integer>> BUFFS = new HashMap<>();

	static {
		buff(MobEffects.SPEED, 120, ModItems.ORANGE_JUICE, ModItems.LIMONADA, ModItems.MELON_JUICE, ModItems.TROPICAL_SMOOTHIE, ModItems.BERRY_SMOOTHIE,
				ModItems.ORCHARD_SMOOTHIE);
		buff(MobEffects.JUMP_BOOST, 120, ModItems.APPLE_JUICE, ModItems.PEAR_JUICE, ModItems.CHERRY_JUICE, ModItems.PLUM_JUICE, ModItems.SWEET_BERRY_JUICE,
				ModItems.TROPICAL_SMOOTHIE, ModItems.BERRY_SMOOTHIE, ModItems.ORCHARD_SMOOTHIE);
		buff(MobEffects.SPEED, 60, ModItems.BANANA_SMOOTHIE, ModItems.MIXED_FRUIT_SMOOTHIE, ModItems.CHOCOLATE_BAR);
		buff(MobEffects.JUMP_BOOST, 60, ModItems.BANANA_SMOOTHIE, ModItems.MIXED_FRUIT_SMOOTHIE);
		buff(MobEffects.NIGHT_VISION, 120, ModItems.GLOW_BERRY_JUICE);
		buff(MobEffects.NIGHT_VISION, 60, ModItems.GLOW_BERRY_MUFFIN);
		buff(MobEffects.SLOW_FALLING, 60, ModItems.CHORUS_TART);
		buff(MobEffects.FIRE_RESISTANCE, 60, ModItems.FUNGUS_SKEWER);
		buff(MobEffects.HASTE, 180, ModItems.KNAFEH_SANDWICH, ModItems.BANANA_SPLIT, ModItems.BROWNIE_SUNDAE);
		buff(MobEffects.HASTE, 120, ModItems.SWIRL_MILKSHAKE);
		buff(MobEffects.SPEED, 120, ModItems.SWIRL_MILKSHAKE);
		buff(MobEffects.HASTE, 30, ModItems.JAM_COOKIE, ModItems.OREO, ModItems.CREPE);

		for (IceCream flavor : ModItems.ICE_CREAMS) {
			buff(MobEffects.HASTE, 180, flavor.crepe());
			buff(MobEffects.HASTE, 120, flavor.milkshake());
			buff(MobEffects.SPEED, 120, flavor.milkshake());

			switch (flavor.name()) {
				case "chocolate" -> buff(MobEffects.SPEED, 60, flavor.scoop(), flavor.cone());
				case "glow_berry" -> buff(MobEffects.NIGHT_VISION, 60, flavor.scoop(), flavor.cone());
				case "chorus" -> buff(MobEffects.SLOW_FALLING, 60, flavor.scoop(), flavor.cone());
				default -> buff(MobEffects.HASTE, 60, flavor.scoop(), flavor.cone());
			}
		}

		buff(MobEffects.HASTE, 60, ModItems.APPLE_PIE_SLICE, ModItems.CHERRY_PIE_SLICE, ModItems.PLUM_PIE_SLICE, ModItems.BANANA_CREAM_PIE_SLICE,
				ModItems.CHOCOLATE_CAKE_SLICE, ModItems.CARROT_CAKE_SLICE, ModItems.ORANGE_CAKE_SLICE, ModItems.BERRY_CHEESECAKE_SLICE, ModItems.KNAFEH_SLICE,
				ModItems.BANANA_BREAD_SLICE, ModItems.DOUGHNUT, ModItems.CHOCOLATE_DOUGHNUT, ModItems.CHERRY_CUPCAKE, ModItems.BROWNIE, ModItems.ECLAIR,
				ModItems.HONEY_BUN, ModItems.PANCAKES, ModItems.RICE_PUDDING, ModItems.BAKLAWA, ModItems.MAAMOUL, ModItems.AWAMAT, ModItems.MELON_POPSICLE,
				ModItems.ICE_CREAM_SANDWICH, ModItems.APPLE_PIE_A_LA_MODE);
		buff(MobEffects.STRENGTH, 180, ModItems.BACON_CHEESEBURGER, ModItems.STUFFED_PEPPER, ModItems.HAMBURGER, ModItems.MUTTON_CHOPS_AND_CORN,
				ModItems.BEEF_SHAWARMA);
		buff(MobEffects.STRENGTH, 90, ModItems.STEAK_SANDWICH, ModItems.MUTTON_SKEWER, ModItems.BEEF_TACOS, ModItems.KAFTA_SKEWER);
		buff(MobEffects.ABSORPTION, 300, ModItems.FULL_BREAKFAST, ModItems.BLT_SANDWICH, ModItems.CHICKEN_CAESAR_SANDWICH, ModItems.LOADED_POTATO, ModItems.FALAFEL_WRAP, ModItems.ORANGE_CHICKEN,
				ModItems.CHICKEN_AND_FRIES, ModItems.CHICKEN_SHAWARMA, ModItems.FRIED_RICE);
		buff(MobEffects.ABSORPTION, 90, ModItems.PORK_SANDWICH, ModItems.BACON_AND_EGGS, ModItems.CHICKEN_SANDWICH, ModItems.SHISH_TAOUK, ModItems.PIZZA_SLICE);
		buff(MobEffects.WATER_BREATHING, 180, ModItems.FISH_AND_CHIPS, ModItems.SALMON_RICE_BOWL, ModItems.FISH_STEW, ModItems.FISH_BURGER, ModItems.FISH_TACOS);
		buff(MobEffects.WATER_BREATHING, 90, ModItems.FISH_SANDWICH, ModItems.SALMON_NIGIRI, ModItems.SALMON_ROLL, ModItems.KELP_ROLL);
		buff(MobEffects.JUMP_BOOST, 180, ModItems.RABBIT_AND_CARROTS);
		buff(MobEffects.JUMP_BOOST, 90, ModItems.RABBIT_POT_PIE_SLICE);
		buff(MobEffects.REGENERATION, 15, ModItems.TOMATO_SOUP, ModItems.PUMPKIN_SOUP);
		buff(MobEffects.REGENERATION, 10, ModItems.GARDEN_SALAD, ModItems.FRESH_SALAD, ModItems.CHICKEN_SALAD, ModItems.CAESAR_SALAD, ModItems.CHICKEN_CAESAR_SALAD,
				ModItems.FRUIT_SALAD, ModItems.HUMMUS, ModItems.TABBOULEH, ModItems.MOUTABAL);
	}

	private static void buff(Holder<MobEffect> effect, int seconds, Item... foods) {
		for (Item food : foods) {
			BUFFS.computeIfAbsent(food, item -> new HashMap<>()).put(effect, seconds * 20);
		}
	}

	/** Every food is eaten, so one that gives an effect by mistake fails too. */
	@GameTest
	public void foodsGiveTheirBuffs(GameTestHelper helper) {
		// Raw chicken only sometimes causes hunger, so it can't be checked by eating it.
		helper.assertValueEqual(new ItemStack(ModItems.RAW_CHICKEN_STRIP).get(DataComponents.CONSUMABLE),
				new ItemStack(Items.CHICKEN).get(DataComponents.CONSUMABLE), "effects of raw chicken strips");

		for (Item food : ModItems.ALL) {
			ItemStack stack = new ItemStack(food);

			if (food != ModItems.RAW_CHICKEN_STRIP && stack.has(DataComponents.CONSUMABLE)) {
				Player player = helper.makeMockPlayer(GameType.SURVIVAL);
				stack.finishUsingItem(helper.getLevel(), player);
				Map<Holder<MobEffect>, Integer> given = new HashMap<>();

				for (MobEffectInstance effect : player.getActiveEffects()) {
					helper.assertValueEqual(effect.getAmplifier(), 0, "level of the effect of " + food);
					given.put(effect.getEffect(), effect.getDuration());
				}

				helper.assertValueEqual(given, BUFFS.getOrDefault(food, Map.of()), "effects of " + food);
			}
		}

		helper.succeed();
	}

	/** Only drinks are for the effect alone. */
	@GameTest
	public void onlyDrinksWorkOnAFullStomach(GameTestHelper helper) {
		for (Item food : ModItems.ALL) {
			FoodProperties properties = new ItemStack(food).get(DataComponents.FOOD);

			if (properties != null) {
				helper.assertValueEqual(properties.canAlwaysEat(), DRINKS.contains(food), "eating " + food + " on a full stomach");
			}
		}

		helper.succeed();
	}

	/** Cooking has to be worth it. The cheapest of several possible ingredients counts. */
	@GameTest
	public void dishesRestoreAsMuchAsTheirIngredients(GameTestHelper helper) {
		Stream<Made> crafted = helper.getLevel().recipeAccess().getRecipes().stream()
				.filter(recipe -> recipe.id().identifier().getNamespace().equals(JEHomestead.MOD_ID))
				.filter(recipe -> recipe.value() instanceof ShapedRecipe || recipe.value() instanceof ShapelessRecipe)
				.map(recipe -> new Made(((CraftingRecipe) recipe.value()).display().getFirst().result().resolveForFirstStack(
						SlotDisplayContext.fromLevel(helper.getLevel())),
						recipe.value().placementInfo().ingredients().stream().mapToInt(FoodGameTests::worth).sum()));
		Stream<Made> batches = Stream.of(BatchRecipe.Kind.values())
				.flatMap(kind -> BatchRecipe.all(helper.getLevel(), kind).stream())
				.map(recipe -> new Made(recipe.value().result().create(),
						recipe.value().ingredients().stream().mapToInt(portion -> worth(portion.ingredient()) * portion.count()).sum()));
		List<Made> made = Stream.concat(crafted, batches).filter(recipe -> worth(recipe.result()) > 0 && !NOT_BETTER.contains(recipe.result().getItem())).toList();
		List<String> tooLittle = made.stream().filter(recipe -> worth(recipe.result()) < recipe.ingredients())
				.map(recipe -> recipe.result() + " restores " + worth(recipe.result()) + " and its ingredients " + recipe.ingredients()).distinct().toList();
		helper.assertTrue(made.size() > 100, "only " + made.size() + " dishes were found");
		helper.assertTrue(tooLittle.isEmpty(), String.join("; ", tooLittle));
		helper.succeed();
	}

	private record Made(ItemStack result, int ingredients) {
	}

	private static int worth(Ingredient ingredient) {
		return ingredient.items().mapToInt(item -> worth(new ItemStack(item))).min().orElse(0);
	}

	/** The hunger points that a stack restores. Whole goods count as all their slices. */
	private static int worth(ItemStack stack) {
		Sliceable good = Sliceable.of(stack);
		FoodProperties food = good == null ? stack.get(DataComponents.FOOD) : new ItemStack(good.slice()).get(DataComponents.FOOD);
		return food == null ? 0 : food.nutrition() * stack.getCount() * (good == null ? 1 : good.slices());
	}
}
