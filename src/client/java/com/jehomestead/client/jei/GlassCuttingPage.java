package com.jehomestead.client.jei;

import java.util.List;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One design, with all kinds of glass in turn. */
class GlassCuttingPage extends AbstractRecipeCategory<WindowDesign> {
	static final String TITLE = "jehomestead.jei.glass_cutting";

	GlassCuttingPage(IGuiHelper helper) {
		super(JeiPages.GLASS_CUTTING, Component.translatable(TITLE), helper.createDrawableItemLike(ModBlocks.GLASS_CUTTER_ITEM), 82, 26);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, WindowDesign design, IFocusGroup focuses) {
		List<Windows.Window> windows = Windows.of(design);
		builder.createFocusLink(
				builder.addInputSlot(1, 5).setStandardSlotBackground().addItemStacks(windows.stream().map(window -> new ItemStack(window.pane())).toList()),
				builder.addOutputSlot(61, 5).setOutputSlotBackground().addItemStacks(windows.stream().map(window -> new ItemStack(window.block())).toList()));
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, WindowDesign design, IFocusGroup focuses) {
		builder.addRecipeArrow().setPosition(26, 5);
	}
}
