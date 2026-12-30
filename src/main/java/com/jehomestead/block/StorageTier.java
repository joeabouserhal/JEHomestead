package com.jehomestead.block;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** How far storage is upgraded. Every tier adds as many slots as one vanilla chest has. */
public enum StorageTier implements StringRepresentable {
	NONE(null),
	IRON(Items.IRON_INGOT),
	GOLD(Items.GOLD_INGOT),
	DIAMOND(Items.DIAMOND),
	NETHERITE(Items.NETHERITE_INGOT);

	private static final int SLOTS = 27;

	private final Item material;

	StorageTier(Item material) {
		this.material = material;
	}

	/** What the upgrade is made of. */
	public Item material() {
		return material;
	}

	public int extraSlots() {
		return ordinal() * SLOTS;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
