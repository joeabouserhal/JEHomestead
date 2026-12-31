package com.jehomestead.plant;

import com.jehomestead.JEHomestead;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;

/** A fruit, the log, leaves and sapling of the vanilla tree it grows on, the leaves that bear it and the sapling that grows such a tree, also in a pot. */
public record Fruit(String name, Item food, Block log, Block treeLeaves, FruitLeavesBlock leaves, Block treeSapling, Block sapling, Block pottedSapling) {
	/** One in this many trees has fruit in {@link #commonBiomes()}. */
	public static final int COMMON_TREES = 10;
	/** One in this many trees has fruit in {@link #uncommonBiomes()}. */
	public static final int UNCOMMON_TREES = 25;

	/** The biomes where about 1 in 10 of these trees has fruit. Data packs can change this tag. */
	public TagKey<Biome> commonBiomes() {
		return TagKey.create(Registries.BIOME, JEHomestead.id("grows_" + name + "_common"));
	}

	/** The biomes where about 1 in 25 of these trees has fruit. Data packs can change this tag. */
	public TagKey<Biome> uncommonBiomes() {
		return TagKey.create(Registries.BIOME, JEHomestead.id("grows_" + name + "_uncommon"));
	}

	/** The tree that the sapling grows into. */
	public ResourceKey<Feature> tree() {
		return tree(name);
	}

	/** What is picked from ripe leaves. */
	public ResourceKey<LootTable> harvest() {
		return harvest(name);
	}

	static ResourceKey<LootTable> harvest(String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, JEHomestead.id("harvest/" + name + "_leaves"));
	}

	static ResourceKey<Feature> tree(String name) {
		return ResourceKey.create(Registries.FEATURE, JEHomestead.id(name + "_tree"));
	}
}
