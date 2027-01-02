package com.jehomestead.client.picture;

import java.util.function.BooleanSupplier;

import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrames;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** A button with a little frame in the shape of its size. */
final class SizeButton extends Button {
	static final int SIZE = 26;
	private static final int BLOCK = 5;
	private static final int CHOSEN = 0xFFFFD83D;
	private static final int FADED = 0xB0808080;

	private final PictureFrames.Style style;
	private final FrameSize size;
	private final BooleanSupplier chosen;

	SizeButton(int x, int y, PictureFrames.Style style, FrameSize size, boolean room, Runnable choose, BooleanSupplier chosen) {
		super(x, y, SIZE, SIZE, size.title(), pressed -> choose.run(), DEFAULT_NARRATION);
		this.style = style;
		this.size = size;
		this.chosen = chosen;
		active = room;
		setTooltip(Tooltip.create(room ? size.title() : size.title().copy().append("\n").append(Component.translatable("jehomestead.picture_frame.no_room"))));
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		if (chosen.getAsBoolean()) {
			graphics.fill(getX() - 1, getY() - 1, getX() + width + 1, getY() + height + 1, CHOSEN);
		}

		extractDefaultSprite(graphics);
		int frameWidth = size.width() * BLOCK;
		int frameHeight = size.height() * BLOCK;
		int x = getX() + (width - frameWidth) / 2;
		int y = getY() + (height - frameHeight) / 2;
		FrameDrawing.outline(graphics, x, y, frameWidth, frameHeight);
		FrameDrawing.frame(graphics, style, x, y, frameWidth, frameHeight, 1);

		if (!active) {
			graphics.fill(x - 1, y - 1, x + frameWidth + 1, y + frameHeight + 1, FADED);
		}
	}
}
