package com.jehomestead.worldgen;

import com.jehomestead.plant.ModPlants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** Lets an orchid climb up one side of some of the jungle trees that already stand in a chunk. */
public record VanillaOrchidsFeature(float chance) implements Feature {
	public static final MapCodec<VanillaOrchidsFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.floatRange(0, 1).fieldOf("chance").forGetter(VanillaOrchidsFeature::chance)
	).apply(instance, VanillaOrchidsFeature::new));
	private static final int SHORTEST = 2;
	private static final int LONGEST = 4;

	@Override
	public MapCodec<VanillaOrchidsFeature> codec() {
		return CODEC;
	}

	@Override
	public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
		boolean[] placed = {false};
		Trunks.forEach(level, origin, state -> state.is(Blocks.JUNGLE_LOG), (trunk, height) -> {
			if (random.nextFloat() < chance) {
				placed[0] |= climb(level, random, trunk, Math.min(height, random.nextIntBetweenInclusive(SHORTEST, LONGEST)));
			}
		});
		return placed[0];
	}

	/** On the first free side, from the ground up. */
	private static boolean climb(WorldGenLevel level, RandomSource random, BlockPos trunk, int length) {
		for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
			int grown = 0;
			for (BlockPos pos = trunk.relative(side); grown < length && level.isEmptyBlock(pos); pos = pos.above()) {
				level.setBlock(pos, ModPlants.VANILLA_ORCHID.defaultBlockState().setValue(CocoaBlock.FACING, side.getOpposite())
						.setValue(CocoaBlock.AGE, random.nextInt(CocoaBlock.MAX_AGE + 1)), Block.UPDATE_CLIENTS);
				grown++;
			}
			if (grown > 0) {
				return true;
			}
		}
		return false;
	}
}
