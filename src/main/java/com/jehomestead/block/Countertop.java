package com.jehomestead.block;

import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** What the top of a counter is made of: the counter's own wood, or one of vanilla's stones. */
public enum Countertop implements StringRepresentable {
	WOOD(null),
	STONE(Blocks.STONE),
	COBBLESTONE(Blocks.COBBLESTONE),
	SMOOTH_STONE(Blocks.SMOOTH_STONE),
	STONE_BRICKS(Blocks.STONE_BRICKS),
	BRICKS(Blocks.BRICKS),
	GRANITE(Blocks.GRANITE),
	POLISHED_GRANITE(Blocks.POLISHED_GRANITE),
	DIORITE(Blocks.DIORITE),
	POLISHED_DIORITE(Blocks.POLISHED_DIORITE),
	ANDESITE(Blocks.ANDESITE),
	POLISHED_ANDESITE(Blocks.POLISHED_ANDESITE),
	POLISHED_DEEPSLATE(Blocks.POLISHED_DEEPSLATE),
	SMOOTH_QUARTZ(Blocks.SMOOTH_QUARTZ);

	public static final EnumProperty<Countertop> PROPERTY = EnumProperty.create("top", Countertop.class);

	private final @Nullable Block stone;

	Countertop(@Nullable Block stone) {
		this.stone = stone;
	}

	public static Stream<Countertop> stones() {
		return Stream.of(values()).filter(top -> top != WOOD);
	}

	/** The top of a counter in an inventory. */
	public static Countertop of(ItemStack stack) {
		Countertop top = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(PROPERTY);
		return top == null ? WOOD : top;
	}

	/** Gives a counter in an inventory this top. Placing it keeps the top, as vanilla does with any state in an item. */
	public ItemStack on(ItemStack stack) {
		if (this != WOOD) {
			stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(PROPERTY, this));
		}

		return stack;
	}

	static ItemStack pick(BlockState state) {
		return state.getValue(PROPERTY).on(new ItemStack(state.getBlock()));
	}

	/** Only for tops that are not wood. */
	Block stone() {
		return Objects.requireNonNull(stone);
	}

	/** The block that it is made of on this counter. */
	public Block block(Counters.Counter counter) {
		return stone == null ? counter.strippedLog() : stone;
	}

	/** Whether its texture has a border. The client's CountertopModel draws that only around the outside of joined counters. */
	public boolean hasBorder() {
		return switch (this) {
			case SMOOTH_STONE, POLISHED_GRANITE, POLISHED_DIORITE, POLISHED_ANDESITE, POLISHED_DEEPSLATE -> true;
			default -> false;
		};
	}

	/** Whether the top of a counter goes on into another block. The kind of counter and its wood don't matter. */
	public static boolean joins(BlockState counter, BlockState other) {
		return other.hasProperty(PROPERTY) && other.getValue(PROPERTY) == counter.getValue(PROPERTY);
	}

	/** The name of a block's texture. Only smooth quartz has none of its own. */
	public static String texture(Block block) {
		return block == Blocks.SMOOTH_QUARTZ ? "quartz_block_bottom" : BuiltInRegistries.BLOCK.getKey(block).getPath();
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
