package com.jehomestead.client.screen;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.GlassCutterMenu;
import com.jehomestead.block.Trim;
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

/** The table with a sheet of glass, a button for each design and for each trim, and a picture of the window that they make. */
public class GlassCutterScreen extends StationScreen<GlassCutterMenu> {
	private static final int BUTTONS_X = 60;
	private static final int BUTTONS_Y = 17;
	private static final int COLUMNS = 3;
	private static final int TRIMS_X = 44;
	private static final int TRIMS_Y = 59;
	private static final int PICTURE_X = 128;
	private static final int PICTURE_Y = 14;
	private static final int BLOCK = 16;
	private static final int SIZE = BLOCK * 2;
	private static final int RESULT_X = 132;
	private static final int RESULT_Y = 53;
	private static final int RESULT_SIZE = 24;

	static final String NEEDS_KEY = "jehomestead.glass_cutter.needs";

	/** The glass that the buttons show. */
	private Item glass = Items.GLASS_PANE;

	public GlassCutterScreen(GlassCutterMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "glass_cutter", GlassCutterMenu.INVENTORY_TOP);
		titleColor = LIGHT_TEXT;
	}

	@Override
	protected void init() {
		super.init();

		for (WindowDesign design : WindowDesign.values()) {
			int index = design.ordinal();
			ItemStack window = Windows.cut(new ItemStack(glass), design, Trim.BLACK);
			// Glass that already has this design.
			ItemStack shown = window.isEmpty() ? new ItemStack(glass) : window;
			addRenderableWidget(RecipeButton.create(shown, leftPos + BUTTONS_X, topPos + BUTTONS_Y, index, COLUMNS,
					() -> choose(index), () -> menu.getDesign().orElse(null) == design));
		}

		for (Trim trim : Trim.values()) {
			int index = trim.ordinal();
			addRenderableWidget(new TrimButton(leftPos + TRIMS_X + index * RecipeButton.WIDTH, topPos + TRIMS_Y, trim,
					() -> choose(GlassCutterMenu.TRIM_BUTTONS + index), () -> menu.getTrim() == trim));
		}
	}

	private void choose(int button) {
		if (menu.clickMenuButton(minecraft.player, button)) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		}
	}

	/** The buttons take the color and the shape of the glass. The last one stays when the slot is empty. */
	@Override
	protected void containerTick() {
		super.containerTick();

		if (!menu.getGlass().isEmpty() && !menu.getGlass().is(glass)) {
			glass = menu.getGlass().getItem();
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
		RecipeButton.outline(graphics, leftPos + TRIMS_X, topPos + TRIMS_Y, Trim.values().length, Trim.values().length);
		ItemStack cut = menu.getCut();
		Windows.ALL.stream().filter(window -> cut.is(window.block().asItem())).findFirst().ifPresent(window -> picture(graphics, window));

		if (!cut.isEmpty() && menu.isNuggetMissing()) {
			warn(graphics, RESULT_X, RESULT_Y, RESULT_SIZE, RESULT_SIZE, Component.translatable(NEEDS_KEY, menu.getTrim().nugget().getDefaultInstance().getHoverName()));
		}
	}

	/** A window of two by two blocks, the way it looks in the world. */
	private void picture(GuiGraphicsExtractor graphics, Windows.Window window) {
		int left = leftPos + PICTURE_X;
		int top = topPos + PICTURE_Y;

		for (int block = 0; block < 4; block++) {
			Identifier pattern = WindowModel.Unbaked.pattern(window.design(), block < 2, window.glass(), menu.getTrim()).sprite();
			graphics.blitSprite(GuiPipeline.TEXTURED, graphics.getSprite(new SpriteId(TextureAtlas.LOCATION_BLOCKS, pattern)),
					left + block % 2 * BLOCK, top + block / 2 * BLOCK, BLOCK, BLOCK);
		}

		Identifier frame = JEHomestead.id("textures/block/window_item_frame_" + menu.getTrim().id() + ".png");
		graphics.blit(GuiPipeline.TEXTURED, frame, left, top, 0, 0, SIZE, SIZE, BLOCK, BLOCK, BLOCK, BLOCK);
	}
}
