package com.jehomestead.client.datagen;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.TierChestBlock;
import com.jehomestead.block.Trim;
import com.jehomestead.block.Windows;
import com.jehomestead.block.Chests;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Curtains;
import com.jehomestead.block.Dining;
import com.jehomestead.block.FreezerBlock;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.Tableware;
import com.jehomestead.client.screen.StorageScreen;
import com.jehomestead.item.ModCreativeTabs;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.StorageUpgradeItem;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;

public class ModEnglishProvider extends FabricLanguageProvider {
	public ModEnglishProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
		builder.add(ModCreativeTabs.TITLE_KEY, "JEHomestead Food & Plants");
		builder.add(ModCreativeTabs.FURNITURE_TITLE_KEY, "JEHomestead Furniture & Tools");
		builder.add(ModCreativeTabs.WINDOWS_TITLE_KEY, "JEHomestead Windows");

		builder.add(ModBlocks.STOVE, "Stove");
		builder.add(ModBlocks.BAKERS_OVEN, "Baker's Oven");
		builder.add(ModBlocks.COOKING_STATION, "Cooking Station");
		builder.add(ModBlocks.CAKE_STAND, "Cake Stand");
		builder.add(ModBlocks.BREAD_BASKET, "Bread Basket");
		builder.add(ModBlocks.FRIDGE, "Fridge");
		builder.add(ModBlocks.FREEZER, "Chest Freezer");
		builder.add(FreezerBlock.LARGE_TITLE_KEY, "Large Chest Freezer");
		builder.add(TierChestBlock.LARGE_TITLE_KEY, "Large %s");
		builder.add(StorageScreen.SORT_KEY, "Sort");
		builder.add(StorageUpgradeItem.NEXT_KEY, "This needs the %s next");
		builder.add(StorageUpgradeItem.FINISHED_KEY, "This has the best upgrade already");
		builder.add(StorageUpgradeItem.PAIR_KEY, "A double chest needs two upgrades");

		for (Chests.Chest chest : Chests.ALL) {
			builder.add(chest.block(), words(BuiltInRegistries.BLOCK.getKey(chest.block()).getPath()));
			builder.add(chest.upgrade(), words(BuiltInRegistries.ITEM.getKey(chest.upgrade()).getPath()));
		}

		for (Counters.Counter counter : Counters.ALL) {
			String wood = words(counter.wood().name());
			builder.add(counter.plain(), wood + " Counter");
			builder.add(counter.drawers(), wood + " Counter with Drawers");
			builder.add(counter.doors(), wood + " Counter with Doors");
			builder.add(counter.sink(), wood + " Sink");
			builder.add(counter.wallCabinet(), wood + " Wall Cabinet");
			builder.add(counter.displayCase(), wood + " Display Case");
			builder.add(counter.pantry(), wood + " Pantry");
			builder.add(counter.drinksRack(), wood + " Drinks Rack");
		}

		builder.add(Counters.TOP_KEY, "Top: %s");

		for (Dining.Set set : Dining.ALL) {
			String wood = words(set.counter().wood().name());
			builder.add(set.table(), wood + " Table");
			builder.add(set.chair(), wood + " Chair");
			builder.add(set.stool(), wood + " Bar Stool");
		}

		for (Curtains.Curtain curtain : Curtains.ALL) {
			builder.add(curtain.block(), words(curtain.color().getSerializedName()) + " Curtain");
		}

		builder.add(ModBlocks.PENDANT_LAMP, "Pendant Lamp");
		builder.add(ModBlocks.RANGE_HOOD, "Range Hood");
		builder.add(ModBlocks.UTENSIL_RAIL, "Utensil Rail");

		Furniture.PIECES.forEach(piece -> builder.add(piece.translationKey(), words(piece.name()).replace("With", "with")));
		builder.add("jehomestead.furniture.counter_with_stone_top", "Counter with Stone Top");
		builder.add(ModBlocks.SEAT, "Seat");

		for (Trim trim : Trim.values()) {
			builder.add(Trim.KEY + trim.id(), words(trim.id()) + " Trim");
		}

		builder.add("jehomestead.glass_cutter.needs", "Needs 1 %s");

		for (Windows.Window window : Windows.ALL) {
			builder.add(window.block(), words((window.color() == null ? "" : window.glass() + "_") + window.design().getSerializedName()) + (window.shape() == Windows.Shape.PANE ? " Window" : " Glass"));
		}

		builder.add(ModItems.TOMATO, "Tomato");
		builder.add(ModItems.LETTUCE, "Lettuce");
		builder.add(ModItems.ONION, "Onion");
		builder.add(ModItems.CORN, "Corn");
		builder.add(ModItems.BELL_PEPPER, "Bell Pepper");
		builder.add(ModItems.CUCUMBER, "Cucumber");
		builder.add(ModItems.CHICKPEAS, "Chickpeas");
		builder.add(ModItems.PARSLEY, "Parsley");
		builder.add(ModItems.EGGPLANT, "Eggplant");
		builder.add(ModItems.RICE, "Rice");
		builder.add(ModItems.PEAR, "Pear");
		builder.add(ModItems.CHERRIES, "Cherries");
		builder.add(ModItems.PLUM, "Plum");
		builder.add(ModItems.ORANGE, "Orange");
		builder.add(ModItems.LEMON, "Lemon");
		builder.add(ModItems.BANANA, "Banana");

		builder.add(ModItems.BREAD_SLICE, "Bread Slice");
		builder.add(ModItems.FLOUR, "Flour");
		builder.add(ModItems.BUTTER, "Butter");
		builder.add(ModItems.CHEESE, "Cheese");
		builder.add(ModItems.SWEET_BERRY_JAM, "Sweet Berry Jam");
		builder.add(ModItems.RAW_FRIES, "Raw Fries");
		builder.add(ModItems.RAW_HASH_BROWN, "Raw Hash Brown");
		builder.add(ModItems.NETHER_WART_JAM, "Nether Wart Jam");
		builder.add(ModItems.PLUM_JAM, "Plum Jam");
		builder.add(ModItems.PIE_CRUST, "Pie Crust");

		builder.add(ModItems.FRIED_EGG, "Fried Egg");
		builder.add(ModItems.TOAST, "Toast");
		builder.add(ModItems.FRIES, "Fries");
		builder.add(ModItems.HASH_BROWN, "Hash Brown");
		builder.add(ModItems.ROASTED_CARROT, "Roasted Carrot");
		builder.add(ModItems.GRILLED_CACTUS, "Grilled Cactus");
		builder.add(ModItems.POPCORN, "Popcorn");
		builder.add(ModItems.GRILLED_CORN, "Grilled Corn");
		builder.add(ModItems.GRILLED_EGGPLANT, "Grilled Eggplant");
		builder.add(ModItems.COOKED_RICE, "Cooked Rice");
		builder.add(ModItems.BAKED_PEAR, "Baked Pear");

		builder.add(ModItems.RAW_BACON, "Raw Bacon");
		builder.add(ModItems.BACON, "Bacon");
		builder.add(ModItems.RAW_BEEF_PATTY, "Raw Beef Patty");
		builder.add(ModItems.BEEF_PATTY, "Beef Patty");
		builder.add(ModItems.RAW_CHICKEN_STRIP, "Raw Chicken Strip");
		builder.add(ModItems.CHICKEN_STRIP, "Chicken Strip");
		builder.add(ModItems.RAW_MUTTON_CHOP, "Raw Mutton Chop");
		builder.add(ModItems.MUTTON_CHOP, "Mutton Chop");
		builder.add(ModItems.RAW_RABBIT_LEG, "Raw Rabbit Leg");
		builder.add(ModItems.RABBIT_LEG, "Rabbit Leg");
		builder.add(ModItems.RAW_COD_FILLET, "Raw Cod Fillet");
		builder.add(ModItems.COD_FILLET, "Cod Fillet");
		builder.add(ModItems.RAW_SALMON_SLICE, "Raw Salmon Slice");
		builder.add(ModItems.SALMON_SLICE, "Salmon Slice");
		builder.add(ModItems.TOMATO_SLICES, "Tomato Slices");
		builder.add(ModItems.ONION_SLICES, "Onion Slices");
		builder.add(ModItems.CUCUMBER_SLICES, "Cucumber Slices");
		builder.add(ModItems.CARROT_STICKS, "Carrot Sticks");

		builder.add(ModItems.BUTTERED_TOAST, "Buttered Toast");
		builder.add(ModItems.JAM_ON_TOAST, "Jam on Toast");
		builder.add(ModItems.EGG_ON_TOAST, "Egg on Toast");
		builder.add(ModItems.FRIED_EGG_SANDWICH, "Fried Egg Sandwich");
		builder.add(ModItems.CHICKEN_SANDWICH, "Chicken Sandwich");
		builder.add(ModItems.STEAK_SANDWICH, "Steak Sandwich");
		builder.add(ModItems.PORK_SANDWICH, "Pork Sandwich");
		builder.add(ModItems.BLT_SANDWICH, "BLT Sandwich");
		builder.add(ModItems.CHEESE_SANDWICH, "Cheese Sandwich");
		builder.add(ModItems.GRILLED_CHEESE, "Grilled Cheese");
		builder.add(ModItems.MUSHROOMS_ON_TOAST, "Mushrooms on Toast");
		builder.add(ModItems.FISH_SANDWICH, "Fish Sandwich");
		builder.add(ModItems.FISH_AND_CHIPS, "Fish and Chips");
		builder.add(ModItems.BURGER_BUN, "Burger Bun");
		builder.add(ModItems.BACON_AND_EGGS, "Bacon and Eggs");
		builder.add(ModItems.OMELETTE, "Omelette");
		builder.add(ModItems.FULL_BREAKFAST, "Full Breakfast");
		builder.add(ModItems.LOADED_POTATO, "Loaded Potato");
		builder.add(ModItems.HAMBURGER, "Hamburger");
		builder.add(ModItems.BACON_CHEESEBURGER, "Bacon Cheeseburger");
		builder.add(ModItems.CHICKEN_AND_FRIES, "Chicken and Fries");
		builder.add(ModItems.MUTTON_CHOPS_AND_CORN, "Mutton Chops and Corn");
		builder.add(ModItems.RABBIT_AND_CARROTS, "Rabbit and Carrots");
		builder.add(ModItems.KELP_ROLL, "Kelp Roll");
		builder.add(ModItems.MUTTON_SKEWER, "Mutton Skewer");
		builder.add(ModItems.FUNGUS_SKEWER, "Fungus Skewer");
		builder.add(ModItems.VEGETABLE_SKEWER, "Vegetable Skewer");
		builder.add(ModItems.STUFFED_PEPPER, "Stuffed Pepper");
		builder.add(ModItems.GARDEN_SALAD, "Garden Salad");
		builder.add(ModItems.FRESH_SALAD, "Fresh Salad");
		builder.add(ModItems.CHICKEN_SALAD, "Chicken Salad");
		builder.add(ModItems.CAESAR_SALAD, "Caesar Salad");
		builder.add(ModItems.CHICKEN_CAESAR_SALAD, "Chicken Caesar Salad");
		builder.add(ModItems.SALMON_ROLL, "Salmon Roll");
		builder.add(ModItems.GARDEN_ROLL, "Garden Roll");
		builder.add(ModItems.SALMON_NIGIRI, "Salmon Nigiri");
		builder.add(ModItems.SALMON_RICE_BOWL, "Salmon Rice Bowl");
		builder.add(ModItems.FRIED_RICE, "Fried Rice");
		builder.add(ModItems.ORANGE_CHICKEN, "Orange Chicken");
		builder.add(ModItems.FISH_STEW, "Fish Stew");
		builder.add(ModItems.FISH_BURGER, "Fish Burger");
		builder.add(ModItems.FISH_TACOS, "Fish Tacos");
		builder.add(ModItems.BEEF_TACOS, "Beef Tacos");
		builder.add(ModItems.PIZZA, "Pizza");
		builder.add(ModItems.PIZZA_SLICE, "Pizza Slice");
		builder.add(ModItems.PITA_BREAD, "Pita Bread");
		builder.add(ModItems.KAAK, "Kaak");
		builder.add(ModItems.MANOUSHE_JEBNEH, "Man'oushe Jebneh");
		builder.add(ModItems.LAHM_BI_AJIN, "Lahm bi Ajin");
		builder.add(ModItems.SAMBOUSEK, "Sambousek");
		builder.add(ModItems.RAKAKAT, "Rakakat");
		builder.add(ModItems.RAW_FALAFEL, "Raw Falafel");
		builder.add(ModItems.FALAFEL, "Falafel");
		builder.add(ModItems.FALAFEL_WRAP, "Falafel Wrap");
		builder.add(ModItems.CHICKEN_SHAWARMA, "Chicken Shawarma");
		builder.add(ModItems.BEEF_SHAWARMA, "Beef Shawarma");
		builder.add(ModItems.SHISH_TAOUK, "Shish Taouk");
		builder.add(ModItems.KAFTA_SKEWER, "Kafta Skewer");
		builder.add(ModItems.HUMMUS, "Hummus");
		builder.add(ModItems.MOUTABAL, "Moutabal");
		builder.add(ModItems.TABBOULEH, "Tabbouleh");
		builder.add(ModItems.FRUIT_SALAD, "Fruit Salad");
		builder.add(ModItems.TOMATO_SOUP, "Tomato Soup");
		builder.add(ModItems.PUMPKIN_SOUP, "Pumpkin Soup");
		builder.add(ModItems.RABBIT_POT_PIE, "Rabbit Pot Pie");
		builder.add(ModItems.RABBIT_POT_PIE_SLICE, "Slice of Rabbit Pot Pie");

		builder.add(ModItems.APPLE_PIE, "Apple Pie");
		builder.add(ModItems.APPLE_PIE_SLICE, "Slice of Apple Pie");
		builder.add(ModItems.CHERRY_PIE, "Cherry Pie");
		builder.add(ModItems.CHERRY_PIE_SLICE, "Slice of Cherry Pie");
		builder.add(ModItems.PUMPKIN_PIE_SLICE, "Slice of Pumpkin Pie");
		builder.add(ModItems.PLUM_PIE, "Plum Pie");
		builder.add(ModItems.PLUM_PIE_SLICE, "Slice of Plum Pie");
		builder.add(ModItems.BANANA_CREAM_PIE, "Banana Cream Pie");
		builder.add(ModItems.BANANA_CREAM_PIE_SLICE, "Slice of Banana Cream Pie");
		builder.add(ModItems.CAKE_SLICE, "Slice of Cake");
		builder.add(ModItems.CHOCOLATE_CAKE, "Chocolate Cake");
		builder.add(ModItems.CHOCOLATE_CAKE_SLICE, "Slice of Chocolate Cake");
		builder.add(ModItems.CARROT_CAKE, "Carrot Cake");
		builder.add(ModItems.CARROT_CAKE_SLICE, "Slice of Carrot Cake");
		builder.add(ModItems.ORANGE_CAKE, "Orange Cake");
		builder.add(ModItems.ORANGE_CAKE_SLICE, "Slice of Orange Cake");
		builder.add(ModItems.BERRY_CHEESECAKE, "Berry Cheesecake");
		builder.add(ModItems.BERRY_CHEESECAKE_SLICE, "Slice of Berry Cheesecake");
		builder.add(ModItems.CHORUS_TART, "Chorus Tart");
		builder.add(ModItems.PANCAKES, "Pancakes");
		builder.add(ModItems.RICE_PUDDING, "Rice Pudding");
		builder.add(ModItems.BAGUETTE, "Baguette");
		builder.add(ModItems.PRETZEL, "Pretzel");
		builder.add(ModItems.CHEESE_ROLL, "Cheese Roll");
		builder.add(ModItems.JAM_COOKIE, "Jam Cookie");
		builder.add(ModItems.CROISSANT, "Croissant");
		builder.add(ModItems.DOUGHNUT, "Doughnut");
		builder.add(ModItems.CHOCOLATE_DOUGHNUT, "Chocolate Doughnut");
		builder.add(ModItems.CHERRY_CUPCAKE, "Cherry Cupcake");
		builder.add(ModItems.BROWNIE, "Brownie");
		builder.add(ModItems.ECLAIR, "Éclair");
		builder.add(ModItems.HONEY_BUN, "Honey Bun");
		builder.add(ModItems.GLOW_BERRY_MUFFIN, "Glow Berry Muffin");
		builder.add(ModItems.BANANA_BREAD, "Banana Bread");
		builder.add(ModItems.BANANA_BREAD_SLICE, "Slice of Banana Bread");
		builder.add(ModItems.CORNBREAD, "Cornbread");
		builder.add(ModItems.CORNBREAD_SLICE, "Slice of Cornbread");
		builder.add(ModItems.KNAFEH, "Knafeh");
		builder.add(ModItems.KNAFEH_SLICE, "Slice of Knafeh");
		builder.add(ModItems.KNAFEH_SANDWICH, "Knafeh Sandwich");
		builder.add(ModItems.BAKLAWA, "Baklawa");
		builder.add(ModItems.MAAMOUL, "Ma'amoul");
		builder.add(ModItems.AWAMAT, "Awamat");
		builder.add(ModItems.CHOCOLATE_BAR, "Chocolate Bar");
		builder.add(ModItems.MELON_POPSICLE, "Melon Popsicle");
		builder.add(ModItems.ORANGE_JUICE, "Orange Juice");
		builder.add(ModItems.LIMONADA, "Limonada");
		builder.add(ModItems.APPLE_JUICE, "Apple Juice");
		builder.add(ModItems.PEAR_JUICE, "Pear Juice");
		builder.add(ModItems.CHERRY_JUICE, "Cherry Juice");
		builder.add(ModItems.PLUM_JUICE, "Plum Juice");
		builder.add(ModItems.MELON_JUICE, "Melon Juice");
		builder.add(ModItems.SWEET_BERRY_JUICE, "Sweet Berry Juice");
		builder.add(ModItems.GLOW_BERRY_JUICE, "Glow Berry Juice");
		builder.add(ModItems.BANANA_SMOOTHIE, "Banana Smoothie");
		builder.add(ModItems.TROPICAL_SMOOTHIE, "Tropical Smoothie");
		builder.add(ModItems.BERRY_SMOOTHIE, "Berry Smoothie");
		builder.add(ModItems.ORCHARD_SMOOTHIE, "Orchard Smoothie");
		builder.add(ModItems.MIXED_FRUIT_SMOOTHIE, "Mixed Fruit Smoothie");

		builder.add(ModItems.GUIDEBOOK, "Guidebook");
		builder.add("jehomestead.guidebook.title", "JEHomestead Guide");
		builder.add("jehomestead.guidebook.contents", "Contents");
		builder.add("jehomestead.guidebook.crafting", "Crafting");
		builder.add("jehomestead.guidebook.cooking", "Cooking");
		builder.add("jehomestead.guidebook.cutting", "Cutting Board");
		builder.add("jehomestead.guidebook.blending", "Blender");
		builder.add("jehomestead.guidebook.baking", "Baking");
		builder.add("jehomestead.guidebook.oven", "Make flour from wheat. The oven takes all ingredients from your inventory. Click Bake again for more.");
		builder.add("jehomestead.guidebook.oven_fuel", "It burns what a furnace does. Click its window to take back what hasn't started.");
		builder.add("jehomestead.guidebook.display_case", "A display case has four places. Point at one to fill or empty it. Cases of the same wood join.");
		builder.add("jehomestead.guidebook.cake_stand", "A cake stand holds a cake, a pie or four small foods. A bread basket fits six.");
		builder.add("jehomestead.guidebook.whole_goods", "Cakes, pies, loaves and pizza are for sharing. Place them, also on a plate or tray, and use them to eat a slice.");
		builder.add("jehomestead.guidebook.slices", "Use a knife to cut off a slice to keep. Sneak and use an empty hand to pick up the rest. In a crafting grid, they split into slices.");
		builder.add("jehomestead.guidebook.furniture", "Furniture");
		builder.add("jehomestead.guidebook.countertops", "Counters and sinks can have a top of stone instead of wood. Choose one of 13 stones at the workbench.");
		builder.add("jehomestead.guidebook.sinks", "Fill buckets and bottles at a sink. It never runs dry.");
		builder.add("jehomestead.guidebook.stove", "A stove cooks four foods at once on one fire. Its burners cook what a smoker does.");
		builder.add("jehomestead.furniture_workbench.dining", "Tables and Seats");
		builder.add("jehomestead.furniture_workbench.kitchen", "Kitchen");
		builder.add("jehomestead.furniture_workbench.walls", "Walls and Ceiling");
		builder.add("jehomestead.furniture_workbench.bakery", "Bakery");
		builder.add("jehomestead.furniture_workbench.tableware", "Plates and Trays");
		builder.add("jehomestead.bakers_oven.bread", "Bread");
		builder.add("jehomestead.bakers_oven.pastries", "Pastries");
		builder.add("jehomestead.bakers_oven.cakes", "Cakes");
		builder.add("jehomestead.bakers_oven.pies", "Pies");
		builder.add("jehomestead.bakers_oven.cook", "Bake");
		builder.add("jehomestead.bakers_oven.cook_all", "Hold Shift for up to a full stack");
		builder.add("jehomestead.bakers_oven.batches", "In the oven: %s of %s");
		builder.add("jehomestead.bakers_oven.give_back", "Click to take back what waits");
		builder.add("jehomestead.kitchen.time_left", "Done in %s");
		builder.add("jehomestead.kitchen.needs_fuel", "Needs fuel, like coal");
		builder.add("jehomestead.kitchen.full", "No room. Take out finished food.");
		builder.add("jehomestead.kitchen.missing", "Missing: %s");
		builder.add("jehomestead.kitchen.busy", "%s has to be finished first, or taken back");
		builder.add("jehomestead.kitchen.line_full", "No more than %s can wait at once");
		builder.add("jehomestead.cooking_station.breakfast", "Breakfast");
		builder.add("jehomestead.cooking_station.sandwiches", "Sandwiches, Burgers and Tacos");
		builder.add("jehomestead.cooking_station.bowls", "Salads and Soups");
		builder.add("jehomestead.cooking_station.mains", "Main Dishes");
		builder.add("jehomestead.cooking_station.rice", "Rice and Sushi");
		builder.add("jehomestead.cooking_station.sides", "Sides");
		builder.add("jehomestead.cooking_station.meats", "Meat and Fish");
		builder.add("jehomestead.cooking_station.make", "Make");
		builder.add("jehomestead.cooking_station.missing", "You have %s of %s");
		builder.add("jehomestead.cooking_station.make_all", "Hold Shift for up to a full stack.");
		builder.add("jehomestead.cooking_station.or", "or %s %s");
		builder.add("jehomestead.guidebook.cooking_station", "Choose a dish, and it takes the ingredients from your inventory. It cuts what is whole, cooks what is raw, and hands you the dish at once.");
		builder.add("jehomestead.guidebook.tableware", "Use food on a plate or a tray to serve it. Trays of the same wood join side by side.");
		builder.add("jehomestead.guidebook.cushions", "Use wool on a seat for a cushion, and carpet on a table for a tablecloth. Shears take them off.");
		builder.add("jehomestead.guidebook.curtains", "Curtains of one color open together. Use a lamp to turn it off.");
		builder.add("jehomestead.guidebook.racks", "A drinks rack shows six drinks, jams or honey bottles. A utensil rail has four hooks for anything. Point at a place to fill or empty it.");
		builder.add("jehomestead.guidebook.range_hood", "A range hood up to three blocks above a stove or an oven takes in the smoke. Use it to turn its light off.");
		builder.add("jehomestead.guidebook.storage", "Storage");
		builder.add("jehomestead.guidebook.storage_upgrades", "Sneak and use a storage upgrade on a placed chest, fridge, pantry, freezer, wall cabinet or counter with storage.");
		builder.add("jehomestead.guidebook.storage_order", "Iron comes first, then gold, diamond and netherite. A double chest needs two.");
		builder.add("jehomestead.guidebook.slots", "%s slots");
		builder.add("jehomestead.guidebook.storage_furniture", "Furniture holds as much as a chest of the same tier, and a fridge or a pantry a bit more. It keeps its upgrade when it is broken, but drops what is inside.");
		builder.add("jehomestead.guidebook.storage_sorting", "The small button at the top right sorts what is inside.");
		builder.add("jehomestead.guidebook.windows", "Windows");
		builder.add("jehomestead.guidebook.window_frames", "Panes and glass blocks can be cut. Gold and copper trims need a nugget. Dye or a nugget also changes a placed window.");
		builder.add("jehomestead.guidebook.vegetables", "Vegetables");
		builder.add("jehomestead.guidebook.fruit", "Fruit Trees");
		builder.add("jehomestead.guidebook.biomes", "Biomes");
		builder.add("jehomestead.guidebook.hint", "Click words and items to turn to their page.");
		builder.add("jehomestead.guidebook.vegetable", "Wild plants drop seeds for farmland. Farmers and wandering traders may sell seeds.");
		builder.add("jehomestead.guidebook.water_vegetable", "Grows at the water's edge. Plant seeds on dirt under one block of water. Farmers and wandering traders may sell seeds.");
		builder.add("jehomestead.guidebook.fruit_tree", "Found among %s. Pick ripe fruit by hand. It grows back.");
		builder.add("jehomestead.guidebook.chunks", "1 in %s chunks");
		builder.add("jehomestead.guidebook.trees", "1 in %s trees");

		advancement(builder, "root", "JEHomestead", "Find a wild vegetable or its seeds");
		advancement(builder, "cut_food", "Chop Chop", "Cut food with a knife on a cutting board");
		advancement(builder, "serve_food", "Dinner Is Served", "Put food on a plate or tray");
		advancement(builder, "full_breakfast", "Rise and Dine", "Make a full breakfast");
		advancement(builder, "plant_rice", "Rice to Meet You", "Plant rice on dirt under one block of water");
		advancement(builder, "sushi", "That's How I Roll", "Make any kind of sushi");
		advancement(builder, "blend_drink", "Smooth Operator", "Make a drink in a blender");
		advancement(builder, "all_fruits", "Pick of the Bunch", "Eat an apple, a pear, sweet cherries, a plum, an orange, a lemon and a banana");
		advancement(builder, "bake", "Fresh from the Oven", "Bake something in a baker's oven");
		advancement(builder, "all_cakes", "Let Them Eat Cake", "Bake a cake, a chocolate cake, a carrot cake, an orange cake and a berry cheesecake");
		advancement(builder, "sit_down", "Take a Seat", "Sit down on a chair");
		advancement(builder, "cut_window", "Window of Opportunity", "Cut a window at a glass cutter");
		advancement(builder, "upgrade_storage", "Room for More", "Use a storage upgrade on a placed chest or other storage");

		builder.add(ModItems.KNIFE, "Knife");
		Tableware.blocks().forEach(block -> builder.add(block, words(BuiltInRegistries.BLOCK.getKey(block).getPath())));
		builder.add(ModBlocks.CUTTING_BOARD, "Cutting Board");
		builder.add(ModBlocks.BLENDER, "Blender");
		builder.add(ModBlocks.GLASS_CUTTER, "Glass Cutter");
		builder.add(ModBlocks.FURNITURE_WORKBENCH, "Furniture Workbench");
		builder.add("jehomestead.jei.cutting", "Cutting");
		builder.add("jehomestead.jei.blending", "Blending");
		builder.add("jehomestead.jei.baking", "Baking");
		builder.add("jehomestead.jei.cooking", "Cooking Station");
		builder.add("jehomestead.jei.glass_cutting", "Glass Cutting");
		builder.add("jehomestead.jei.furniture", "Furniture");
		builder.add("jehomestead.jei.any_other_mix", "Any other mix of fruit");
		builder.add("subtitles.jehomestead.block.blender.blend", "Blender whirs");
		builder.add("subtitles.jehomestead.block.kitchen.done", "Food is done");
		builder.add(ModBlocks.PLACED_BOWL, "Bowl of Food");
		builder.add(ModBlocks.PLACED_JAR, "Jar of Food");
		builder.add(ModBlocks.PLACED_GOOD, "Baked Good");

		vegetable(builder, "tomato", "Tomato Seeds", "Tomatoes");
		vegetable(builder, "lettuce", "Lettuce Seeds", "Lettuce");
		vegetable(builder, "onion", "Onion Seeds", "Onions");
		vegetable(builder, "corn", "Corn Kernels", "Corn");
		vegetable(builder, "bell_pepper", "Bell Pepper Seeds", "Bell Peppers");
		vegetable(builder, "cucumber", "Cucumber Seeds", "Cucumbers");
		vegetable(builder, "chickpea", "Dried Chickpeas", "Chickpea Plants");
		vegetable(builder, "parsley", "Parsley Seeds", "Parsley");
		vegetable(builder, "eggplant", "Eggplant Seeds", "Eggplants");
		vegetable(builder, "rice", "Rice Seeds", "Rice Plants");
		fruit(builder, "apple", "Apple");
		fruit(builder, "pear", "Pear");
		fruit(builder, "sweet_cherry", "Sweet Cherry");
		fruit(builder, "plum", "Plum");
		fruit(builder, "orange", "Orange");
		fruit(builder, "lemon", "Lemon");
		fruit(builder, "banana", "Banana");
	}

	/** @param name in lower case, with underscores */
	private static String words(String name) {
		return Arrays.stream(name.split("_")).map(StringUtils::capitalize).collect(Collectors.joining(" "));
	}

	private static void advancement(TranslationBuilder builder, String name, String title, String description) {
		builder.add("advancements.jehomestead." + name + ".title", title);
		builder.add("advancements.jehomestead." + name + ".description", description);
	}

	private static void vegetable(TranslationBuilder builder, String name, String seeds, String plants) {
		Vegetable vegetable = ModPlants.VEGETABLES.stream().filter(entry -> entry.name().equals(name)).findFirst().orElseThrow();
		builder.add(vegetable.seeds(), seeds);
		builder.add(vegetable.crop(), plants);
		builder.add(vegetable.wild(), "Wild " + plants);
	}

	private static void fruit(TranslationBuilder builder, String name, String title) {
		Fruit fruit = ModPlants.FRUITS.stream().filter(entry -> entry.name().equals(name)).findFirst().orElseThrow();
		builder.add(fruit.leaves(), title + " Leaves");
		builder.add(fruit.sapling(), title + " Sapling");
		builder.add(fruit.pottedSapling(), "Potted " + title + " Sapling");
	}
}
