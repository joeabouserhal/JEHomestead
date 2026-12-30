package com.jeconfections.client.screen;

import com.jeconfections.JEConfections;
import com.jeconfections.block.BlenderMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class BlenderScreen extends AbstractContainerScreen<BlenderMenu> {
	private static final Identifier BACKGROUND = JEConfections.id("textures/gui/container/blender.png");
	private static final Identifier PROGRESS = JEConfections.id("container/blender/blend_progress");
	private static final int ARROW_WIDTH = 24;
	private static final int ARROW_HEIGHT = 16;

	public BlenderScreen(BlenderMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	protected void init() {
		super.init();
		titleLabelX = (imageWidth - font.width(title)) / 2;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
		int filled = Mth.ceil(menu.getProgress() * ARROW_WIDTH);

		if (filled > 0) {
			graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, leftPos + 89, topPos + 37, filled, ARROW_HEIGHT);
		}
	}
}
