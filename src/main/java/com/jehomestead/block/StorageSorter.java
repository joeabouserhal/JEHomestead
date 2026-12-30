package com.jehomestead.block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Puts equal items together, and similar ones next to each other. */
final class StorageSorter {
	/** In the order of the game's own list, where the blocks of one kind follow each other. Plain items come before named, enchanted and damaged ones. */
	private static final Comparator<ItemStack> ORDER = Comparator
			.<ItemStack>comparingInt(stack -> BuiltInRegistries.ITEM.getId(stack.getItem()))
			.thenComparingInt(stack -> stack.getComponentsPatch().size())
			.thenComparing(stack -> stack.getHoverName().getString())
			.thenComparingInt(ItemStack::getDamageValue);

	private StorageSorter() {
	}

	static void sort(Container container) {
		// All stacks of the same item, as full as they can be. Only the last one may have room left.
		List<List<ItemStack>> kinds = new ArrayList<>();

		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot).copy();
			int most = container.getMaxStackSize(stack);

			// Only commands and data packs can do that. A container would cut off the rest when it is moved.
			if (stack.getCount() > most) {
				return;
			}

			if (!stack.isEmpty()) {
				add(kinds, stack, most);
			}
		}

		// What compares as equal stays in its order, so sorting twice changes nothing.
		kinds.sort(Comparator.comparing(List::getFirst, ORDER));
		List<ItemStack> sorted = kinds.stream().flatMap(List::stream).toList();

		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = slot < sorted.size() ? sorted.get(slot) : ItemStack.EMPTY;

			if (!ItemStack.matches(stack, container.getItem(slot))) {
				container.setItem(slot, stack);
			}
		}
	}

	private static void add(List<List<ItemStack>> kinds, ItemStack stack, int most) {
		for (List<ItemStack> kind : kinds) {
			ItemStack last = kind.getLast();

			if (ItemStack.isSameItemSameComponents(last, stack)) {
				int moved = Math.min(stack.getCount(), most - last.getCount());
				last.grow(moved);
				stack.shrink(moved);

				if (!stack.isEmpty()) {
					kind.add(stack);
				}

				return;
			}
		}

		kinds.add(new ArrayList<>(List.of(stack)));
	}
}
