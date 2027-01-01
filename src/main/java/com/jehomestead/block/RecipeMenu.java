package com.jehomestead.block;

import java.util.List;
import java.util.stream.IntStream;

import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** A menu where the player chooses a recipe and pays for it from the inventory. */
public abstract class RecipeMenu extends AbstractContainerMenu {
	/** Buttons below this number are recipes. */
	static final int FIRST_ACTION = 1000;
	/** Of food that doesn't stack, like soup and cake, more than one is made too. */
	private static final int FEWEST_AT_ONCE = 8;

	protected final Player player;
	private final List<RecipeHolder<BatchRecipe>> recipes;
	private final DataSlot chosen = DataSlot.standalone();

	protected RecipeMenu(MenuType<?> type, int containerId, Inventory inventory, BatchRecipe.Kind kind) {
		super(type, containerId);
		player = inventory.player;
		recipes = BatchRecipe.all(player.level(), kind);
		addDataSlot(chosen);
		// Starts with something that the player has the ingredients for.
		chosen.set(IntStream.range(0, recipes.size()).filter(this::canPay).findFirst().orElse(0));
	}

	public List<RecipeHolder<BatchRecipe>> getRecipes() {
		return recipes;
	}

	/** The number of the chosen recipe. */
	public int getChosen() {
		return Math.clamp(chosen.get(), 0, Math.max(0, recipes.size() - 1));
	}

	protected boolean choose(int recipe) {
		if (recipe < 0 || recipe >= Math.min(FIRST_ACTION, recipes.size())) {
			return false;
		}

		chosen.set(recipe);
		return true;
	}

	public boolean canPay(int recipe) {
		return player.hasInfiniteMaterials() || Payment.canPay(player.getInventory(), recipes.get(recipe).value());
	}

	/** How many times the chosen recipe makes a full stack. */
	protected int stackOfChosen() {
		ItemStack result = recipes.get(getChosen()).value().result().create();
		return Math.max(FEWEST_AT_ONCE, result.getMaxStackSize() / result.getCount());
	}
}
