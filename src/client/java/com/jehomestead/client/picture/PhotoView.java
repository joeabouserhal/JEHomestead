package com.jehomestead.client.picture;

import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrames;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

/** The frame as it will be. The photo in it can be dragged, and the mouse wheel zooms. The arrow keys, plus and minus do the same. */
final class PhotoView extends AbstractWidget {
	private static final double ZOOM = 1.15;
	private static final double KEY_STEP = 0.05;
	private static final int FOCUSED = 0xFFFFFFFF;

	private final PictureFrames.Style style;
	private final Content content;

	/** What is in the frame right now. */
	interface Content {
		FrameSize size();

		@Nullable PhotoTexture photo();

		boolean canMove();

		/** By parts of the frame. */
		void move(double right, double down);

		void zoom(double factor);
	}

	PhotoView(int x, int y, int size, PictureFrames.Style style, Content content) {
		super(x, y, size, size, Component.translatable("jehomestead.picture_frame.photo"));
		this.style = style;
		this.content = content;
	}

	private int block() {
		return width / Math.max(content.size().width(), content.size().height());
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		FrameSize size = content.size();
		int block = block();
		int frameWidth = size.width() * block;
		int frameHeight = size.height() * block;
		int x = getX() + (width - frameWidth) / 2;
		int y = getY() + (height - frameHeight) / 2;
		FrameDrawing.outline(graphics, x, y, frameWidth, frameHeight);

		if (isFocused() && content.canMove()) {
			graphics.outline(x - 1, y - 1, frameWidth + 2, frameHeight + 2, FOCUSED);
		}

		// Drawn in pixels of a block, and then made as large as there is room for.
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(block / 16.0F);
		FrameDrawing.frame(graphics, style, 0, 0, 16 * size.width(), 16 * size.height(), FrameSize.BORDER);
		PhotoTexture photo = content.photo();

		if (photo != null) {
			FrameDrawing.photo(graphics, photo, FrameSize.BORDER, FrameSize.BORDER, size.pictureWidth(), size.pictureHeight());
		}

		pose.popMatrix();

		if (isHovered() && content.canMove()) {
			graphics.requestCursor(CursorTypes.RESIZE_ALL);
		}
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
	}

	@Override
	protected void onDrag(MouseButtonEvent event, double dx, double dy) {
		double scale = 16.0 / block();
		content.move(dx * scale / content.size().pictureWidth(), dy * scale / content.size().pictureHeight());
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		content.zoom(Math.pow(ZOOM, scrollY));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!content.canMove()) {
			return false;
		}

		if (event.isLeft() || event.isRight()) {
			content.move(event.isLeft() ? KEY_STEP : -KEY_STEP, 0);
		} else if (event.isUp() || event.isDown()) {
			content.move(0, event.isUp() ? KEY_STEP : -KEY_STEP);
		} else if (event.key() == InputConstants.KEY_EQUALS || event.key() == InputConstants.KEY_ADD) {
			content.zoom(ZOOM);
		} else if (event.key() == InputConstants.KEY_MINUS) {
			content.zoom(1 / ZOOM);
		} else {
			return false;
		}

		return true;
	}

	@Override
	public void playDownSound(SoundManager soundManager) {
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		output.add(NarratedElementType.TITLE, createNarrationMessage());
	}
}
