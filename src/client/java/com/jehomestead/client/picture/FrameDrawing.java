package com.jehomestead.client.picture;

import com.jehomestead.JEHomestead;
import com.jehomestead.picture.PictureFrames;
import org.joml.Matrix3x2fStack;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Flat picture frames for the screen. They have the same textures as those on the walls. */
final class FrameDrawing {
	private static final Identifier PAPER = JEHomestead.id("textures/block/picture_frame_paper.png");
	private static final int TILE = 16;
	private static final int OUTLINE = 0xFF2A221C;
	/** Of the outer edge, and the shadow of the frame on the paper. */
	private static final int SHINE = 0x40FFFFFF;
	private static final int SHADOW = 0x38000000;

	private FrameDrawing() {
	}

	/** A dark line around a frame. */
	static void outline(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, OUTLINE);
	}

	static void frame(GuiGraphicsExtractor graphics, PictureFrames.Style style, int x, int y, int width, int height, int border) {
		tile(graphics, PAPER, x, y, width, height);
		Identifier texture = style.texture().withPath(path -> "textures/" + path + ".png");
		bar(graphics, texture, x, y, height, border, 0);
		bar(graphics, texture, x + width, y + height, height, border, 180);
		bar(graphics, texture, x + width, y, width, border, 90);
		bar(graphics, texture, x, y + height, width, border, -90);
		graphics.fill(x, y, x + width, y + 1, SHINE);
		graphics.fill(x + border, y + border, x + width - border, y + border + 1, SHADOW);
		graphics.fill(x + border, y + border + 1, x + border + 1, y + height - border, SHADOW);
	}

	/** All of a photo, in the middle of a place. */
	static void photo(GuiGraphicsExtractor graphics, PhotoTexture photo, int x, int y, int width, int height) {
		float photoWidth = photo.widthIn(width, height);
		float photoHeight = photo.heightIn(width, height);
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x + (width - photoWidth) / 2, y + (height - photoHeight) / 2);
		pose.scale(photoWidth, photoHeight);
		graphics.blit(photo.id(), 0, 0, 1, 1, 0, 1, 0, 1);
		pose.popMatrix();
	}

	/** One side of a frame, with its outer edge on the left before it is turned. */
	private static void bar(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int length, int border, int turn) {
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.rotate((float) Math.toRadians(turn));
		tile(graphics, texture, 0, 0, border, length);
		pose.popMatrix();
	}

	private static void tile(GuiGraphicsExtractor graphics, Identifier texture, int left, int top, int width, int height) {
		for (int y = 0; y < height; y += TILE) {
			for (int x = 0; x < width; x += TILE) {
				graphics.blit(GuiPipeline.TEXTURED, texture, left + x, top + y, 0, 0, Math.min(TILE, width - x), Math.min(TILE, height - y), TILE, TILE);
			}
		}
	}
}
