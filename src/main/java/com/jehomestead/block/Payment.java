package com.jehomestead.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.jehomestead.recipe.BakingRecipe;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Takes what something costs straight from a player's inventory. */
public final class Payment {
	private Payment() {
	}

	/** How many fitting items there are. */
	public static int owned(Inventory inventory, Predicate<ItemStack> fits) {
		return inventory.getNonEquipmentItems().stream().filter(fits).mapToInt(ItemStack::getCount).sum();
	}

	/** @return what was taken, which is less if there wasn't enough */
	static List<ItemStack> take(List<ItemStack> stacks, Predicate<ItemStack> fits, int count) {
		List<ItemStack> taken = new ArrayList<>();
		int left = count;

		for (ItemStack stack : stacks) {
			if (left > 0 && fits.test(stack)) {
				ItemStack part = stack.split(left);
				left -= part.getCount();
				taken.add(part);
			}
		}

		return taken;
	}

	/** The ingredients of one batch, or nothing if some are missing. Items that several ingredients accept are not counted twice. */
	private static Optional<List<ItemStack>> take(List<ItemStack> stacks, BakingRecipe recipe) {
		List<ItemStack> taken = new ArrayList<>();

		for (BakingRecipe.Portion portion : recipe.ingredients()) {
			List<ItemStack> part = take(stacks, portion.ingredient(), portion.count());

			if (part.stream().mapToInt(ItemStack::getCount).sum() < portion.count()) {
				return Optional.empty();
			}

			taken.addAll(part);
		}

		return Optional.of(taken);
	}

	public static boolean canPay(Inventory inventory, BakingRecipe recipe) {
		return take(inventory.getNonEquipmentItems().stream().map(ItemStack::copy).toList(), recipe).isPresent();
	}

	static Optional<List<ItemStack>> pay(Inventory inventory, BakingRecipe recipe) {
		if (!canPay(inventory, recipe)) {
			return Optional.empty();
		}

		Optional<List<ItemStack>> taken = take(inventory.getNonEquipmentItems(), recipe);
		inventory.setChanged();
		return taken;
	}
}
