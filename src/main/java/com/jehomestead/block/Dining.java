package com.jehomestead.block;

import java.util.List;
import java.util.stream.Stream;

import net.minecraft.world.level.block.Block;

/** Tables and chairs in every wood that counters come in. Drops, models, names and tags are all made from this list. */
public final class Dining {
	public static final List<Set> ALL = Counters.ALL.stream().map(counter -> new Set(counter,
			Counters.register(counter.wood().name() + "_table", counter.planks(), TableBlock::new),
			Counters.register(counter.wood().name() + "_chair", counter.planks(), ChairBlock::new))).toList();

	/** @param counter the counter of the same wood */
	public record Set(Counters.Counter counter, Block table, Block chair) {
	}

	private Dining() {
	}

	public static Stream<Block> blocks() {
		return ALL.stream().flatMap(set -> Stream.of(set.table(), set.chair()));
	}

	public static void initialize() {
	}
}
