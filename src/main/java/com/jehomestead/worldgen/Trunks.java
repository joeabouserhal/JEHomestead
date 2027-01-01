package com.jehomestead.worldgen;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Finds the trees that already stand in a chunk. */
final class Trunks {
	/** Shorter ones are bushes or the stumps of fallen trees. */
	private static final int SMALLEST = 2;

	private Trunks() {
	}

	/** @param found gets the lowest block of each trunk in the chunk around the origin, and its height */
	static void forEach(WorldGenLevel level, BlockPos origin, Predicate<BlockState> log, BiConsumer<BlockPos, Integer> found) {
		int startX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
		int startZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
		for (int x = startX; x < startX + 16; x++) {
			for (int z = startZ; z < startZ + 16; z++) {
				find(level, x, z, log, found);
			}
		}
	}

	private static void find(WorldGenLevel level, int x, int z, Predicate<BlockState> log, BiConsumer<BlockPos, Integer> found) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
		BlockState top = level.getBlockState(pos);
		if (!log.test(top)) {
			return;
		}
		int height = 0;
		while (level.getBlockState(pos).is(top.getBlock())) {
			pos.move(0, -1, 0);
			height++;
		}
		// Branches have air or leaves below them.
		if (height < SMALLEST || !level.getBlockState(pos).is(BlockTags.SUPPORTS_VEGETATION)) {
			return;
		}
		BlockPos trunk = pos.above();
		// Thick trunks count once, at their north-west corner.
		if (!level.getBlockState(trunk.north()).is(top.getBlock()) && !level.getBlockState(trunk.west()).is(top.getBlock())) {
			found.accept(trunk, height);
		}
	}
}
