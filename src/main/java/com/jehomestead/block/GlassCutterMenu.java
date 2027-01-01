package com.jehomestead.block;

import java.util.Optional;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Works like a stonecutter, but the design stays chosen when another pane is put in. */
public class GlassCutterMenu extends AbstractContainerMenu {
	/** Where the panel with the player's inventory starts. The screen above it looks like the block. */
	public static final int INVENTORY_TOP = 86;
	public static final int PANE = 0;
	public static final int RESULT = 1;
	private static final int INVENTORY_START = 2;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int END = HOTBAR_START + 9;

	private final ContainerLevelAccess access;
	private final Container panes = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			slotsChanged(this);
		}
	};
	private final ResultContainer results = new ResultContainer();
	/** The number of the chosen design, or -1. */
	private final DataSlot design = DataSlot.standalone();
	private long lastSoundTime;

	/** Used on the client, where the server fills it in. */
	public GlassCutterMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public GlassCutterMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
		super(ModBlocks.GLASS_CUTTER_MENU, containerId);
		this.access = access;
		design.set(-1);
		addSlot(new Slot(panes, 0, 20, 34, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return Windows.isPane(stack);
			}
		});
		addSlot(new ResultSlot());
		addDataSlot(design);
		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
	}

	public ItemStack getPane() {
		return slots.get(PANE).getItem();
	}

	public Optional<WindowDesign> getDesign() {
		int index = design.get();
		return index < 0 || index >= WindowDesign.values().length ? Optional.empty() : Optional.of(WindowDesign.values()[index]);
	}

	/** Buttons have the numbers of the designs. */
	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button < 0 || button >= WindowDesign.values().length || button == design.get()) {
			return false;
		}

		design.set(button);
		slotsChanged(panes);
		return true;
	}

	@Override
	public void slotsChanged(Container container) {
		results.setItem(0, getDesign().flatMap(chosen -> Windows.cut(getPane(), chosen))
				.map(window -> new ItemStack(window.block())).orElse(ItemStack.EMPTY));
		broadcastChanges();
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, ModBlocks.GLASS_CUTTER);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
		return target.container != results && super.canTakeItemForPickAll(carried, target);
	}

	/** Shift-clicking the result repeats this until the panes are used up. */
	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);

		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved;

		if (index == RESULT) {
			stack.onCraftedBy(player, stack.getCount());
			moved = moveItemStackTo(stack, INVENTORY_START, END, true);
		} else if (index == PANE) {
			moved = moveItemStackTo(stack, INVENTORY_START, END, false);
		} else if (Windows.isPane(stack)) {
			moved = moveItemStackTo(stack, PANE, PANE + 1, false);
		} else if (index < HOTBAR_START) {
			moved = moveItemStackTo(stack, HOTBAR_START, END, false);
		} else {
			moved = moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false);
		}

		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		}

		slot.setChanged();
		slot.onTake(player, stack);
		broadcastChanges();
		return before;
	}

	/** Gives the panes back. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, panes));
	}

	private class ResultSlot extends Slot {
		ResultSlot() {
			super(results, 0, 136, 57, Section.RESULT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public void onTake(Player player, ItemStack taken) {
			taken.onCraftedBy(player, taken.getCount());
			// This also puts the next window in the slot.
			panes.removeItem(0, 1);
			access.execute((level, pos) -> {
				long time = level.getGameTime();

				if (lastSoundTime != time) {
					level.playSound(null, pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS);
					lastSoundTime = time;
				}
			});
			super.onTake(player, taken);
		}
	}
}
