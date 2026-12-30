package com.jehomestead;

import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** The mod was called JEConfections at first. Worlds from that time keep their blocks and items. */
final class OldName {
	private static final String OLD_ID = "jeconfections";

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
	}
}
