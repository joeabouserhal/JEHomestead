package com.jehomestead.client.screen;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A tab on the left side of a menu, like those of the recipe book. */
final class TabButton extends Button {
	private static final Identifier TAB = Identifier.withDefaultNamespace("recipe_book/tab");
	private static final Identifier SELECTED = Identifier.withDefaultNamespace("recipe_book/tab_selected");
	private static final int WIDTH = 35;
	private static final int HEIGHT = 27;
	/** How far it reaches out of the menu. */
	private static final int OUTSIDE = 30;
	private static final int SHIFT_WHEN_SELECTED = 2;

	private final ItemStack icon;
	private final BooleanSupplier selected;

	TabButton(int menuX, int menuY, int index, Component name, ItemStack icon, Runnable choose, BooleanSupplier selected) {
		super(menuX - OUTSIDE, menuY + 4 + index * HEIGHT, WIDTH, HEIGHT, name, pressed -> choose.run(), DEFAULT_NARRATION);
		this.icon = icon;
		this.selected = selected;
		setTooltip(Tooltip.create(name));
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		boolean chosen = selected.getAsBoolean();
		int x = chosen ? getX() - SHIFT_WHEN_SELECTED : getX();
		graphics.blitSprite(GuiPipeline.TEXTURED, chosen ? SELECTED : TAB, x, getY(), WIDTH, HEIGHT);
		graphics.item(icon, x + 9, getY() + 5);
	}
}
