package com.jehomestead.item;

import net.minecraft.world.food.FoodProperties;

/**
 * Food values. A dish restores more than its ingredients: 1 or 2 points for light ones,
 * 2 or 3 for meals. {@link FoodBuffs} has the effects that come with them.
 */
public final class ModFoods {
	// Vegetables and fruits
	public static final FoodProperties TOMATO = food(2, 0.3F);
	public static final FoodProperties LETTUCE = food(1, 0.3F);
	public static final FoodProperties ONION = food(1, 0.3F);
	public static final FoodProperties CORN = food(2, 0.3F);
	public static final FoodProperties BELL_PEPPER = food(2, 0.3F);
	public static final FoodProperties CUCUMBER = food(2, 0.3F);
	public static final FoodProperties CHICKPEAS = food(2, 0.3F);
	public static final FoodProperties PARSLEY = food(1, 0.3F);
	public static final FoodProperties EGGPLANT = food(2, 0.3F);
	public static final FoodProperties PEAR = food(4, 0.3F);
	public static final FoodProperties CHERRIES = food(2, 0.3F);
	public static final FoodProperties PLUM = food(2, 0.3F);
	public static final FoodProperties ORANGE = food(3, 0.3F);
	public static final FoodProperties LEMON = food(2, 0.3F);
	public static final FoodProperties BANANA = food(4, 0.3F);

	// Ingredients
	public static final FoodProperties BREAD_SLICE = food(2, 0.6F);
	public static final FoodProperties CHEESE = food(3, 0.4F);
	public static final FoodProperties SWEET_BERRY_JAM = food(6, 0.3F);
	public static final FoodProperties RAW_FRIES = food(1, 0.3F);
	public static final FoodProperties RAW_HASH_BROWN = food(1, 0.3F);

	public static final FoodProperties NETHER_WART_JAM = food(6, 0.3F);
	public static final FoodProperties PLUM_JAM = food(6, 0.3F);
	public static final FoodProperties CHOCOLATE_SAUCE = food(4, 0.2F);
	public static final FoodProperties PIE_CRUST = food(2, 0.3F);

	// Cooked
	public static final FoodProperties FRIED_EGG = food(4, 0.6F);
	public static final FoodProperties TOAST = food(3, 0.6F);
	public static final FoodProperties FRIES = food(6, 0.6F);
	public static final FoodProperties HASH_BROWN = food(6, 0.7F);
	public static final FoodProperties GRILLED_CHEESE = food(9, 0.8F);

	public static final FoodProperties ROASTED_CARROT = food(5, 0.6F);
	public static final FoodProperties GRILLED_CACTUS = food(3, 0.4F);
	public static final FoodProperties GRILLED_CORN = food(5, 0.6F);
	public static final FoodProperties GRILLED_EGGPLANT = food(5, 0.6F);
	public static final FoodProperties POPCORN = food(2, 0.2F);
	public static final FoodProperties COOKED_RICE = food(3, 0.5F);
	public static final FoodProperties BAKED_PEAR = food(5, 0.5F);

	// Cuts of meat. All pieces together are worth about as much as the whole meat.
	public static final FoodProperties RAW_BACON = food(1, 0.3F);
	public static final FoodProperties BACON = food(3, 0.8F);
	public static final FoodProperties RAW_BEEF_PATTY = food(2, 0.3F);
	public static final FoodProperties BEEF_PATTY = food(4, 0.8F);
	public static final FoodProperties RAW_CHICKEN_STRIP = food(1, 0.3F);
	public static final FoodProperties CHICKEN_STRIP = food(2, 0.6F);
	public static final FoodProperties RAW_MUTTON_CHOP = food(1, 0.3F);
	public static final FoodProperties MUTTON_CHOP = food(3, 0.8F);
	public static final FoodProperties RAW_RABBIT_LEG = food(1, 0.3F);
	public static final FoodProperties RABBIT_LEG = food(3, 0.6F);

	// Cuts of fish and vegetables
	public static final FoodProperties RAW_COD_FILLET = food(1, 0.1F);
	public static final FoodProperties COD_FILLET = food(3, 0.6F);
	public static final FoodProperties RAW_SALMON_SLICE = food(1, 0.1F);
	public static final FoodProperties SALMON_SLICE = food(3, 0.8F);
	public static final FoodProperties TOMATO_SLICES = food(1, 0.3F);
	public static final FoodProperties ONION_SLICES = food(1, 0.3F);
	public static final FoodProperties CUCUMBER_SLICES = food(1, 0.3F);
	public static final FoodProperties CARROT_STICKS = food(1, 0.6F);

	// Assembled
	public static final FoodProperties FRIED_EGG_SANDWICH = food(9, 0.6F);
	public static final FoodProperties CHICKEN_SANDWICH = food(11, 0.7F);
	public static final FoodProperties STEAK_SANDWICH = food(13, 0.8F);
	public static final FoodProperties PORK_SANDWICH = food(13, 0.8F);
	public static final FoodProperties BLT_SANDWICH = food(14, 0.8F);
	public static final FoodProperties CHICKEN_CAESAR_SANDWICH = food(14, 0.8F);
	public static final FoodProperties CHEESE_SANDWICH = food(8, 0.6F);
	public static final FoodProperties EGG_ON_TOAST = food(8, 0.6F);
	public static final FoodProperties BUTTERED_TOAST = food(5, 0.6F);
	public static final FoodProperties JAM_ON_TOAST = food(5, 0.5F);

	public static final FoodProperties MUSHROOMS_ON_TOAST = food(6, 0.6F);
	public static final FoodProperties FISH_SANDWICH = food(10, 0.7F);
	public static final FoodProperties FISH_AND_CHIPS = food(14, 0.7F);
	public static final FoodProperties BURGER_BUN = food(3, 0.6F);
	public static final FoodProperties BACON_AND_EGGS = food(11, 0.8F);
	public static final FoodProperties OMELETTE = food(10, 0.7F);
	public static final FoodProperties FULL_BREAKFAST = food(18, 0.8F);
	public static final FoodProperties LOADED_POTATO = food(13, 0.7F);
	public static final FoodProperties HAMBURGER = food(14, 0.8F);
	public static final FoodProperties BACON_CHEESEBURGER = food(16, 0.8F);
	public static final FoodProperties CHICKEN_AND_FRIES = food(13, 0.7F);
	public static final FoodProperties MUTTON_CHOPS_AND_CORN = food(14, 0.8F);
	public static final FoodProperties RABBIT_AND_CARROTS = food(11, 0.7F);
	public static final FoodProperties KELP_ROLL = food(4, 0.6F);
	public static final FoodProperties MUTTON_SKEWER = food(11, 0.7F);
	public static final FoodProperties FUNGUS_SKEWER = food(4, 0.6F);
	public static final FoodProperties VEGETABLE_SKEWER = food(7, 0.6F);
	public static final FoodProperties STUFFED_PEPPER = food(15, 0.8F);
	public static final FoodProperties GARDEN_SALAD = food(7, 0.6F);
	public static final FoodProperties FRESH_SALAD = food(8, 0.6F);
	public static final FoodProperties CHICKEN_SALAD = food(9, 0.6F);
	public static final FoodProperties CAESAR_SALAD = food(10, 0.6F);
	public static final FoodProperties CHICKEN_CAESAR_SALAD = food(13, 0.7F);
	public static final FoodProperties SALMON_ROLL = food(4, 0.6F);
	public static final FoodProperties GARDEN_ROLL = food(4, 0.5F);
	public static final FoodProperties SALMON_NIGIRI = food(5, 0.6F);
	public static final FoodProperties SALMON_RICE_BOWL = food(13, 0.8F);
	public static final FoodProperties FRIED_RICE = food(12, 0.7F);
	public static final FoodProperties ORANGE_CHICKEN = food(13, 0.7F);
	public static final FoodProperties FISH_STEW = food(12, 0.8F);
	public static final FoodProperties FISH_BURGER = food(11, 0.7F);
	public static final FoodProperties FISH_TACOS = food(9, 0.7F);
	public static final FoodProperties BEEF_TACOS = food(10, 0.7F);
	/** All four slices together are worth more than the ingredients. The same goes for the other slices. */
	public static final FoodProperties PIZZA_SLICE = food(3, 0.7F);

	// Lebanese dishes
	public static final FoodProperties PITA_BREAD = food(3, 0.6F);
	public static final FoodProperties KAAK = food(4, 0.6F);
	public static final FoodProperties MANOUSHE_JEBNEH = food(8, 0.6F);
	public static final FoodProperties LAHM_BI_AJIN = food(7, 0.7F);
	public static final FoodProperties SAMBOUSEK = food(5, 0.6F);
	public static final FoodProperties RAKAKAT = food(4, 0.5F);
	public static final FoodProperties RAW_FALAFEL = food(1, 0.3F);
	public static final FoodProperties FALAFEL = food(3, 0.6F);
	public static final FoodProperties FALAFEL_WRAP = food(13, 0.7F);
	public static final FoodProperties CHICKEN_SHAWARMA = food(12, 0.7F);
	public static final FoodProperties BEEF_SHAWARMA = food(13, 0.8F);
	public static final FoodProperties SHISH_TAOUK = food(10, 0.7F);
	public static final FoodProperties KAFTA_SKEWER = food(8, 0.8F);
	public static final FoodProperties HUMMUS = food(8, 0.6F);
	public static final FoodProperties MOUTABAL = food(9, 0.6F);
	public static final FoodProperties TABBOULEH = food(8, 0.6F);

	// Fruit and soups
	public static final FoodProperties FRUIT_SALAD = food(14, 0.4F);
	public static final FoodProperties TOMATO_SOUP = food(9, 0.7F);
	public static final FoodProperties PUMPKIN_SOUP = food(9, 0.7F);
	public static final FoodProperties RABBIT_POT_PIE_SLICE = food(4, 0.7F);

	// Sweets
	public static final FoodProperties APPLE_PIE_SLICE = food(3, 0.4F);
	public static final FoodProperties CHERRY_PIE_SLICE = food(3, 0.4F);
	/** Four are worth the same as vanilla's whole pie. */
	public static final FoodProperties PUMPKIN_PIE_SLICE = food(2, 0.3F);
	public static final FoodProperties PLUM_PIE_SLICE = food(3, 0.4F);
	public static final FoodProperties BANANA_CREAM_PIE_SLICE = food(3, 0.4F);
	/** The same as a bite of vanilla's cake. The other cakes also have seven slices. */
	public static final FoodProperties CAKE_SLICE = food(2, 0.1F);
	public static final FoodProperties CHOCOLATE_CAKE_SLICE = food(3, 0.3F);
	public static final FoodProperties CARROT_CAKE_SLICE = food(3, 0.3F);
	public static final FoodProperties ORANGE_CAKE_SLICE = food(3, 0.2F);
	public static final FoodProperties BERRY_CHEESECAKE_SLICE = food(3, 0.3F);
	public static final FoodProperties CHORUS_TART = food(8, 0.4F);
	public static final FoodProperties PANCAKES = food(8, 0.5F);
	public static final FoodProperties RICE_PUDDING = food(8, 0.5F);
	public static final FoodProperties BAGUETTE = food(4, 0.6F);
	public static final FoodProperties PRETZEL = food(4, 0.5F);
	public static final FoodProperties CHEESE_ROLL = food(5, 0.6F);
	public static final FoodProperties JAM_COOKIE = food(2, 0.3F);
	public static final FoodProperties OREO = food(2, 0.3F);
	public static final FoodProperties CROISSANT = food(4, 0.5F);
	public static final FoodProperties DOUGHNUT = food(4, 0.3F);
	public static final FoodProperties CHOCOLATE_DOUGHNUT = food(5, 0.3F);
	public static final FoodProperties CHERRY_CUPCAKE = food(5, 0.3F);
	public static final FoodProperties BROWNIE = food(4, 0.3F);
	public static final FoodProperties ECLAIR = food(5, 0.3F);
	public static final FoodProperties HONEY_BUN = food(5, 0.5F);
	public static final FoodProperties GLOW_BERRY_MUFFIN = food(5, 0.4F);
	public static final FoodProperties BANANA_BREAD_SLICE = food(3, 0.5F);
	public static final FoodProperties CORNBREAD_SLICE = food(3, 0.5F);
	public static final FoodProperties KNAFEH_SLICE = food(4, 0.5F);
	public static final FoodProperties KNAFEH_SANDWICH = food(10, 0.6F);
	public static final FoodProperties BAKLAWA = food(4, 0.4F);
	public static final FoodProperties MAAMOUL = food(4, 0.4F);
	public static final FoodProperties AWAMAT = food(4, 0.3F);
	public static final FoodProperties CREPE = food(4, 0.5F);
	/** A scoop. */
	public static final FoodProperties ICE_CREAM = food(4, 0.3F);
	public static final FoodProperties LOADED_CREPE = food(18, 0.5F);
	public static final FoodProperties WAFFLE_CONE = food(2, 0.3F);
	public static final FoodProperties ICE_CREAM_CONE = food(6, 0.3F);
	/** One of two. */
	public static final FoodProperties BANANA_SPLIT = food(12, 0.4F);
	public static final FoodProperties BROWNIE_SUNDAE = food(16, 0.4F);
	public static final FoodProperties ICE_CREAM_SANDWICH = food(9, 0.3F);
	public static final FoodProperties APPLE_PIE_A_LA_MODE = food(8, 0.4F);
	public static final FoodProperties CHOCOLATE_BAR = food(4, 0.2F);
	public static final FoodProperties MELON_POPSICLE = food(5, 0.3F);

	// Drinks. They are for the effect, so they also work on a full stomach, like vanilla's honey bottle.
	public static final FoodProperties JUICE = drink(6, 0.2F);
	public static final FoodProperties SMOOTHIE = drink(8, 0.3F);
	/** As much as its three scoops. */
	public static final FoodProperties MILKSHAKE = drink(12, 0.3F);

	private ModFoods() {
	}

	private static FoodProperties food(int nutrition, float saturationModifier) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturationModifier).build();
	}

	private static FoodProperties drink(int nutrition, float saturationModifier) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturationModifier).alwaysEdible().build();
	}
}
