package com.jehomestead.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import com.jehomestead.JEHomestead;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

public final class ModItems {
	private static final List<Item> REGISTERED = new ArrayList<>();

	/** Every food and ingredient, in creative tab order. */
	public static final List<Item> ALL = Collections.unmodifiableList(REGISTERED);

	// Vegetables and fruits
	public static final Item TOMATO = registerVegetable("tomato", ModFoods.TOMATO);
	public static final Item LETTUCE = registerVegetable("lettuce", ModFoods.LETTUCE);
	public static final Item ONION = registerVegetable("onion", ModFoods.ONION);
	public static final Item CORN = registerVegetable("corn", ModFoods.CORN);
	public static final Item BELL_PEPPER = registerVegetable("bell_pepper", ModFoods.BELL_PEPPER);
	public static final Item CUCUMBER = registerVegetable("cucumber", ModFoods.CUCUMBER);
	public static final Item CHICKPEAS = registerVegetable("chickpeas", ModFoods.CHICKPEAS);
	public static final Item PARSLEY = registerVegetable("parsley", ModFoods.PARSLEY);
	public static final Item EGGPLANT = registerVegetable("eggplant", ModFoods.EGGPLANT);
	/** Has to be cooked before it can be eaten. */
	public static final Item RICE = register("rice", new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	public static final Item PEAR = registerProduce("pear", ModFoods.PEAR);
	public static final Item CHERRIES = registerProduce("cherries", ModFoods.CHERRIES);
	public static final Item PLUM = registerProduce("plum", ModFoods.PLUM);
	public static final Item ORANGE = registerProduce("orange", ModFoods.ORANGE);
	public static final Item LEMON = registerProduce("lemon", ModFoods.LEMON);
	public static final Item BANANA = registerProduce("banana", ModFoods.BANANA);

	// Ingredients
	/** For everything that is baked. */
	public static final Item FLOUR = register("flour", new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	public static final Item BREAD_SLICE = registerBaked("bread_slice", ModFoods.BREAD_SLICE);
	public static final Item BUTTER = register("butter", new Item.Properties());
	public static final Item CHEESE = registerFood("cheese", ModFoods.CHEESE);
	public static final Item SWEET_BERRY_JAM = registerJam("sweet_berry_jam", ModFoods.SWEET_BERRY_JAM);
	public static final Item NETHER_WART_JAM = registerJam("nether_wart_jam", ModFoods.NETHER_WART_JAM);
	public static final Item PLUM_JAM = registerJam("plum_jam", ModFoods.PLUM_JAM);
	public static final Item CHOCOLATE_SAUCE = registerJam("chocolate_sauce", ModFoods.CHOCOLATE_SAUCE);
	/** Too strong to drink. */
	public static final Item VANILLA_EXTRACT = register("vanilla_extract", new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).stacksTo(16));
	public static final Item PIE_CRUST = registerBaked("pie_crust", ModFoods.PIE_CRUST);
	public static final Item RAW_FRIES = registerProduce("raw_fries", ModFoods.RAW_FRIES);
	public static final Item RAW_HASH_BROWN = registerProduce("raw_hash_brown", ModFoods.RAW_HASH_BROWN);

	// Cooked
	public static final Item FRIED_EGG = registerFood("fried_egg", ModFoods.FRIED_EGG);
	public static final Item TOAST = registerBaked("toast", ModFoods.TOAST);
	public static final Item FRIES = registerBaked("fries", ModFoods.FRIES);
	public static final Item HASH_BROWN = registerBaked("hash_brown", ModFoods.HASH_BROWN);

	public static final Item ROASTED_CARROT = registerBaked("roasted_carrot", ModFoods.ROASTED_CARROT);
	public static final Item GRILLED_CACTUS = registerBaked("grilled_cactus", ModFoods.GRILLED_CACTUS);
	public static final Item GRILLED_CORN = registerBaked("grilled_corn", ModFoods.GRILLED_CORN);
	public static final Item GRILLED_EGGPLANT = registerBaked("grilled_eggplant", ModFoods.GRILLED_EGGPLANT);
	public static final Item POPCORN = registerBaked("popcorn", ModFoods.POPCORN);
	public static final Item COOKED_RICE = registerBaked("cooked_rice", ModFoods.COOKED_RICE);
	public static final Item BAKED_PEAR = registerBaked("baked_pear", ModFoods.BAKED_PEAR);

	// Cuts of meat, made on a cutting board
	public static final Item RAW_BACON = registerFood("raw_bacon", ModFoods.RAW_BACON);
	public static final Item BACON = registerFood("bacon", ModFoods.BACON);
	public static final Item RAW_BEEF_PATTY = registerFood("raw_beef_patty", ModFoods.RAW_BEEF_PATTY);
	public static final Item BEEF_PATTY = registerFood("beef_patty", ModFoods.BEEF_PATTY);
	public static final Item RAW_CHICKEN_STRIP = register("raw_chicken_strip", new Item.Properties()
			.food(ModFoods.RAW_CHICKEN_STRIP, Consumables.CHICKEN));
	public static final Item CHICKEN_STRIP = registerFood("chicken_strip", ModFoods.CHICKEN_STRIP);
	public static final Item RAW_MUTTON_CHOP = registerFood("raw_mutton_chop", ModFoods.RAW_MUTTON_CHOP);
	public static final Item MUTTON_CHOP = registerFood("mutton_chop", ModFoods.MUTTON_CHOP);
	public static final Item RAW_RABBIT_LEG = registerFood("raw_rabbit_leg", ModFoods.RAW_RABBIT_LEG);
	public static final Item RABBIT_LEG = registerFood("rabbit_leg", ModFoods.RABBIT_LEG);

	// Cuts of fish and vegetables
	public static final Item RAW_COD_FILLET = registerFood("raw_cod_fillet", ModFoods.RAW_COD_FILLET);
	public static final Item COD_FILLET = registerFood("cod_fillet", ModFoods.COD_FILLET);
	public static final Item RAW_SALMON_SLICE = registerFood("raw_salmon_slice", ModFoods.RAW_SALMON_SLICE);
	public static final Item SALMON_SLICE = registerFood("salmon_slice", ModFoods.SALMON_SLICE);
	public static final Item TOMATO_SLICES = registerProduce("tomato_slices", ModFoods.TOMATO_SLICES);
	public static final Item ONION_SLICES = registerProduce("onion_slices", ModFoods.ONION_SLICES);
	public static final Item CUCUMBER_SLICES = registerProduce("cucumber_slices", ModFoods.CUCUMBER_SLICES);
	public static final Item CARROT_STICKS = registerProduce("carrot_sticks", ModFoods.CARROT_STICKS);

	// Assembled
	public static final Item BUTTERED_TOAST = registerBaked("buttered_toast", ModFoods.BUTTERED_TOAST);
	public static final Item JAM_ON_TOAST = registerBaked("jam_on_toast", ModFoods.JAM_ON_TOAST);
	public static final Item EGG_ON_TOAST = registerFood("egg_on_toast", ModFoods.EGG_ON_TOAST);
	public static final Item FRIED_EGG_SANDWICH = registerFood("fried_egg_sandwich", ModFoods.FRIED_EGG_SANDWICH);
	public static final Item CHICKEN_SANDWICH = registerFood("chicken_sandwich", ModFoods.CHICKEN_SANDWICH, FoodBuffs.LIGHT_MEAL);
	public static final Item STEAK_SANDWICH = registerFood("steak_sandwich", ModFoods.STEAK_SANDWICH, FoodBuffs.LIGHT_RED_MEAT);
	public static final Item PORK_SANDWICH = registerFood("pork_sandwich", ModFoods.PORK_SANDWICH, FoodBuffs.LIGHT_MEAL);
	public static final Item BLT_SANDWICH = registerFood("blt_sandwich", ModFoods.BLT_SANDWICH, FoodBuffs.MEAL);
	public static final Item CHICKEN_CAESAR_SANDWICH = registerFood("chicken_caesar_sandwich", ModFoods.CHICKEN_CAESAR_SANDWICH, FoodBuffs.MEAL);
	public static final Item CHEESE_SANDWICH = registerFood("cheese_sandwich", ModFoods.CHEESE_SANDWICH);
	public static final Item GRILLED_CHEESE = registerFood("grilled_cheese", ModFoods.GRILLED_CHEESE);

	public static final Item MUSHROOMS_ON_TOAST = registerBaked("mushrooms_on_toast", ModFoods.MUSHROOMS_ON_TOAST);
	public static final Item FISH_SANDWICH = registerFood("fish_sandwich", ModFoods.FISH_SANDWICH, FoodBuffs.LIGHT_FISH);
	public static final Item FISH_AND_CHIPS = registerFood("fish_and_chips", ModFoods.FISH_AND_CHIPS, FoodBuffs.FISH);
	public static final Item BURGER_BUN = registerBaked("burger_bun", ModFoods.BURGER_BUN);
	public static final Item BACON_AND_EGGS = registerFood("bacon_and_eggs", ModFoods.BACON_AND_EGGS, FoodBuffs.LIGHT_MEAL);
	public static final Item OMELETTE = registerFood("omelette", ModFoods.OMELETTE);
	public static final Item FULL_BREAKFAST = registerFood("full_breakfast", ModFoods.FULL_BREAKFAST, FoodBuffs.MEAL);
	public static final Item LOADED_POTATO = registerFood("loaded_potato", ModFoods.LOADED_POTATO, FoodBuffs.MEAL);
	public static final Item HAMBURGER = registerFood("hamburger", ModFoods.HAMBURGER, FoodBuffs.RED_MEAT);
	public static final Item BACON_CHEESEBURGER = registerFood("bacon_cheeseburger", ModFoods.BACON_CHEESEBURGER, FoodBuffs.RED_MEAT);
	public static final Item CHICKEN_AND_FRIES = registerFood("chicken_and_fries", ModFoods.CHICKEN_AND_FRIES, FoodBuffs.MEAL);
	public static final Item MUTTON_CHOPS_AND_CORN = registerFood("mutton_chops_and_corn", ModFoods.MUTTON_CHOPS_AND_CORN, FoodBuffs.RED_MEAT);
	public static final Item RABBIT_AND_CARROTS = registerFood("rabbit_and_carrots", ModFoods.RABBIT_AND_CARROTS, FoodBuffs.RABBIT);
	public static final Item KELP_ROLL = registerBaked("kelp_roll", ModFoods.KELP_ROLL, FoodBuffs.LIGHT_FISH);
	public static final Item MUTTON_SKEWER = registerSkewer("mutton_skewer", ModFoods.MUTTON_SKEWER, FoodBuffs.LIGHT_RED_MEAT);
	public static final Item FUNGUS_SKEWER = registerSkewer("fungus_skewer", ModFoods.FUNGUS_SKEWER, FoodBuffs.FUNGUS);
	public static final Item VEGETABLE_SKEWER = registerSkewer("vegetable_skewer", ModFoods.VEGETABLE_SKEWER);
	public static final Item STUFFED_PEPPER = registerFood("stuffed_pepper", ModFoods.STUFFED_PEPPER, FoodBuffs.RED_MEAT);
	public static final Item GARDEN_SALAD = registerBowl("garden_salad", ModFoods.GARDEN_SALAD, FoodBuffs.SALAD);
	public static final Item FRESH_SALAD = registerBowl("fresh_salad", ModFoods.FRESH_SALAD, FoodBuffs.SALAD);
	public static final Item CHICKEN_SALAD = registerBowl("chicken_salad", ModFoods.CHICKEN_SALAD, FoodBuffs.SALAD);
	public static final Item CAESAR_SALAD = registerBowl("caesar_salad", ModFoods.CAESAR_SALAD, FoodBuffs.SALAD);
	public static final Item CHICKEN_CAESAR_SALAD = registerBowl("chicken_caesar_salad", ModFoods.CHICKEN_CAESAR_SALAD, FoodBuffs.SALAD);
	public static final Item SALMON_ROLL = registerFood("salmon_roll", ModFoods.SALMON_ROLL, FoodBuffs.LIGHT_FISH);
	public static final Item GARDEN_ROLL = registerBaked("garden_roll", ModFoods.GARDEN_ROLL);
	public static final Item SALMON_NIGIRI = registerFood("salmon_nigiri", ModFoods.SALMON_NIGIRI, FoodBuffs.LIGHT_FISH);
	public static final Item SALMON_RICE_BOWL = registerBowl("salmon_rice_bowl", ModFoods.SALMON_RICE_BOWL, FoodBuffs.FISH);
	public static final Item FRIED_RICE = registerBowl("fried_rice", ModFoods.FRIED_RICE, FoodBuffs.MEAL);
	public static final Item ORANGE_CHICKEN = registerBowl("orange_chicken", ModFoods.ORANGE_CHICKEN, FoodBuffs.MEAL);
	public static final Item FISH_STEW = registerBowl("fish_stew", ModFoods.FISH_STEW, FoodBuffs.FISH);
	public static final Item FISH_BURGER = registerFood("fish_burger", ModFoods.FISH_BURGER, FoodBuffs.FISH);
	public static final Item FISH_TACOS = registerFood("fish_tacos", ModFoods.FISH_TACOS, FoodBuffs.FISH);
	public static final Item BEEF_TACOS = registerFood("beef_tacos", ModFoods.BEEF_TACOS, FoodBuffs.LIGHT_RED_MEAT);
	public static final Item PIZZA = registerWhole("pizza");
	public static final Item PIZZA_SLICE = registerBaked("pizza_slice", ModFoods.PIZZA_SLICE, FoodBuffs.LIGHT_MEAL);

	// Lebanese dishes
	public static final Item PITA_BREAD = registerBaked("pita_bread", ModFoods.PITA_BREAD);
	public static final Item KAAK = registerBaked("kaak", ModFoods.KAAK);
	public static final Item MANOUSHE_JEBNEH = registerBaked("manoushe_jebneh", ModFoods.MANOUSHE_JEBNEH);
	public static final Item LAHM_BI_AJIN = registerFood("lahm_bi_ajin", ModFoods.LAHM_BI_AJIN);
	public static final Item SAMBOUSEK = registerFood("sambousek", ModFoods.SAMBOUSEK);
	public static final Item RAKAKAT = registerBaked("rakakat", ModFoods.RAKAKAT);
	public static final Item RAW_FALAFEL = registerProduce("raw_falafel", ModFoods.RAW_FALAFEL);
	public static final Item FALAFEL = registerBaked("falafel", ModFoods.FALAFEL);
	public static final Item FALAFEL_WRAP = registerFood("falafel_wrap", ModFoods.FALAFEL_WRAP, FoodBuffs.MEAL);
	public static final Item CHICKEN_SHAWARMA = registerFood("chicken_shawarma", ModFoods.CHICKEN_SHAWARMA, FoodBuffs.MEAL);
	public static final Item BEEF_SHAWARMA = registerFood("beef_shawarma", ModFoods.BEEF_SHAWARMA, FoodBuffs.RED_MEAT);
	public static final Item SHISH_TAOUK = registerSkewer("shish_taouk", ModFoods.SHISH_TAOUK, FoodBuffs.LIGHT_MEAL);
	public static final Item KAFTA_SKEWER = registerSkewer("kafta_skewer", ModFoods.KAFTA_SKEWER, FoodBuffs.LIGHT_RED_MEAT);
	public static final Item HUMMUS = registerBowl("hummus", ModFoods.HUMMUS, FoodBuffs.SALAD);
	public static final Item MOUTABAL = registerBowl("moutabal", ModFoods.MOUTABAL, FoodBuffs.SALAD);
	public static final Item TABBOULEH = registerBowl("tabbouleh", ModFoods.TABBOULEH, FoodBuffs.SALAD);

	// Fruit and soups
	public static final Item FRUIT_SALAD = registerBowl("fruit_salad", ModFoods.FRUIT_SALAD, FoodBuffs.SALAD);
	public static final Item TOMATO_SOUP = registerBowl("tomato_soup", ModFoods.TOMATO_SOUP, FoodBuffs.SOUP);
	public static final Item PUMPKIN_SOUP = registerBowl("pumpkin_soup", ModFoods.PUMPKIN_SOUP, FoodBuffs.SOUP);
	public static final Item RABBIT_POT_PIE = register("rabbit_pot_pie", WholeGoodItem::new, new Item.Properties());
	public static final Item RABBIT_POT_PIE_SLICE = registerFood("rabbit_pot_pie_slice", ModFoods.RABBIT_POT_PIE_SLICE, FoodBuffs.LIGHT_RABBIT);

	// Sweets
	public static final Item APPLE_PIE = registerWhole("apple_pie");
	public static final Item APPLE_PIE_SLICE = registerBaked("apple_pie_slice", ModFoods.APPLE_PIE_SLICE, FoodBuffs.SWEET);
	public static final Item CHERRY_PIE = registerWhole("cherry_pie");
	public static final Item CHERRY_PIE_SLICE = registerBaked("cherry_pie_slice", ModFoods.CHERRY_PIE_SLICE, FoodBuffs.SWEET);
	public static final Item PUMPKIN_PIE_SLICE = registerBaked("pumpkin_pie_slice", ModFoods.PUMPKIN_PIE_SLICE);
	public static final Item PLUM_PIE = registerWhole("plum_pie");
	public static final Item PLUM_PIE_SLICE = registerBaked("plum_pie_slice", ModFoods.PLUM_PIE_SLICE, FoodBuffs.SWEET);
	public static final Item BANANA_CREAM_PIE = registerWhole("banana_cream_pie");
	public static final Item BANANA_CREAM_PIE_SLICE = registerBaked("banana_cream_pie_slice", ModFoods.BANANA_CREAM_PIE_SLICE, FoodBuffs.SWEET);
	public static final Item CAKE_SLICE = registerBaked("cake_slice", ModFoods.CAKE_SLICE);
	public static final Item CHOCOLATE_CAKE = registerWhole("chocolate_cake");
	public static final Item CHOCOLATE_CAKE_SLICE = registerBaked("chocolate_cake_slice", ModFoods.CHOCOLATE_CAKE_SLICE, FoodBuffs.SWEET);
	public static final Item CARROT_CAKE = registerWhole("carrot_cake");
	public static final Item CARROT_CAKE_SLICE = registerBaked("carrot_cake_slice", ModFoods.CARROT_CAKE_SLICE, FoodBuffs.SWEET);
	public static final Item ORANGE_CAKE = registerWhole("orange_cake");
	public static final Item ORANGE_CAKE_SLICE = registerBaked("orange_cake_slice", ModFoods.ORANGE_CAKE_SLICE, FoodBuffs.SWEET);
	public static final Item BERRY_CHEESECAKE = registerWhole("berry_cheesecake");
	public static final Item BERRY_CHEESECAKE_SLICE = registerBaked("berry_cheesecake_slice", ModFoods.BERRY_CHEESECAKE_SLICE, FoodBuffs.SWEET);
	public static final Item CHORUS_TART = registerBaked("chorus_tart", ModFoods.CHORUS_TART, FoodBuffs.CHORUS);
	public static final Item PANCAKES = registerBaked("pancakes", ModFoods.PANCAKES, FoodBuffs.SWEET);
	public static final Item RICE_PUDDING = registerBowl("rice_pudding", ModFoods.RICE_PUDDING, FoodBuffs.SWEET);
	public static final Item BAGUETTE = registerBaked("baguette", ModFoods.BAGUETTE);
	public static final Item PRETZEL = registerBaked("pretzel", ModFoods.PRETZEL);
	public static final Item CHEESE_ROLL = registerBaked("cheese_roll", ModFoods.CHEESE_ROLL);
	public static final Item JAM_COOKIE = registerBaked("jam_cookie", ModFoods.JAM_COOKIE, FoodBuffs.SMALL_SWEET);
	public static final Item OREO = registerBaked("oreo", ModFoods.OREO, FoodBuffs.SMALL_SWEET);
	public static final Item CROISSANT = registerBaked("croissant", ModFoods.CROISSANT);
	public static final Item DOUGHNUT = registerBaked("doughnut", ModFoods.DOUGHNUT, FoodBuffs.SWEET);
	public static final Item CHOCOLATE_DOUGHNUT = registerBaked("chocolate_doughnut", ModFoods.CHOCOLATE_DOUGHNUT, FoodBuffs.SWEET);
	public static final Item CHERRY_CUPCAKE = registerBaked("cherry_cupcake", ModFoods.CHERRY_CUPCAKE, FoodBuffs.SWEET);
	public static final Item BROWNIE = registerBaked("brownie", ModFoods.BROWNIE, FoodBuffs.SWEET);
	public static final Item ECLAIR = registerBaked("eclair", ModFoods.ECLAIR, FoodBuffs.SWEET);
	public static final Item HONEY_BUN = registerBaked("honey_bun", ModFoods.HONEY_BUN, FoodBuffs.SWEET);
	public static final Item GLOW_BERRY_MUFFIN = registerBaked("glow_berry_muffin", ModFoods.GLOW_BERRY_MUFFIN, FoodBuffs.GLOW_BERRY);
	public static final Item BANANA_BREAD = registerWhole("banana_bread");
	public static final Item BANANA_BREAD_SLICE = registerBaked("banana_bread_slice", ModFoods.BANANA_BREAD_SLICE, FoodBuffs.SWEET);
	public static final Item CORNBREAD = registerWhole("cornbread");
	public static final Item CORNBREAD_SLICE = registerBaked("cornbread_slice", ModFoods.CORNBREAD_SLICE);
	public static final Item KNAFEH = registerWhole("knafeh");
	public static final Item KNAFEH_SLICE = registerBaked("knafeh_slice", ModFoods.KNAFEH_SLICE, FoodBuffs.SWEET);
	public static final Item KNAFEH_SANDWICH = registerBaked("knafeh_sandwich", ModFoods.KNAFEH_SANDWICH, FoodBuffs.BIG_SWEET);
	public static final Item BAKLAWA = registerBaked("baklawa", ModFoods.BAKLAWA, FoodBuffs.SWEET);
	public static final Item MAAMOUL = registerBaked("maamoul", ModFoods.MAAMOUL, FoodBuffs.SWEET);
	public static final Item AWAMAT = registerBaked("awamat", ModFoods.AWAMAT, FoodBuffs.SWEET);
	public static final Item CHOCOLATE_BAR = registerFood("chocolate_bar", ModFoods.CHOCOLATE_BAR, FoodBuffs.CHOCOLATE);
	public static final Item MELON_POPSICLE = registerSkewer("melon_popsicle", ModFoods.MELON_POPSICLE, FoodBuffs.SWEET);

	// Ice cream, and what to put it in
	public static final Item CREPE = registerBaked("crepe", ModFoods.CREPE, FoodBuffs.SMALL_SWEET);
	/** Recipes, models, names and the wiki are all made from this list, so a new flavor needs one more entry here and its colors. */
	public static final List<IceCream> ICE_CREAMS = List.of(
			iceCream("vanilla", VANILLA_EXTRACT, 1, FoodBuffs.SWEET),
			iceCream("chocolate", Items.COCOA_BEANS, 2, FoodBuffs.CHOCOLATE),
			iceCream("oreo", OREO, 2, FoodBuffs.SWEET),
			iceCream("sweet_berry", Items.SWEET_BERRIES, 2, FoodBuffs.SWEET),
			iceCream("glow_berry", Items.GLOW_BERRIES, 2, FoodBuffs.GLOW_BERRY),
			iceCream("cherry", CHERRIES, 2, FoodBuffs.SWEET),
			iceCream("plum", PLUM, 2, FoodBuffs.SWEET),
			iceCream("orange", ORANGE, 2, FoodBuffs.SWEET),
			iceCream("lemon", LEMON, 2, FoodBuffs.SWEET),
			iceCream("banana", BANANA, 2, FoodBuffs.SWEET),
			iceCream("apple", Items.APPLE, 2, FoodBuffs.SWEET),
			iceCream("pear", PEAR, 2, FoodBuffs.SWEET),
			iceCream("melon", Items.MELON_SLICE, 2, FoodBuffs.SWEET),
			iceCream("pumpkin", Items.PUMPKIN, 1, FoodBuffs.SWEET),
			iceCream("honey", Items.HONEY_BOTTLE, 1, FoodBuffs.SWEET),
			iceCream("chorus", Items.CHORUS_FRUIT, 2, FoodBuffs.CHORUS));

	public static final Item WAFFLE_CONE = registerBaked("waffle_cone", ModFoods.WAFFLE_CONE);

	static {
		// All scoops, then all cones and all crepes.
		ICE_CREAMS.forEach(flavor -> REGISTERED.add(flavor.cone()));
		ICE_CREAMS.forEach(flavor -> REGISTERED.add(flavor.crepe()));
	}

	public static final Item BANANA_SPLIT = registerFood("banana_split", ModFoods.BANANA_SPLIT, FoodBuffs.BIG_SWEET);
	public static final Item BROWNIE_SUNDAE = registerFood("brownie_sundae", ModFoods.BROWNIE_SUNDAE, FoodBuffs.BIG_SWEET);
	public static final Item ICE_CREAM_SANDWICH = registerFood("ice_cream_sandwich", ModFoods.ICE_CREAM_SANDWICH, FoodBuffs.SWEET);
	public static final Item APPLE_PIE_A_LA_MODE = registerFood("apple_pie_a_la_mode", ModFoods.APPLE_PIE_A_LA_MODE, FoodBuffs.SWEET);

	// Drinks, made in a blender
	public static final Item ORANGE_JUICE = registerDrink("orange_juice", ModFoods.JUICE, FoodBuffs.CITRUS_DRINK);
	public static final Item LIMONADA = registerDrink("limonada", ModFoods.JUICE, FoodBuffs.CITRUS_DRINK);
	public static final Item APPLE_JUICE = registerDrink("apple_juice", ModFoods.JUICE, FoodBuffs.FRUIT_DRINK);
	public static final Item PEAR_JUICE = registerDrink("pear_juice", ModFoods.JUICE, FoodBuffs.FRUIT_DRINK);
	public static final Item CHERRY_JUICE = registerDrink("cherry_juice", ModFoods.JUICE, FoodBuffs.FRUIT_DRINK);
	public static final Item PLUM_JUICE = registerDrink("plum_juice", ModFoods.JUICE, FoodBuffs.FRUIT_DRINK);
	public static final Item MELON_JUICE = registerDrink("melon_juice", ModFoods.JUICE, FoodBuffs.CITRUS_DRINK);
	public static final Item SWEET_BERRY_JUICE = registerDrink("sweet_berry_juice", ModFoods.JUICE, FoodBuffs.FRUIT_DRINK);
	public static final Item GLOW_BERRY_JUICE = registerDrink("glow_berry_juice", ModFoods.JUICE, FoodBuffs.GLOWING_DRINK);
	public static final Item BANANA_SMOOTHIE = registerDrink("banana_smoothie", ModFoods.SMOOTHIE, FoodBuffs.SIMPLE_SMOOTHIE);
	public static final Item TROPICAL_SMOOTHIE = registerDrink("tropical_smoothie", ModFoods.SMOOTHIE, FoodBuffs.SMOOTHIE);
	public static final Item BERRY_SMOOTHIE = registerDrink("berry_smoothie", ModFoods.SMOOTHIE, FoodBuffs.SMOOTHIE);
	public static final Item ORCHARD_SMOOTHIE = registerDrink("orchard_smoothie", ModFoods.SMOOTHIE, FoodBuffs.SMOOTHIE);
	public static final Item MIXED_FRUIT_SMOOTHIE = registerDrink("mixed_fruit_smoothie", ModFoods.SMOOTHIE, FoodBuffs.SIMPLE_SMOOTHIE);

	static {
		ICE_CREAMS.forEach(flavor -> REGISTERED.add(flavor.milkshake()));
	}

	/** From several flavors, or from ice cream and fruit. */
	public static final Item SWIRL_MILKSHAKE = registerDrink("swirl_milkshake", ModFoods.MILKSHAKE, FoodBuffs.MILKSHAKE);

	/** Cuts food on a cutting board. */
	public static final Item KNIFE = create("knife", new Item.Properties()
			.durability(250)
			.enchantable(14)
			.repairable(ItemTags.IRON_TOOL_MATERIALS));

	/** Lists every recipe and where each plant grows. */

	private ModItems() {
	}

	/** Loads this class, which registers every item above. */
	public static void initialize() {
	}

	/** A flavor of ice cream with what is made from it. Only the scoop is listed right away. */
	private static IceCream iceCream(String name, Item from, int count, Consumable buff) {
		return new IceCream(name, from, count, registerFood(name + "_ice_cream", ModFoods.ICE_CREAM, buff),
				create(name + "_ice_cream_cone", new Item.Properties().food(ModFoods.ICE_CREAM_CONE, buff)),
				create("loaded_" + name + "_crepe", new Item.Properties().food(ModFoods.LOADED_CREPE, FoodBuffs.BIG_SWEET)),
				create(name + "_milkshake", drink(ModFoods.MILKSHAKE, FoodBuffs.MILKSHAKE)));
	}

	/** See {@link Sliceable}. Composted like vanilla's cake. */
	private static Item registerWhole(String name) {
		return register(name, WholeGoodItem::new, new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_ALWAYS_ADD_ONE));
	}

	private static Item registerFood(String name, FoodProperties food) {
		return registerFood(name, food, Consumables.DEFAULT_FOOD);
	}

	private static Item registerFood(String name, FoodProperties food, Consumable buff) {
		return register(name, new Item.Properties().food(food, buff));
	}

	/** Picked from a plant, so it can be composted like vanilla's crops. */
	private static Item registerProduce(String name, FoodProperties food) {
		return register(name, new Item.Properties().food(food).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));
	}

	/** Eaten and shared by villagers, like vanilla's carrots. */
	private static Item registerVegetable(String name, FoodProperties food) {
		return register(name, new Item.Properties().food(food).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM).villagerFood(1));
	}

	/** Made from plants, so it can be composted like vanilla's bread. */
	private static Item registerBaked(String name, FoodProperties food) {
		return registerBaked(name, food, Consumables.DEFAULT_FOOD);
	}

	private static Item registerBaked(String name, FoodProperties food, Consumable buff) {
		return register(name, new Item.Properties().food(food, buff).compostable(ContextIntProviders.COMPOSTABLE_MEDIUM_HIGH));
	}

	/** Leaves its stick. */
	private static Item registerSkewer(String name, FoodProperties food) {
		return registerSkewer(name, food, Consumables.DEFAULT_FOOD);
	}

	private static Item registerSkewer(String name, FoodProperties food, Consumable buff) {
		return register(name, new Item.Properties().food(food, buff).usingConvertsTo(Items.STICK));
	}

	private static Item registerBowl(String name, FoodProperties food) {
		return registerBowl(name, food, Consumables.DEFAULT_FOOD);
	}

	private static Item registerBowl(String name, FoodProperties food, Consumable buff) {
		return register(name, new Item.Properties()
				.food(food, buff)
				.usingConvertsTo(Items.BOWL)
				.stacksTo(1));
	}

	private static Item registerJam(String name, FoodProperties food) {
		return register(name, new Item.Properties()
				.food(food)
				.craftRemainder(Items.GLASS_BOTTLE)
				.usingConvertsTo(Items.GLASS_BOTTLE)
				.stacksTo(16));
	}

	private static Item registerDrink(String name, FoodProperties food, Consumable buff) {
		return register(name, drink(food, buff));
	}

	private static Item.Properties drink(FoodProperties food, Consumable buff) {
		return new Item.Properties()
				.food(food, buff)
				.craftRemainder(Items.GLASS_BOTTLE)
				.usingConvertsTo(Items.GLASS_BOTTLE)
				.stacksTo(16);
	}

	private static Item register(String name, Item.Properties properties) {
		return register(name, Item::new, properties);
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		Item item = create(name, factory, properties);
		REGISTERED.add(item);
		return item;
	}

	private static Item create(String name, Item.Properties properties) {
		return create(name, Item::new, properties);
	}

	private static Item create(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, JEHomestead.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}
}
