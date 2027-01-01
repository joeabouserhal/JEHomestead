package com.jehomestead.client.datagen;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Chests;
import com.jehomestead.block.BlenderBlockEntity;
import com.jehomestead.block.CuttingBoardBlock;
import com.jehomestead.block.PlateBlock;
import com.jehomestead.item.IceCream;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.SharedTags;
import com.jehomestead.item.Sliceable;
import com.jehomestead.item.WholeGoodItem;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public class ModItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
	/** Shared between mods, so that they can use each other's knives. */
	static final TagKey<Item> COMMON_KNIVES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "tools/knife"));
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
	/** They can't be eaten as they are. */
	private static final List<Item> INGREDIENTS = List.of(ModItems.RICE, ModItems.FLOUR, ModItems.BUTTER, ModItems.VANILLA_EXTRACT);
	/** How Croptopia spells it. */
	static final TagKey<Item> BELLPEPPER = SharedTags.common("crops/bellpepper");
	/** Tags for food that we don't use ourselves. Cuts are in the same ones as whole meat, as in other mods. */
	static final Map<String, List<Item>> MORE = Map.ofEntries(
			Map.entry("tomato", List.of(ModItems.TOMATO)), Map.entry("onion", List.of(ModItems.ONION)), Map.entry("leafy_green", List.of(ModItems.LETTUCE)),
			Map.entry("raw_beef", List.of(ModItems.RAW_BEEF_PATTY)), Map.entry("cooked_beef", List.of(ModItems.BEEF_PATTY)),
			Map.entry("raw_pork", List.of(ModItems.RAW_BACON)), Map.entry("cooked_pork", List.of(ModItems.BACON)),
			Map.entry("raw_chicken", List.of(ModItems.RAW_CHICKEN_STRIP)), Map.entry("cooked_chicken", List.of(ModItems.CHICKEN_STRIP)),
			Map.entry("raw_mutton", List.of(ModItems.RAW_MUTTON_CHOP)), Map.entry("cooked_mutton", List.of(ModItems.MUTTON_CHOP)),
			Map.entry("raw_cod", List.of(ModItems.RAW_COD_FILLET)), Map.entry("cooked_cod", List.of(ModItems.COD_FILLET)),
			Map.entry("raw_salmon", List.of(ModItems.RAW_SALMON_SLICE)), Map.entry("cooked_salmon", List.of(ModItems.SALMON_SLICE)));
	private static final List<Item> SOUPS = List.of(ModItems.TOMATO_SOUP, ModItems.PUMPKIN_SOUP, ModItems.FISH_STEW);

	public ModItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		builder(PlateBlock.PLATE_FOODS).add(key(Items.CAKE));

		Chests.blocks().forEach(chest -> {
			builder(ConventionalItemTags.CHESTS).add(key(chest.asItem()));
			builder(BlockItemTags.JUKEBOX_CONTAINERS.item()).add(key(chest.asItem()));
		});
		builder(COMMON_KNIVES).add(key(ModItems.KNIFE));
		builder(CuttingBoardBlock.KNIVES).addTag(COMMON_KNIVES);
		builder(ConventionalItemTags.TOOLS).addTag(COMMON_KNIVES);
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

			if (fruit.treeLeaves() == Blocks.CHERRY_LEAVES) {
				builder(BlockItemTags.FLOWERS.item()).add(key(fruit.leaves().asItem()));
				builder(ItemTags.BEE_FOOD).add(key(fruit.leaves().asItem()));
				builder(ConventionalItemTags.FLOWERS).add(key(fruit.leaves().asItem()));
			}

			// Apples are in here already.
			if (fruit.food() != Items.APPLE) {
				builder(ConventionalItemTags.FRUIT_FOODS).add(key(fruit.food()));
			}
		});
		ModPlants.FRUITS.forEach(fruit -> {
			TagKey<Item> tag = SharedTags.of(fruit.food());

			if (tag == null) {
				builder(BlenderBlockEntity.BLENDABLE_FRUIT).add(key(fruit.food()));
			} else {
				builder(BlenderBlockEntity.BLENDABLE_FRUIT).addTag(tag);
			}
		});
		builder(BlenderBlockEntity.BLENDABLE_FRUIT).add(key(Items.MELON_SLICE)).addOptionalTag(ConventionalItemTags.BERRY_FOODS);
		SharedTags.OTHER_FRUIT.forEach(builder(BlenderBlockEntity.BLENDABLE_FRUIT)::addOptionalTag);
		ModItems.ICE_CREAMS.forEach(flavor -> builder(BlenderBlockEntity.ICE_CREAM).add(key(flavor.scoop())));
		builder(BlenderBlockEntity.BLENDABLE).addTag(BlenderBlockEntity.BLENDABLE_FRUIT).addTag(BlenderBlockEntity.ICE_CREAM);
		List<Item> milkshakes = Stream.concat(ModItems.ICE_CREAMS.stream().map(IceCream::milkshake), Stream.of(ModItems.SWIRL_MILKSHAKE)).toList();
		Stream.of(JUICES, SMOOTHIES, milkshakes).flatMap(List::stream).forEach(drink -> builder(ConventionalItemTags.DRINK_CONTAINING_BOTTLE).add(key(drink)));
		JUICES.forEach(juice -> builder(ConventionalItemTags.JUICE_DRINKS).add(key(juice)));
		Stream.concat(SMOOTHIES.stream(), milkshakes.stream()).forEach(drink -> builder(ConventionalItemTags.DRINKS).add(key(drink)));

		shared();
		builder(ConventionalItemTags.CANDY_FOODS).add(key(ModItems.CHOCOLATE_BAR));
		// Most dishes fit in none of the more exact tags.
		List<Item> drinks = Stream.of(JUICES, SMOOTHIES, milkshakes).flatMap(List::stream).toList();
		ModItems.ALL.stream().filter(item -> !(item instanceof WholeGoodItem) && !drinks.contains(item) && !INGREDIENTS.contains(item))
				.forEach(food -> builder(ConventionalItemTags.FOODS).add(key(food)));
	}

	/** What other food mods look for. */
	private void shared() {
		SharedTags.ours().forEach((item, tag) -> builder(tag).add(key(item)));
		builder(BELLPEPPER).add(key(ModItems.BELL_PEPPER));
		builder(SharedTags.of(ModItems.BELL_PEPPER)).addTag(BELLPEPPER);
		ModPlants.VEGETABLES.forEach(vegetable -> builder(seeds(vegetable)).add(key(vegetable.seeds())));
		MORE.forEach((name, items) -> items.forEach(item -> builder(SharedTags.common("foods/" + name)).add(key(item))));
		builder(SharedTags.TOMATOES).addTag(SharedTags.of(ModItems.TOMATO)).add(key(ModItems.TOMATO_SLICES));
		builder(SharedTags.ONIONS).addTag(SharedTags.of(ModItems.ONION)).add(key(ModItems.ONION_SLICES));
		builder(SharedTags.CUCUMBERS).addTag(SharedTags.of(ModItems.CUCUMBER)).add(key(ModItems.CUCUMBER_SLICES));
	}

	static TagKey<Item> seeds(Vegetable vegetable) {
		return SharedTags.common("seeds/" + vegetable.name());
	}

	private static ResourceKey<Item> key(Item item) {
		return BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();
	}
}
