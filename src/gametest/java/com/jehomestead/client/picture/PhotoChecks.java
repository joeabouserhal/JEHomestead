package com.jehomestead.client.picture;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Random;

import javax.imageio.ImageIO;

import com.jehomestead.gametest.Checks;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PhotoFile;

/** Reads, cuts and shrinks all kinds of pictures. */
public final class PhotoChecks {
	private static final int[] PIXELS = {PhotoCrop.ORIGINAL, 64, 48, 32, 24, 16, 12, 8};

	private PhotoChecks() {
	}

	public static void run() throws IOException {
		everySize();
		upright();
		unusual();
		crops();
	}

	/** Each frame gets the right number of pixels, and the server would take each file. */
	private static void everySize() throws IOException {
		PhotoSource photo = PhotoSource.read(file(landscape(4032, 3024), "jpg"));
		Checks.check(photo.width() == 2048 && photo.height() == 1536, "a phone's photo is shrunk, but is " + photo.width());

		for (FrameSize size : FrameSize.values()) {
			for (int pixels : PIXELS) {
				long start = System.nanoTime();
				byte[] made = photo.make(PhotoCrop.WHOLE.withPixels(pixels), size);
				long took = (System.nanoTime() - start) / 1_000_000;
				PhotoFile file = PhotoFile.of(made);
				int perBlock = pixels == 0 ? 256 : pixels;
				String name = size.getSerializedName() + " with " + pixels;
				Checks.check(file.width() == size.pictureWidth() * perBlock / 16 && file.height() == size.pictureHeight() * perBlock / 16, name + " is " + file);
				Checks.check(file.fits(size) && made.length <= PhotoFile.MAX_BYTES && file.png() == (pixels != 0), name + " has " + made.length + " bytes, " + file);
				Checks.check(Arrays.equals(made, photo.make(PhotoCrop.WHOLE.withPixels(pixels), size)), name + " should be the same each time");
				System.out.println("photo " + name + ": " + file.width() + " x " + file.height() + ", " + (made.length + 1023) / 1024 + " KB, " + took + " ms");
			}
		}

		// The worst that there is for JPG files.
		byte[] made = PhotoSource.read(file(noise(1400), "png")).make(PhotoCrop.WHOLE, FrameSize.LARGE_SQUARE);
		Checks.check(made.length <= PhotoFile.MAX_BYTES, "noise has " + made.length + " bytes");
	}

	/** Phones save pictures sideways and say how they were held. */
	private static void upright() throws IOException {
		// Red is at the upper left and blue at the upper right of what the player should see, which is 200 wide and 300 high.
		for (int turn = 1; turn <= 8; turn++) {
			boolean sideways = turn >= 5;
			BufferedImage saved = new BufferedImage(sideways ? 300 : 200, sideways ? 200 : 300, BufferedImage.TYPE_INT_RGB);

			for (int y = 0; y < saved.getHeight(); y++) {
				for (int x = 0; x < saved.getWidth(); x++) {
					int right = saved.getWidth() - 1 - x;
					int down = saved.getHeight() - 1 - y;
					int seenX = switch (turn) {
						case 1, 4 -> x;
						case 2, 3 -> right;
						case 5, 8 -> y;
						default -> down;
					};
					int seenY = switch (turn) {
						case 1, 2 -> y;
						case 3, 4 -> down;
						case 5, 6 -> x;
						default -> right;
					};
					saved.setRGB(x, y, seenY >= 150 ? 0x00FF00 : seenX < 100 ? 0xFF0000 : 0x0000FF);
				}
			}

			for (boolean little : new boolean[] {true, false}) {
				PhotoSource source = PhotoSource.read(withOrientation(file(saved, "jpg"), turn, little));
				Checks.check(source.width() == 200 && source.height() == 300, turn + " is " + source.width() + " x " + source.height());
				Checks.check(near(source, 40, 40, 0xFF0000) && near(source, 160, 40, 0x0000FF) && near(source, 100, 260, 0x00FF00), "held like " + turn);
			}
		}
	}

	private static void unusual() throws IOException {
		BufferedImage clear = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
		clear.setRGB(150, 150, 0xFF123456);

		for (String kind : new String[] {"png", "gif"}) {
			PhotoSource source = PhotoSource.read(file(clear, kind));
			Checks.check(source.pixels()[0] == 0xFFFFFF || (source.pixels()[0] & 0xFFFFFF) == 0xFFFFFF, "transparent " + kind + " should be white");
		}

		for (String kind : new String[] {"png", "jpg", "bmp", "gif"}) {
			byte[] file = file(landscape(640, 480), kind);
			PhotoSource source = PhotoSource.read(file);
			Checks.check(source.width() == 640 && source.height() == 480, kind);
			Checks.check(PhotoSource.read(source.toFile()).width() == 640, kind + " is kept");

			// Broken files say so, and never anything else.
			for (int length : new int[] {0, 1, 3, 20, 200, file.length / 2}) {
				try {
					PhotoSource.read(Arrays.copyOf(file, length));
				} catch (IOException expected) {
					// Some of them can still be read in part.
				}
			}
		}

		for (int[] shape : new int[][] {{1, 1}, {1, 3000}, {5000, 2}, {16, 16}, {3, 200}, {9000, 400}}) {
			PhotoSource source = PhotoSource.read(file(landscape(shape[0], shape[1]), "png"));

			for (FrameSize size : FrameSize.values()) {
				for (int pixels : PIXELS) {
					PhotoFile file = PhotoFile.of(source.make(new PhotoCrop(0.9, 0.1, 3, pixels), size));
					Checks.check(file != null && file.fits(size), shape[0] + " x " + shape[1] + " in " + size);
				}
			}
		}

		// Pixel art stays as it is.
		BufferedImage art = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);

		for (int i = 0; i < 144; i++) {
			art.setRGB(i % 12, i / 12, i * 1_000_003 & 0xFFFFFF);
		}

		PhotoSource source = PhotoSource.read(file(art, "png"));
		byte[] made = source.make(PhotoCrop.WHOLE, FrameSize.SMALL_SQUARE);
		Checks.check(PhotoFile.of(made).png() && PhotoFile.of(made).width() == 12 && Arrays.equals(PhotoSource.read(made).pixels(), source.pixels()), "pixel art");
		Checks.check(Arrays.equals(PhotoSource.read(source.toFile()).pixels(), source.pixels()), "pixel art is kept");
	}

	private static void crops() throws IOException {
		PhotoSource photo = PhotoSource.read(file(landscape(1000, 500), "png"));
		FrameSize size = FrameSize.SMALL_SQUARE;
		Checks.check(PhotoCrop.WHOLE.widthIn(photo, size) == 500, "as high as the picture");
		PhotoCrop moved = PhotoCrop.WHOLE.move(photo, size, 5, 5);
		Checks.check(Math.abs(moved.x() - 0.25) < 1e-9 && moved.y() == 0.5, "stops at the edge: " + moved);
		moved = PhotoCrop.WHOLE.move(photo, size, -0.1, 0);
		Checks.check(Math.abs(moved.x() - 0.55) < 1e-9, "a tenth of the frame: " + moved);
		PhotoCrop near = moved.zoom(photo, size, 2);
		Checks.check(near.zoom() == 2 && near.widthIn(photo, size) == 250, "twice as close: " + near);
		Checks.check(near.zoom(photo, size, 0.001).zoom() == 1 && near.zoom(photo, size, 1000).zoom() == 8, "limits");
	}

	/** What the editor makes of a photo from a phone. */
	public static byte[] photo(FrameSize size, int pixels) {
		try {
			return PhotoSource.read(file(landscape(2000, 1500), "jpg")).make(PhotoCrop.WHOLE.withPixels(pixels), size);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static boolean near(PhotoSource source, int x, int y, int color) {
		int pixel = source.pixels()[y * source.width() + x];
		return Math.abs((pixel >> 16 & 255) - (color >> 16 & 255)) < 30 && Math.abs((pixel >> 8 & 255) - (color >> 8 & 255)) < 30 && Math.abs((pixel & 255) - (color & 255)) < 30;
	}

	private static byte[] withOrientation(byte[] jpg, int turn, boolean little) {
		byte[] exif = {(byte) 0xFF, (byte) 0xE1, 0, 34, 'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 8, 0, 1, 1, 0x12, 0, 3, 0, 0, 0, 1, 0, (byte) turn, 0, 0, 0, 0, 0, 0};

		if (little) {
			byte[] other = {'I', 'I', 42, 0, 8, 0, 0, 0, 1, 0, 0x12, 1, 3, 0, 1, 0, 0, 0, (byte) turn, 0, 0, 0};
			System.arraycopy(other, 0, exif, 10, other.length);
		}

		byte[] file = new byte[jpg.length + exif.length];
		System.arraycopy(jpg, 0, file, 0, 2);
		System.arraycopy(exif, 0, file, 2, exif.length);
		System.arraycopy(jpg, 2, file, 2 + exif.length, jpg.length - 2);
		return file;
	}

	public static byte[] file(BufferedImage image, String kind) {
		ByteArrayOutputStream output = new ByteArrayOutputStream();

		try {
			Checks.check(ImageIO.write(image, kind, output), kind + " can't be written");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}

		return output.toByteArray();
	}

	public static BufferedImage noise(int size) {
		BufferedImage noise = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
		Random random = new Random(1);

		for (int i = 0; i < size * size; i++) {
			noise.setRGB(i % size, i / size, random.nextInt(0x1000000));
		}

		return noise;
	}

	/** A lake in the evening, with fine and coarse parts. */
	public static BufferedImage landscape(int width, int height) {
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.scale(width / 1000.0, height / 750.0);
		graphics.setPaint(new GradientPaint(0, 0, new Color(0x2B4C8C), 0, 430, new Color(0xFFC27A)));
		graphics.fillRect(0, 0, 1000, 450);
		graphics.setColor(new Color(0xFFF1C9));
		graphics.fillOval(610, 250, 110, 110);
		int[] shades = {0x6C6A95, 0x4B5078, 0x2F3B55};
		Random random = new Random(7);

		for (int layer = 0; layer < 3; layer++) {
			graphics.setColor(new Color(shades[layer]));
			int[] xs = new int[43];
			int[] ys = new int[43];

			for (int i = 0; i <= 40; i++) {
				xs[i] = i * 25;
				ys[i] = (int) (300 + layer * 45 - 90 * Math.abs(Math.sin(i * (0.21 + layer * 0.09) + layer)) + random.nextInt(14));
			}

			xs[41] = 1000;
			ys[41] = 450;
			ys[42] = 450;
			graphics.fillPolygon(xs, ys, 43);
		}

		graphics.setPaint(new GradientPaint(0, 440, new Color(0xE0A070), 0, 750, new Color(0x1D3352)));
		graphics.fillRect(0, 440, 1000, 310);

		for (int i = 0; i < 260; i++) {
			int y = 445 + random.nextInt(300);
			graphics.setColor(new Color(255, 225, 170, 40 + random.nextInt(80)));
			graphics.fillRect(560 + random.nextInt(210) - (y - 440) / 6, y, 20 + random.nextInt(60), 1 + (y - 440) / 90);
		}

		graphics.setColor(new Color(0x17212B));

		for (int i = 0; i < 14; i++) {
			int x = i < 9 ? i * 34 : 800 + (i - 9) * 45;
			int tall = 150 + random.nextInt(130);

			for (int level = 0; level < 7; level++) {
				int wide = 12 + level * 8;
				int y = 620 - tall + level * tall / 7;
				graphics.fillPolygon(new int[] {x - wide, x, x + wide}, new int[] {y + tall / 5, y - 12, y + tall / 5}, 3);
			}

			graphics.fillRect(x - 4, 600, 8, 50);
		}

		graphics.fillRect(0, 630, 330, 120);
		graphics.fillOval(-60, 590, 440, 120);
		graphics.setColor(new Color(0xB5482E));
		graphics.fillPolygon(new int[] {430, 560, 535, 455}, new int[] {560, 560, 590, 590}, 4);
		graphics.setColor(new Color(0xF4EFE4));
		graphics.fillPolygon(new int[] {490, 490, 560}, new int[] {430, 552, 552}, 3);
		graphics.dispose();
		return image;
	}
}
