package com.jehomestead.picture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import org.jspecify.annotations.Nullable;

/** A folder with photos. Not for the game's main threads, because disks can be slow. */
public record PhotoFolder(Path path) {
	public synchronized void write(String name, byte[] bytes) {
		Path file = path.resolve(name);

		if (Files.exists(file)) {
			return;
		}

		try {
			Files.createDirectories(path);
			// Never half a photo, even if the computer goes off.
			Path unfinished = path.resolve(name + ".tmp");
			Files.write(unfinished, bytes);
			Files.move(unfinished, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			JEHomestead.LOGGER.error("Could not save {}", file, e);
		}
	}

	/** Nothing if there is no such file. */
	public byte @Nullable [] read(String name) {
		Path file = path.resolve(name);

		try {
			return Files.readAllBytes(file);
		} catch (NoSuchFileException e) {
			return null;
		} catch (IOException e) {
			JEHomestead.LOGGER.error("Could not read {}", file, e);
			return null;
		}
	}

	public synchronized void delete(String name) {
		try {
			Files.deleteIfExists(path.resolve(name));
		} catch (IOException e) {
			JEHomestead.LOGGER.error("Could not delete {}", path.resolve(name), e);
		}
	}

	/** Those that were used last stay the longest in {@link #trim}. */
	public void markUsed(String name) {
		try {
			Files.setLastModifiedTime(path.resolve(name), FileTime.fromMillis(System.currentTimeMillis()));
		} catch (IOException e) {
			JEHomestead.LOGGER.debug("Could not mark {} as used", name, e);
		}
	}

	/** Deletes the oldest files until the folder is small enough. */
	public synchronized void trim(long maxBytes) {
		record Entry(Path file, long size, long used) {
		}

		if (!Files.isDirectory(path)) {
			return;
		}

		try (Stream<Path> files = Files.list(path)) {
			List<Entry> entries = new ArrayList<>();

			for (Path file : files.toList()) {
				entries.add(new Entry(file, Files.size(file), Files.getLastModifiedTime(file).toMillis()));
			}

			entries.sort(Comparator.comparingLong(Entry::used));
			long total = entries.stream().mapToLong(Entry::size).sum();

			for (Entry entry : entries) {
				if (total <= maxBytes) {
					break;
				}

				Files.delete(entry.file());
				total -= entry.size();
			}
		} catch (IOException e) {
			JEHomestead.LOGGER.warn("Could not clean up {}", path, e);
		}
	}
}
