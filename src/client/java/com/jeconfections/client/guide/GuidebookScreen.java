package com.jeconfections.client.guide;

import com.jeconfections.item.ModItems;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.platform.InputConstants;

/** Looks and works like vanilla's books, but its words and items can be clicked. */
public class GuidebookScreen extends Screen {
	private static final Component CONTENTS = Component.translatable("jeconfections.guidebook.contents");
	/** Where vanilla's books have their paper, text and buttons. */
	private static final int BOOK_SIZE = 192;
	private static final int TEXT_X = 34;
	private static final int TEXT_Y = 29;
	private static final int HEADER_Y = 16;
	private static final int BUTTON_Y = 157;

	private static final int SLOT_FRAME = 0xFFC9B58C;
	private static final int SLOT_INSIDE = 0xFFEFE2C0;
	private static final int ARROW = 0xFF9A8258;
	private static final int HOVERED_ICON = 0x40A07A3C;
	private static final int MILLIS_PER_ITEM = 1000;

	/** The book opens where it was closed. */
	private static int lastPage;

	private final Guidebook book;
	private PageButton forward;
	private PageButton back;

	public GuidebookScreen(Guidebook book) {
		super(new ItemStack(ModItems.GUIDEBOOK).getHoverName());
		this.book = book;
		lastPage = Math.clamp(lastPage, 0, book.pages().size() - 1);
	}

	public Guidebook book() {
		return book;
	}

	public int page() {
		return lastPage;
	}

	@Override
	protected void init() {
		forward = addRenderableWidget(new PageButton(left() + 116, top() + BUTTON_Y, true, button -> showPage(lastPage + 1), true));
		back = addRenderableWidget(new PageButton(left() + 43, top() + BUTTON_Y, false, button -> showPage(lastPage - 1), true));
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).pos((width - 200) / 2, top() + BOOK_SIZE + 2).width(200).build());
		showPage(lastPage);
	}

	public void showPage(int page) {
		lastPage = Math.clamp(page, 0, book.pages().size() - 1);
		forward.setVisible(lastPage < book.pages().size() - 1);
		back.setVisible(lastPage > 0);
	}

	/** Turns to a page from a click on it. Does nothing for the page that is open or one that doesn't exist. */
	private boolean turnTo(int page) {
		if (page < 0 || page == lastPage) {
			return false;
		}

		showPage(page);
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN));
		return true;
	}

	private int left() {
		return (width - BOOK_SIZE) / 2;
	}

	private int top() {
		return 2;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, BookViewScreen.BOOK_LOCATION, left(), top(), 0, 0, BOOK_SIZE, BOOK_SIZE, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		GuidebookPage page = book.pages().get(lastPage);
		int x = left() + TEXT_X;
		int y = top() + TEXT_Y;
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();

		if (lastPage > 0) {
			graphics.text(font, CONTENTS, x, top() + HEADER_Y, onContents(mouseX, mouseY) ? Guidebook.BLACK : Guidebook.LINK, false);
		}

		String number = (lastPage + 1) + "/" + book.pages().size();
		graphics.text(font, number, x + GuidebookPage.WIDTH - font.width(number), top() + HEADER_Y, Guidebook.GRAY, false);

		for (GuidebookPage.Line line : page.lines()) {
			boolean hovered = line.target() != null && isOn(line, mouseX - x, mouseY - y);
			graphics.text(font, line.text(), x + line.x(), y + line.y(), hovered ? Guidebook.BLACK : line.color(), false);
		}

		for (GuidebookPage.Arrow arrow : page.arrows()) {
			arrow(graphics, x + arrow.x(), y + arrow.y());
		}

		for (GuidebookPage.Icon icon : page.icons()) {
			icon(graphics, icon, x + icon.x(), y + icon.y(), isOn(icon, mouseX - x, mouseY - y));
		}
	}

	private void icon(GuiGraphicsExtractor graphics, GuidebookPage.Icon icon, int x, int y, boolean hovered) {
		int inset = icon.slot() ? 1 : 0;

		if (icon.slot()) {
			graphics.fill(x, y, x + 18, y + 18, SLOT_FRAME);
			graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_INSIDE);
		}

		if (icon.items().isEmpty()) {
			return;
		}

		ItemStack item = shown(icon);

		if (hovered) {
			graphics.fill(x + inset, y + inset, x + inset + 16, y + inset + 16, HOVERED_ICON);
			graphics.setTooltipForNextFrame(font, item, graphics.mouseX(), graphics.mouseY());
		}

		graphics.fakeItem(item, x + inset, y + inset);
		graphics.itemDecorations(font, item, x + inset, y + inset);
	}

	private static void arrow(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.fill(x, y + 4, x + 9, y + 6, ARROW);

		for (int i = 0; i < 5; i++) {
			graphics.fill(x + 9 + i, y + i, x + 10 + i, y + 10 - i, ARROW);
		}
	}

	private static ItemStack shown(GuidebookPage.Icon icon) {
		return icon.items().get((int) (Util.getMillis() / MILLIS_PER_ITEM % icon.items().size()));
	}

	private boolean onContents(double mouseX, double mouseY) {
		double x = mouseX - left() - TEXT_X;
		double y = mouseY - top() - HEADER_Y;
		return lastPage > 0 && x >= 0 && x < font.width(CONTENTS) && y >= -1 && y < GuidebookPage.LINE;
	}

	private boolean isOn(GuidebookPage.Line line, double x, double y) {
		return x >= line.x() && x < line.x() + font.width(line.text()) && y >= line.y() - 1 && y < line.y() + GuidebookPage.LINE - 1;
	}

	private static boolean isOn(GuidebookPage.Icon icon, double x, double y) {
		int size = icon.slot() ? 18 : 16;
		return x >= icon.x() && x < icon.x() + size && y >= icon.y() && y < icon.y() + size;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse()) {
			if (onContents(event.x(), event.y())) {
				return turnTo(0);
			}

			GuidebookPage page = book.pages().get(lastPage);
			double x = event.x() - left() - TEXT_X;
			double y = event.y() - top() - TEXT_Y;

			for (GuidebookPage.Line line : page.lines()) {
				if (line.target() != null && isOn(line, x, y)) {
					return turnTo(line.target().getAsInt());
				}
			}

			for (GuidebookPage.Icon icon : page.icons()) {
				if (!icon.items().isEmpty() && isOn(icon, x, y)) {
					return turnTo(book.pageOf(shown(icon).getItem()));
				}
			}
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		return scrollY != 0 && turnTo(Math.clamp(lastPage - (int) Math.signum(scrollY), 0, book.pages().size() - 1));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}

		return switch (event.shortcutKey()) {
			case InputConstants.KEY_PAGEUP -> turnTo(lastPage - 1);
			case InputConstants.KEY_PAGEDOWN -> turnTo(Math.min(lastPage + 1, book.pages().size() - 1));
			default -> false;
		};
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}
}
