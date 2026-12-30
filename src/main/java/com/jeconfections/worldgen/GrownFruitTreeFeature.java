package com.jeconfections.worldgen;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Grows another feature's tree, then always puts fruit on it. Used by the fruit saplings. */
public record GrownFruitTreeFeature(Holder<Feature> grown, FruitTree tree) implements Feature {
	public static final MapCodec<GrownFruitTreeFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Feature.CODEC.fieldOf("feature").forGetter(GrownFruitTreeFeature::grown),
			FruitTree.CODEC.fieldOf("tree").forGetter(GrownFruitTreeFeature::tree)
	).apply(instance, GrownFruitTreeFeature::new));

	@Override
	public MapCodec<GrownFruitTreeFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		if (!grown.value().place(level, generator, random, origin)) {
			return false;
		}
		tree.bearFruit(level, random, origin);
		return true;
	}

	@Override
	public Stream<Holder<Feature>> getSubFeatures() {
		return Stream.of(grown);
	}
}
