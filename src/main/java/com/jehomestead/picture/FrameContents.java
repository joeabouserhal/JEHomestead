package com.jehomestead.picture;

import java.util.function.Consumer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipProvider;

/**
 * What a picture frame keeps when it is taken down.
 *
 * @param photo its name in {@link PhotoStore}, or nothing
 */
public record FrameContents(FrameSize size, String photo) implements TooltipProvider {
	public static final FrameContents EMPTY = new FrameContents(FrameSize.SMALL_SQUARE, "");
	public static final Codec<FrameContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			FrameSize.CODEC.optionalFieldOf("size", FrameSize.SMALL_SQUARE).forGetter(FrameContents::size),
			Codec.STRING.validate(name -> PhotoFile.isName(name) ? DataResult.success(name) : DataResult.error(() -> "Not a photo: " + name)).optionalFieldOf("photo", "").forGetter(FrameContents::photo)).apply(instance, FrameContents::new));
	public static final StreamCodec<ByteBuf, FrameContents> STREAM_CODEC = StreamCodec.composite(FrameSize.STREAM_CODEC, FrameContents::size,
			ByteBufCodecs.stringUtf8(80), FrameContents::photo, FrameContents::new);

	@Override
	public void addToTooltip(Item.TooltipContext context, Consumer<Component> lines, TooltipFlag flag, DataComponentGetter components) {
		lines.accept(size.title().copy().withStyle(ChatFormatting.GRAY));

		if (!photo.isEmpty()) {
			lines.accept(Component.translatable("jehomestead.picture_frame.photo").withStyle(ChatFormatting.GRAY));
		}
	}
}
