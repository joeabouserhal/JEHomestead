package com.jehomestead.client.screen;

import java.util.List;
import java.util.Map;

import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.FurnitureWorkbenchMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A tab for each group, a button for each wood, each piece and each style, and a plan of the piece with the list of what it needs. */
public class FurnitureWorkbenchScreen extends StationScreen<FurnitureWorkbenchMenu> {
	private static final int BUTTONS_X = 8;
	public static final int WOODS_Y = 13;
	public static final int PIECES_Y = 52;
	public static final int STYLES_Y = 73;
	private static final int WOOD_COLUMNS = 7;
	private static final int COLUMNS = 8;
	private static final int PICTURE_X = 134;
	private static final int PICTURE_Y = 14;
	private static final int PICTURE_SCALE = 2;
	private static final int COSTS_Y = 112;
	private static final int COST_WIDTH = 40;
	private static final int ITEM = 16;
	private static final int ENOUGH = 0xFF404040;
	private static final int MISSING = 0xFFB02020;

	/** What the buttons show. */
	private int shownWood;
	private int shownPiece;
	private int shownStyle;

	public FurnitureWorkbenchScreen(FurnitureWorkbenchMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "furniture_workbench", FurnitureWorkbenchMenu.INVENTORY_TOP);
		titleColor = DARK_TEXT;
		titleLabelY = 3;
	}

	@Override
	protected void init() {
		super.init();
		shownWood = menu.getWood();
		shownPiece = menu.getPiece();
		shownStyle = menu.getStyle();
		Furniture.Piece chosen = Furniture.PIECES.get(shownPiece);
		int tab = 0;

		for (Map.Entry<String, List<Furniture.Piece>> group : Furniture.GROUPS.entrySet()) {
			boolean open = group.getValue().contains(chosen);
			int first = Furniture.PIECES.indexOf(group.getValue().getFirst());
			addRenderableWidget(new TabButton(leftPos, topPos, tab++, Component.translatable("jehomestead.furniture_workbench." + group.getKey()),
					group.getValue().getFirst().in(shownWood, 0).result().copyWithCount(1),
					() -> choose(open ? menu.getPiece() : first, FurnitureWorkbenchMenu.PIECE_BUTTONS), () -> open));

			if (open) {
				for (int i = 0; i < group.getValue().size(); i++) {
					int piece = first + i;
					addRenderableWidget(RecipeButton.create(group.getValue().get(i).in(shownWood, shownStyle).result().copyWithCount(1), leftPos + BUTTONS_X, topPos + PIECES_Y, i, COLUMNS,
							() -> choose(piece, FurnitureWorkbenchMenu.PIECE_BUTTONS), () -> menu.getPiece() == piece));
				}
			}
		}

		for (int i = 0; i < Counters.ALL.size() && chosen.wooden(); i++) {
			int wood = i;
			addRenderableWidget(RecipeButton.create(new ItemStack(Counters.ALL.get(i).planks()), leftPos + BUTTONS_X, topPos + WOODS_Y, i, WOOD_COLUMNS,
					() -> choose(wood, 0), () -> menu.getWood() == wood));
		}

		for (int i = 0; i < chosen.styles() && chosen.styles() > 1; i++) {
			int style = i;
			ItemStack icon = chosen.hasTops() ? new ItemStack(Countertop.values()[i].block(Counters.ALL.get(shownWood))) : chosen.in(shownWood, i).result().copyWithCount(1);
			addRenderableWidget(RecipeButton.create(icon, leftPos + BUTTONS_X, topPos + STYLES_Y, i, COLUMNS,
					() -> choose(style, FurnitureWorkbenchMenu.STYLE_BUTTONS), () -> menu.getStyle() == style));
		}
	}

	private void choose(int index, int firstButton) {
		int button = firstButton + index;

		if (menu.clickMenuButton(minecraft.player, button)) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();

		if (menu.getWood() != shownWood || menu.getPiece() != shownPiece || menu.getStyle() != shownStyle) {
			rebuildWidgets();
		}
	}

	@Override
	protected void extractMaterial(GuiGraphicsExtractor graphics) {
		tile(graphics, "oak_planks", 0);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		Furniture.Piece chosen = Furniture.PIECES.get(shownPiece);
		int pieces = Furniture.GROUPS.values().stream().filter(group -> group.contains(chosen)).findFirst().orElseThrow().size();
		RecipeButton.outline(graphics, leftPos + BUTTONS_X, topPos + WOODS_Y, chosen.wooden() ? Counters.ALL.size() : 0, WOOD_COLUMNS);
		RecipeButton.outline(graphics, leftPos + BUTTONS_X, topPos + PIECES_Y, pieces, COLUMNS);
		RecipeButton.outline(graphics, leftPos + BUTTONS_X, topPos + STYLES_Y, chosen.styles() > 1 ? chosen.styles() : 0, COLUMNS);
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
		List<Item> items = cost.items();
		// A data pack can leave none.
		return items.isEmpty() ? ItemStack.EMPTY : new ItemStack(items.get((int) (Util.getMillis() / 1000 % items.size())));
	}
}
