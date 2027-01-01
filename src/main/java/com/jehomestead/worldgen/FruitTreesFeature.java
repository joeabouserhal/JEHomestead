package com.jehomestead.worldgen;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Gives fruit to some of the trees that already stand in a chunk. Working on finished
 * trees leaves vanilla's own tree features alone, so this gets along with data packs
 * and mods that change them.
 */
public record FruitTreesFeature(List<Entry> trees, float commonChance, float uncommonChance) implements Feature {
	public static final MapCodec<FruitTreesFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Entry.CODEC.listOf().fieldOf("trees").forGetter(FruitTreesFeature::trees),
			Codec.floatRange(0, 1).fieldOf("common_chance").forGetter(FruitTreesFeature::commonChance),
			Codec.floatRange(0, 1).fieldOf("uncommon_chance").forGetter(FruitTreesFeature::uncommonChance)
	).apply(instance, FruitTreesFeature::new));

	/** Where a kind of tree bears fruit often and where now and then. */
	public record Entry(FruitTree tree, TagKey<Biome> common, TagKey<Biome> uncommon) {
		public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				FruitTree.CODEC.fieldOf("tree").forGetter(Entry::tree),
				TagKey.codec(Registries.BIOME).fieldOf("common_biomes").forGetter(Entry::common),
				TagKey.codec(Registries.BIOME).fieldOf("uncommon_biomes").forGetter(Entry::uncommon)
		).apply(instance, Entry::new));
	}

	@Override
	public MapCodec<FruitTreesFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		boolean[] placed = {false};
		Trunks.forEach(level, origin, state -> trees.stream().anyMatch(entry -> state.is(entry.tree().log())),
				(trunk, height) -> placed[0] |= growOnTrunk(level, random, trunk));
		return placed[0];
	}

	private boolean growOnTrunk(WorldGenLevel level, RandomSource random, BlockPos trunk) {
		BlockState log = level.getBlockState(trunk);
		Holder<Biome> biome = Habitat.of(level.getBiome(trunk), level.registryAccess());
		// Several fruits can share a kind of tree, but each tree bears only one.
		for (Entry entry : trees) {
			if (log.is(entry.tree().log())) {
				float chance = biome.is(entry.common()) ? commonChance : biome.is(entry.uncommon()) ? uncommonChance : 0;
				if (random.nextFloat() < chance && entry.tree().bearFruit(level, random, trunk)) {
					return true;
				}
			}
		}
		return false;
	}
}
