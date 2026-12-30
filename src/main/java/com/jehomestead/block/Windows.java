package com.jehomestead.block;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.jehomestead.JEHomestead;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Windows in every design, clear and in every color. Drops, models, names and what a glass cutter makes all come from this list. */
public final class Windows {
	/** In the order of vanilla's creative tab. */
	private static final List<DyeColor> COLORS = List.of(DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK, DyeColor.BROWN,
			DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE,
			DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK);
	public static final List<Window> ALL = Arrays.stream(WindowDesign.values())
			.flatMap(design -> Stream.concat(Stream.of(register(design, null)), COLORS.stream().map(color -> register(design, color))))
			.toList();

	/**
	 * @param color null for clear glass
	 * @param pane  vanilla's pane with the same glass
	 */
	public record Window(WindowDesign design, @Nullable DyeColor color, Block pane, WindowBlock block) {
		/** What the glass is called in the names of blocks and textures. */
		public String glass() {
			return color == null ? "clear" : color.getSerializedName();
		}
	}

	private Windows() {
	}

	/** The clear one first, then every color. */
	public static List<Window> of(WindowDesign design) {
		return ALL.stream().filter(window -> window.design() == design).toList();
	}

	public static boolean isPane(ItemStack stack) {
		return ALL.stream().anyMatch(window -> stack.is(window.pane().asItem()));
	}

	/** The window that a glass cutter makes from a pane. Nothing for other items. */
	public static Optional<Window> cut(ItemStack pane, WindowDesign design) {
		return of(design).stream().filter(window -> pane.is(window.pane().asItem())).findFirst();
	}

	static void initialize() {
	}

	private static Window register(WindowDesign design, @Nullable DyeColor color) {
		String name = (color == null ? "" : color.getSerializedName() + "_") + design.getSerializedName() + "_window";
		Block pane = color == null ? Blocks.GLASS_PANE : Blocks.STAINED_GLASS_PANE.pick(color);
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, JEHomestead.id(name));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(pane).setId(key);
		WindowBlock block = Registry.register(BuiltInRegistries.BLOCK, key,
				color == null ? new WindowBlock(design, properties) : new WindowBlock.Stained(design, color, properties));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, JEHomestead.id(name));
		Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
		return new Window(design, color, pane, block);
	}
}
