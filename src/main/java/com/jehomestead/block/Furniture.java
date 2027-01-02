package com.jehomestead.block;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import com.jehomestead.item.SharedTags;
import com.jehomestead.picture.PictureFrames;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/** Everything that the furniture workbench makes. Its screen, the wiki and JEI are all made from these lists. */
public final class Furniture {
	private static final List<Piece> DINING = List.of(
			wooden("table", (counter, set) -> new Make(set.table(), 1, List.of(cost(3, counter.planks())))),
			wooden("chair", (counter, set) -> new Make(set.chair(), 1, List.of(cost(2, counter.planks())))),
			wooden("bar_stool", (counter, set) -> new Make(set.stool(), 1, List.of(cost(1, counter.planks()), cost(2, Items.STICK)))));
	private static final List<Piece> KITCHEN = List.of(
			counter("counter", 2, 2, counter -> new Make(counter.plain(), 4, List.of(cost(4, counter.planks())))),
			counter("counter_with_drawers", 0, 1, counter -> new Make(counter.drawers(), 1, List.of(cost(4, counter.planks()), cost(1, Items.CHEST)))),
			counter("counter_with_doors", 0, 1, counter -> new Make(counter.doors(), 1,
					List.of(cost(4, counter.planks()), cost(1, Items.CHEST), cost(1, counter.trapdoor())))),
			counter("sink", 0, 1, counter -> new Make(counter.sink(), 1, List.of(cost(4, counter.planks()), cost(3, Items.IRON_INGOT)))),
			new Piece("stove", List.of(new Make(ModBlocks.STOVE_ITEM, 1, List.of(cost(6, Items.IRON_INGOT), cost(1, Items.SMOKER))))),
			new Piece("fridge", List.of(new Make(ModBlocks.FRIDGE_ITEM, 1,
					List.of(cost(6, Items.IRON_INGOT), cost(2, Items.CHEST), cost(1, Items.SNOW_BLOCK, Items.ICE))))),
			new Piece("chest_freezer", List.of(new Make(ModBlocks.FREEZER_ITEM, 1,
					List.of(cost(4, Items.IRON_INGOT), cost(1, Items.CHEST), cost(1, Items.SNOW_BLOCK, Items.ICE))))),
			wooden("pantry", (counter, set) -> new Make(counter.pantry(), 1,
					List.of(cost(6, counter.planks()), cost(2, Items.CHEST), cost(2, counter.trapdoor())))));
	private static final List<Piece> BAKERY = List.of(
			new Piece("bakers_oven", List.of(new Make(ModBlocks.BAKERS_OVEN_ITEM, 1, List.of(cost(4, Items.BRICKS), cost(2, Items.IRON_INGOT), cost(1, Items.FURNACE))))),
			wooden("display_case", (counter, set) -> new Make(counter.displayCase(), 1, List.of(cost(3, counter.planks()), cost(2, Items.GLASS)))),
			new Piece("cake_stand", List.of(new Make(ModBlocks.CAKE_STAND_ITEM, 1, List.of(cost(3, Items.BRICK), cost(1, Items.GLASS))))),
			new Piece("bread_basket", List.of(new Make(ModBlocks.BREAD_BASKET_ITEM, 1, List.of(cost(4, Items.STICK), cost(2, Items.WHEAT))))));
	private static final List<Piece> TABLEWARE = List.of(
			colored("plate", Tableware.RIMMED),
			colored("glazed_plate", Tableware.GLAZED),
			new Piece("stoneware_plate", Tableware.STONEWARE.stream().map(plate -> new Make(plate, 2,
					List.of(cost(1, Tableware.STONEWARE.indexOf(plate) < 2 ? Items.TERRACOTTA : Items.POLISHED_DEEPSLATE)))).toList()),
			tableware("wooden_plate", wooden -> new Make(wooden.plate(), 2, List.of(cost(1, wooden.counter().planks())))),
			tableware("tray", wooden -> new Make(wooden.tray(), 1, List.of(cost(1, wooden.counter().planks())))),
			// What one of vanilla's candles costs.
			new Piece("church_candle", List.of(new Make(ModBlocks.CHURCH_CANDLE_ITEM, 4, List.of(cost(1, Items.HONEYCOMB), cost(1, Items.STRING))))));
	private static final List<Piece> WALLS = List.of(
			wooden("wall_cabinet", (counter, set) -> new Make(counter.wallCabinet(), 1,
					List.of(cost(3, counter.planks()), cost(1, Items.CHEST), cost(1, counter.trapdoor())))),
			new Piece("range_hood", List.of(new Make(ModBlocks.RANGE_HOOD_ITEM, 1, List.of(cost(4, Items.IRON_INGOT), cost(1, Items.TORCH))))),
			wooden("drinks_rack", (counter, set) -> new Make(counter.drinksRack(), 1, List.of(cost(3, counter.planks())))),
			new Piece("utensil_rail", List.of(new Make(ModBlocks.UTENSIL_RAIL_ITEM, 1, List.of(cost(2, Items.IRON_INGOT))))),
			new Piece("curtain", Curtains.ALL.stream().map(curtain -> new Make(curtain.block(), 2, List.of(cost(1, curtain.wool()), cost(1, Items.STICK)))).toList()),
			new Piece("pendant_lamp", List.of(
					lamp(Trim.BLACK, Items.IRON_INGOT, cost(1, Items.DYE.black())),
					lamp(Trim.WHITE, Items.IRON_INGOT, cost(1, Items.DYE.white())),
					lamp(Trim.GOLD, Items.GOLD_INGOT),
					lamp(Trim.COPPER, Items.COPPER_INGOT),
					lamp(Trim.OXIDIZED_COPPER, Items.COPPER_INGOT))),
			icons("icon", Icons.Icon::block, 1),
			icons("small_icon", Icons.Icon::small, SmallIconsBlock.PLACES));
	private static final List<Piece> PICTURES = List.of(
			new Piece("picture_frame", true, IntStream.range(0, Counters.ALL.size()).mapToObj(wood -> frame(PictureFrames.WOODEN.get(wood), cost(2, Counters.ALL.get(wood).planks()))).toList(), List.of()),
			new Piece("metal_picture_frame", List.of(
					frame(PictureFrames.METAL.get(0), cost(1, Items.IRON_INGOT), cost(1, Items.DYE.black())),
					frame(PictureFrames.METAL.get(1), cost(1, Items.IRON_INGOT), cost(1, Items.DYE.white())),
					frame(PictureFrames.METAL.get(2), cost(1, Items.GOLD_INGOT)),
					frame(PictureFrames.METAL.get(3), cost(1, Items.COPPER_INGOT)),
					frame(PictureFrames.METAL.get(4), cost(1, Items.COPPER_INGOT)))));
	/** Each group has its own tab on the workbench. */
	public static final Map<String, List<Piece>> GROUPS = new LinkedHashMap<>();
	public static final List<Piece> PIECES = Stream.of(DINING, KITCHEN, WALLS, BAKERY, TABLEWARE, PICTURES).flatMap(List::stream).toList();

	static {
		GROUPS.put("dining", DINING);
		GROUPS.put("kitchen", KITCHEN);
		GROUPS.put("walls", WALLS);
		GROUPS.put("bakery", BAKERY);
		GROUPS.put("tableware", TABLEWARE);
		GROUPS.put("pictures", PICTURES);
	}

	/**
	 * @param wooden whether there is one for each wood, in the order of {@link Counters#ALL}. If not, there is one for each style.
	 * @param stoneTops for counters: every stone on the first wood, then on the next one
	 */
	public record Piece(String name, boolean wooden, List<Make> makes, List<Make> stoneTops) {
		Piece(String name, List<Make> makes) {
			this(name, false, makes, List.of());
		}

		/** How many there are to choose from in one wood: the tops of counters, or the colors of plates. */
		public int styles() {
			return hasTops() ? Countertop.values().length : wooden ? 1 : makes.size();
		}

		/** @param style the last one if there are not that many */
		public Make in(int wood, int style) {
			int shown = Math.min(style, styles() - 1);

			if (hasTops() && shown > 0) {
				return stoneTops.get(wood * (styles() - 1) + shown - 1);
			}

			return makes.get(wooden ? wood : shown);
		}

		/** What each slot of its recipe shows, for all makes in turn. Nothing where one needs less than the others. */
		public List<List<ItemStack>> costSlots() {
			int slots = makes.stream().mapToInt(make -> make.costs().size()).max().orElse(0);
			return IntStream.range(0, slots).mapToObj(slot -> makes.stream()
					.flatMap(make -> slot < make.costs().size() ? make.costs().get(slot).stacks().stream() : Stream.of(ItemStack.EMPTY)).toList()).toList();
		}

		/** The same counter with a stone top, or nothing for other furniture. */
		public Stream<Piece> withStoneTop() {
			return hasTops() ? Stream.of(new Piece(name + "_with_stone_top", true, stoneTops, List.of())) : Stream.empty();
		}

		public boolean hasTops() {
			return !stoneTops.isEmpty();
		}

		public String translationKey() {
			return "jehomestead.furniture." + name;
		}
	}

	/**
	 * One piece in one wood.
	 *
	 * @param top  only for counters
	 * @param trim only for lamps
	 */
	public record Make(ItemLike item, int count, Countertop top, Trim trim, List<Cost> costs) {
		Make(ItemLike item, int count, List<Cost> costs) {
			this(item, count, Countertop.WOOD, Trim.BLACK, costs);
		}

		private Make with(Countertop top, Cost cost) {
			return new Make(item, count, top, trim, Stream.concat(costs.stream(), Stream.of(cost)).toList());
		}

		public ItemStack result() {
			return trim.on(top.on(new ItemStack(item, count)), PendantLampBlock.TRIM);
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
				Payment.take(inventory.getNonEquipmentItems(), cost::fits, cost.count());
			}

			inventory.setChanged();
		}
	}

	/**
	 * @param exact any of these
	 * @param tag   if not null, anything in it instead
	 */
	public record Cost(int count, List<Item> exact, @Nullable TagKey<Item> tag) {
		/** Tags are only known once a world is open. */
		public List<Item> items() {
			return tag == null ? exact : StreamSupport.stream(BuiltInRegistries.ITEM.getTagOrEmpty(tag).spliterator(), false)
					.sorted(Comparator.comparing(SharedTags::isForeign)).map(Holder::value).toList();
		}

		public List<ItemStack> stacks() {
			return items().stream().map(item -> new ItemStack(item, count)).toList();
		}

		public int owned(Inventory inventory) {
			return Payment.owned(inventory, this::fits);
		}

		private boolean fits(ItemStack stack) {
			return tag == null ? exact.stream().anyMatch(stack::is) : stack.is(tag);
		}
	}

	private Furniture() {
	}

	private static Make lamp(Trim trim, Item ingot, Cost... dye) {
		return new Make(ModBlocks.PENDANT_LAMP_ITEM, 1, Countertop.WOOD, trim, Stream.concat(Stream.of(cost(1, ingot), cost(1, Items.TORCH)), Stream.of(dye)).toList());
	}

	/** With a pane of glass, and paper behind it. */
	private static Make frame(PictureFrames.Style style, Cost... material) {
		return new Make(style.item(), 1, Stream.concat(Stream.of(material), Stream.of(cost(1, Items.GLASS_PANE), cost(1, Items.PAPER))).toList());
	}

	private static Piece wooden(String name, BiFunction<Counters.Counter, Dining.Set, Make> make) {
		return new Piece(name, true, Dining.ALL.stream().map(set -> make.apply(set.counter(), set)).toList(), List.of());
	}

	private static Piece tableware(String name, Function<Tableware.Wooden, Make> make) {
		return new Piece(name, true, Tableware.WOODEN.stream().map(make).toList(), List.of());
	}

	/** Egg paint and gold on wood, as real ones. */
	private static Piece icons(String name, Function<Icons.Icon, ItemLike> size, int count) {
		return new Piece(name, Icons.ALL.stream().map(icon -> new Make(size.apply(icon), count, List.of(
				new Cost(1, List.of(), ItemTags.PLANKS), new Cost(1, List.of(), ItemTags.EGGS), cost(1, Items.GOLD_NUGGET)))).toList());
	}

	/** @param plates in the order of the dyes, but white comes last, and needs only bone meal */
	private static Piece colored(String name, List<Block> plates) {
		return new Piece(name, IntStream.range(0, plates.size()).mapToObj(color -> new Make(plates.get(color), 2,
				List.of(cost(3, Items.BRICK), cost(1, plates.get(color) == ModBlocks.PLATE ? Items.BONE_MEAL : Items.DYE.pick(DyeColor.values()[color + 1]))))).toList());
	}

	/** Its top costs stripped logs, if any, or stone. */
	private static Piece counter(String name, int logs, int stones, Function<Counters.Counter, Make> make) {
		return new Piece(name, true,
				Counters.ALL.stream().map(counter -> logs == 0 ? make.apply(counter) : make.apply(counter).with(Countertop.WOOD, cost(logs, counter.strippedLog()))).toList(),
				Counters.ALL.stream().flatMap(counter -> Countertop.stones().map(top -> make.apply(counter).with(top, cost(stones, top.stone())))).toList());
	}

	private static Cost cost(int count, ItemLike... items) {
		return new Cost(count, Stream.of(items).map(ItemLike::asItem).toList(), items.length == 1 ? SharedTags.of(items[0]) : null);
	}
}
