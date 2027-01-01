package com.jehomestead.client.screen;

import com.jehomestead.JEHomestead;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import org.jspecify.annotations.Nullable;

/** The look of a block, drawn by tools/textures.py, with vanilla's own panel for the player's inventory below it. */
abstract class StationScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	protected static final int WIDTH = 176;
	/** Between the block and the inventory. */
	private static final int GAP = 2;
	/** The upper edge of a chest's screen, and where the inventory starts in it. */
	private static final int CHEST_EDGE = 4;
	private static final int CHEST_INVENTORY = 126;
	private static final int INVENTORY_HEIGHT = 96;
	private static final int TILE = 16;
	private static final int VANILLA_TEXT = 0xFF404040;
	/** Text that stands out on light and on dark wood. */
	protected static final int DARK_TEXT = 0xFF1E1A16;
	protected static final int LIGHT_TEXT = 0xFFF4F4F4;

	/** Vanilla's red square with an exclamation mark. */
	private static final Identifier WARNING = Identifier.withDefaultNamespace("icon/unseen_notification");
	private static final int WARNING_SIZE = 10;

	private final Identifier background;
	private final int inventoryTop;
	protected int titleColor = VANILLA_TEXT;

	/** @param inventoryTop where the inventory's panel starts. Its first slot is 18 pixels lower. */
	protected StationScreen(T menu, Inventory inventory, Component title, String name, int inventoryTop) {
		super(menu, inventory, title, WIDTH, inventoryTop + CHEST_EDGE + INVENTORY_HEIGHT);
		background = JEHomestead.id("textures/gui/container/" + name + ".png");
		this.inventoryTop = inventoryTop;
		titleLabelY = 4;
		inventoryLabelY = inventoryTop + 6;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		extractMaterial(graphics);
		graphics.blit(GuiPipeline.TEXTURED, background, leftPos, topPos, 0, 0, WIDTH, inventoryTop - GAP, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, leftPos, topPos + inventoryTop, 0, 0, WIDTH, CHEST_EDGE, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, leftPos, topPos + inventoryTop + CHEST_EDGE, 0, CHEST_INVENTORY, WIDTH, INVENTORY_HEIGHT, 256, 256);
	}

	/** What shows through the see-through parts of the background. */
	protected void extractMaterial(GuiGraphicsExtractor graphics) {
	}

	/** Covers the block's part of the screen with a texture of vanilla, so that resource packs change it too. */
	protected void tile(GuiGraphicsExtractor graphics, String block, int top) {
		Identifier texture = Identifier.withDefaultNamespace("textures/block/" + block + ".png");
		int bottom = inventoryTop - GAP;

		for (int y = top; y < bottom; y += TILE) {
			for (int x = 0; x < WIDTH; x += TILE) {
				graphics.blit(GuiPipeline.TEXTURED, texture, leftPos + x, topPos + y, 0, 0, TILE, Math.min(TILE, bottom - y), TILE, TILE);
			}
		}
	}

	/** Explains a part of the menu that isn't a button when the mouse is over it. */
	protected void explain(GuiGraphicsExtractor graphics, int x, int y, int width, int height, @Nullable Component text) {
		if (text != null && isHovering(x, y, width, height, graphics.mouseX(), graphics.mouseY())) {
			graphics.setTooltipForNextFrame(font, text, graphics.mouseX(), graphics.mouseY());
		}
	}

	/** Marks a part of the menu that keeps the food waiting. It has a shape and a text, and not only a color. */
	protected void warn(GuiGraphicsExtractor graphics, int x, int y, int width, int height, Component reason) {
		graphics.blitSprite(GuiPipeline.TEXTURED, WARNING, leftPos + x + (width - WARNING_SIZE) / 2, topPos + y + (height - WARNING_SIZE) / 2, WARNING_SIZE, WARNING_SIZE);
		explain(graphics, x, y, width, height, reason);
	}

	/** With the keyboard, the same button stays chosen. Vanilla goes back to the first one. */
	@Override
	protected void rebuildWidgets() {
		int focused = children().indexOf(getFocused());
		super.rebuildWidgets();

		if (focused >= 0 && focused < children().size() && minecraft.getLastInputType().isKeyboard()) {
			setFocused(children().get(focused));
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, titleLabelX, titleLabelY, titleColor, false);
		graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, VANILLA_TEXT, false);
	}
}
