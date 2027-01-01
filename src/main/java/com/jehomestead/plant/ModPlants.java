package com.jehomestead.plant;

import java.util.List;
import java.util.Optional;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Registering;
import com.jehomestead.item.ModItems;

import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/**
 * Every plant. Drops, models, names, tags and world generation are all made from
 * these two lists, so a new plant needs one more entry here, its biomes and its art.
 */
public final class ModPlants {
	public static final List<Vegetable> VEGETABLES = List.of(
			vegetable("tomato", ModItems.TOMATO),
			vegetable("lettuce", ModItems.LETTUCE),
			vegetable("onion", ModItems.ONION),
			vegetable("corn", ModItems.CORN),
			vegetable("bell_pepper", ModItems.BELL_PEPPER),
			vegetable("cucumber", ModItems.CUCUMBER),
			vegetable("chickpea", ModItems.CHICKPEAS),
			vegetable("parsley", ModItems.PARSLEY),
			vegetable("eggplant", ModItems.EGGPLANT),
			rice());

	/** Vanilla's own apples get a tree too. Oranges and lemons share theirs. */
	public static final List<Fruit> FRUITS = List.of(
			fruit("apple", Items.APPLE, Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.OAK_SAPLING, TreeFeatures.OAK),
			fruit("pear", ModItems.PEAR, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, Blocks.BIRCH_SAPLING, TreeFeatures.BIRCH),
			fruit("sweet_cherry", ModItems.CHERRIES, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, Blocks.CHERRY_SAPLING, TreeFeatures.CHERRY),
			fruit("plum", ModItems.PLUM, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES, Blocks.DARK_OAK_SAPLING, TreeFeatures.OAK),
			fruit("orange", ModItems.ORANGE, Blocks.ACACIA_LOG, Blocks.ACACIA_LEAVES, Blocks.ACACIA_SAPLING, TreeFeatures.ACACIA),
			fruit("lemon", ModItems.LEMON, Blocks.ACACIA_LOG, Blocks.ACACIA_LEAVES, Blocks.ACACIA_SAPLING, TreeFeatures.ACACIA),
			fruit("banana", ModItems.BANANA, Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, Blocks.JUNGLE_SAPLING, TreeFeatures.JUNGLE_TREE_NO_VINE));
	/** Planted on logs like cocoa, and picked like fruit. */
	public static final Block VANILLA_ORCHID = Registering.block("vanilla_orchid", VanillaOrchidBlock::new,
			BlockBehaviour.Properties.ofFullCopy(Blocks.COCOA).noCollision().sound(BlockSoundSets.VINE));
	public static final Item VANILLA_BEANS = item("vanilla_beans", VANILLA_ORCHID, new Item.Properties()
			.useItemDescriptionPrefix()
			.compostable(ContextIntProviders.COMPOSTABLE_MEDIUM));

	private ModPlants() {
	}

	/** Loads this class, which registers every plant above, and lets them burn like vanilla's. */
	public static void initialize() {
		FlammableBlockRegistry flammable = FlammableBlockRegistry.getDefaultInstance();
		VEGETABLES.stream().filter(vegetable -> !vegetable.growsInWater()).forEach(vegetable -> flammable.add(vegetable.wild(), 60, 100));
		FRUITS.forEach(fruit -> flammable.add(fruit.leaves(), 30, 60));
	}

	private static Vegetable vegetable(String name, Item food) {
		Block crop = Registering.block(name + "_crop", VegetableCropBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS));
		Block wild = Registering.block("wild_" + name, properties -> new WildPlantBlock(crop, properties), BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY).ignitedByLava());
		return vegetable(name, food, crop, wild);
	}

	private static Vegetable rice() {
		Block crop = Registering.block("rice_crop", RiceCropBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS));
		Block wild = Registering.block("wild_rice", properties -> new WildRiceBlock(crop, properties), BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
		return vegetable("rice", ModItems.RICE, crop, wild);
	}

	private static Vegetable vegetable(String name, Item food, Block crop, Block wild) {
		Item seeds = item(name + "_seeds", crop, new Item.Properties()
				.useItemDescriptionPrefix()
				.compostable(ContextIntProviders.COMPOSTABLE_LOW));
		return new Vegetable(name, food, seeds, crop, wild);
	}

	/** @param smallestTree a vanilla tree as tall as the sapling's, which decides how much room bone meal needs */
	private static Fruit fruit(String name, Item food, Block log, Block treeLeaves, Block treeSapling, ResourceKey<Feature> smallestTree) {
		boolean cherry = treeLeaves == Blocks.CHERRY_LEAVES;
		Optional<ParticleOptions> fallingLeaf = cherry ? Optional.of(ParticleTypes.CHERRY_LEAVES) : Optional.empty();
		FruitLeavesBlock leaves = Registering.block(name + "_leaves",
				properties -> new FruitLeavesBlock(Fruit.harvest(name), cherry ? 0.1F : 0.01F, fallingLeaf, properties),
				BlockBehaviour.Properties.ofFullCopy(treeLeaves));
		TreeGrower grower = new TreeGrower(WeightedList.of(Fruit.tree(name)), WeightedList.of(), WeightedList.of(), smallestTree);
		Block sapling = Registering.block(name + "_sapling", properties -> new SaplingBlock(grower, properties), BlockBehaviour.Properties.ofFullCopy(treeSapling));
		Block pottedSapling = Registering.block("potted_" + name + "_sapling", properties -> new FlowerPotBlock(sapling, properties), Blocks.flowerPotProperties());
		item(name + "_leaves", leaves, new Item.Properties()
				.useBlockDescriptionPrefix()
				.compostable(ContextIntProviders.COMPOSTABLE_LOW));
		item(name + "_sapling", sapling, new Item.Properties()
				.useBlockDescriptionPrefix()
				.compostable(ContextIntProviders.COMPOSTABLE_LOW)
				.cookingFuel(ContextIntProviders.COOKING_TIME_DRY_PLANTS));
		return new Fruit(name, food, log, treeLeaves, leaves, treeSapling, sapling, pottedSapling);
	}

	private static Item item(String name, Block block, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, JEHomestead.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, new BlockItem(block, properties.setId(key)));
	}
}
