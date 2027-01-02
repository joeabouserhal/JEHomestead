package com.jehomestead.picture;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelResource;

import org.jspecify.annotations.Nullable;

/** The photos of a world, in a folder of its own, and the players who are waiting for some of them. */
public final class PhotoStore {
	private static final LevelResource FOLDER = new LevelResource("jehomestead/photos");
	/** How many stay in memory, for when many players come to the same place. */
	private static final int REMEMBERED = 32;
	private static final int TICKS_BETWEEN_UPLOADS = 60;
	/** More than players' games ask for at the same time. */
	private static final int LONGEST_LINE = 32;
	/** About 640 KB a second for each player, which leaves room for the world. */
	private static final int BYTES_PER_TICK = 32 * 1024;
	private static final Map<MinecraftServer, PhotoStore> STORES = new ConcurrentHashMap<>();

	private final MinecraftServer server;
	private final PhotoFolder folder;
	private final Map<String, CompletableFuture<byte @Nullable []>> recent = new LinkedHashMap<>(REMEMBERED, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, CompletableFuture<byte @Nullable []>> eldest) {
			return size() > REMEMBERED;
		}
	};
	private final Map<UUID, Line> lines = new HashMap<>();
	private final Map<UUID, Integer> uploads = new HashMap<>();

	/** The photos that one player waits for. */
	private static final class Line {
		private final LinkedHashSet<String> photos = new LinkedHashSet<>();
		private boolean loading;
		private int wait;
	}

	private PhotoStore(MinecraftServer server) {
		this.server = server;
		folder = new PhotoFolder(server.getWorldPath(FOLDER).normalize());
	}

	static void initialize() {
		ServerLifecycleEvents.SERVER_STOPPED.register(STORES::remove);
		ServerTickEvents.END_SERVER_TICK.register(server -> of(server).sendNext());
		ServerPlayConnectionEvents.DISCONNECT.register((connection, server) -> {
			PhotoStore store = STORES.get(server);

			if (store != null) {
				store.lines.remove(connection.getPlayer().getUUID());
			}
		});
	}

	public static PhotoStore of(MinecraftServer server) {
		return STORES.computeIfAbsent(server, PhotoStore::new);
	}

	/** Also counts as an upload if it is not too early for one. */
	boolean mayUpload(ServerPlayer player) {
		int now = server.getTickCount();
		Integer last = uploads.get(player.getUUID());

		if (last != null && now - last < TICKS_BETWEEN_UPLOADS) {
			return false;
		}

		uploads.values().removeIf(time -> now - time >= TICKS_BETWEEN_UPLOADS);
		uploads.put(player.getUUID(), now);
		return true;
	}

	/** @return the name to find it again */
	public String save(byte[] bytes, boolean png) {
		String name = PhotoFile.nameOf(bytes, png);
		recent.put(name, CompletableFuture.completedFuture(bytes));
		Util.ioPool().execute(() -> folder.write(name, bytes));
		return name;
	}

	/**
	 * Empties all frames with photos that only this player uploaded, now or when they are loaded, and deletes the files.
	 *
	 * @return how many photos there were
	 */
	public int removeAllOf(UUID player) {
		List<String> photos = PhotoUploads.of(server).removeAllOf(player);
		photos.forEach(recent::remove);
		Util.ioPool().execute(() -> photos.forEach(folder::delete));

		for (ServerLevel level : server.getAllLevels()) {
			level.getEntities(PictureFrames.ENTITY, frame -> photos.contains(frame.getPhoto())).forEach(frame -> frame.setPhoto(""));
		}

		return photos.size();
	}

	/** Nothing if it isn't there, for example in a world whose folder was copied without it. */
	public CompletableFuture<byte @Nullable []> load(String name) {
		return recent.computeIfAbsent(name, key -> CompletableFuture.supplyAsync(() -> folder.read(key), Util.ioPool()));
	}

	/** Players' games ask for the photos that they see. */
	void request(ServerPlayer player, String name) {
		if (PhotoFile.isName(name)) {
			Line line = lines.computeIfAbsent(player.getUUID(), key -> new Line());

			if (line.photos.size() < LONGEST_LINE) {
				line.photos.add(name);
			}
		}
	}

	private void sendNext() {
		for (Iterator<Map.Entry<UUID, Line>> all = lines.entrySet().iterator(); all.hasNext(); ) {
			Map.Entry<UUID, Line> entry = all.next();
			Line line = entry.getValue();

			if (line.loading || line.wait-- > 0) {
				continue;
			}

			if (line.photos.isEmpty()) {
				all.remove();
				continue;
			}

			String name = line.photos.removeFirst();
			line.loading = true;
			load(name).thenAcceptAsync(bytes -> {
				line.loading = false;
				ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());

				if (player != null) {
					ServerPlayNetworking.send(player, new FramePackets.Photo(name, bytes == null ? new byte[0] : bytes));
					line.wait = bytes == null ? 0 : bytes.length / BYTES_PER_TICK;
				}
			}, server);
		}
	}
}
