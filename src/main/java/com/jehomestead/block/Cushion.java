package com.jehomestead.block;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What lies on a chair: nothing, or wool in one of vanilla's colors. */
public enum Cushion implements StringRepresentable {
	NONE(null),
	WHITE(DyeColor.WHITE),
	LIGHT_GRAY(DyeColor.LIGHT_GRAY),
	GRAY(DyeColor.GRAY),
	BLACK(DyeColor.BLACK),
	BROWN(DyeColor.BROWN),
	RED(DyeColor.RED),
	ORANGE(DyeColor.ORANGE),
	YELLOW(DyeColor.YELLOW),
	LIME(DyeColor.LIME),
	GREEN(DyeColor.GREEN),
	CYAN(DyeColor.CYAN),
	LIGHT_BLUE(DyeColor.LIGHT_BLUE),
	BLUE(DyeColor.BLUE),
	PURPLE(DyeColor.PURPLE),
	MAGENTA(DyeColor.MAGENTA),
	PINK(DyeColor.PINK);

	private final @Nullable DyeColor color;

	Cushion(@Nullable DyeColor color) {
		this.color = color;
	}

	/** The cushion that a stack of wool makes, or none for other items. */
	static Cushion of(ItemStack stack) {
		return Arrays.stream(values()).filter(cushion -> cushion.color != null && stack.is(cushion.wool())).findFirst().orElse(NONE);
	}

	/** Air for no cushion. */
	public Item wool() {
		return color == null ? Items.AIR : Items.WOOL.pick(color);
	}

	@Override
	public String getSerializedName() {
		return color == null ? "none" : color.getSerializedName();
	}
}
