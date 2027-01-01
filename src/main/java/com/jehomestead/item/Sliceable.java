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
	/** How it is cut, and its size in pixels when it stands on a table. */
	public enum Form {
		/** From right to left. */
		CAKE(14, 8, 14, false), CHEESECAKE(14, 6, 14, false), LOAF(12, 5, 7, false),
		/** Into quarters. */
		PIE(13, 3, 13, true), PIZZA(13, 2, 13, true), CORNBREAD(13, 4, 13, true);

		private final int width;
		private final int height;
		private final int depth;
		private final boolean quartered;

		Form(int width, int height, int depth, boolean quartered) {
			this.width = width;
			this.height = height;
			this.depth = depth;
			this.quartered = quartered;
		}

		public int width() {
			return width;
		}

		public int height() {
			return height;
		}

		public int depth() {
			return depth;
		}

		public boolean isQuartered() {
			return quartered;
		}
	}

	private static final int QUARTERS = 4;
	/** As many as vanilla's. */
	private static final int CAKE_SLICES = 7;

	/** Vanilla's cake is only sliced this way on plates and trays. On its own it stays vanilla's block. */
	public static final List<Sliceable> ALL = List.of(
			new Sliceable(Items.CAKE, ModItems.CAKE_SLICE, CAKE_SLICES, Form.CAKE),
			new Sliceable(ModItems.CHOCOLATE_CAKE, ModItems.CHOCOLATE_CAKE_SLICE, CAKE_SLICES, Form.CAKE),
			new Sliceable(ModItems.CARROT_CAKE, ModItems.CARROT_CAKE_SLICE, CAKE_SLICES, Form.CAKE),
			new Sliceable(ModItems.ORANGE_CAKE, ModItems.ORANGE_CAKE_SLICE, CAKE_SLICES, Form.CAKE),
			new Sliceable(ModItems.BERRY_CHEESECAKE, ModItems.BERRY_CHEESECAKE_SLICE, CAKE_SLICES, Form.CHEESECAKE),
			new Sliceable(ModItems.CORNBREAD, ModItems.CORNBREAD_SLICE, QUARTERS, Form.CORNBREAD),
			new Sliceable(ModItems.BANANA_BREAD, ModItems.BANANA_BREAD_SLICE, QUARTERS, Form.LOAF),
			new Sliceable(ModItems.PIZZA, ModItems.PIZZA_SLICE, QUARTERS, Form.PIZZA),
			new Sliceable(ModItems.KNAFEH, ModItems.KNAFEH_SLICE, QUARTERS, Form.PIZZA),
			new Sliceable(ModItems.APPLE_PIE, ModItems.APPLE_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(ModItems.CHERRY_PIE, ModItems.CHERRY_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(ModItems.PLUM_PIE, ModItems.PLUM_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(ModItems.BANANA_CREAM_PIE, ModItems.BANANA_CREAM_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(Items.PUMPKIN_PIE, ModItems.PUMPKIN_PIE_SLICE, QUARTERS, Form.PIE),
			new Sliceable(ModItems.RABBIT_POT_PIE, ModItems.RABBIT_POT_PIE_SLICE, QUARTERS, Form.PIE));
	private static final Map<Item, Sliceable> BY_WHOLE = ALL.stream().collect(Collectors.toMap(Sliceable::whole, Function.identity()));

	public static @Nullable Sliceable of(ItemStack stack) {
		return BY_WHOLE.get(stack.getItem());
	}
}
