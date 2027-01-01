package com.jehomestead.block;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.BiPredicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Finds all blocks that are joined with one, such as a whole window. */
final class Connected {
	private static final int MAX = 1024;

	private Connected() {
	}

	static Set<BlockPos> find(BlockGetter level, BlockPos start, BiPredicate<BlockState, BlockState> joins) {
		return find(level, start, List.of(Direction.values()), joins);
	}

	static Set<BlockPos> find(BlockGetter level, BlockPos start, List<Direction> directions, BiPredicate<BlockState, BlockState> joins) {
		Set<BlockPos> found = new HashSet<>(Set.of(start));
		Queue<BlockPos> next = new ArrayDeque<>(found);

		while (!next.isEmpty()) {
			BlockPos pos = next.remove();

			for (Direction direction : directions) {
				BlockPos neighbor = pos.relative(direction);

				if (found.size() < MAX && !found.contains(neighbor) && joins.test(level.getBlockState(pos), level.getBlockState(neighbor))) {
					found.add(neighbor);
					next.add(neighbor);
				}
			}
		}

		return found;
	}
}
