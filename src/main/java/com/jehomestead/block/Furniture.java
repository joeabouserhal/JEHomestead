package com.jehomestead.block;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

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
			counter("counter", 2, 2, counter -> new Make(counter.plain(), 4, List.of(cost(4, counter.planks())))),
			counter("counter_with_drawers", 0, 1, counter -> new Make(counter.drawers(), 1, List.of(cost(4, counter.planks()), cost(1, Items.CHEST)))),
			counter("counter_with_doors", 0, 1, counter -> new Make(counter.doors(), 1,
					List.of(cost(4, counter.planks()), cost(1, Items.CHEST), cost(1, counter.trapdoor())))),
			new Piece("fridge", List.of(new Make(ModBlocks.FRIDGE_ITEM, 1,
					List.of(cost(6, Items.IRON_INGOT), cost(2, Items.CHEST), cost(1, Items.SNOW_BLOCK, Items.ICE))))),
			new Piece("chest_freezer", List.of(new Make(ModBlocks.FREEZER_ITEM, 1,
					List.of(cost(4, Items.IRON_INGOT), cost(1, Items.CHEST), cost(1, Items.SNOW_BLOCK, Items.ICE))))));

	/**
	 * @param makes one for each wood, in the order of {@link Counters#ALL}, or only one
	 * @param stoneTops for counters: every stone on the first wood, then on the next one
	 */
	public record Piece(String name, List<Make> makes, List<Make> stoneTops) {
		Piece(String name, List<Make> makes) {
			this(name, makes, List.of());
		}

		public Make in(int wood, Countertop top) {
			if (top != Countertop.WOOD && hasTops()) {
				return stoneTops.get(wood * (Countertop.values().length - 1) + top.ordinal() - 1);
			}

			return makes.get(makes.size() == 1 ? 0 : wood);
		}

		/** The same counter with a stone top, or nothing for other furniture. */
		public Stream<Piece> withStoneTop() {
			return hasTops() ? Stream.of(new Piece(name + "_with_stone_top", stoneTops)) : Stream.empty();
		}

		public boolean hasTops() {
			return !stoneTops.isEmpty();
		}

		public String translationKey() {
			return "jehomestead.furniture." + name;
		}
	}

	/** One piece in one wood. */
	public record Make(ItemLike item, int count, Countertop top, List<Cost> costs) {
		Make(ItemLike item, int count, List<Cost> costs) {
			this(item, count, Countertop.WOOD, costs);
		}

		private Make with(Countertop top, Cost cost) {
			return new Make(item, count, top, Stream.concat(costs.stream(), Stream.of(cost)).toList());
		}

		public ItemStack result() {
			return top.on(new ItemStack(item, count));
		}

		/** Free in creative mode. */
		public boolean affordable(Inventory inventory) {
			return inventory.player.hasInfiniteMaterials() || costs.stream().allMatch(cost -> cost.owned(inventory) >= cost.count());
		}

		void pay(Inventory inventory) {
			if (inventory.player.hasInfiniteMaterials()) {
				return;
			}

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
		return new Piece(name, Dining.ALL.stream().map(set -> make.apply(set.counter(), set)).toList());
	}

	/** Its top costs stripped logs, if any, or stone. */
	private static Piece counter(String name, int logs, int stones, Function<Counters.Counter, Make> make) {
		return new Piece(name,
				Counters.ALL.stream().map(counter -> logs == 0 ? make.apply(counter) : make.apply(counter).with(Countertop.WOOD, cost(logs, counter.strippedLog()))).toList(),
				Counters.ALL.stream().flatMap(counter -> Countertop.stones().map(top -> make.apply(counter).with(top, cost(stones, top.stone())))).toList());
	}

	private static Cost cost(int count, ItemLike... items) {
		return new Cost(count, List.of(items).stream().map(ItemLike::asItem).toList());
	}
}
