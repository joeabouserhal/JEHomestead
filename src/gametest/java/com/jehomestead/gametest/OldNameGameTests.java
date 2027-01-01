package com.jehomestead.gametest;

import java.util.List;

import com.google.gson.JsonParser;
import com.jehomestead.JEHomestead;
import com.jehomestead.OldName;
import com.mojang.serialization.JsonOps;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Worlds from before the mod got its present name must keep their blocks and items. */
public class OldNameGameTests {
	@GameTest
	public void oldNamesStillWork(GameTestHelper helper) {
		BuiltInRegistries.ITEM.stream().filter(item -> isOurs(BuiltInRegistries.ITEM.getKey(item))).forEach(item -> {
			Identifier old = old(BuiltInRegistries.ITEM.getKey(item));
			var read = BuiltInRegistries.ITEM.byNameCodec().parse(JsonOps.INSTANCE, JsonOps.INSTANCE.createString(old.toString()));
			helper.assertTrue(read.result().filter(found -> found == item).isPresent(), old + " is gone");
		});
		BuiltInRegistries.BLOCK.stream().filter(block -> isOurs(BuiltInRegistries.BLOCK.getKey(block))).forEach(block ->
				helper.assertTrue(BuiltInRegistries.BLOCK.getValue(old(BuiltInRegistries.BLOCK.getKey(block))) == block, block + " lost its old name"));
		helper.succeed();
	}

	@GameTest
	public void guidebooksBecomeBooks(GameTestHelper helper) {
		for (String old : List.of(JEHomestead.MOD_ID, OldName.OLD_ID)) {
			var saved = JsonParser.parseString("{\"id\": \"" + old + ":guidebook\", \"count\": 1}");
			ItemStack read = ItemStack.CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), saved).getOrThrow();
			helper.assertTrue(read.is(Items.BOOK), old + "'s guidebook became " + read);
		}

		helper.succeed();
	}

	private static boolean isOurs(Identifier id) {
		return id.getNamespace().equals(JEHomestead.MOD_ID);
	}

	private static Identifier old(Identifier id) {
		return Identifier.fromNamespaceAndPath(OldName.OLD_ID, id.getPath());
	}
}
