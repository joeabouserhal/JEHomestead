package com.jehomestead.item;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A big baked good that is put down and eaten slice by slice, or split into its slices by crafting. */
public record Sliceable(Item whole, Item slice, int slices, Form form) {
	/** How it is cut, and how high it is in pixels when it stands on a table. */
	public enum Form {
		/** From right to left. */
		CAKE(8), LOAF(5),
		/** Into quarters. */
		PIE(3), PIZZA(2);

		private final int height;

		Form(int height) {
			this.height = height;
		}

		public int height() {
			return height;
		}

		public boolean isRound() {
			return this == PIE || this == PIZZA;
		}
	}

	private static final int QUARTERS = 4;

	/** Vanilla's cake is only sliced this way on plates and trays. On its own it stays vanilla's block. */
	public static final List<Sliceable> ALL = List.of(
			new Sliceable(Items.CAKE, ModItems.CAKE_SLICE, 7, Form.CAKE),
			new Sliceable(ModItems.BANANA_BREAD, ModItems.BANANA_BREAD_SLICE, QUARTERS, Form.LOAF),
			new Sliceable(ModItems.PIZZA, ModItems.PIZZA_SLICE, QUARTERS, Form.PIZZA),
			new Sliceable(ModItems.APPLE_PIE, ModItems.APPLE_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(ModItems.CHERRY_PIE, ModItems.CHERRY_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(Items.PUMPKIN_PIE, ModItems.PUMPKIN_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(ModItems.RABBIT_POT_PIE, ModItems.RABBIT_POT_PIE_SLICE, QUARTERS, Form.PIE));
	private static final Map<Item, Sliceable> BY_WHOLE = ALL.stream().collect(Collectors.toMap(Sliceable::whole, Function.identity()));

	public static @Nullable Sliceable of(ItemStack stack) {
		return BY_WHOLE.get(stack.getItem());
	}
}
