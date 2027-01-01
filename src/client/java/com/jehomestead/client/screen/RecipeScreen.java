package com.jehomestead.client.screen;

import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import com.jehomestead.block.RecipeMenu;
import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/** A screen with recipes on tabs. What the player has the ingredients for comes first, and the rest is faded. */
abstract class RecipeScreen<T extends RecipeMenu> extends StationScreen<T> {
	/** Over recipes without enough ingredients, in the color of the board. */
	private static final int FADED = 0xA0B8935A;
	private static final int ROWS = 2;

	/** What its texts start with. */
	protected final String key;
	private final int listX;
	private final int listY;
	private final int columns;
	private BatchRecipe.@Nullable Tab openTab;
	/** The numbers of the recipes on the open tab. They keep their places while it is open. */
	private List<Integer> list = List.of();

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

		for (int i = 0; i < list.size(); i++) {
			int recipe = list.get(i);
			addRenderableWidget(RecipeButton.create(recipe(recipe).result().create(), leftPos + listX, topPos + listY, i, columns,
					() -> choose(recipe), () -> menu.getChosen() == recipe));
		}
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
		list = sorted(recipes(openTab)).stream().limit(ROWS * columns).toList();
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

		for (int i = 0; i < list.size(); i++) {
			if (!menu.canPay(list.get(i))) {
				int left = leftPos + listX + i % columns * RecipeButton.WIDTH;
				int top = topPos + listY + i / columns * RecipeButton.HEIGHT;
				graphics.fill(left + 1, top + 1, left + RecipeButton.WIDTH - 1, top + RecipeButton.HEIGHT - 1, FADED);
			}
		}
	}
}
