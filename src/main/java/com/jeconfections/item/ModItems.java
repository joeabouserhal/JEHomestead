package com.jeconfections.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.jeconfections.JEConfections;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ModItems {
	private static final List<Item> REGISTERED = new ArrayList<>();

	/** Every food and ingredient, in creative tab order. */
	public static final List<Item> ALL = Collections.unmodifiableList(REGISTERED);

	// Ingredients
	public static final Item BREAD_SLICE = registerFood("bread_slice", ModFoods.BREAD_SLICE);
	public static final Item BUTTER = register("butter", new Item.Properties());
	public static final Item CHEESE = registerFood("cheese", ModFoods.CHEESE);
	public static final Item SWEET_BERRY_JAM = register("sweet_berry_jam", new Item.Properties()
			.food(ModFoods.SWEET_BERRY_JAM)
			.craftRemainder(Items.GLASS_BOTTLE)
			.usingConvertsTo(Items.GLASS_BOTTLE)
			.stacksTo(16));
	public static final Item RAW_FRIES = registerFood("raw_fries", ModFoods.RAW_FRIES);
	public static final Item RAW_HASH_BROWN = registerFood("raw_hash_brown", ModFoods.RAW_HASH_BROWN);

	// Cooked
	public static final Item FRIED_EGG = registerFood("fried_egg", ModFoods.FRIED_EGG);
	public static final Item TOAST = registerFood("toast", ModFoods.TOAST);
	public static final Item FRIES = registerFood("fries", ModFoods.FRIES);
	public static final Item HASH_BROWN = registerFood("hash_brown", ModFoods.HASH_BROWN);

	// Assembled
	public static final Item BUTTERED_TOAST = registerFood("buttered_toast", ModFoods.BUTTERED_TOAST);
	public static final Item JAM_ON_TOAST = registerFood("jam_on_toast", ModFoods.JAM_ON_TOAST);
	public static final Item EGG_ON_TOAST = registerFood("egg_on_toast", ModFoods.EGG_ON_TOAST);
	public static final Item FRIED_EGG_SANDWICH = registerFood("fried_egg_sandwich", ModFoods.FRIED_EGG_SANDWICH);
	public static final Item CHICKEN_SANDWICH = registerFood("chicken_sandwich", ModFoods.CHICKEN_SANDWICH);
	public static final Item STEAK_SANDWICH = registerFood("steak_sandwich", ModFoods.STEAK_SANDWICH);
	public static final Item PORK_SANDWICH = registerFood("pork_sandwich", ModFoods.PORK_SANDWICH);
	public static final Item CHEESE_SANDWICH = registerFood("cheese_sandwich", ModFoods.CHEESE_SANDWICH);
	public static final Item GRILLED_CHEESE = registerFood("grilled_cheese", ModFoods.GRILLED_CHEESE);

	private ModItems() {
	}

	/** Loads this class, which registers every item above. */
	public static void initialize() {
	}

	private static Item registerFood(String name, FoodProperties food) {
		return register(name, new Item.Properties().food(food));
	}

	private static Item register(String name, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, JEConfections.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
		REGISTERED.add(item);
		return item;
	}
}
