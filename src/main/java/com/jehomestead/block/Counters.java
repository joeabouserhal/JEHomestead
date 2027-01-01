package com.jehomestead.block;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Kitchen counters in every wood. Drops, models, names, tags and recipes are all made from this list. */
public final class Counters {
	public static final String TOP_KEY = "jehomestead.countertop";
	/** In the order of vanilla's creative tab. */
	public static final List<Counter> ALL = List.of(
			counter(WoodType.OAK, Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_TRAPDOOR),
			counter(WoodType.SPRUCE, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_TRAPDOOR),
			counter(WoodType.BIRCH, Blocks.BIRCH_PLANKS, Blocks.STRIPPED_BIRCH_LOG, Blocks.BIRCH_TRAPDOOR),
			counter(WoodType.JUNGLE, Blocks.JUNGLE_PLANKS, Blocks.STRIPPED_JUNGLE_LOG, Blocks.JUNGLE_TRAPDOOR),
			counter(WoodType.ACACIA, Blocks.ACACIA_PLANKS, Blocks.STRIPPED_ACACIA_LOG, Blocks.ACACIA_TRAPDOOR),
			counter(WoodType.DARK_OAK, Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_TRAPDOOR),
			counter(WoodType.MANGROVE, Blocks.MANGROVE_PLANKS, Blocks.STRIPPED_MANGROVE_LOG, Blocks.MANGROVE_TRAPDOOR),
			counter(WoodType.CHERRY, Blocks.CHERRY_PLANKS, Blocks.STRIPPED_CHERRY_LOG, Blocks.CHERRY_TRAPDOOR),
			counter(WoodType.PALE_OAK, Blocks.PALE_OAK_PLANKS, Blocks.STRIPPED_PALE_OAK_LOG, Blocks.PALE_OAK_TRAPDOOR),
			counter(WoodType.POPLAR, Blocks.POPLAR_PLANKS, Blocks.STRIPPED_POPLAR_LOG, Blocks.POPLAR_TRAPDOOR),
			counter(WoodType.BAMBOO, Blocks.BAMBOO_PLANKS, Blocks.STRIPPED_BAMBOO_BLOCK, Blocks.BAMBOO_TRAPDOOR),
			counter(WoodType.CRIMSON, Blocks.CRIMSON_PLANKS, Blocks.STRIPPED_CRIMSON_STEM, Blocks.CRIMSON_TRAPDOOR),
			counter(WoodType.WARPED, Blocks.WARPED_PLANKS, Blocks.STRIPPED_WARPED_STEM, Blocks.WARPED_TRAPDOOR));

	/** @param strippedLog what the top is made of */
	public record Counter(WoodType wood, Block planks, Block strippedLog, Block trapdoor, Block plain, Block drawers, Block doors, Block sink, Block wallCabinet, Block displayCase, Block pantry, Block drinksRack) {
		/** All that have a top. */
		public Stream<Block> blocks() {
			return Stream.of(plain, drawers, doors, sink);
		}

		boolean isFlammable() {
			return planks.defaultBlockState().ignitedByLava();
		}
	}

	private Counters() {
	}

	public static Stream<Block> blocks() {
		return ALL.stream().flatMap(Counter::blocks);
	}

	public static Stream<Block> storageBlocks() {
		return blocks().filter(StorageBlock.class::isInstance);
	}

	public static Stream<Block> wallCabinets() {
		return ALL.stream().map(Counter::wallCabinet);
	}

	public static Stream<Block> displayCases() {
		return ALL.stream().map(Counter::displayCase);
	}

	public static Stream<Block> pantries() {
		return ALL.stream().map(Counter::pantry);
	}

	public static Stream<Block> drinksRacks() {
		return ALL.stream().map(Counter::drinksRack);
	}

	private static Counter counter(WoodType wood, Block planks, Block strippedLog, Block trapdoor) {
		String name = wood.name() + "_counter";
		return new Counter(wood, planks, strippedLog, trapdoor,
				register(name, planks, CounterBlock::new, CounterItem::new),
				register(name + "_with_drawers", planks, properties -> new StorageCounterBlock(StorageLayout.DRAWERS,
						SoundEvents.BARREL_OPEN, SoundEvents.BARREL_CLOSE, properties), CounterItem::new),
				register(name + "_with_doors", planks, properties -> new StorageCounterBlock(StorageLayout.DOORS,
						wood.setType().trapdoorOpen(), wood.setType().trapdoorClose(), properties), CounterItem::new),
				register(wood.name() + "_sink", planks, SinkBlock::new, CounterItem::new),
				register(wood.name() + "_wall_cabinet", planks, properties -> new WallCabinetBlock(StorageLayout.DOORS,
						wood.setType().trapdoorOpen(), wood.setType().trapdoorClose(), properties)),
				register(wood.name() + "_display_case", planks, DisplayCaseBlock::new),
				register(wood.name() + "_pantry", planks, properties -> new TallCabinetBlock(StorageLayout.PANTRY,
						wood.setType().doorOpen(), wood.setType().doorClose(), properties), DoubleHighBlockItem::new),
				register(wood.name() + "_drinks_rack", planks, DrinksRackBlock::new));
	}

	/** As hard as the planks, and burns like them, if they do. */
	static <T extends Block> T register(String name, Block planks, Function<BlockBehaviour.Properties, T> factory) {
		return register(name, planks, factory, BlockItem::new);
	}

	private static <T extends Block> T register(String name, Block planks, Function<BlockBehaviour.Properties, T> factory,
			BiFunction<Block, Item.Properties, Item> item) {
		T block = Registering.block(name, factory, BlockBehaviour.Properties.ofFullCopy(planks));
		Item.Properties properties = new Item.Properties();

		if (planks.defaultBlockState().ignitedByLava()) {
			properties.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
		}

		Registering.item(block, item, properties);
		return block;
	}
}
