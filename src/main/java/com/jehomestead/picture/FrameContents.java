package com.jehomestead.picture;

import java.util.function.Consumer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipProvider;

/** What a picture frame keeps when it is taken down. */
public record FrameContents(FrameSize size) implements TooltipProvider {
	public static final FrameContents EMPTY = new FrameContents(FrameSize.SMALL_SQUARE);
	public static final Codec<FrameContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			FrameSize.CODEC.optionalFieldOf("size", FrameSize.SMALL_SQUARE).forGetter(FrameContents::size)).apply(instance, FrameContents::new));
	public static final StreamCodec<ByteBuf, FrameContents> STREAM_CODEC = StreamCodec.composite(FrameSize.STREAM_CODEC, FrameContents::size, FrameContents::new);

	@Override
	public void addToTooltip(Item.TooltipContext context, Consumer<Component> lines, TooltipFlag flag, DataComponentGetter components) {
		lines.accept(size.title().copy().withStyle(ChatFormatting.GRAY));
	}
}
