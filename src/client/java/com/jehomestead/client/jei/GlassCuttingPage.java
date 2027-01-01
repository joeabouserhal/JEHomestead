package com.jehomestead.client.jei;

import java.util.Arrays;
import java.util.List;

import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One design with one trim, with all kinds of glass in turn. */
class GlassCuttingPage extends AbstractRecipeCategory<GlassCuttingPage.Cut> {
	record Cut(WindowDesign design, Trim trim) {
		static List<Cut> all() {
			return Arrays.stream(WindowDesign.values()).flatMap(design -> Arrays.stream(Trim.values()).map(trim -> new Cut(design, trim))).toList();
		}
	}

	static final String TITLE = "jehomestead.jei.glass_cutting";

	GlassCuttingPage(IGuiHelper helper) {
		super(JeiPages.GLASS_CUTTING, Component.translatable(TITLE), helper.createDrawableItemLike(ModBlocks.GLASS_CUTTER_ITEM), 102, 26);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Cut cut, IFocusGroup focuses) {
		List<Windows.Window> windows = Windows.of(cut.design());
		builder.createFocusLink(
				builder.addInputSlot(1, 5).setStandardSlotBackground().addItemStacks(windows.stream().map(window -> new ItemStack(window.plain())).toList()),
				builder.addOutputSlot(81, 5).setOutputSlotBackground().addItemStacks(windows.stream().map(window -> window.with(cut.trim())).toList()));

		if (cut.trim().nugget() != null) {
			builder.addInputSlot(21, 5).setStandardSlotBackground().addItemStack(new ItemStack(cut.trim().nugget()));
		}
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, Cut cut, IFocusGroup focuses) {
		builder.addRecipeArrow().setPosition(46, 5);
	}
}
