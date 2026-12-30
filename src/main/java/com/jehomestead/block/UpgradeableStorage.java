package com.jehomestead.block;

/** Furniture that keeps its tier with its contents. Chests are another block for each tier instead. */
public interface UpgradeableStorage {
	/** Where the tier is saved. */
	String TIER_KEY = "storage_tier";

	StorageTier getTier();
}
