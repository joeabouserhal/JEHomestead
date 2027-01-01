package com.jehomestead.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Chests;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.CuttingBoardBlock;
import com.jehomestead.block.PlateBlock;
import com.jehomestead.item.IceCream;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;
import com.jehomestead.plant.ModPlants;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class ModItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
	/** Shared between mods, so that they can use each other's knives. */
	private static final TagKey<Item> COMMON_KNIVES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "tools/knife"));
	private static final List<Item> RAW_CUTS = List.of(ModItems.RAW_BACON, ModItems.RAW_BEEF_PATTY, ModItems.RAW_CHICKEN_STRIP,
			ModItems.RAW_MUTTON_CHOP, ModItems.RAW_RABBIT_LEG);
	private static final List<Item> COOKED_CUTS = List.of(ModItems.BACON, ModItems.BEEF_PATTY, ModItems.CHICKEN_STRIP,
			ModItems.MUTTON_CHOP, ModItems.RABBIT_LEG);
	private static final List<Item> CUT_VEGETABLES = List.of(ModItems.TOMATO_SLICES, ModItems.ONION_SLICES, ModItems.CUCUMBER_SLICES, ModItems.CARROT_STICKS);
	private static final List<Item> JUICES = List.of(ModItems.ORANGE_JUICE, ModItems.LIMONADA, ModItems.APPLE_JUICE, ModItems.PEAR_JUICE, ModItems.CHERRY_JUICE,
			ModItems.PLUM_JUICE, ModItems.MELON_JUICE, ModItems.SWEET_BERRY_JUICE, ModItems.GLOW_BERRY_JUICE);
	private static final List<Item> SMOOTHIES = List.of(ModItems.BANANA_SMOOTHIE, ModItems.TROPICAL_SMOOTHIE, ModItems.BERRY_SMOOTHIE,
			ModItems.ORCHARD_SMOOTHIE, ModItems.MIXED_FRUIT_SMOOTHIE);

	private static final List<Item> BREADS = List.of(ModItems.BREAD_SLICE, ModItems.TOAST, ModItems.BURGER_BUN, ModItems.BAGUETTE, ModItems.PRETZEL,
			ModItems.CHEESE_ROLL, ModItems.CROISSANT, ModItems.BANANA_BREAD, ModItems.CORNBREAD, ModItems.PITA_BREAD, ModItems.KAAK);
	private static final List<Item> SOUPS = List.of(ModItems.TOMATO_SOUP, ModItems.PUMPKIN_SOUP, ModItems.FISH_STEW);

	public ModItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		builder(PlateBlock.PLATE_FOODS).add(key(Items.CAKE));

		Chests.blocks().forEach(chest -> builder(ConventionalItemTags.CHESTS).add(key(chest.asItem())));
		builder(COMMON_KNIVES).add(key(ModItems.KNIFE));
		builder(CuttingBoardBlock.KNIVES).addTag(COMMON_KNIVES);
		builder(ItemTags.DURABILITY_ENCHANTABLE).add(key(ModItems.KNIFE));
		RAW_CUTS.forEach(cut -> {
			builder(ItemTags.MEAT).add(key(cut));
			builder(ConventionalItemTags.RAW_MEAT_FOODS).add(key(cut));
		});
		COOKED_CUTS.forEach(cut -> {
			builder(ItemTags.MEAT).add(key(cut));
			builder(ConventionalItemTags.COOKED_MEAT_FOODS).add(key(cut));
		});

		builder(ConventionalItemTags.RAW_FISH_FOODS).add(key(ModItems.RAW_COD_FILLET)).add(key(ModItems.RAW_SALMON_SLICE));
		builder(ConventionalItemTags.COOKED_FISH_FOODS).add(key(ModItems.COD_FILLET)).add(key(ModItems.SALMON_SLICE));
		List.of(ItemTags.CAT_FOOD, ItemTags.OCELOT_FOOD).forEach(food -> builder(food).add(key(ModItems.RAW_COD_FILLET)).add(key(ModItems.RAW_SALMON_SLICE)));
		// Whole fish are in these too.
		Stream.of(ModItems.RAW_COD_FILLET, ModItems.RAW_SALMON_SLICE, ModItems.COD_FILLET, ModItems.SALMON_SLICE).forEach(cut -> {
			builder(ItemTags.FISHES).add(key(cut));
			builder(ItemTags.WOLF_FOOD).add(key(cut));
		});
		BREADS.forEach(bread -> builder(ConventionalItemTags.BREAD_FOODS).add(key(bread)));
		SOUPS.forEach(soup -> builder(ConventionalItemTags.SOUP_FOODS).add(key(soup)));
		builder(ConventionalItemTags.COOKIE_FOODS).add(key(ModItems.JAM_COOKIE)).add(key(ModItems.OREO));
		Sliceable.ALL.stream().filter(good -> BuiltInRegistries.ITEM.getKey(good.whole()).getNamespace().equals(JEHomestead.MOD_ID)).forEach(good -> {
			builder(ConventionalItemTags.EDIBLE_WHEN_PLACED_FOODS).add(key(good.whole()));

			if (good.form() == Sliceable.Form.PIE) {
				builder(ConventionalItemTags.PIE_FOODS).add(key(good.whole()));
			}
		});
		CUT_VEGETABLES.forEach(cut -> builder(ConventionalItemTags.VEGETABLE_FOODS).add(key(cut)));

		ModPlants.VEGETABLES.forEach(vegetable -> {
			builder(ItemTags.CHICKEN_FOOD).add(key(vegetable.seeds()));
			builder(ItemTags.PARROT_FOOD).add(key(vegetable.seeds()));
			builder(ConventionalItemTags.SEEDS).add(key(vegetable.seeds()));
			builder(ConventionalItemTags.CROPS).add(key(vegetable.food()));

			// Villagers only plant on farmland.
			if (!vegetable.growsInWater()) {
				builder(ItemTags.VILLAGER_PLANTABLE_SEEDS).add(key(vegetable.seeds()));
			}

			// Rice can't be eaten raw.
			if (vegetable.food() != ModItems.RICE) {
				builder(ConventionalItemTags.VEGETABLE_FOODS).add(key(vegetable.food()));
			}
		});
		builder(ConventionalItemTags.CROPS).add(key(ModPlants.VANILLA_BEANS));
		// Like wheat, which they don't eat either. The other vegetables are food to them.
		builder(ItemTags.VILLAGER_PICKS_UP).add(key(ModItems.RICE));
		builder(ItemTags.PIG_FOOD).add(key(ModItems.TOMATO)).add(key(ModItems.LETTUCE)).add(key(ModItems.CORN)).add(key(ModItems.CUCUMBER));
		builder(ItemTags.RABBIT_FOOD).add(key(ModItems.LETTUCE)).add(key(ModItems.PARSLEY));

		ModPlants.FRUITS.forEach(fruit -> {
			builder(ItemTags.LEAVES).add(key(fruit.leaves().asItem()));
			builder(ItemTags.SAPLINGS).add(key(fruit.sapling().asItem()));
			// Apples are in here already.
			if (fruit.food() != Items.APPLE) {
				builder(ConventionalItemTags.FRUIT_FOODS).add(key(fruit.food()));
			}
		});
		ModPlants.FRUITS.forEach(fruit -> builder(BlenderBlockEntity.BLENDABLE_FRUIT).add(key(fruit.food())));
		builder(BlenderBlockEntity.BLENDABLE_FRUIT).add(key(Items.MELON_SLICE)).add(key(Items.SWEET_BERRIES)).add(key(Items.GLOW_BERRIES));
		ModItems.ICE_CREAMS.forEach(flavor -> builder(BlenderBlockEntity.ICE_CREAM).add(key(flavor.scoop())));
		builder(BlenderBlockEntity.BLENDABLE).addTag(BlenderBlockEntity.BLENDABLE_FRUIT).addTag(BlenderBlockEntity.ICE_CREAM);
		List<Item> milkshakes = Stream.concat(ModItems.ICE_CREAMS.stream().map(IceCream::milkshake), Stream.of(ModItems.SWIRL_MILKSHAKE)).toList();
		Stream.of(JUICES, SMOOTHIES, milkshakes).flatMap(List::stream).forEach(drink -> builder(ConventionalItemTags.DRINK_CONTAINING_BOTTLE).add(key(drink)));
		JUICES.forEach(juice -> builder(ConventionalItemTags.JUICE_DRINKS).add(key(juice)));
		Stream.concat(SMOOTHIES.stream(), milkshakes.stream()).forEach(drink -> builder(ConventionalItemTags.DRINKS).add(key(drink)));
	}

	private static ResourceKey<Item> key(Item item) {
		return BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();
	}
}
