package com.jehomestead.client.picture;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PhotoFile;

/**
 * A picture that the player chose. It stays on this computer, and only what {@link #make} cuts out of it goes to the server.
 * All of this takes a while, so it is not for the game's main thread.
 *
 * @param pixels row by row, without transparency
 */
record PhotoSource(int width, int height, int[] pixels) {
	/** Larger ones are shrunk to this, which leaves enough for zooming in. */
	private static final int LONGEST_SIDE = 2048;
	private static final long LARGEST = 400_000_000;
	/** The smallest pictures are kept exactly as they are, because they may be pixel art. */
	private static final int SMALL = 256;
	private static final int SHARPEST_PIXELS = 64;
	private static final float QUALITY = 0.85F;

	/** PNG, JPG, BMP and the first picture of a GIF. */
	static PhotoSource read(byte[] file) throws IOException {
		BufferedImage image = decode(file, LONGEST_SIDE);
		int turn = orientation(file);
		boolean sideways = turn >= 5;
		double scale = Math.min(1, (double) LONGEST_SIDE / Math.max(image.getWidth(), image.getHeight()));
		BufferedImage upright = new BufferedImage(sideways ? image.getHeight() : image.getWidth(), sideways ? image.getWidth() : image.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = upright.createGraphics();
		graphics.setColor(Color.WHITE);
		graphics.fillRect(0, 0, upright.getWidth(), upright.getHeight());
		graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		graphics.drawImage(image, turned(turn, image.getWidth(), image.getHeight()), null);
		graphics.dispose();
		PhotoSource source = of(upright);
		return scale < 1 ? source.part(0, 0, source.width, source.height, Math.max(1, (int) (source.width * scale)), Math.max(1, (int) (source.height * scale))) : source;
	}

	/** @param longestSide pictures that are more than twice as large are read at a part of their size, so that they don't take too much memory */
	static BufferedImage decode(byte[] file, int longestSide) throws IOException {
		try (ImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(file))) {
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

			if (!readers.hasNext()) {
				throw new IOException("Not a picture");
			}

			ImageReader reader = readers.next();

			try {
				reader.setInput(input, true, false);
				long width = reader.getWidth(0);
				long height = reader.getHeight(0);

				if (width * height > LARGEST) {
					throw new IOException("Too large: " + width + " x " + height);
				}

				ImageReadParam param = reader.getDefaultReadParam();
				int step = Math.max(1, (int) (Math.max(width, height) / 2 / longestSide));
				param.setSourceSubsampling(step, step, 0, 0);
				return reader.read(0, param);
			} finally {
				reader.dispose();
			}
		} catch (RuntimeException e) {
			// Broken files cause all kinds of these.
			throw new IOException(e);
		}
	}

	private static PhotoSource of(BufferedImage image) {
		return new PhotoSource(image.getWidth(), image.getHeight(), ((DataBufferInt) image.getRaster().getDataBuffer()).getData());
	}

	/** How phones were held, from 1 for upright to 8. */
	private static int orientation(byte[] file) {
		for (int part = PhotoFile.findInJpg(file, 0, kind -> kind == 0xE1); part >= 0; part = PhotoFile.findInJpg(file, part, kind -> kind == 0xE1)) {
			if (part + 14 > file.length || file[part] != 'E' || file[part + 1] != 'x' || file[part + 2] != 'i' || file[part + 3] != 'f') {
				continue;
			}

			int start = part + 6;
			boolean little = file[start] == 'I';
			int list = start + number(file, start + 4, 4, little);
			int entries = number(file, list, 2, little);

			for (int i = 0; i < entries; i++) {
				if (number(file, list + 2 + 12 * i, 2, little) == 0x0112) {
					int turn = number(file, list + 10 + 12 * i, 2, little);
					return turn >= 1 && turn <= 8 ? turn : 1;
				}
			}
		}

		return 1;
	}

	private static int number(byte[] file, int place, int length, boolean little) {
		int number = 0;

		for (int i = 0; i < length; i++) {
			int at = place + (little ? length - 1 - i : i);
			number = number << 8 | (at >= 0 && at < file.length ? file[at] & 0xFF : 0);
		}

		return number;
	}

	private static AffineTransform turned(int turn, int width, int height) {
		return switch (turn) {
			case 2 -> new AffineTransform(-1, 0, 0, 1, width, 0);
			case 3 -> new AffineTransform(-1, 0, 0, -1, width, height);
			case 4 -> new AffineTransform(1, 0, 0, -1, 0, height);
			case 5 -> new AffineTransform(0, 1, 1, 0, 0, 0);
			case 6 -> new AffineTransform(0, 1, -1, 0, height, 0);
			case 7 -> new AffineTransform(0, -1, -1, 0, height, width);
			case 8 -> new AffineTransform(0, -1, 1, 0, 0, width);
			default -> new AffineTransform();
		};
	}

	/** The finished file for a frame: cut out, no larger than the frame needs, and with visible pixels if the player wants them. */
	byte[] make(PhotoCrop crop, FrameSize size) throws IOException {
		double partWidth = crop.widthIn(this, size);
		double partHeight = partWidth * size.pictureHeight() / size.pictureWidth();
		double x = Math.clamp(crop.x() * width - partWidth / 2, 0, width - partWidth);
		double y = Math.clamp(crop.y() * height - partHeight / 2, 0, height - partHeight);
		int perBlock = crop.pixels() == PhotoCrop.ORIGINAL ? 16 * PhotoFile.SHARPNESS : crop.pixels();
		double madeWidth = size.pictureWidth() * perBlock / 16.0;
		double madeHeight = size.pictureHeight() * perBlock / 16.0;
		// Never more than there is.
		double scale = Math.min(1, partWidth / madeWidth);
		boolean few = crop.pixels() != PhotoCrop.ORIGINAL || partWidth < size.pictureWidth() * SHARPEST_PIXELS / 16.0;

		if (few && scale < 1) {
			// As they are, so that pixel art stays sharp.
			int columns = Math.clamp(Math.round(partWidth), 1, width);
			int rows = Math.clamp(Math.round(partHeight), 1, height);
			return png(part(Math.min((int) Math.round(x), width - columns), Math.min((int) Math.round(y), height - rows), columns, rows, columns, rows));
		}

		PhotoSource made = part(x, y, partWidth, partHeight, Math.max(1, (int) Math.round(madeWidth * scale)), Math.max(1, (int) Math.round(madeHeight * scale)));
		return few ? png(made) : jpg(made, QUALITY);
	}

	/** To keep for later. */
	byte[] toFile() throws IOException {
		return width <= SMALL && height <= SMALL ? png(this) : jpg(this, 0.9F);
	}

	private BufferedImage toImage() {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		image.setRGB(0, 0, width, height, pixels, 0, width);
		return image;
	}

	private static byte[] png(PhotoSource source) throws IOException {
		ByteArrayOutputStream output = new ByteArrayOutputStream();

		try (MemoryCacheImageOutputStream image = new MemoryCacheImageOutputStream(output)) {
			ImageIO.write(source.toImage(), "png", image);
		}

		return output.toByteArray();
	}

	/** With less quality if it would be too large otherwise. */
	private static byte[] jpg(PhotoSource source, float quality) throws IOException {
		BufferedImage image = source.toImage();
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();

		try {
			while (true) {
				ByteArrayOutputStream output = new ByteArrayOutputStream();

				try (MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(output)) {
					ImageWriteParam param = writer.getDefaultWriteParam();
					param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
					param.setCompressionQuality(quality);
					writer.setOutput(stream);
					writer.write(null, new IIOImage(image, null, null), param);
				}

				if (output.size() <= PhotoFile.MAX_BYTES || quality < 0.2F || Math.max(source.width, source.height) > PhotoFile.LONGEST_SIDE) {
					return output.toByteArray();
				}

				quality -= 0.1F;
			}
		} finally {
			writer.dispose();
		}
	}

	/** Cuts out a part and shrinks it. Each new pixel is the average of what it covers. */
	private PhotoSource part(double x, double y, double partWidth, double partHeight, int newWidth, int newHeight) {
		int firstRow = (int) y;
		int rows = Math.min(height, (int) Math.ceil(y + partHeight)) - firstRow;
		float[] narrow = new float[rows * newWidth * 3];
		double step = partWidth / newWidth;

		for (int column = 0; column < newWidth; column++) {
			double start = x + column * step;
			double end = Math.min(width, start + step);

			for (int from = (int) start; from < end; from++) {
				float share = (float) ((Math.min(end, from + 1) - Math.max(start, from)) / step);

				for (int row = 0; row < rows; row++) {
					int pixel = pixels[(firstRow + row) * width + from];
					int to = (row * newWidth + column) * 3;
					narrow[to] += share * (pixel >> 16 & 0xFF);
					narrow[to + 1] += share * (pixel >> 8 & 0xFF);
					narrow[to + 2] += share * (pixel & 0xFF);
				}
			}
		}

		int[] made = new int[newWidth * newHeight];
		float[] line = new float[newWidth * 3];
		step = partHeight / newHeight;

		for (int row = 0; row < newHeight; row++) {
			double start = y - firstRow + row * step;
			double end = Math.min(rows, start + step);
			Arrays.fill(line, 0);

			for (int from = (int) start; from < end; from++) {
				float share = (float) ((Math.min(end, from + 1) - Math.max(start, from)) / step);

				for (int i = 0; i < line.length; i++) {
					line[i] += share * narrow[from * line.length + i];
				}
			}

			for (int column = 0; column < newWidth; column++) {
				made[row * newWidth + column] = whole(line[column * 3]) << 16 | whole(line[column * 3 + 1]) << 8 | whole(line[column * 3 + 2]);
			}
		}

		return new PhotoSource(newWidth, newHeight, made);
	}

	private static int whole(float color) {
		return Math.clamp(Math.round(color), 0, 255);
	}
}
