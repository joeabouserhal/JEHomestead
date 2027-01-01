package com.jehomestead.client.screen;

import com.jehomestead.block.GlassCutterMenu;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.client.render.WindowModel;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The table with a sheet of glass, a button for each design, and a frame with a picture of the window that it makes. */
public class GlassCutterScreen extends StationScreen<GlassCutterMenu> {
	private static final int BUTTONS_X = 60;
	private static final int BUTTONS_Y = 24;
	private static final int COLUMNS = 3;
	private static final int PICTURE_X = 128;
	private static final int PICTURE_Y = 14;
	private static final int BLOCK = 16;
	private static final int SIZE = BLOCK * 2;
	private static final int FRAME_LIGHT = 0xFF383840;
	private static final int FRAME_DARK = 0xFF2D2D33;

	/** The glass that the buttons show. */
	private Item pane = Items.GLASS_PANE;

	public GlassCutterScreen(GlassCutterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "glass_cutter", GlassCutterMenu.INVENTORY_TOP);
		titleColor = LIGHT_TEXT;
	}

	@Override
	protected void init() {
		super.init();

		for (WindowDesign design : WindowDesign.values()) {
			int index = design.ordinal();
			ItemStack window = new ItemStack(Windows.cut(new ItemStack(pane), design).orElseThrow().block());
			addRenderableWidget(RecipeButton.create(window, leftPos + BUTTONS_X, topPos + BUTTONS_Y, index, COLUMNS,
					() -> choose(index), () -> menu.getDesign().orElse(null) == design));
		}
	}

	private void choose(int design) {
		if (menu.clickMenuButton(minecraft.player, design)) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, design);
		}
	}

	/** The buttons take the color of the pane. The last one stays when the slot is empty. */
	@Override
	protected void containerTick() {
		super.containerTick();

		if (!menu.getPane().isEmpty() && !menu.getPane().is(pane)) {
			pane = menu.getPane().getItem();
			rebuildWidgets();
		}
	}

	@Override
	protected void extractMaterial(GuiGraphicsExtractor graphics) {
		tile(graphics, "spruce_planks", 0);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		RecipeButton.outline(graphics, leftPos + BUTTONS_X, topPos + BUTTONS_Y, WindowDesign.values().length, COLUMNS);
		menu.getDesign().flatMap(design -> Windows.cut(menu.getPane(), design)).ifPresent(window -> picture(graphics, window));
	}

	/** A window of two by two blocks, the way it looks in the world. */
	private void picture(GuiGraphicsExtractor graphics, Windows.Window window) {
		int left = leftPos + PICTURE_X;
		int top = topPos + PICTURE_Y;

		for (int block = 0; block < 4; block++) {
			Identifier pattern = WindowModel.Unbaked.pattern(window.design(), block < 2, window.glass(), false).sprite();
			graphics.blitSprite(GuiPipeline.TEXTURED, graphics.getSprite(new SpriteId(TextureAtlas.LOCATION_BLOCKS, pattern)),
					left + block % 2 * BLOCK, top + block / 2 * BLOCK, BLOCK, BLOCK);
		}

		frame(graphics, left, top, SIZE, FRAME_LIGHT);
		frame(graphics, left + 1, top + 1, SIZE - 2, FRAME_DARK);
	}

	private static void frame(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
		graphics.fill(x, y, x + size, y + 1, color);
		graphics.fill(x, y + size - 1, x + size, y + size, color);
		graphics.fill(x, y + 1, x + 1, y + size - 1, color);
		graphics.fill(x + size - 1, y + 1, x + size, y + size - 1, color);
	}
}
