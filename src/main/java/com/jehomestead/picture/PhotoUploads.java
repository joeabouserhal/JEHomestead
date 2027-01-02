package com.jehomestead.picture;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.jehomestead.JEHomestead;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Who uploaded which photo, saved with the world. This is how operators can remove all photos of one player. */
final class PhotoUploads extends SavedData {
	private static final Codec<PhotoUploads> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.unboundedMap(Codec.STRING, UUIDUtil.STRING_CODEC.listOf()).fieldOf("uploads").forGetter(data -> {
				Map<String, List<UUID>> lists = new HashMap<>();
				data.uploads.forEach((photo, players) -> lists.put(photo, List.copyOf(players)));
				return lists;
			}),
			Codec.STRING.listOf().fieldOf("removed").forGetter(data -> List.copyOf(data.removed))).apply(instance, PhotoUploads::new));
	private static final SavedDataType<PhotoUploads> TYPE = new SavedDataType<>(JEHomestead.id("photo_uploads"), () -> new PhotoUploads(Map.of(), List.of()), CODEC, null);

	/** The first one for each photo is the player whom it counts for. */
	private final Map<String, Set<UUID>> uploads = new HashMap<>();
	/** Frames and items that still have one of these become empty. */
	private final Set<String> removed;

	private PhotoUploads(Map<String, List<UUID>> uploads, List<String> removed) {
		uploads.forEach((photo, players) -> this.uploads.put(photo, new LinkedHashSet<>(players)));
		this.removed = new HashSet<>(removed);
	}

	static PhotoUploads of(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	void add(String photo, UUID player) {
		if (uploads.computeIfAbsent(photo, key -> new LinkedHashSet<>()).add(player) | removed.remove(photo)) {
			setDirty();
		}
	}

	@Nullable UUID whoUploaded(String photo) {
		Set<UUID> players = uploads.get(photo);
		return players == null ? null : players.iterator().next();
	}

	boolean isRemoved(String photo) {
		return removed.contains(photo);
	}

	/** @return the photos that nobody else uploaded as well */
	List<String> removeAllOf(UUID player) {
		List<String> gone = new ArrayList<>();
		uploads.forEach((photo, players) -> {
			if (players.remove(player)) {
				setDirty();

				if (players.isEmpty()) {
					gone.add(photo);
				}
			}
		});
		gone.forEach(uploads::remove);
		removed.addAll(gone);
		return gone;
	}
}
