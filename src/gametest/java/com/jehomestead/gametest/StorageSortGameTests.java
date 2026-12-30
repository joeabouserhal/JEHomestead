package com.jehomestead.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.jehomestead.block.Chests;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageMenu;
import com.jehomestead.block.StorageTier;
import com.jehomestead.item.ModItems;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The sort button. It only moves things: nothing may get lost, doubled or changed. */
public class StorageSortGameTests {
	@GameTest
	public void sortsEveryKind(GameTestHelper helper) {
		ServerPlayer player = StorageUpgradeGameTests.player(helper);
		Random random = new Random(7);

		for (BlockState kind : StorageUpgradeGameTests.kinds()) {
			StorageUpgradeGameTests.place(helper, kind);

			// Vanilla's own chest has no button.
			for (StorageTier tier : StorageTier.values()) {
				if (tier != StorageTier.NONE) {
					StorageUpgradeGameTests.upgrade(helper, player, tier, 1, StorageUpgradeGameTests.ONE);
				} else if (kind.is(Blocks.CHEST)) {
					continue;
				}

				for (double full : new double[] {0, 0.4, 1}) {
					sort(helper, player, random, full, kind.getBlock() + " with " + tier + ", " + full + " full");
				}
			}

			StorageUpgradeGameTests.clear(helper);
		}

		player.discard();
		helper.succeed();
	}

	/** Both halves as one, so the second one is empty when everything fits in the first. */
	@GameTest
	public void sortsBothHalves(GameTestHelper helper) {
		ServerPlayer player = StorageUpgradeGameTests.player(helper);
		Random random = new Random(8);

		for (Block block : List.of(ModBlocks.FREEZER, Chests.of(StorageTier.NETHERITE).block())) {
			StorageUpgradeGameTests.join(helper, block);
			sort(helper, player, random, 0.7, "pair of " + block);
			StorageUpgradeGameTests.storage(helper, StorageUpgradeGameTests.ONE).clearContent();
			StorageUpgradeGameTests.storage(helper, StorageUpgradeGameTests.TWO).clearContent();
			StorageUpgradeGameTests.storage(helper, StorageUpgradeGameTests.ONE).setItem(3, new ItemStack(Items.APPLE, 5));
			StorageUpgradeGameTests.storage(helper, StorageUpgradeGameTests.TWO).setItem(20, new ItemStack(Items.APPLE, 60));
			StorageMenu menu = open(helper, player);
			menu.clickMenuButton(player, StorageMenu.SORT);
			helper.assertTrue(menu.getSlot(0).getItem().getCount() == 64 && menu.getSlot(1).getItem().getCount() == 1, "apples of both halves in " + block);
			player.closeContainer();
			StorageUpgradeGameTests.clear(helper);
		}

		player.discard();
		helper.succeed();
	}

	/** The same kinds next to each other, plain ones first, and full stacks before the rest. */
	@GameTest
	public void putsSimilarItemsTogether(GameTestHelper helper) {
		ServerPlayer player = StorageUpgradeGameTests.player(helper);
		helper.setBlock(StorageUpgradeGameTests.ONE, ModBlocks.FREEZER);
		Container storage = StorageUpgradeGameTests.storage(helper, StorageUpgradeGameTests.ONE);
		ItemStack named = new ItemStack(Items.OAK_PLANKS, 3);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("A"));
		storage.setItem(1, named.copy());
		storage.setItem(2, new ItemStack(Items.DIAMOND, 2));
		storage.setItem(5, new ItemStack(Items.OAK_PLANKS, 40));
		storage.setItem(6, new ItemStack(ModItems.TOMATO, 9));
		storage.setItem(9, new ItemStack(Items.SPRUCE_PLANKS, 1));
		storage.setItem(26, new ItemStack(Items.OAK_PLANKS, 50));
		StorageMenu menu = open(helper, player);
		helper.assertFalse(menu.clickMenuButton(player, 1) || menu.clickMenuButton(player, -1), "there is only one button");
		helper.assertTrue(storage.getItem(26).getCount() == 50, "other buttons do nothing");
		menu.clickMenuButton(player, StorageMenu.SORT);
		List<ItemStack> expected = List.of(new ItemStack(Items.OAK_PLANKS, 64), new ItemStack(Items.OAK_PLANKS, 26), named,
				new ItemStack(Items.SPRUCE_PLANKS, 1), new ItemStack(Items.DIAMOND, 2), new ItemStack(ModItems.TOMATO, 9), ItemStack.EMPTY);

		for (int slot = 0; slot < expected.size(); slot++) {
			helper.assertTrue(ItemStack.matches(expected.get(slot), storage.getItem(slot)), "slot " + slot + " has " + storage.getItem(slot));
		}

		player.closeContainer();
		StorageUpgradeGameTests.clear(helper);
		player.discard();
		helper.succeed();
	}

	private static StorageMenu open(GameTestHelper helper, ServerPlayer player) {
		StorageUpgradeGameTests.use(helper, player, ItemStack.EMPTY, StorageUpgradeGameTests.ONE, false);
		return (StorageMenu) player.containerMenu;
	}

	private static void sort(GameTestHelper helper, ServerPlayer player, Random random, double full, String what) {
		player.getInventory().clearContent();
		StorageMenu menu = open(helper, player);
		Container storage = menu.getContainer();

		for (int slot = 0; slot < menu.slots.size(); slot++) {
			menu.getSlot(slot).set(random.nextDouble() < full ? something(helper, random) : ItemStack.EMPTY);
		}

		ItemStack held = new ItemStack(Items.STICK, 11);
		menu.setCarried(held.copy());
		List<ItemStack> before = copy(menu, 0, storage.getContainerSize());
		List<ItemStack> inventory = copy(menu, storage.getContainerSize(), menu.slots.size());
		helper.assertTrue(menu.clickMenuButton(player, StorageMenu.SORT), "it should sort");
		List<ItemStack> after = copy(menu, 0, storage.getContainerSize());

		for (ItemStack stack : before) {
			helper.assertValueEqual(count(after, stack), count(before, stack), stack + " in " + what);
		}

		helper.assertValueEqual(after.stream().mapToInt(ItemStack::getCount).sum(), before.stream().mapToInt(ItemStack::getCount).sum(), "items in " + what);
		same(helper, inventory, copy(menu, storage.getContainerSize(), menu.slots.size()), "inventory next to " + what);
		helper.assertTrue(ItemStack.matches(held, menu.getCarried()), "what is held");

		// One stack after the other, without gaps, and each item in one place with only its last stack not full.
		for (int slot = 1; slot < after.size(); slot++) {
			ItemStack stack = after.get(slot);
			ItemStack previous = after.get(slot - 1);
			helper.assertTrue(stack.isEmpty() || !previous.isEmpty(), "gap in " + what);

			if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, previous)) {
				helper.assertTrue(previous.getCount() == previous.getMaxStackSize(), "stack that isn't full in " + what);
			} else if (!stack.isEmpty()) {
				helper.assertTrue(after.subList(0, slot).stream().noneMatch(other -> ItemStack.isSameItemSameComponents(stack, other)), stack + " is in two places in " + what);
			}
		}

		menu.clickMenuButton(player, StorageMenu.SORT);
		same(helper, after, copy(menu, 0, storage.getContainerSize()), what + " sorted twice");
		menu.setCarried(ItemStack.EMPTY);
		player.closeContainer();
	}

	/** Mostly plain items, and some that are damaged, enchanted, named or have things inside. */
	private static ItemStack something(GameTestHelper helper, Random random) {
		int kind = random.nextInt(14);

		if (kind < 9) {
			ItemStack stack = new ItemStack(List.of(Items.OAK_PLANKS, Items.STONE, Items.APPLE, Items.EGG, Items.ENDER_PEARL, Items.BUCKET, ModItems.TOMATO, ModItems.BACON, Items.WATER_BUCKET).get(kind));
			stack.setCount(1 + random.nextInt(stack.getMaxStackSize()));
			return stack;
		}

		ItemStack stack = new ItemStack(switch (kind) {
			case 9 -> Items.IRON_PICKAXE;
			case 10 -> Items.DIAMOND_SWORD;
			case 11 -> Items.SHULKER_BOX;
			case 12 -> Items.STONE;
			default -> ModBlocks.FREEZER.asItem();
		});

		switch (kind) {
			case 9 -> stack.setDamageValue(random.nextInt(4) * 10);
			case 10 -> stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 1 + random.nextInt(3));
			case 11 -> stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.GOLD_INGOT, 1 + random.nextInt(3)))));
			case 12 -> {
				stack.set(DataComponents.CUSTOM_NAME, Component.literal("Stone " + random.nextInt(2)));
				stack.setCount(1 + random.nextInt(64));
			}
			default -> stack.set(ModBlocks.STORAGE_TIER, StorageTier.values()[1 + random.nextInt(4)]);
		}

		return stack;
	}

	private static List<ItemStack> copy(StorageMenu menu, int from, int to) {
		List<ItemStack> stacks = new ArrayList<>();

		for (int slot = from; slot < to; slot++) {
			stacks.add(menu.getSlot(slot).getItem().copy());
		}

		return stacks;
	}

	private static int count(List<ItemStack> stacks, ItemStack kind) {
		return stacks.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, kind)).mapToInt(ItemStack::getCount).sum();
	}

	private static void same(GameTestHelper helper, List<ItemStack> expected, List<ItemStack> actual, String what) {
		for (int slot = 0; slot < expected.size(); slot++) {
			helper.assertTrue(ItemStack.matches(expected.get(slot), actual.get(slot)), "slot " + slot + " of the " + what + " has " + BuiltInRegistries.ITEM.getKey(actual.get(slot).getItem()));
		}
	}
}
