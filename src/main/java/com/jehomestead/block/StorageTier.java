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

/** How far storage is upgraded. The amounts can be spread over full rows in wide and narrow windows. A block can save at most 256 slots. */
public enum StorageTier implements StringRepresentable, TooltipProvider {
	NONE(null, 27, 54),
	IRON(Items.IRON_INGOT, 72, 108),
	GOLD(Items.GOLD_INGOT, 108, 144),
	DIAMOND(Items.DIAMOND, 162, 180),
	NETHERITE(Items.NETHERITE_INGOT, 216, 252);

	public static final Codec<StorageTier> CODEC = StringRepresentable.fromEnum(StorageTier::values);
	public static final StreamCodec<ByteBuf, StorageTier> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[index], StorageTier::ordinal);

	private final Item material;
	private final int slots;
	private final int tallSlots;

	StorageTier(Item material, int slots, int tallSlots) {
		this.material = material;
		this.slots = slots;
		this.tallSlots = tallSlots;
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

	/** What one chest, freezer, counter or cabinet holds. */
	public int slots() {
		return slots;
	}

	/** What a fridge or a pantry holds. */
	public int tallSlots() {
		return tallSlots;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
