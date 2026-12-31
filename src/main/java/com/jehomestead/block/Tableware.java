package com.jehomestead.block;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Plates and trays. Drops, models, names and tags are all made from these lists. */
public final class Tableware {
	/** White plates with a colored rim, in the order of the dyes. The last one is plain white. */
	public static final List<Block> RIMMED = Stream.concat(colored("_rimmed_plate"), Stream.of(ModBlocks.PLATE)).toList();
	/** Plates in one color, in the same order. */
	public static final List<Block> GLAZED = colored("_plate").toList();
	public static final List<Block> STONEWARE = Stream.of("terracotta", "deepslate").flatMap(stone -> Stream.of(stone + "_plate", "square_" + stone + "_plate")
			.map(name -> register(name, PlateBlock::new, BlockBehaviour.Properties.ofFullCopy(ModBlocks.PLATE)
					.mapColor(stone.equals("deepslate") ? Blocks.DEEPSLATE.defaultMapColor() : Blocks.TERRACOTTA.defaultMapColor())
					.sound(stone.equals("deepslate") ? BlockSoundSets.POLISHED_DEEPSLATE : BlockSoundSets.DECORATED_POT)))).toList();
	/** In the order of {@link Counters#ALL}. */
	public static final List<Wooden> WOODEN = Counters.ALL.stream().map(counter -> new Wooden(counter,
			registerWooden(counter, "_plate", PlateBlock::new),
			registerWooden(counter, "_tray", TrayBlock::new))).toList();

	/** @param counter the counter of the same wood */
	public record Wooden(Counters.Counter counter, Block plate, Block tray) {
	}

	private Tableware() {
	}

	/** Every plate and tray once. */
	public static Stream<Block> blocks() {
		return Stream.of(RIMMED.stream(), GLAZED.stream(), STONEWARE.stream(), wooden()).flatMap(Function.identity());
	}

	public static Stream<Block> wooden() {
		return WOODEN.stream().flatMap(wooden -> Stream.of(wooden.plate(), wooden.tray()));
	}

	private static Stream<Block> colored(String suffix) {
		return Arrays.stream(DyeColor.values()).filter(color -> color != DyeColor.WHITE).map(color -> register(color.getName() + suffix, PlateBlock::new, BlockBehaviour.Properties.ofFullCopy(ModBlocks.PLATE).mapColor(Blocks.WOOL.pick(color).defaultMapColor())));
	}

	/** Burns if the planks do. */
	private static Block registerWooden(Counters.Counter counter, String suffix, Function<BlockBehaviour.Properties, Block> factory) {
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(ModBlocks.PLATE)
				.mapColor(counter.planks().defaultMapColor())
				.instrument(NoteBlockInstrument.BASS)
				.sound(counter.wood().blockSoundSet());
		Item.Properties item = new Item.Properties();

		if (counter.isFlammable()) {
			properties.ignitedByLava();
			item.cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_SLABS);
		}

		return register(counter.wood().name() + suffix, factory, properties, item);
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		return register(name, factory, properties, new Item.Properties());
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties, Item.Properties item) {
		Block block = Registering.block(name, factory, properties);
		Registering.item(block, item);
		return block;
	}

	/** All of them hold their food like the first plate does. */
	static void initialize() {
		blocks().filter(block -> block != ModBlocks.PLATE).forEach(ModBlocks.PLATE_ENTITY::addValidBlock);
	}
}
