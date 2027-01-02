package com.jehomestead.picture;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** How large a picture frame is, in blocks. In the order of the buttons: three square ones, three wide ones and three long ones. */
public enum FrameSize implements StringRepresentable {
	SMALL_SQUARE(1, 1),
	SQUARE(2, 2),
	LARGE_SQUARE(3, 3),
	SMALL_WIDE(2, 1),
	WIDE(3, 2),
	LARGE_WIDE(4, 2),
	SMALL_LONG(1, 2),
	LONG(2, 3),
	LARGE_LONG(2, 4);

	public static final Codec<FrameSize> CODEC = StringRepresentable.fromEnum(FrameSize::values);
	public static final StreamCodec<ByteBuf, FrameSize> STREAM_CODEC = ByteBufCodecs.idMapper(FrameSize::byId, FrameSize::ordinal);
	/** How much of each side the frame covers, in pixels of a block. */
	public static final int BORDER = 2;

	private final int width;
	private final int height;

	FrameSize(int width, int height) {
		this.width = width;
		this.height = height;
	}

	/** The smallest one for anything that isn't a size. */
	public static FrameSize byId(int id) {
		return id < 0 || id >= values().length ? SMALL_SQUARE : values()[id];
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	/** The width of the picture, in pixels of a block. */
	public int pictureWidth() {
		return 16 * width - 2 * BORDER;
	}

	public int pictureHeight() {
		return 16 * height - 2 * BORDER;
	}

	public Component title() {
		return Component.translatable("jehomestead.picture_frame.size", width, height);
	}

	@Override
	public String getSerializedName() {
		return width + "x" + height;
	}
}
