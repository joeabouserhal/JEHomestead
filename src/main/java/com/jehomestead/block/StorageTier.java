package com.jehomestead.block;

import java.util.Locale;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipProvider;

/** How far storage is upgraded. Every tier adds as many slots as one vanilla chest has. */
public enum StorageTier implements StringRepresentable, TooltipProvider {
	NONE(null),
	IRON(Items.IRON_INGOT),
	GOLD(Items.GOLD_INGOT),
	DIAMOND(Items.DIAMOND),
	NETHERITE(Items.NETHERITE_INGOT);

	public static final Codec<StorageTier> CODEC = StringRepresentable.fromEnum(StorageTier::values);
	public static final StreamCodec<ByteBuf, StorageTier> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[index], StorageTier::ordinal);
	private static final int SLOTS = 27;

	private final Item material;

	StorageTier(Item material) {
		this.material = material;
	}

	/** What the upgrade is made of. */
	public Item material() {
		return material;
	}

	/** Not for the last one. */
	public StorageTier next() {
		return values()[ordinal() + 1];
	}

	/** On furniture that was broken after it had been upgraded. */
	@Override
	public void addToTooltip(Item.TooltipContext context, Consumer<Component> lines, TooltipFlag flag, DataComponentGetter components) {
		if (this != NONE) {
			lines.accept(Chests.of(this).upgrade().getDefaultInstance().getHoverName().copy().withStyle(ChatFormatting.GRAY));
		}
	}

	public int extraSlots() {
		return ordinal() * SLOTS;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
