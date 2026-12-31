package com.jehomestead.block;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.item.StorageUpgradeItem;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/** One chest and one upgrade for each {@link StorageTier}. Recipes, drops, names and models are all made from this list. */
public final class Chests {
	/** As much as obsidian withstands. */
	private static final float BLAST_PROOF = 1200;

	/** From the first tier to the last. */
	public static final List<Chest> ALL = Arrays.stream(StorageTier.values()).filter(tier -> tier != StorageTier.NONE).map(Chests::register).toList();

	private Chests() {
	}

	/** @param upgrade turns storage of the tier below into this tier */
	public record Chest(StorageTier tier, TierChestBlock block, Item upgrade) {
		/** What this is made from. */
		public Item previous() {
			return tier == StorageTier.IRON ? Items.CHEST : of(StorageTier.values()[tier.ordinal() - 1]).block().asItem();
		}
	}

	public static Chest of(StorageTier tier) {
		return ALL.get(tier.ordinal() - 1);
	}

	public static Stream<TierChestBlock> blocks() {
		return ALL.stream().map(Chest::block);
	}

	private static Chest register(StorageTier tier) {
		boolean netherite = tier == StorageTier.NETHERITE;
		String name = (tier == StorageTier.GOLD ? "golden" : tier.getSerializedName()) + "_chest";
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
				.mapColor(MapColor.WOOD)
				.instrument(NoteBlockInstrument.BASS)
				.strength(2.5F, netherite ? BLAST_PROOF : 2.5F)
				.sound(BlockSoundSets.WOOD);
		TierChestBlock block = Registering.block(name, settings -> new TierChestBlock(tier, settings), netherite ? properties : properties.ignitedByLava());
		Registering.item(block, properties(netherite));
		ResourceKey<Item> upgradeKey = ResourceKey.create(Registries.ITEM, JEHomestead.id(tier.getSerializedName() + "_storage_upgrade"));
		Item upgrade = Registry.register(BuiltInRegistries.ITEM, upgradeKey, new StorageUpgradeItem(tier, properties(netherite).setId(upgradeKey)));
		return new Chest(tier, block, upgrade);
	}

	private static Item.Properties properties(boolean fireResistant) {
		return fireResistant ? new Item.Properties().fireResistant() : new Item.Properties();
	}
}
