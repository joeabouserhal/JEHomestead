package com.jeconfections.recipe;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** The fruit in a blender, one stack for each of its slots. */
public record BlendingInput(List<ItemStack> fruit) implements RecipeInput {
	@Override
	public ItemStack getItem(int index) {
		return fruit.get(index);
	}

	@Override
	public int size() {
		return fruit.size();
	}
}
