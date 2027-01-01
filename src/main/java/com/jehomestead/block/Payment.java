package com.jehomestead.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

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

	/** How many there are of an ingredient, counting what its substitutes are cut into. */
	public static int owned(Inventory inventory, BatchRecipe.Portion portion) {
		return owned(inventory, portion.ingredient())
				+ portion.substitutes().stream().mapToInt(substitute -> owned(inventory, substitute.ingredient()) * substitute.pieces()).sum();
	}

	/** The ingredients that the player doesn't have enough of. */
	public static List<BatchRecipe.Portion> missing(Inventory inventory, BatchRecipe recipe) {
		return recipe.ingredients().stream().filter(portion -> owned(inventory, portion) < portion.count()).toList();
	}

	/** What the player would pay with for an ingredient, or nothing without enough of it. */
	public static Optional<ItemStack> choice(Inventory inventory, BatchRecipe.Portion portion) {
		if (owned(inventory, portion) < portion.count()) {
			return Optional.empty();
		}

		if (owned(inventory, portion.ingredient()) == 0) {
			for (BatchRecipe.Substitute substitute : portion.substitutes()) {
				if (owned(inventory, substitute.ingredient()) >= substitute.needed(portion.count())) {
					return find(inventory, substitute.ingredient(), substitute.needed(portion.count()));
				}
			}
		}

		return find(inventory, portion.ingredient(), portion.count()).or(() -> portion.stacks().stream().findFirst());
	}

	private static Optional<ItemStack> find(Inventory inventory, Predicate<ItemStack> fits, int count) {
		return inventory.getNonEquipmentItems().stream().filter(fits).findFirst().map(stack -> stack.copyWithCount(count));
	}

	/** What one batch takes, and the pieces that were cut from it but not needed. */
	record Paid(List<ItemStack> ingredients, List<ItemStack> leftovers) {
	}

	/** The ingredients of one batch, or nothing if some are missing. Items that several ingredients accept are not counted twice. */
	private static Optional<Paid> take(List<ItemStack> stacks, BatchRecipe recipe) {
		List<ItemStack> ingredients = new ArrayList<>();
		List<ItemStack> leftovers = new ArrayList<>();

		for (BatchRecipe.Portion portion : recipe.ingredients()) {
			int left = portion.count() - takeInto(ingredients, stacks, portion.ingredient(), portion.count());

			for (BatchRecipe.Substitute substitute : portion.substitutes()) {
				if (left > 0) {
					int taken = takeInto(ingredients, stacks, substitute.ingredient(), substitute.needed(left));
					left -= taken * substitute.pieces();
				}
			}

			if (left > 0) {
				return Optional.empty();
			}

			if (left < 0) {
				int pieces = -left;
				portion.ingredient().items().findFirst().ifPresent(item -> leftovers.add(new ItemStack(item, pieces)));
			}
		}

		return Optional.of(new Paid(ingredients, leftovers));
	}

	/** @return how many were taken */
	private static int takeInto(List<ItemStack> taken, List<ItemStack> stacks, Predicate<ItemStack> fits, int count) {
		List<ItemStack> part = take(stacks, fits, count);
		taken.addAll(part);
		return part.stream().mapToInt(ItemStack::getCount).sum();
	}

	/** Leaves the stacks as they are. */
	private static Optional<Paid> tryOut(List<ItemStack> stacks, BatchRecipe recipe) {
		return take(stacks.stream().map(ItemStack::copy).toList(), recipe);
	}

	/** What is left of a batch's ingredients when it is done: unneeded pieces of food, buckets and bottles. Nothing in creative mode, where they were free. */
	static List<ItemStack> remains(List<ItemStack> ingredients, BatchRecipe recipe) {
		List<ItemStack> remains = new ArrayList<>(tryOut(ingredients, recipe).map(Paid::leftovers).orElse(List.of()));

		for (ItemStack ingredient : ingredients) {
			ItemStackTemplate remainder = ingredient.getItem().getCraftingRemainder();

			if (remainder != null) {
				ItemStack empty = remainder.create();
				remains.add(empty.copyWithCount(empty.getCount() * ingredient.getCount()));
			}
		}

		return remains;
	}

	public static boolean canPay(Inventory inventory, BatchRecipe recipe) {
		return tryOut(inventory.getNonEquipmentItems(), recipe).isPresent();
	}

	static Optional<Paid> pay(Inventory inventory, BatchRecipe recipe) {
		if (!canPay(inventory, recipe)) {
			return Optional.empty();
		}

		Optional<Paid> taken = take(inventory.getNonEquipmentItems(), recipe);
		inventory.setChanged();
		return taken;
	}
}
