package com.jeconfections.client.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** What is on one page. Positions are measured from the top left of the page's text. */
record GuidebookPage(List<Line> lines, List<Icon> icons, List<Arrow> arrows) {
	static final int WIDTH = 118;
	static final int HEIGHT = 126;
	static final int LINE = 9;
	static final int SLOT = 18;

	/** @param target the page that a click turns to, or null */
	record Line(FormattedCharSequence text, int x, int y, int color, IntSupplier target) {
	}

	/** Shows its items in turn. A click turns to the page about the item. */
	record Icon(List<ItemStack> items, int x, int y, boolean slot) {
	}

	record Arrow(int x, int y) {
	}

	GuidebookPage() {
		this(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
	}

	void text(Component text, int x, int y, int color) {
		lines.add(new Line(text.getVisualOrderText(), x, y, color, null));
	}

	void link(Component text, int x, int y, int color, IntSupplier target) {
		lines.add(new Line(text.getVisualOrderText(), x, y, color, target));
	}

	void icon(ItemStack item, int x, int y) {
		icons.add(new Icon(List.of(item), x, y, false));
	}

	/** An item with a frame around it, or only the frame when there are no items. */
	void slot(List<ItemStack> items, int x, int y) {
		icons.add(new Icon(items, x, y, true));
	}

	void arrow(int x, int y) {
		arrows.add(new Arrow(x, y));
	}
}
