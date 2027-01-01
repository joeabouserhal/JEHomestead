package com.jehomestead.block;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** What the frame around windows and glass blocks is made of, the lead between their pieces of glass, and the shade of pendant lamps. */
public enum Trim implements StringRepresentable {
	BLACK("false", null, Items.DYE.black()),
	WHITE("true", null, Items.DYE.white()),
	GOLD("gold", Items.GOLD_NUGGET, Items.GOLD_NUGGET),
	COPPER("copper", Items.COPPER_NUGGET, Items.COPPER_NUGGET),
	OXIDIZED_COPPER("oxidized_copper", Items.COPPER_NUGGET, null);

	public static final String KEY = "jehomestead.trim.";
	/** Black and white were once the only ones. Worlds still have them saved under this name, as false and true. */
	public static final EnumProperty<Trim> PROPERTY = EnumProperty.create("white_frame", Trim.class);

	private final String savedName;
	private final @Nullable Item nugget;
	private final @Nullable Item changer;

	/**
	 * @param nugget  what a glass cutter needs for it
	 * @param changer what gives this trim to a placed window
	 */
	Trim(String savedName, @Nullable Item nugget, @Nullable Item changer) {
		this.savedName = savedName;
		this.nugget = nugget;
		this.changer = changer;
	}

	/** The trim of a window in an inventory. Black for anything else. */
	public static Trim of(ItemStack stack) {
		return of(stack, PROPERTY);
	}

	public static Trim of(ItemStack stack, EnumProperty<Trim> property) {
		Trim trim = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(property);
		return trim == null ? BLACK : trim;
	}

	/** Gives a window in an inventory this trim. Placing it keeps the trim, as vanilla does with any state in an item. */
	public ItemStack on(ItemStack stack) {
		return on(stack, PROPERTY);
	}

	public ItemStack on(ItemStack stack, EnumProperty<Trim> property) {
		if (this != BLACK) {
			stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(property, this));
		}

		return stack;
	}

	static ItemStack pick(BlockState state, EnumProperty<Trim> property) {
		return state.getValue(property).on(new ItemStack(state.getBlock()), property);
	}

	/** The trim that using this item on a placed window gives it. */
	static @Nullable Trim changedBy(ItemStack stack) {
		for (Trim trim : values()) {
			if (trim.changer != null && stack.is(trim.changer)) {
				return trim;
			}
		}

		return null;
	}

	public @Nullable Item nugget() {
		return nugget;
	}

	/** For textures and translations. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable(KEY + id());
	}

	@Override
	public String getSerializedName() {
		return savedName;
	}
}
