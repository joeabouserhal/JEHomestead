package com.jehomestead.client.screen;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The housing with the fruit in its jar. The bottle stands below the spout. */
public class BlenderScreen extends StationScreen<BlenderMenu> {
	private static final Identifier PROGRESS = JEHomestead.id("container/blender/blend_progress");
	private static final Identifier BUTTON_ON = JEHomestead.id("container/blender/button_on");
	private static final int BUTTON_X = 20;
	private static final int BUTTON_Y = 63;
	private static final int BUTTON_WIDTH = 8;
	private static final int BUTTON_HEIGHT = 6;
	/** The arrow. JEI shows all recipes when it is clicked. */
	public static final int ARROW_X = 98;
	public static final int ARROW_Y = 42;
	public static final int ARROW_WIDTH = 23;
	public static final int ARROW_HEIGHT = 15;

	public BlenderScreen(BlenderMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "blender", BlenderMenu.INVENTORY_TOP);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int filled = Mth.ceil(menu.getProgress() * ARROW_WIDTH);

		if (filled > 0) {
			graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, leftPos + ARROW_X, topPos + ARROW_Y, filled, ARROW_HEIGHT);
			graphics.blitSprite(GuiPipeline.TEXTURED, BUTTON_ON, leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT);
		}
	}
}
