package com.jehomestead.client.picture;

import com.jehomestead.picture.FrameSize;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Which part of a picture is in the frame.
 *
 * @param x      the middle of it, from 0 to 1
 * @param zoom   1 if as much as possible is in the frame
 * @param pixels how many there are in each block, or {@link #ORIGINAL}
 */
record PhotoCrop(double x, double y, double zoom, int pixels) {
	static final int ORIGINAL = 0;
	static final PhotoCrop WHOLE = new PhotoCrop(0.5, 0.5, 1, ORIGINAL);
	static final Codec<PhotoCrop> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.doubleRange(0, 1).fieldOf("x").forGetter(PhotoCrop::x),
			Codec.doubleRange(0, 1).fieldOf("y").forGetter(PhotoCrop::y),
			Codec.doubleRange(1, 16).fieldOf("zoom").forGetter(PhotoCrop::zoom),
			Codec.intRange(0, 64).fieldOf("pixels").forGetter(PhotoCrop::pixels)).apply(instance, PhotoCrop::new));
	private static final double CLOSEST = 8;

	/** How many pixels of the picture are next to each other in the frame. */
	double widthIn(PhotoSource source, FrameSize size) {
		return Math.min(source.width(), (double) source.height() * size.pictureWidth() / size.pictureHeight()) / zoom;
	}

	/** Moves the picture by parts of the frame, and not beyond its edges. */
	PhotoCrop move(PhotoSource source, FrameSize size, double right, double down) {
		double partWidth = widthIn(source, size);
		double partHeight = partWidth * size.pictureHeight() / size.pictureWidth();
		double halfX = partWidth / source.width() / 2;
		double halfY = partHeight / source.height() / 2;
		return new PhotoCrop(between(x - right * halfX * 2, halfX), between(y - down * halfY * 2, halfY), zoom, pixels);
	}

	private static double between(double middle, double half) {
		return Math.clamp(middle, Math.min(half, 0.5), Math.max(1 - half, 0.5));
	}

	PhotoCrop zoom(PhotoSource source, FrameSize size, double factor) {
		return new PhotoCrop(x, y, Math.clamp(zoom * factor, 1, CLOSEST), pixels).move(source, size, 0, 0);
	}

	PhotoCrop withPixels(int pixels) {
		return new PhotoCrop(x, y, zoom, pixels);
	}
}
