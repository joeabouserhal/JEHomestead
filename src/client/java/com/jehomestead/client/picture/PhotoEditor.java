package com.jehomestead.client.picture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.jehomestead.JEHomestead;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PhotoFile;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Makes the photo for a frame from the player's own picture, again after each change. What it shows is the same file that the server gets. */
final class PhotoEditor {
	private static final Identifier PREVIEW = JEHomestead.id("photo/preview");
	private static final long LARGEST_FILE = 200L * 1024 * 1024;

	enum Status {
		EMPTY, READING, UNREADABLE, NO_WINDOW, READY
	}

	private final Minecraft minecraft;
	private FrameSize size;
	private Status status = Status.EMPTY;
	private Photos.@Nullable Original original;
	private byte @Nullable [] made;
	private @Nullable PhotoTexture preview;
	/** Whether the photo is another one than in the frame so far. */
	private boolean edited;
	private boolean making;
	private boolean changed;
	private boolean closed;
	private int attempt;

	PhotoEditor(Minecraft minecraft, FrameSize size, String photo) {
		this.minecraft = minecraft;
		this.size = size;
		int current = attempt;
		Photos.findOriginal(photo, found -> {
			if (attempt == current) {
				use(found);
			}
		});
	}

	Status status() {
		return status;
	}

	boolean hasPicture() {
		return original != null;
	}

	/** Not while the finished file is still behind the last change. */
	boolean isBusy() {
		return status == Status.READING || making;
	}

	boolean isEdited() {
		return edited && original != null;
	}

	PhotoCrop crop() {
		return original == null ? PhotoCrop.WHOLE : original.crop();
	}

	byte @Nullable [] made() {
		return made;
	}

	@Nullable PhotoTexture preview() {
		return preview;
	}

	void noWindow() {
		status = Status.NO_WINDOW;
	}

	void read(Path path) {
		int current = ++attempt;
		int pixels = crop().pixels();
		status = Status.READING;
		Util.ioPool().execute(() -> {
			Photos.Original found = null;

			try {
				if (Files.size(path) > LARGEST_FILE) {
					throw new IOException("The file is too large");
				}

				PhotoSource source = PhotoSource.read(Files.readAllBytes(path));
				found = new Photos.Original(source, source.toFile(), PhotoCrop.WHOLE.withPixels(pixels));
			} catch (IOException | OutOfMemoryError e) {
				JEHomestead.LOGGER.info("Could not read the chosen picture: {}", e.toString());
			}

			Photos.Original result = found;
			minecraft.execute(() -> {
				if (closed || attempt != current) {
					return;
				}

				if (result == null) {
					status = Status.UNREADABLE;
				} else {
					edited = true;
					use(result);
				}
			});
		});
	}

	private void use(Photos.Original found) {
		original = found;
		status = Status.READY;
		make();
	}

	/** Without the player's picture. */
	void clear() {
		attempt++;
		original = null;
		made = null;
		status = Status.EMPTY;
		closePreview();
	}

	void setSize(FrameSize size) {
		this.size = size;

		if (original != null) {
			change(original.crop().move(original.source(), size, 0, 0));
		}
	}

	void move(double right, double down) {
		if (original != null) {
			change(original.crop().move(original.source(), size, right, down));
		}
	}

	void zoom(double factor) {
		if (original != null) {
			change(original.crop().zoom(original.source(), size, factor));
		}
	}

	void setPixels(int pixels) {
		if (original != null) {
			change(original.crop().withPixels(pixels));
		}
	}

	private void change(PhotoCrop crop) {
		edited = true;
		original = new Photos.Original(original.source(), original.file(), crop);
		make();
	}

	/** One after the other. Those in between are left out if the player is faster. */
	private void make() {
		if (closed || original == null) {
			return;
		}

		if (making) {
			changed = true;
			return;
		}

		making = true;
		changed = false;
		Photos.Original from = original;
		FrameSize to = size;
		Util.backgroundExecutor().execute(() -> {
			byte[] bytes = null;
			PhotoTexture.Image image = null;

			try {
				bytes = from.source().make(from.crop(), to);
				image = PhotoTexture.Image.read(PREVIEW, bytes);
			} catch (IOException | RuntimeException e) {
				JEHomestead.LOGGER.error("Could not make a photo", e);
			}

			byte[] result = bytes;
			PhotoTexture.Image picture = image;
			minecraft.execute(() -> finish(from, result, picture));
		});
	}

	private void finish(Photos.Original from, byte @Nullable [] bytes, PhotoTexture.@Nullable Image image) {
		making = false;

		if (image == null) {
			clear();
			status = Status.UNREADABLE;
		} else if (closed || original == null || original.source() != from.source()) {
			image.close();
			make();
		} else {
			closePreview();
			made = bytes;
			preview = image.upload(PREVIEW);

			if (changed) {
				make();
			}
		}
	}

	/** Its name once the server has it. */
	String madeName() {
		return PhotoFile.nameOf(made, PhotoFile.of(made).png());
	}

	void remember() {
		Photos.remember(made, original);
	}

	private void closePreview() {
		if (preview != null) {
			preview.close();
			preview = null;
		}
	}

	void close() {
		closed = true;
		closePreview();
	}
}
