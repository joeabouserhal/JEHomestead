package com.jehomestead.picture;

import java.util.List;

import com.jehomestead.JEHomestead;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** What the server and the players' games tell each other about picture frames. */
public final class FramePackets {
	/**
	 * Opens the screen of a frame.
	 *
	 * @param sizes those that there is room for
	 */
	public record Open(int frame, List<FrameSize> sizes) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(JEHomestead.id("open_picture_frame"));
		static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Open::frame,
				FrameSize.STREAM_CODEC.apply(ByteBufCodecs.list(FrameSize.values().length)), Open::sizes, Open::new);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	public record Resize(int frame, FrameSize size) implements CustomPacketPayload {
		public static final Type<Resize> TYPE = new Type<>(JEHomestead.id("resize_picture_frame"));
		static final StreamCodec<RegistryFriendlyByteBuf, Resize> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Resize::frame, FrameSize.STREAM_CODEC, Resize::size, Resize::new);

		@Override
		public Type<Resize> type() {
			return TYPE;
		}
	}

	private FramePackets() {
	}

	static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Resize.TYPE, Resize.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Resize.TYPE, (packet, context) -> resize(context.player(), packet));
	}

	/** The player's game can ask for anything, so this looks again whether it is allowed. */
	public static void resize(ServerPlayer player, Resize packet) {
		if (player.level().getEntity(packet.frame()) instanceof PictureFrameEntity frame && frame.canBeChangedBy(player)) {
			BlockPos room = frame.findRoom(packet.size());

			if (room != null) {
				frame.resize(packet.size(), room);
				frame.playPlacementSound();
			}
		}
	}
}
