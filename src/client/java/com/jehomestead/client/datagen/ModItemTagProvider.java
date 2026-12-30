package com.jehomestead.client.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.jehomestead.block.Chests;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.CuttingBoardBlock;
import com.jehomestead.block.PlateBlock;
import com.jehomestead.item.ModItems;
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
	private static final List<Item> JUICES = List.of(ModItems.ORANGE_JUICE, ModItems.APPLE_JUICE, ModItems.PEAR_JUICE, ModItems.CHERRY_JUICE,
			ModItems.PLUM_JUICE, ModItems.MELON_JUICE, ModItems.SWEET_BERRY_JUICE, ModItems.GLOW_BERRY_JUICE);
	private static final List<Item> SMOOTHIES = List.of(ModItems.BANANA_SMOOTHIE, ModItems.TROPICAL_SMOOTHIE, ModItems.BERRY_SMOOTHIE,
			ModItems.ORCHARD_SMOOTHIE, ModItems.MIXED_FRUIT_SMOOTHIE);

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
		builder(ItemTags.PIG_FOOD).add(key(ModItems.TOMATO)).add(key(ModItems.LETTUCE)).add(key(ModItems.CORN)).add(key(ModItems.CUCUMBER));
		builder(ItemTags.RABBIT_FOOD).add(key(ModItems.LETTUCE));

		ModPlants.FRUITS.forEach(fruit -> {
			builder(ItemTags.LEAVES).add(key(fruit.leaves().asItem()));
			builder(ItemTags.SAPLINGS).add(key(fruit.sapling().asItem()));
			// Apples are in here already.
			if (fruit.food() != Items.APPLE) {
				builder(ConventionalItemTags.FRUIT_FOODS).add(key(fruit.food()));
			}
		});
		ModPlants.FRUITS.forEach(fruit -> builder(BlenderBlockEntity.BLENDABLE).add(key(fruit.food())));
		builder(BlenderBlockEntity.BLENDABLE).add(key(Items.MELON_SLICE)).add(key(Items.SWEET_BERRIES)).add(key(Items.GLOW_BERRIES));
		JUICES.forEach(juice -> builder(ConventionalItemTags.JUICE_DRINKS).add(key(juice)));
		SMOOTHIES.forEach(smoothie -> builder(ConventionalItemTags.DRINKS).add(key(smoothie)));
	}

	private static ResourceKey<Item> key(Item item) {
		return BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();
	}
}
