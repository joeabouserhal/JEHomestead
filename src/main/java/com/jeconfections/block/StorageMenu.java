package com.jeconfections.block;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.Block;

/**
 * A chest's menu with the slots in other places. Vanilla only counts players with a
 * {@link ChestMenu} when it checks whether a container is still open.
 */
public class StorageMenu extends ChestMenu {
	/** What vanilla puts above the inventory besides the rows of slots. */
	private static final int INVENTORY_GAP = 18 + 13;
	/** Between the top of the inventory's panel and its first slot. */
	private static final int PANEL_TOP = 18;

	private final StorageLayout layout;
	private final Block block;

	/** Used on the client, where the server fills it in. */
	public StorageMenu(int containerId, Inventory inventory, Block block) {
		this(containerId, inventory, new SimpleContainer(layout(block).slots()), block);
	}

	public StorageMenu(int containerId, Inventory inventory, Container container, Block block) {
		// Needed by addSlot, which the constructor of ChestMenu calls.
		this.block = block;
		layout = layout(block);
		super(ModBlocks.STORAGE_MENU, containerId, inventory, container, layout(block).rows());
	}

	private static StorageLayout layout(Block block) {
		return block instanceof StorageBlock storage ? storage.layout() : StorageLayout.DRAWERS;
	}

	public StorageLayout getLayout() {
		return layout;
	}

	/** The furniture that this belongs to. */
	public Block getBlock() {
		return block;
	}

	@Override
	protected Slot addSlot(Slot slot) {
		int index = slots.size();
		int x = slot.x + layout.inventoryLeft();
		int y = index < layout.slots()
				? layout.rowTop(index / StorageLayout.COLUMNS)
				: slot.y - layout.rows() * 18 - INVENTORY_GAP + layout.inventoryTop() + PANEL_TOP;
		return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), x, y,
				index < layout.slots() ? Slot.Section.CONTAINER : index < layout.slots() + 27 ? Slot.Section.INVENTORY : Slot.Section.HOTBAR));
	}
}
