package com.jehomestead.picture;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

import net.minecraft.util.PngInfo;

/** What the start of a photo's file says about it. Servers look at nothing else, and never open the picture. */
public record PhotoFile(int width, int height, boolean png) {
	public static final int MAX_BYTES = 512 * 1024;
	/** How many pixels a photo has at most for each pixel of a block. */
	public static final int SHARPNESS = 16;
	/** More than the largest frame needs. */
	public static final int LONGEST_SIDE = 1024;
	private static final Pattern NAME = Pattern.compile("[0-9a-f]{64}\\.(png|jpg)");
	private static final int JPG_START = 0xFFD8;

	/** Nothing if it is neither a PNG nor a JPG file. */
	public static @Nullable PhotoFile of(byte[] bytes) {
		int frame = findInJpg(bytes, 0, kind -> kind >= 0xC0 && kind <= 0xCF && kind != 0xC4 && kind != 0xC8 && kind != 0xCC);

		if (frame >= 0) {
			return frame + 5 > bytes.length ? null : sized(number(bytes, frame + 3), number(bytes, frame + 1), false);
		}

		try {
			PngInfo info = PngInfo.fromBytes(bytes);
			return sized(info.width(), info.height(), true);
		} catch (IOException e) {
			return null;
		}
	}

	private static @Nullable PhotoFile sized(int width, int height, boolean png) {
		return width > 0 && height > 0 ? new PhotoFile(width, height, png) : null;
	}

	/** No larger than a frame needs. */
	public boolean fits(FrameSize size) {
		return width <= size.pictureWidth() * SHARPNESS && height <= size.pictureHeight() * SHARPNESS;
	}

	/** The name comes from what is in the file, so the same photo always has the same one. */
	public static String nameOf(byte[] bytes, boolean png) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)) + (png ? ".png" : ".jpg");
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Names come from others, and are used for files. */
	public static boolean isName(String name) {
		return NAME.matcher(name).matches();
	}

	/**
	 * Looks for one of the parts before the picture itself.
	 *
	 * @param start 0, or a place in the part before
	 * @return where that part's contents start, or -1
	 */
	public static int findInJpg(byte[] bytes, int start, IntPredicate kind) {
		if (bytes.length < 4 || number(bytes, 0) != JPG_START) {
			return -1;
		}

		int place = 2;

		while (place + 4 <= bytes.length && (bytes[place] & 0xFF) == 0xFF) {
			int part = bytes[place + 1] & 0xFF;

			if (part == 0xFF) {
				place++;
				continue;
			}

			if (place > start && kind.test(part)) {
				return place + 4;
			}

			if (part == 0xDA) {
				return -1;
			}

			place += 2 + number(bytes, place + 2);
		}

		return -1;
	}

	private static int number(byte[] bytes, int place) {
		return (bytes[place] & 0xFF) << 8 | bytes[place + 1] & 0xFF;
	}
}
