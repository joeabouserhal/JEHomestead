package com.jehomestead.client.screen;

import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import com.jehomestead.block.RecipeMenu;
import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.IconRadioButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/** A screen with recipes on tabs. What the player has the ingredients for comes first, and the rest is faded. Tabs with more than fit can be scrolled. */
abstract class RecipeScreen<T extends RecipeMenu> extends StationScreen<T> {
	/** Over recipes without enough ingredients, in the color of the board. */
	private static final int FADED = 0xA0B8935A;
	private static final int ROWS = 2;
	/** At the right edge of the board. */
	private static final int SCROLL_BAR_WIDTH = 4;
	private static final int SCROLL_BAR = 0xFF2E2112;
	private static final int SCROLL_HANDLE = 0xFFE8CF9C;
	private static final int SCROLL_HANDLE_SHADE = 0xFFB08A50;

	/** What its texts start with. */
	protected final String key;
	private final int listX;
	private final int listY;
	private final int columns;
	private BatchRecipe.@Nullable Tab openTab;
	/** The numbers of the recipes on the open tab. They keep their places while it is open. */
	private List<Integer> list = List.of();
	/** The row at the top. */
	private int firstRow;
	private boolean scrolling;
	private List<IconRadioButton> buttons = List.of();

	protected RecipeScreen(T menu, Inventory inventory, Component title, BatchRecipe.Kind kind, int inventoryTop, int listX, int listY, int columns) {
		super(menu, inventory, title, kind.block, inventoryTop);
		key = "jehomestead." + kind.block + ".";
		this.listX = listX;
		this.listY = listY;
		this.columns = columns;
	}

	@Override
	protected void init() {
		super.init();
		openTab();
		int index = 0;

		for (BatchRecipe.Tab tab : BatchRecipe.Tab.values()) {
			List<Integer> recipes = recipes(tab);

			if (!recipes.isEmpty()) {
				addTab(index++, Component.translatable(key + tab.getSerializedName()), icon(tab, recipe(recipes.getFirst())),
						() -> choose(openTab == tab ? menu.getChosen() : sorted(recipes).getFirst()), () -> openTab == tab);
			}
		}

		List<Integer> shown = shown();
		buttons = IntStream.range(0, shown.size()).mapToObj(i -> {
			int recipe = shown.get(i);
			return addRenderableWidget(RecipeButton.create(recipe(recipe).result().create(), leftPos + listX, topPos + listY, i, columns,
					() -> choose(recipe), () -> menu.getChosen() == recipe));
		}).toList();
	}

	/** The recipes on the rows that can be seen. */
	private List<Integer> shown() {
		return list.stream().skip((long) firstRow * columns).limit(ROWS * columns).toList();
	}

	/** How many rows can't be seen. */
	private int hiddenRows() {
		return Math.max(0, Math.ceilDiv(list.size(), columns) - ROWS);
	}

	private boolean scrollTo(int row) {
		int first = Math.clamp(row, 0, hiddenRows());

		if (first == firstRow) {
			return false;
		}

		firstRow = first;
		rebuildWidgets();
		return true;
	}

	private int scrollBarLeft() {
		return leftPos + listX + columns * RecipeButton.WIDTH;
	}

	private int handleHeight() {
		return ROWS * RecipeButton.HEIGHT * ROWS / (ROWS + hiddenRows());
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (super.mouseScrolled(x, y, scrollX, scrollY)) {
			return true;
		}

		return scrollY != 0 && hiddenRows() > 0 && scrollTo(firstRow - (int) Math.signum(scrollY));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse() && hiddenRows() > 0 && isHovering(listX + columns * RecipeButton.WIDTH, listY, SCROLL_BAR_WIDTH, ROWS * RecipeButton.HEIGHT, event.x(), event.y())) {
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
		int handle = handleHeight();
		scrollTo((int) Math.round((y - topPos - listY - handle / 2.0) / (ROWS * RecipeButton.HEIGHT - handle) * hiddenRows()));
	}

	/** The arrow keys go on to the rows above and below. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		int place = getFocused() instanceof IconRadioButton button ? buttons.indexOf(button) : -1;
		int rows = event.isUp() && place < columns ? -1 : event.isDown() && place / columns == ROWS - 1 ? 1 : 0;

		if (place >= 0 && rows != 0 && scrollTo(firstRow + rows)) {
			setFocused(buttons.get(Math.min(place, buttons.size() - 1)));
			return true;
		}

		return super.keyPressed(event);
	}

	/** What a tab shows: its simplest recipe. */
	protected ItemStack icon(BatchRecipe.Tab tab, BatchRecipe first) {
		return first.result().create().copyWithCount(1);
	}

	/** @param open chooses the first recipe on it */
	protected abstract void addTab(int index, Component name, ItemStack icon, Runnable open, BooleanSupplier isOpen);

	private List<Integer> recipes(BatchRecipe.Tab tab) {
		return IntStream.range(0, menu.getRecipes().size()).filter(index -> recipe(index).tab() == tab).boxed().toList();
	}

	private List<Integer> sorted(List<Integer> recipes) {
		return recipes.stream().sorted(Comparator.comparing(recipe -> !menu.canPay(recipe))).toList();
	}

	/** @return whether the chosen recipe is on another tab than before */
	private boolean openTab() {
		if (menu.getRecipes().isEmpty() || recipe(menu.getChosen()).tab() == openTab) {
			return false;
		}

		openTab = recipe(menu.getChosen()).tab();
		list = sorted(recipes(openTab));
		firstRow = Math.clamp(list.indexOf(menu.getChosen()) / columns - ROWS + 1, 0, hiddenRows());
		return true;
	}

	protected BatchRecipe recipe(int index) {
		return menu.getRecipes().get(index).value();
	}

	private void choose(int recipe) {
		if (menu.clickMenuButton(minecraft.player, recipe)) {
			press(recipe);
		}
	}

	protected void press(int button) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	@Override
	protected void containerTick() {
		super.containerTick();

		if (openTab()) {
			rebuildWidgets();
		}
	}

	@Override
	protected void extractSlots(GuiGraphicsExtractor graphics) {
		super.extractSlots(graphics);
		graphics.nextStratum();

		List<Integer> shown = shown();

		for (int i = 0; i < shown.size(); i++) {
			if (!menu.canPay(shown.get(i))) {
				int left = leftPos + listX + i % columns * RecipeButton.WIDTH;
				int top = topPos + listY + i / columns * RecipeButton.HEIGHT;
				graphics.fill(left + 1, top + 1, left + RecipeButton.WIDTH - 1, top + RecipeButton.HEIGHT - 1, FADED);
			}
		}

		if (hiddenRows() > 0) {
			int left = scrollBarLeft();
			int top = topPos + listY;
			int height = ROWS * RecipeButton.HEIGHT;
			int handle = handleHeight();
			int handleTop = top + (height - handle) * firstRow / hiddenRows();
			graphics.fill(left, top, left + SCROLL_BAR_WIDTH, top + height, SCROLL_BAR);
			graphics.fill(left + 1, handleTop + 1, left + SCROLL_BAR_WIDTH - 1, handleTop + handle - 1, SCROLL_HANDLE);
			graphics.fill(left + 1, handleTop + handle - 2, left + SCROLL_BAR_WIDTH - 1, handleTop + handle - 1, SCROLL_HANDLE_SHADE);
		}
	}
}
