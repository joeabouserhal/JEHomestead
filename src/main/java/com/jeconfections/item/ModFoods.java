package com.jeconfections.item;

import net.minecraft.world.food.FoodProperties;

/**
 * Food values. Assembled foods restore about the sum of their parts, so their
 * benefit is fewer bites and less inventory space rather than free hunger.
 */
public final class ModFoods {
	// Ingredients
	public static final FoodProperties BREAD_SLICE = food(2, 0.6F);
	public static final FoodProperties CHEESE = food(3, 0.4F);
	public static final FoodProperties SWEET_BERRY_JAM = food(4, 0.3F);
	public static final FoodProperties RAW_FRIES = food(1, 0.3F);
	public static final FoodProperties RAW_HASH_BROWN = food(1, 0.3F);

	// Cooked
	public static final FoodProperties FRIED_EGG = food(4, 0.6F);
	public static final FoodProperties TOAST = food(3, 0.6F);
	public static final FoodProperties FRIES = food(6, 0.6F);
	public static final FoodProperties HASH_BROWN = food(6, 0.7F);
	public static final FoodProperties GRILLED_CHEESE = food(8, 0.8F);

	// Assembled
	public static final FoodProperties FRIED_EGG_SANDWICH = food(8, 0.6F);
	public static final FoodProperties CHICKEN_SANDWICH = food(10, 0.7F);
	public static final FoodProperties STEAK_SANDWICH = food(12, 0.8F);
	public static final FoodProperties PORK_SANDWICH = food(12, 0.8F);
	public static final FoodProperties CHEESE_SANDWICH = food(7, 0.6F);
	public static final FoodProperties EGG_ON_TOAST = food(7, 0.6F);
	public static final FoodProperties BUTTERED_TOAST = food(5, 0.6F);
	public static final FoodProperties JAM_ON_TOAST = food(5, 0.5F);

	private ModFoods() {
	}

	private static FoodProperties food(int nutrition, float saturationModifier) {
		return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturationModifier).build();
	}
}
