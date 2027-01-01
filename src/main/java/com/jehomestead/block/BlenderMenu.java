package com.jehomestead.block;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Three fruits over a bottle, and the finished drinks next to them. */
public class BlenderMenu extends AbstractContainerMenu {
	/** Where the panel with the player's inventory starts. The screen above it looks like the block. */
	public static final int INVENTORY_TOP = 86;
	private static final int INVENTORY_START = BlenderBlockEntity.SLOTS;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int END = HOTBAR_START + 9;

	private final Container blender;
	private final ContainerData data;

	/** Used on the client, where the server fills it in. */
	public BlenderMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(BlenderBlockEntity.SLOTS), new SimpleContainerData(1));
	}

	public BlenderMenu(int containerId, Inventory inventory, Container blender, ContainerData data) {
		super(ModBlocks.BLENDER_MENU, containerId);
		checkContainerSize(blender, BlenderBlockEntity.SLOTS);
		checkContainerDataCount(data, 1);
		this.blender = blender;
		this.data = data;

		for (int slot = 0; slot < BlenderBlockEntity.FRUITS; slot++) {
			addSlot(new BlenderSlot(blender, slot, 24 + slot * 18, 23, Slot.Section.INPUT, "ingredient"));
		}

		addSlot(new BlenderSlot(blender, BlenderBlockEntity.BOTTLE, 42, 58, Slot.Section.SECOND_INPUT, "bottle"));
		addSlot(new BlenderSlot(blender, BlenderBlockEntity.RESULT, 138, 42, Slot.Section.RESULT, "result"));
		addDataSlots(data);
		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
	}

	/** From 0 to 1. */
	public float getProgress() {
		return Math.clamp((float) data.get(0) / BlenderBlockEntity.BLENDING_TIME, 0, 1);
	}

	@Override
	public boolean stillValid(Player player) {
		return blender.stillValid(player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);

		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved;

		if (index < INVENTORY_START) {
			moved = moveItemStackTo(stack, INVENTORY_START, END, true);
		} else if (stack.is(BlenderBlockEntity.BLENDABLE)) {
			moved = spreadFruit(stack);
		} else if (stack.is(Items.GLASS_BOTTLE)) {
			moved = moveItemStackTo(stack, BlenderBlockEntity.BOTTLE, BlenderBlockEntity.BOTTLE + 1, false);
		} else if (index < HOTBAR_START) {
			moved = moveItemStackTo(stack, HOTBAR_START, END, false);
		} else {
			moved = moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false);
		}

		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, before);
		} else {
			slot.setChanged();
		}

		slot.onTake(player, before.copyWithCount(before.getCount() - stack.getCount()));
		// Everything that fits has moved already, so there is no need to try again.
		return ItemStack.EMPTY;
	}

	/** Shares the fruit between the slots, so that a stack of oranges can be blended right away. */
	private boolean spreadFruit(ItemStack stack) {
		boolean moved = false;

		while (!stack.isEmpty()) {
			int target = BlenderBlockEntity.emptiestSlot(getItems().subList(0, BlenderBlockEntity.FRUITS), stack);

			if (target < 0) {
				break;
			}

			Slot slot = slots.get(target);
			ItemStack one = stack.split(1);

			if (slot.hasItem()) {
				slot.getItem().grow(1);
				slot.setChanged();
			} else {
				slot.setByPlayer(one);
			}

			moved = true;
		}

		return moved;
	}

	private static class BlenderSlot extends Slot {
		private static final Identifier EMPTY_BOTTLE = Identifier.withDefaultNamespace("container/slot/potion");

		private final int slot;
		private final String name;

		BlenderSlot(Container container, int slot, int x, int y, Section section, String name) {
			super(container, slot, x, y, section);
			this.slot = slot;
			this.name = name;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return switch (slot) {
				case BlenderBlockEntity.BOTTLE -> stack.is(Items.GLASS_BOTTLE);
				case BlenderBlockEntity.RESULT -> false;
				default -> stack.is(BlenderBlockEntity.BLENDABLE);
			};
		}

		@Override
		public void onTake(Player player, ItemStack taken) {
			if (slot == BlenderBlockEntity.RESULT) {
				taken.onCraftedBy(player, taken.getCount());
			}

			super.onTake(player, taken);
		}

		@Override
		public Identifier getNoItemIcon() {
			return slot == BlenderBlockEntity.BOTTLE ? EMPTY_BOTTLE : super.getNoItemIcon();
		}

		@Override
		public Component getNarrationName() {
			return slot == BlenderBlockEntity.BOTTLE ? Component.translatable(Items.GLASS_BOTTLE.getDescriptionId()) : Component.translatable("narration.slot.name." + name);
		}
	}
}
