package com.jehomestead.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Windows and glass blocks in every design, clear and in every color. Drops, models, names and what a glass cutter makes all come from this list. */
public final class Windows {
	/** In the order of vanilla's creative tab. */
	private static final List<DyeColor> COLORS = List.of(DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK, DyeColor.BROWN,
			DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE,
			DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK);
	/** By design, then by color with the clear one first. Each window comes right before the glass block of the same glass. */
	public static final List<Window> ALL = Arrays.stream(WindowDesign.values()).flatMap(Windows::register).toList();

	public enum Shape implements StringRepresentable {
		PANE,
		BLOCK;

		public static final StringRepresentable.EnumCodec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * @param color null for clear glass
	 * @param plain vanilla's pane or block with the same glass
	 */
	public record Window(Shape shape, WindowDesign design, @Nullable DyeColor color, Block plain, Block block) {
		/** What the glass is called in the names of blocks and textures. */
		public String glass() {
			return color == null ? "clear" : color.getSerializedName();
		}

		public ItemStack with(Trim trim) {
			return trim.on(new ItemStack(block));
		}
	}

	private Windows() {
	}

	public static List<Window> of(WindowDesign design) {
		return ALL.stream().filter(window -> window.design() == design).toList();
	}

	/** The clear one first, then every color. */
	public static List<Window> of(Shape shape, WindowDesign design) {
		return of(design).stream().filter(window -> window.shape() == shape).toList();
	}

	/** Whether it can go into a glass cutter: plain glass, or glass that was cut before. */
	public static boolean isGlass(ItemStack stack) {
		return madeOf(stack).isPresent();
	}

	/** Any window of the same glass and shape. Of glass that was cut, it is that one. */
	private static Optional<Window> madeOf(ItemStack stack) {
		Item item = stack.getItem();
		return ALL.stream().filter(window -> item == window.block().asItem() || item == window.plain().asItem()).findFirst();
	}

	/** What a glass cutter makes from a pane or a block of glass. Nothing if it would stay the same. */
	public static ItemStack cut(ItemStack glass, WindowDesign design, Trim trim) {
		return madeOf(glass).flatMap(from -> of(from.shape(), design).stream().filter(window -> window.color() == from.color()).findFirst())
				.map(window -> window.with(trim)).filter(cut -> !ItemStack.isSameItem(cut, glass) || Trim.of(glass) != trim).orElse(ItemStack.EMPTY);
	}

	static void initialize() {
	}

	private static Stream<Window> register(WindowDesign design) {
		List<Window> windows = new ArrayList<>();
		windows.add(window(design, null));
		windows.add(block(design, null));

		for (DyeColor color : COLORS) {
			windows.add(window(design, color));
			windows.add(block(design, color));
		}

		return windows.stream();
	}

	private static Window window(WindowDesign design, @Nullable DyeColor color) {
		Block pane = color == null ? Blocks.GLASS_PANE : Blocks.STAINED_GLASS_PANE.pick(color);
		return new Window(Shape.PANE, design, color, pane, withItem(Registering.block(name(design, color) + "_window",
				properties -> color == null ? new WindowBlock(design, properties) : new WindowBlock.Stained(design, color, properties),
				BlockBehaviour.Properties.ofFullCopy(pane))));
	}

	private static Window block(WindowDesign design, @Nullable DyeColor color) {
		Block glass = color == null ? Blocks.GLASS : Blocks.STAINED_GLASS.pick(color);
		return new Window(Shape.BLOCK, design, color, glass, withItem(Registering.block(name(design, color) + "_glass",
				properties -> color == null ? new GlassDesignBlock(design, properties) : new GlassDesignBlock.Stained(design, color, properties),
				BlockBehaviour.Properties.ofFullCopy(glass))));
	}

	private static String name(WindowDesign design, @Nullable DyeColor color) {
		return (color == null ? "" : color.getSerializedName() + "_") + design.getSerializedName();
	}

	private static Block withItem(Block block) {
		Registering.item(block, (made, itemProperties) -> new TrimItem(Trim.PROPERTY, made, itemProperties), new Item.Properties());
		return block;
	}
}
