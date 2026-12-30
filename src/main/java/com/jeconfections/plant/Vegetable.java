package com.jeconfections.plant;

import java.util.List;

import com.jeconfections.JEConfections;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** A vegetable: the food, its seeds, the crop and the plant found in the wild. */
public record Vegetable(String name, Item food, Item seeds, Block crop, Block wild) {
	/** How often a patch grows in a chunk. */
	public enum Rarity {
		/** Most tries in a river land in the water, which leaves about as many patches as {@link #COMMON}. */
		RIVERBANK("riverbank", 5),
		COMMON("common", 24),
		UNCOMMON("uncommon", 80),
		RARE("rare", 300);

		public static final List<Rarity> ALL = List.of(values());

		private final String name;
		private final int chunksPerPatch;

		Rarity(String name, int chunksPerPatch) {
			this.name = name;
			this.chunksPerPatch = chunksPerPatch;
		}

		public int chunksPerPatch() {
			return chunksPerPatch;
		}
	}

	/** Whether it is planted under water instead of on farmland. */
	public boolean growsInWater() {
		return crop instanceof RiceBlock;
	}

	/** The biomes where it grows this often. Data packs can change these tags. */
	public TagKey<Biome> biomes(Rarity rarity) {
		return TagKey.create(Registries.BIOME, JEConfections.id("grows_" + name + "_" + rarity.name));
	}

	public ResourceKey<Feature> feature() {
		return ResourceKey.create(Registries.FEATURE, JEConfections.id("wild_" + name));
	}

	public ResourceKey<PlacedFeature> patch(Rarity rarity) {
		return ResourceKey.create(Registries.PLACED_FEATURE, JEConfections.id("patch_wild_" + name + "_" + rarity.name));
	}
}
