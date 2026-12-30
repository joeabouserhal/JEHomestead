package com.jehomestead.client.screen;

import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.StorageLayout;
import com.jehomestead.block.StorageMenu;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Block;

/** The inside of the furniture, with vanilla's own panel for the player's inventory below it. */
public class StorageScreen extends AbstractContainerScreen<StorageMenu> {
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final Identifier DRAWERS = JEHomestead.id("textures/gui/container/counter_with_drawers.png");
	private static final Identifier DOORS = JEHomestead.id("textures/gui/container/counter_with_doors.png");
	private static final Identifier FRIDGE = JEHomestead.id("textures/gui/container/fridge.png");
	private static final Identifier FREEZER = JEHomestead.id("textures/gui/container/chest_freezer.png");
	private static final Identifier LARGE_FREEZER = JEHomestead.id("textures/gui/container/large_chest_freezer.png");
	/** The upper edge of a chest's screen, and where the inventory starts in it. */
	private static final int CHEST_EDGE = 4;
	private static final int CHEST_INVENTORY = 126;
	private static final int COUNTERTOP = 15;
	private static final int TILE = 16;
	private static final int VANILLA_TEXT = 0xFF404040;
	/** Darker than vanilla's, to stand out on wood. */
	private static final int DARK_TEXT = 0xFF1E1A16;
	private static final int LIGHT_TEXT = 0xFFF4F4F4;

	private final StorageLayout layout;
	/** Which wood to draw. Not used for the fridge and the freezer. */
	private final Counters.Counter counter;
	private final Block top;
	/** How much to leave out on the left and right of the top's texture, so that no border shows between its tiles. */
	private final int topBorder;
	private final int titleColor;
	/** Stone is too speckled for text without a shadow. */
	private final boolean titleShadow;

	public StorageScreen(StorageMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, menu.getLayout().width(), menu.getLayout().height());
		layout = menu.getLayout();
		counter = Counters.ALL.stream().filter(entry -> Stream.concat(entry.blocks(), Stream.of(entry.wallCabinet())).anyMatch(menu.getState()::is)).findFirst().orElse(null);
		// Cabinets on a wall have no top. They are framed with the same wood.
		Countertop countertop = menu.getState().getValueOrElse(Countertop.PROPERTY, Countertop.WOOD);
		top = counter == null ? null : countertop.block(counter);
		topBorder = countertop.hasBorder() ? 1 : 0;
		boolean stone = top != null && top != counter.strippedLog();
		titleColor = top != null && brightness(top) < (stone ? 160 : 110) ? LIGHT_TEXT : DARK_TEXT;
		titleShadow = stone && titleColor == LIGHT_TEXT;
		titleLabelX = layout.inventoryLeft() + 8;
		titleLabelY = layout == StorageLayout.LARGE_FREEZER ? 3 : 4;
		inventoryLabelX = layout.inventoryLeft() + 8;
		inventoryLabelY = layout.inventoryTop() + 6;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		// The gap above the inventory is left open.
		int bottom = layout.inventoryTop() - 2;

		switch (layout) {
			case DRAWERS -> {
				block(graphics, top, topBorder, 0, 0, imageWidth, COUNTERTOP);
				block(graphics, counter.planks(), 0, 0, COUNTERTOP, imageWidth, bottom);
				overlay(graphics, DRAWERS, bottom);
			}
			case DOORS -> {
				block(graphics, top, topBorder, 20, 0, imageWidth - 20, COUNTERTOP);
				block(graphics, counter.planks(), 0, 0, COUNTERTOP, imageWidth, bottom);
				overlay(graphics, DOORS, bottom);
			}
			case FRIDGE -> overlay(graphics, FRIDGE, bottom);
			case FREEZER -> overlay(graphics, FREEZER, bottom);
			case LARGE_FREEZER -> overlay(graphics, LARGE_FREEZER, bottom);
		}

		int x = leftPos + layout.inventoryLeft();
		int y = topPos + layout.inventoryTop();
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y, 0, 0, StorageLayout.INVENTORY_WIDTH, CHEST_EDGE, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y + CHEST_EDGE, 0, CHEST_INVENTORY,
				StorageLayout.INVENTORY_WIDTH, StorageLayout.INVENTORY_HEIGHT - CHEST_EDGE, 256, 256);
	}

	private void overlay(GuiGraphicsExtractor graphics, Identifier texture, int height) {
		graphics.blit(GuiPipeline.TEXTURED, texture, leftPos, topPos, 0, 0, imageWidth, height, 256, 256);
	}

	/** Covers a part of the screen with a block's own texture, so that resource packs change it too. */
	private void block(GuiGraphicsExtractor graphics, Block block, int border, int left, int top, int right, int bottom) {
		Identifier texture = Identifier.withDefaultNamespace("textures/block/" + Countertop.texture(block) + ".png");

		for (int y = top; y < bottom; y += TILE) {
			for (int x = left; x < right; x += TILE - 2 * border) {
				graphics.blit(GuiPipeline.TEXTURED, texture, leftPos + x, topPos + y, border, 0,
						Math.min(TILE - 2 * border, right - x), Math.min(TILE, bottom - y), TILE, TILE);
			}
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, titleLabelX, titleLabelY, titleColor, titleShadow);
		graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, VANILLA_TEXT, false);
	}

	/** Judged by the color on maps. */
	private static double brightness(Block block) {
		int color = block.defaultMapColor().col;
		return (color >> 16 & 0xFF) * 0.3 + (color >> 8 & 0xFF) * 0.59 + (color & 0xFF) * 0.11;
	}
}
