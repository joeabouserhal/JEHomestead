package com.jehomestead;

import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;

/** Worlds from before the mod got its present name keep their blocks and items. */
public final class OldName {
	/** Saved in those worlds, so it has to stay here. */
	public static final String OLD_ID = "jeconfections";

	private OldName() {
	}

	/** Must run after everything has been registered. */
	static void initialize() {
		for (Registry<?> registry : List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK_ENTITY_TYPE)) {
			registry.keySet().stream()
					.filter(id -> id.getNamespace().equals(JEHomestead.MOD_ID))
					.toList()
					.forEach(id -> registry.addAlias(Identifier.fromNamespaceAndPath(OLD_ID, id.getPath()), id));
		}

		// The guidebook made way for the wiki. Players who had one get its book back.
		for (String namespace : List.of(JEHomestead.MOD_ID, OLD_ID)) {
			BuiltInRegistries.ITEM.addAlias(Identifier.fromNamespaceAndPath(namespace, "guidebook"), BuiltInRegistries.ITEM.getKey(Items.BOOK));
		}
	}
}
