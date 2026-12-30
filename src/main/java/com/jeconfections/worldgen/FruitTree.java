package com.jeconfections.worldgen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import com.jeconfections.plant.FruitLeavesBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** A kind of tree, and the leaves that some of its own turn into when it bears fruit. */
public record FruitTree(Block log, Block leaves, Block fruitLeaves) {
	public static final Codec<FruitTree> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("log").forGetter(FruitTree::log),
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("leaves").forGetter(FruitTree::leaves),
			BuiltInRegistries.BLOCK.byNameCodec().fieldOf("fruit_leaves").forGetter(FruitTree::fruitLeaves)
	).apply(instance, FruitTree::new));

	/** How far logs may be from the trunk. With the reach of leaves this stays within the neighboring chunks. */
	private static final int LOG_REACH = 6;
	private static final int LEAF_REACH = LeavesBlock.DECAY_DISTANCE - 1;
	private static final float FRUIT_SHARE = 0.25F;
	private static final int LEAST_FRUIT = 2;

	/** Puts fruit on the tree that stands on this block. Returns whether it has any leaves to put it on. */
	public boolean bearFruit(WorldGenLevel level, RandomSource random, BlockPos trunk) {
		if (!(fruitLeaves instanceof FruitLeavesBlock fruitBlock)) {
			return false;
		}
		List<BlockPos> outer = new ArrayList<>(findLeaves(level, trunk));
		outer.removeIf(pos -> !touchesAir(level, pos));
		// The order decides which leaves are picked, so it must not depend on how they were found.
		Collections.sort(outer);
		int count = Math.min(outer.size(), Math.max(LEAST_FRUIT, Math.round(outer.size() * FRUIT_SHARE)));
		for (int i = 0; i < count; i++) {
			Collections.swap(outer, i, i + random.nextInt(outer.size() - i));
			BlockPos pos = outer.get(i);
			level.setBlock(pos, fruitBlock.bearingFruit(level.getBlockState(pos), random), Block.UPDATE_CLIENTS);
		}
		return count > 0;
	}

	/**
	 * Follows the leaves outward from this tree's logs. Where the crowns of two trees
	 * touch, a leaf belongs to the nearer one: leaves know how far the nearest log is.
	 */
	private Set<BlockPos> findLeaves(WorldGenLevel level, BlockPos trunk) {
		Map<BlockPos, Integer> distances = new HashMap<>();
		Queue<BlockPos> open = new ArrayDeque<>();
		for (BlockPos pos : findLogs(level, trunk)) {
			distances.put(pos, 0);
			open.add(pos);
		}
		Set<BlockPos> found = new HashSet<>();
		while (!open.isEmpty()) {
			BlockPos pos = open.remove();
			int distance = distances.get(pos) + 1;
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				if (distances.containsKey(next)) {
					continue;
				}
				BlockState state = level.getBlockState(next);
				if (state.is(leaves) && state.getValueOrElse(LeavesBlock.DISTANCE, LeavesBlock.DECAY_DISTANCE) >= distance) {
					distances.put(next, distance);
					found.add(next);
					if (distance < LEAF_REACH) {
						open.add(next);
					}
				}
			}
		}
		return found;
	}

	/** Branches often touch the trunk only at a corner, so diagonal neighbors count. */
	private Set<BlockPos> findLogs(WorldGenLevel level, BlockPos trunk) {
		Set<BlockPos> logs = new HashSet<>(Set.of(trunk));
		Queue<BlockPos> open = new ArrayDeque<>(logs);
		while (!open.isEmpty()) {
			BlockPos pos = open.remove();
			for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
				if (Math.abs(near.getX() - trunk.getX()) <= LOG_REACH && Math.abs(near.getZ() - trunk.getZ()) <= LOG_REACH
						&& level.getBlockState(near).is(log) && !logs.contains(near)) {
					logs.add(near.immutable());
					open.add(near.immutable());
				}
			}
		}
		return logs;
	}

	private static boolean touchesAir(WorldGenLevel level, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			if (level.isEmptyBlock(pos.relative(direction))) {
				return true;
			}
		}
		return false;
	}
}
