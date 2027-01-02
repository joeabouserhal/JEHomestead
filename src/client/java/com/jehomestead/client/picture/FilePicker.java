package com.jehomestead.client.picture;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.function.Consumer;

import com.jehomestead.JEHomestead;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** The file window of the computer, through the library that the game already uses for its own window. */
final class FilePicker {
	/** Stays for as long as the game runs, because the answer may come from another thread that still needs it afterwards. */
	private static final SDL_DialogFileCallback CALLBACK = SDL_DialogFileCallback.create((data, files, filter) -> answer(files));
	private static @Nullable Consumer<Answer> waiting;

	/** Neither a file nor an error if the player closed it. */
	private record Answer(@Nullable String file, @Nullable String error) {
	}

	private FilePicker() {
	}

	/** The game goes on meanwhile. Nothing happens if it is open already, or if the player closes it without choosing a file. */
	static void choose(Minecraft minecraft, Component kind, String endings, Consumer<Path> chosen, Runnable failed) {
		if (waiting != null) {
			return;
		}

		Window window = minecraft.getWindow();
		boolean leavesFullscreen = window.isExclusiveFullscreen();

		if (leavesFullscreen) {
			// It would open behind the game.
			window.setFullscreen(false);
			window.updateFullscreenIfChanged();
		}

		// These have to stay until the answer comes.
		ByteBuffer name = MemoryUtil.memUTF8(kind.getString());
		ByteBuffer pattern = MemoryUtil.memUTF8(endings);
		SDL_DialogFileFilter.Buffer filters = SDL_DialogFileFilter.calloc(1);
		filters.get(0).name(name).pattern(pattern);
		waiting = answer -> minecraft.execute(() -> {
			waiting = null;
			filters.free();
			MemoryUtil.memFree(name);
			MemoryUtil.memFree(pattern);

			if (leavesFullscreen) {
				window.setFullscreen(true);
			}

			if (answer.error() != null) {
				JEHomestead.LOGGER.warn("Could not open the file window: {}", answer.error());
				failed.run();
			} else if (answer.file() != null) {
				chosen.accept(Path.of(answer.file()));
			}
		});
		SDLDialog.SDL_ShowOpenFileDialog(CALLBACK, MemoryUtil.NULL, window.handle(), filters, (CharSequence) null, false);
	}

	/** @param files a list of texts that ends with nothing, or nothing if something went wrong */
	private static void answer(long files) {
		long first = files == MemoryUtil.NULL ? MemoryUtil.NULL : MemoryUtil.memGetAddress(files);
		waiting.accept(new Answer(first == MemoryUtil.NULL ? null : MemoryUtil.memUTF8(first), files == MemoryUtil.NULL ? SDLError.SDL_GetError() : null));
	}
}
