package com.jehomestead.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.FurnitureWorkbenchMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** A button for each wood, each piece and each top, a picture of the piece, and what it needs. The background is drawn by tools/textures.py. */
public class FurnitureWorkbenchScreen extends AbstractContainerScreen<FurnitureWorkbenchMenu> {
	private static final Identifier BACKGROUND = JEHomestead.id("textures/gui/container/furniture_workbench.png");
	private static final int WIDTH = 176;
	private static final int HEIGHT = 232;
	private static final int BUTTONS_X = 8;
	private static final int WOODS_Y = 17;
	private static final int PIECES_Y = 57;
	private static final int TOPS_Y = 79;
	private static final int COLUMNS = 7;
	private static final int PICTURE_X = 132;
	private static final int PICTURE_Y = 34;
	private static final int PICTURE_SCALE = 2;
	private static final int COSTS_Y = 119;
	private static final int COST_WIDTH = 40;
	private static final int ITEM = 16;
	private static final int ENOUGH = 0xFF404040;
	private static final int MISSING = 0xFFB02020;

	/** What the buttons show. */
	private int shownWood;
	private Countertop shownTop;
	private final List<AbstractWidget> tops = new ArrayList<>();

	public FurnitureWorkbenchScreen(FurnitureWorkbenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		inventoryLabelY = HEIGHT - 94;
	}

	@Override
	protected void init() {
		super.init();
		shownWood = menu.getWood();
		shownTop = menu.getTop();
		tops.clear();

		for (int i = 0; i < Counters.ALL.size(); i++) {
			int wood = i;
			addRenderableWidget(RecipeButton.create(new ItemStack(Counters.ALL.get(i).planks()), leftPos + BUTTONS_X, topPos + WOODS_Y, i, COLUMNS,
					() -> choose(wood), () -> menu.getWood() == wood));
		}

		for (int i = 0; i < Furniture.PIECES.size(); i++) {
			int piece = i;
			addRenderableWidget(RecipeButton.create(Furniture.PIECES.get(i).in(shownWood, shownTop).result().copyWithCount(1), leftPos + BUTTONS_X, topPos + PIECES_Y, i, COLUMNS,
					() -> choose(FurnitureWorkbenchMenu.PIECE_BUTTONS + piece), () -> menu.getPiece() == piece));
		}

		for (Countertop top : Countertop.values()) {
			tops.add(addRenderableWidget(RecipeButton.create(new ItemStack(top.block(Counters.ALL.get(shownWood))), leftPos + BUTTONS_X, topPos + TOPS_Y, top.ordinal(), COLUMNS,
					() -> choose(FurnitureWorkbenchMenu.TOP_BUTTONS + top.ordinal()), () -> menu.getTop() == top)));
		}

		showTops();
	}

	/** Only counters have a top to choose. */
	private void showTops() {
		boolean visible = Furniture.PIECES.get(menu.getPiece()).hasTops();
		tops.forEach(button -> button.setVisible(visible));
	}

	private void choose(int button) {
		if (menu.clickMenuButton(minecraft.player, button)) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();

		if (menu.getWood() != shownWood || menu.getTop() != shownTop) {
			rebuildWidgets();
		}

		showTops();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
		graphics.pose().pushMatrix();
		graphics.pose().translate(leftPos + PICTURE_X, topPos + PICTURE_Y);
		graphics.pose().scale(PICTURE_SCALE);
		graphics.item(menu.getMake().result(), 0, 0);
		graphics.pose().popMatrix();
		List<Furniture.Cost> costs = menu.getMake().costs();

		for (int i = 0; i < costs.size(); i++) {
			Furniture.Cost cost = costs.get(i);
			int owned = minecraft.player.hasInfiniteMaterials() ? cost.count() : Math.min(cost.count(), cost.owned(minecraft.player.getInventory()));
			graphics.item(costItem(cost), leftPos + BUTTONS_X + i * COST_WIDTH, topPos + COSTS_Y);
			graphics.text(font, Component.literal(owned + "/" + cost.count()), leftPos + BUTTONS_X + i * COST_WIDTH + ITEM + 2, topPos + COSTS_Y + 5,
					owned < cost.count() ? MISSING : ENOUGH, false);

			if (isHovering(BUTTONS_X + i * COST_WIDTH, COSTS_Y, ITEM, ITEM, graphics.mouseX(), graphics.mouseY())) {
				graphics.setTooltipForNextFrame(font, costItem(cost), graphics.mouseX(), graphics.mouseY());
			}
		}
	}

	/** When any of several items will do, they take turns. */
	private static ItemStack costItem(Furniture.Cost cost) {
		return new ItemStack(cost.items().get((int) (Util.getMillis() / 1000 % cost.items().size())));
	}
}
