package com.jehomestead.block;

import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Everything that the furniture workbench makes. Its screen, the guidebook and JEI are all made from this list. */
public final class Furniture {
	public static final List<Piece> PIECES = List.of(
			wooden("table", (counter, set) -> new Make(set.table(), 1, List.of(cost(3, counter.planks())))),
			wooden("chair", (counter, set) -> new Make(set.chair(), 1, List.of(cost(2, counter.planks())))),
			wooden("counter", (counter, set) -> new Make(counter.plain(), 4, List.of(cost(4, counter.planks()), cost(2, counter.strippedLog())))),
			wooden("counter_with_drawers", (counter, set) -> new Make(counter.drawers(), 1, List.of(cost(4, counter.planks()), cost(1, Items.CHEST)))),
			wooden("counter_with_doors", (counter, set) -> new Make(counter.doors(), 1,
					List.of(cost(4, counter.planks()), cost(1, Items.CHEST), cost(1, counter.trapdoor())))),
			new Piece("fridge", List.of(new Make(ModBlocks.FRIDGE_ITEM, 1,
					List.of(cost(6, Items.IRON_INGOT), cost(2, Items.CHEST), cost(1, Items.SNOW_BLOCK, Items.ICE))))),
			new Piece("chest_freezer", List.of(new Make(ModBlocks.FREEZER_ITEM, 1,
					List.of(cost(4, Items.IRON_INGOT), cost(1, Items.CHEST), cost(1, Items.SNOW_BLOCK, Items.ICE))))));

	/** @param makes one for each wood, in the order of {@link Counters#ALL}, or only one */
	public record Piece(String name, List<Make> makes) {
		public Make in(int wood) {
			return makes.get(makes.size() == 1 ? 0 : wood);
		}

		public String translationKey() {
			return "jehomestead.furniture." + name;
		}
	}

	/** One piece in one wood. */
	public record Make(ItemLike item, int count, List<Cost> costs) {
		public ItemStack result() {
			return new ItemStack(item, count);
		}

		public boolean affordable(Inventory inventory) {
			return costs.stream().allMatch(cost -> cost.owned(inventory) >= cost.count());
		}

		void pay(Inventory inventory) {
			for (Cost cost : costs) {
				int left = cost.count();

				for (ItemStack stack : inventory.getNonEquipmentItems()) {
					if (cost.fits(stack)) {
						int taken = Math.min(left, stack.getCount());
						stack.shrink(taken);
						left -= taken;
					}
				}
			}

			inventory.setChanged();
		}
	}

	/** @param items any of these */
	public record Cost(int count, List<Item> items) {
		public List<ItemStack> stacks() {
			return items.stream().map(item -> new ItemStack(item, count)).toList();
		}

		public int owned(Inventory inventory) {
			return inventory.getNonEquipmentItems().stream().filter(this::fits).mapToInt(ItemStack::getCount).sum();
		}

		private boolean fits(ItemStack stack) {
			return items.stream().anyMatch(stack::is);
		}
	}

	private Furniture() {
	}

	private static Piece wooden(String name, BiFunction<Counters.Counter, Dining.Set, Make> make) {
		return new Piece(name, IntStream.range(0, Dining.ALL.size()).mapToObj(Dining.ALL::get).map(set -> make.apply(set.counter(), set)).toList());
	}

	private static Cost cost(int count, ItemLike... items) {
		return new Cost(count, List.of(items).stream().map(ItemLike::asItem).toList());
	}
}
