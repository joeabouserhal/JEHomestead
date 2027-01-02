package com.jehomestead.client.picture;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.google.gson.JsonParser;
import com.jehomestead.JEHomestead;
import com.jehomestead.picture.FramePackets;
import com.jehomestead.picture.PhotoFile;
import com.jehomestead.picture.PhotoFolder;
import com.jehomestead.picture.PictureFrameEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** The photos that the player sees. They come from the server once, and stay on this computer for the next time. */
public final class Photos {
	private static final Path FOLDER = FabricLoader.getInstance().getGameDir().resolve(JEHomestead.MOD_ID);
	private static final PhotoFolder SEEN = new PhotoFolder(FOLDER.resolve("photos"));
	/** The player's own pictures before they were cut, for changing a frame later. Nobody else gets these. */
	private static final PhotoFolder ORIGINALS = new PhotoFolder(FOLDER.resolve("originals"));
	private static final long MAX_BYTES = 100L * 1024 * 1024;
	private static final int AT_THE_SAME_TIME = 8;
	private static final long PATIENCE = 30_000;
	private static final long UNUSED = 60_000;
	private static final int TICKS_BETWEEN_CLEANING = 100;

	private static final Map<String, Entry> ENTRIES = new HashMap<>();
	/** Whether the player doesn't want to see anything from somebody. Asked elsewhere, because it may take a while. */
	private static final Map<UUID, Boolean> BLOCKED = new ConcurrentHashMap<>();
	private static int asked;
	private static int ticks;

	/** One photo, on its way from the disk or the server to the screen. */
	private static final class Entry {
		private State state = State.LOADING;
		private @Nullable PhotoTexture texture;
		private long used;
		private long askedAt;
	}

	private enum State {
		LOADING, NOT_HERE, ASKED, READY, BROKEN
	}

	/** An original picture, and what was in the frame. */
	record Original(PhotoSource source, byte[] file, PhotoCrop crop) {
	}

	private record Note(String source, PhotoCrop crop) {
		private static final Codec<Note> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.STRING.fieldOf("source").forGetter(Note::source), PhotoCrop.CODEC.fieldOf("crop").forGetter(Note::crop)).apply(instance, Note::new));
	}

	private Photos() {
	}

	public static void initialize() {
		ClientPlayNetworking.registerGlobalReceiver(FramePackets.Photo.TYPE, (packet, context) -> receive(packet));
		// Not when leaving, because the game drops what is left to do then. What nobody looks at goes away by itself.
		ClientPlayConnectionEvents.JOIN.register((connection, sender, minecraft) -> clear());
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			if (++ticks % TICKS_BETWEEN_CLEANING == 0) {
				clean();
			}
		});
		Util.ioPool().execute(() -> {
			SEEN.trim(MAX_BYTES);
			ORIGINALS.trim(MAX_BYTES);
		});
	}

	/** Photos from players who are blocked or hidden in the Social Interactions. Also for a moment while that is being looked up. */
	static boolean isHidden(PictureFrameEntity frame) {
		UUID from = frame.whoUploadedPhoto();

		if (from == null) {
			return false;
		}

		Boolean blocked = BLOCKED.get(from);

		if (blocked == null) {
			BLOCKED.put(from, true);
			lookUp(from);
			return true;
		}

		return blocked;
	}

	private static void lookUp(UUID player) {
		Util.nonCriticalIoPool().execute(() -> BLOCKED.put(player, Minecraft.getInstance().isBlocked(player)));
	}

	/** Nothing while it is on its way, or if it is gone. */
	static @Nullable PhotoTexture get(String name) {
		if (!PhotoFile.isName(name)) {
			return null;
		}

		Entry entry = ENTRIES.get(name);

		if (entry == null) {
			entry = new Entry();
			ENTRIES.put(name, entry);
			loadFromDisk(name, entry);
		}

		entry.used = Util.getMillis();

		if (entry.state == State.NOT_HERE && asked < AT_THE_SAME_TIME) {
			entry.state = State.ASKED;
			entry.askedAt = entry.used;
			asked++;
			ClientPlayNetworking.send(new FramePackets.Request(name));
		}

		return entry.texture;
	}

	private static void loadFromDisk(String name, Entry entry) {
		Util.ioPool().execute(() -> {
			byte[] bytes = SEEN.read(name);

			if (bytes != null && PhotoFile.nameOf(bytes, name.endsWith(".png")).equals(name)) {
				SEEN.markUsed(name);
				decode(name, entry, bytes);
			} else {
				Minecraft.getInstance().execute(() -> entry.state = State.NOT_HERE);
			}
		});
	}

	private static void receive(FramePackets.Photo packet) {
		Entry entry = ENTRIES.get(packet.name());

		if (entry == null || entry.state != State.ASKED) {
			return;
		}

		asked--;
		entry.state = State.LOADING;
		byte[] bytes = packet.bytes();
		Util.ioPool().execute(() -> {
			// Only under its real name, so that no server can swap the photos of another one.
			if (PhotoFile.nameOf(bytes, packet.name().endsWith(".png")).equals(packet.name())) {
				SEEN.write(packet.name(), bytes);
				decode(packet.name(), entry, bytes);
			} else {
				Minecraft.getInstance().execute(() -> entry.state = State.BROKEN);
			}
		});
	}

	private static void decode(String name, Entry entry, byte[] bytes) {
		try {
			var id = JEHomestead.id("photo/" + name);
			PhotoTexture.Image image = PhotoTexture.Image.read(id, bytes);
			Minecraft.getInstance().execute(() -> {
				if (ENTRIES.get(name) == entry) {
					entry.texture = image.upload(id);
					entry.state = State.READY;
				} else {
					image.close();
				}
			});
		} catch (IOException e) {
			JEHomestead.LOGGER.warn("Could not read photo {}", name, e);
			Minecraft.getInstance().execute(() -> entry.state = State.BROKEN);
		}
	}

	private static void clean() {
		long now = Util.getMillis();
		BLOCKED.keySet().forEach(Photos::lookUp);
		ENTRIES.values().removeIf(entry -> {
			if (entry.state == State.ASKED && now - entry.askedAt > PATIENCE) {
				asked--;
				entry.state = State.NOT_HERE;
			}

			if (now - entry.used < UNUSED || entry.state == State.LOADING || entry.state == State.ASKED) {
				return false;
			}

			if (entry.texture != null) {
				entry.texture.close();
			}

			return true;
		});
	}

	private static void clear() {
		ENTRIES.values().stream().filter(entry -> entry.texture != null).forEach(entry -> entry.texture.close());
		ENTRIES.clear();
		BLOCKED.clear();
		asked = 0;
	}

	/** Keeps a photo that the player just made, so that it doesn't have to come back from the server. */
	static void remember(byte[] bytes, Original original) {
		Util.ioPool().execute(() -> {
			boolean png = PhotoFile.of(original.file()).png();
			String name = PhotoFile.nameOf(bytes, PhotoFile.of(bytes).png());
			String source = PhotoFile.nameOf(original.file(), png);
			SEEN.write(name, bytes);
			ORIGINALS.write(source, original.file());
			ORIGINALS.write(name + ".json", Note.CODEC.encodeStart(JsonOps.INSTANCE, new Note(source, original.crop())).getOrThrow().toString().getBytes(StandardCharsets.UTF_8));
		});
	}

	/** Looks for the picture that a photo was made from. Nothing if it was made on another computer or a long time ago. */
	static void findOriginal(String name, Consumer<Original> found) {
		if (!PhotoFile.isName(name)) {
			return;
		}

		CompletableFuture.supplyAsync(() -> {
			byte[] json = ORIGINALS.read(name + ".json");

			if (json == null) {
				return null;
			}

			try {
				Note note = Note.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(new StringReader(new String(json, StandardCharsets.UTF_8)))).getOrThrow();
				byte[] file = PhotoFile.isName(note.source()) ? ORIGINALS.read(note.source()) : null;

				if (file != null) {
					ORIGINALS.markUsed(note.source());
					ORIGINALS.markUsed(name + ".json");
					return new Original(PhotoSource.read(file), file, note.crop());
				}
			} catch (IOException | RuntimeException e) {
				JEHomestead.LOGGER.warn("Could not read the original of photo {}", name, e);
			}

			return null;
		}, Util.ioPool()).thenAcceptAsync(original -> {
			if (original != null) {
				found.accept(original);
			}
		}, Minecraft.getInstance());
	}
}
