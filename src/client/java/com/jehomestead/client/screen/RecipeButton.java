package com.jehomestead.client.screen;

import java.util.function.BooleanSupplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.inventory.IconRadioButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** The buttons of vanilla's stonecutter. */
final class RecipeButton {
	static final int WIDTH = 16;
	static final int HEIGHT = 18;
	private static final int OUTLINE = 0xFF2E2112;
	private static final WidgetSprites SPRITES = new WidgetSprites(
			Identifier.withDefaultNamespace("container/stonecutter/recipe_selected"),
			Identifier.withDefaultNamespace("container/stonecutter/recipe"),
			Identifier.withDefaultNamespace("container/stonecutter/recipe_selected"),
			Identifier.withDefaultNamespace("container/stonecutter/recipe_highlighted"));

	private RecipeButton() {
	}

	/** A dark line around a grid of buttons, so that they stand out on wood. */
	static void outline(GuiGraphicsExtractor graphics, int x, int y, int count, int columns) {
		for (int row = 0; row * columns < count; row++) {
			int top = y + row * HEIGHT;
			graphics.fill(x - 1, top - 1, x + Math.min(columns, count - row * columns) * WIDTH + 1, top + HEIGHT + 1, OUTLINE);
		}
	}

	/** @param index its place in a grid of buttons that starts at x and y */
	static IconRadioButton create(ItemStack stack, int x, int y, int index, int columns, Runnable choose, BooleanSupplier chosen) {
		IconRadioButton button = new IconRadioButton(WIDTH, HEIGHT, stack.getHoverName(), SPRITES, new IconRadioButton.ItemIcon(stack),
				SoundEvents.UI_STONECUTTER_SELECT_RECIPE, pressed -> choose.run(), narration -> Component.translatable("narration.recipe", narration.get()),
				() -> Tooltip.createForItem(Screen.getTooltipFromItem(Minecraft.getInstance(), stack), stack), chosen);
		button.setPosition(x + index % columns * WIDTH, y + index / columns * HEIGHT);
		return button;
	}
}
