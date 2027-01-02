package com.jehomestead.picture;

import java.util.List;

import com.jehomestead.JEHomestead;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** What the server and the players' games tell each other about picture frames. */
public final class FramePackets {
	/**
	 * Opens the screen of a frame.
	 *
	 * @param sizes   those that there is room for
	 * @param uploads whether new photos are allowed
	 */
	public record Open(int frame, List<FrameSize> sizes, boolean uploads) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(JEHomestead.id("open_picture_frame"));
		static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Open::frame,
				FrameSize.STREAM_CODEC.apply(ByteBufCodecs.list(FrameSize.values().length)), Open::sizes, ByteBufCodecs.BOOL, Open::uploads, Open::new);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/**
	 * What the player wants the frame to be like.
	 *
	 * @param keepsPhoto whether the photo in it stays
	 * @param photo      a new one otherwise, or nothing to take it out
	 */
	public record Change(int frame, FrameSize size, boolean keepsPhoto, byte[] photo) implements CustomPacketPayload {
		public static final Type<Change> TYPE = new Type<>(JEHomestead.id("change_picture_frame"));
		static final StreamCodec<RegistryFriendlyByteBuf, Change> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Change::frame, FrameSize.STREAM_CODEC, Change::size,
				ByteBufCodecs.BOOL, Change::keepsPhoto, ByteBufCodecs.byteArray(PhotoFile.MAX_BYTES), Change::photo, Change::new);

		@Override
		public Type<Change> type() {
			return TYPE;
		}
	}

	/** The player's game doesn't have this photo yet. */
	public record Request(String photo) implements CustomPacketPayload {
		public static final Type<Request> TYPE = new Type<>(JEHomestead.id("request_photo"));
		static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(80), Request::photo, Request::new);

		@Override
		public Type<Request> type() {
			return TYPE;
		}
	}

	/** @param bytes the file, or nothing if the server doesn't have it either */
	public record Photo(String name, byte[] bytes) implements CustomPacketPayload {
		public static final Type<Photo> TYPE = new Type<>(JEHomestead.id("photo"));
		static final StreamCodec<RegistryFriendlyByteBuf, Photo> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(80), Photo::name,
				ByteBufCodecs.byteArray(PhotoFile.MAX_BYTES), Photo::bytes, Photo::new);

		@Override
		public Type<Photo> type() {
			return TYPE;
		}
	}

	private FramePackets() {
	}

	static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Photo.TYPE, Photo.CODEC);
		PayloadTypeRegistry.serverboundPlay().registerLarge(Change.TYPE, Change.CODEC, PhotoFile.MAX_BYTES + 256);
		PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Change.TYPE, (packet, context) -> {
			Component problem = change(context.player(), packet);

			if (problem != null) {
				context.player().sendOverlayMessage(problem);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (packet, context) -> PhotoStore.of(context.server()).request(context.player(), packet.photo()));
	}

	/**
	 * The player's game can ask for anything, so this looks again whether it is allowed.
	 *
	 * @return what the player should know if it didn't work
	 */
	public static @Nullable Component change(ServerPlayer player, Change packet) {
		if (!(player.level().getEntity(packet.frame()) instanceof PictureFrameEntity frame) || !frame.canBeChangedBy(player)) {
			return null;
		}

		BlockPos room = frame.findRoom(packet.size());

		if (room == null) {
			return Component.translatable("jehomestead.picture_frame.no_room");
		}

		String photo = packet.keepsPhoto() ? frame.getPhoto() : "";

		if (!packet.keepsPhoto() && packet.photo().length > 0) {
			PhotoFile file = PhotoFile.of(packet.photo());

			if (file == null || !file.fits(packet.size())) {
				JEHomestead.LOGGER.warn("{} sent something that is not a photo for {}", player.getPlainTextName(), packet.size());
				return null;
			}

			if (!player.level().getGameRules().get(PictureFrames.PHOTO_UPLOADS)) {
				return Component.translatable("jehomestead.picture_frame.turned_off");
			}

			PhotoStore store = PhotoStore.of(player.level().getServer());

			if (!store.mayUpload(player)) {
				return Component.translatable("jehomestead.picture_frame.too_fast");
			}

			photo = store.save(packet.photo(), file.png());
			PhotoUploads.of(player.level().getServer()).add(photo, player.getUUID());
			JEHomestead.LOGGER.info("{} hung up photo {} ({} KB) at {}", player.getPlainTextName(), photo, (packet.photo().length + 1023) / 1024, room.toShortString());
		}

		frame.resize(packet.size(), room);
		frame.setPhoto(photo);
		frame.playPlacementSound();
		return null;
	}
}
