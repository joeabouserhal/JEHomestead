package com.jehomestead.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.StorageLayout;
import com.jehomestead.block.StorageMenu;
import com.jehomestead.block.StorageTier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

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
	/** In the pictures of upgraded storage: a slot, the scroll bar's handle, and the lock or the handle of a drawer or door. */
	private static final int EXTRAS = 128;
	private static final int SLOT = 18;
	private static final int HANDLE = 20;
	private static final int HANDLE_WIDTH = 10;
	private static final int HANDLE_HEIGHT = 15;
	private static final int METAL = 40;
	/** The scroll bar stands to the right of the storage. */
	private static final int SCROLL_BAR_WIDTH = 14;
	private static final int SCROLL_BAR_TOP = 13;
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
	private final Identifier tierTexture;
	private final int columns;
	private final int rows;
	private final List<SlotWidget> slots = new ArrayList<>();
	/** How many rows fit in the window, and which one is at the top. Always whole drawers, shelves or baskets. */
	private int visibleRows;
	private int firstRow;
	private boolean scrolling;

	public StorageScreen(StorageMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, menu.getLayout().width(menu.getColumns()), menu.getLayout().height(menu.getRows()));
		layout = menu.getLayout();
		counter = Counters.ALL.stream().filter(entry -> Stream.concat(entry.blocks(), Stream.of(entry.wallCabinet())).anyMatch(menu.getState()::is)).findFirst().orElse(null);
		// Cabinets on a wall have no top. They are framed with the same wood.
		Countertop countertop = menu.getState().getValueOrElse(Countertop.PROPERTY, Countertop.WOOD);
		top = counter != null ? countertop.block(counter) : layout == StorageLayout.CHEST ? Blocks.OAK_PLANKS : null;
		tierTexture = JEHomestead.id("textures/gui/container/" + menu.getTier().getSerializedName() + "_" + pictureName(layout) + ".png");
		columns = menu.getColumns();
		rows = menu.getRows();
		topBorder = countertop.hasBorder() ? 1 : 0;
		boolean stone = counter != null && top != counter.strippedLog();
		titleColor = top != null && brightness(top) < (stone ? 160 : 110) ? LIGHT_TEXT : DARK_TEXT;
		titleShadow = stone && titleColor == LIGHT_TEXT;
		titleLabelX = layout == StorageLayout.CHEST ? 8 : layout.firstColumn();
		titleLabelY = layout == StorageLayout.LARGE_FREEZER ? 3 : 4;
		inventoryLabelX = layout.inventoryLeft(columns) + 8;
	}

	private static String pictureName(StorageLayout layout) {
		return switch (layout) {
			case CHEST -> "chest";
			case DRAWERS, DEEP_DRAWERS -> "drawers";
			case DOORS, HIGH_SHELVES -> "shelves";
			case FRIDGE -> "fridge";
			case FREEZER, LARGE_FREEZER -> "freezer";
		};
	}

	/** Called whenever the window changes its size. */
	@Override
	protected void updateSlotWidgets() {
		visibleRows = rows;

		while (visibleRows > layout.groupSize() && layout.height(visibleRows) > height) {
			visibleRows -= layout.groupSize();
		}

		topPos = (height - layout.height(visibleRows)) / 2;
		inventoryLabelY = layout.inventoryTop(visibleRows) + 6;
		slots.clear();
		// The menu puts the inventory below all rows.
		int hidden = layout.inventoryTop(rows) - layout.inventoryTop(visibleRows);

		for (Slot slot : menu.slots) {
			SlotWidget widget = new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, SlotWidget.defaultTooltip(minecraft));

			if (slot.index >= menu.getSlotCount()) {
				widget.setY(widget.getY() - hidden);
			}

			slots.add(widget);
		}

		showFrom(firstRow);
	}

	/** Moves the slots of the rows that can be seen now, and leaves the others out. */
	private void showFrom(int row) {
		firstRow = Math.clamp(row, 0, rows - visibleRows) / layout.groupSize() * layout.groupSize();
		List<SlotWidget> shown = new ArrayList<>();

		for (SlotWidget widget : slots) {
			int index = widget.slot().index;
			int place = index / columns - firstRow;

			if (index >= menu.getSlotCount()) {
				shown.add(widget);
			} else if (place >= 0 && place < visibleRows) {
				widget.setY(topPos + layout.rowTop(place) - 1);
				shown.add(widget);
			}
		}

		setSlotWidgets(shown);
	}

	private boolean canScroll() {
		return visibleRows < rows;
	}

	private int scrollBarBottom() {
		return layout.inventoryTop(visibleRows) - 2;
	}

	private int scrollBarLeft() {
		return leftPos + imageWidth + 1;
	}

	private boolean isOnScrollBar(double x, double y) {
		return canScroll() && x >= scrollBarLeft() && x < scrollBarLeft() + SCROLL_BAR_WIDTH && y >= topPos + SCROLL_BAR_TOP && y < topPos + scrollBarBottom();
	}

	/** What is on the screen besides the storage and the inventory. JEI leaves this free. */
	public List<Rect2i> extraAreas() {
		return canScroll() ? List.of(new Rect2i(scrollBarLeft(), topPos + SCROLL_BAR_TOP, SCROLL_BAR_WIDTH, scrollBarBottom() - SCROLL_BAR_TOP)) : List.of();
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (super.mouseScrolled(x, y, scrollX, scrollY)) {
			return true;
		}

		if (!canScroll() || scrollY == 0) {
			return false;
		}

		showFrom(firstRow - (int) Math.signum(scrollY) * layout.groupSize());
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse() && isOnScrollBar(event.x(), event.y())) {
			scrolling = true;
			dragTo(event.y());
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (scrolling) {
			dragTo(event.y());
			return true;
		}

		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (scrolling) {
			scrolling = false;
			return true;
		}

		return super.mouseReleased(event);
	}

	private void dragTo(double y) {
		double place = (y - topPos - SCROLL_BAR_TOP - 2 - HANDLE_HEIGHT / 2.0) / handleWay();
		showFrom((int) Math.round(Math.clamp(place, 0, 1) * (rows - visibleRows) / layout.groupSize()) * layout.groupSize());
	}

	/** How far the handle can move. */
	private int handleWay() {
		return scrollBarBottom() - SCROLL_BAR_TOP - HANDLE_HEIGHT - 4;
	}

	/** Items are only thrown away next to what is really drawn. */
	@Override
	protected boolean hasClickedOutside(double x, double y) {
		return !isOnScrollBar(x, y) && (x < leftPos || y < topPos || x >= leftPos + imageWidth || y >= topPos + layout.height(visibleRows));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		// The gap above the inventory is left open.
		int bottom = layout.inventoryTop(visibleRows) - 2;

		switch (layout) {
			case DRAWERS, DEEP_DRAWERS -> {
				block(graphics, top, topBorder, 0, 0, imageWidth, COUNTERTOP);
				block(graphics, counter.planks(), 0, 0, COUNTERTOP, imageWidth, bottom);
			}
			case DOORS, HIGH_SHELVES -> {
				block(graphics, top, topBorder, 20, 0, imageWidth - 20, COUNTERTOP);
				block(graphics, counter.planks(), 0, 0, COUNTERTOP, imageWidth, bottom);
			}
			case CHEST -> block(graphics, top, 0, 0, 0, imageWidth, bottom);
			default -> {
			}
		}

		if (menu.getTier() != StorageTier.NONE) {
			upgraded(graphics, bottom);
		} else {
			overlay(graphics, switch (layout) {
				case DRAWERS -> DRAWERS;
				case DOORS -> DOORS;
				case FREEZER -> FREEZER;
				case LARGE_FREEZER -> LARGE_FREEZER;
				default -> FRIDGE;
			}, bottom);
		}

		int x = leftPos + layout.inventoryLeft(columns);
		int y = topPos + layout.inventoryTop(visibleRows);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y, 0, 0, StorageLayout.INVENTORY_WIDTH, CHEST_EDGE, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, x, y + CHEST_EDGE, 0, CHEST_INVENTORY,
				StorageLayout.INVENTORY_WIDTH, StorageLayout.INVENTORY_HEIGHT - CHEST_EDGE, 256, 256);
	}

	/** Puts the picture of upgraded storage together: its upper edge, a drawer, shelf or basket for each group of rows, and its lower edge. */
	private void upgraded(GuiGraphicsExtractor graphics, int bottom) {
		int header = layout == StorageLayout.LARGE_FREEZER ? 15 : layout.rowTop(0) - 1;
		int group = layout.groupHeight();
		int footer = header + visibleRows / layout.groupSize() * group;
		strip(graphics, 0, 0, header);

		for (int y = header; y < footer; y += group) {
			strip(graphics, y, header, group);
		}

		strip(graphics, footer, header + group, bottom - footer);

		// There may be fewer slots at the end.
		for (int index = firstRow * columns; index < Math.min(menu.getSlotCount(), (firstRow + visibleRows) * columns); index++) {
			part(graphics, layout.firstColumn() - 1 + index % columns * SLOT, layout.rowTop(index / columns - firstRow) - 1, 0, EXTRAS, SLOT, SLOT);
		}

		switch (layout) {
			case CHEST -> part(graphics, imageWidth / 2 - 5, footer, METAL, EXTRAS, 10, 8);
			case DEEP_DRAWERS -> {
				for (int y = header; y < footer; y += group) {
					part(graphics, imageWidth / 2 - 13, y + 39, METAL, EXTRAS, 26, 5);
				}
			}
			case HIGH_SHELVES -> {
				int middle = (COUNTERTOP + bottom - 16) / 2;
				part(graphics, 2, middle, METAL, EXTRAS, 5, 16);
				part(graphics, imageWidth - 7, middle, METAL, EXTRAS, 5, 16);
			}
			default -> {
			}
		}

		if (canScroll()) {
			int left = imageWidth + 1;
			int right = left + SCROLL_BAR_WIDTH;
			graphics.fill(leftPos + left, topPos + SCROLL_BAR_TOP, leftPos + right, topPos + scrollBarBottom(), top == null ? 0xFF33383B : 0xFF1E1A16);
			graphics.fill(leftPos + left + 1, topPos + SCROLL_BAR_TOP + 1, leftPos + right - 1, topPos + scrollBarBottom() - 1, top == null ? 0xFFA3ADB1 : 0xFF4A4038);
			part(graphics, left + 2, SCROLL_BAR_TOP + 2 + handleWay() * firstRow / (rows - visibleRows), HANDLE, EXTRAS, HANDLE_WIDTH, HANDLE_HEIGHT);
		}
	}

	/** A part of the picture over the whole width. It has nine columns, and the middle is repeated for more. */
	private void strip(GuiGraphicsExtractor graphics, int y, int v, int height) {
		int half = layout.width(9) / 2;
		int more = imageWidth - 2 * half;
		part(graphics, 0, y, 0, v, half, height);
		part(graphics, half, y, half - more / 2, v, more, height);
		part(graphics, half + more, y, half, v, half, height);
	}

	private void part(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, tierTexture, leftPos + x, topPos + y, u, v, width, height, 256, 256);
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
