package com.jehomestead.block;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A chest's menu with the slots in other places. Vanilla only counts players with a
 * {@link ChestMenu} when it checks whether a container is still open.
 */
public class StorageMenu extends ChestMenu {
	/** What vanilla puts above the inventory besides the rows of slots. */
	private static final int INVENTORY_GAP = 18 + 13;
	/** Between the top of the inventory's panel and its first slot. */
	private static final int PANEL_TOP = 18;

	private final Data data;

	/** Used on the client, where the server fills it in. */
	public StorageMenu(int containerId, Inventory inventory, Data data) {
		this(containerId, inventory, new SimpleContainer(data.layout().slots()), data);
	}

	public StorageMenu(int containerId, Inventory inventory, Container container, Data data) {
		// Needed by addSlot, which the constructor of ChestMenu calls.
		this.data = data;
		super(ModBlocks.STORAGE_MENU, containerId, inventory, container, data.layout().rows());
	}

	public StorageLayout getLayout() {
		return data.layout();
	}

	/** The furniture that this belongs to. */
	public BlockState getState() {
		return data.state();
	}

	@Override
	protected Slot addSlot(Slot slot) {
		StorageLayout layout = data.layout();
		int index = slots.size();
		int x = slot.x + layout.inventoryLeft();
		int y = index < layout.slots()
				? layout.rowTop(index / StorageLayout.COLUMNS)
				: slot.y - layout.rows() * 18 - INVENTORY_GAP + layout.inventoryTop() + PANEL_TOP;
		return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), x, y,
				index < layout.slots() ? Slot.Section.CONTAINER : index < layout.slots() + 27 ? Slot.Section.INVENTORY : Slot.Section.HOTBAR));
	}

	/** Tells the client which furniture to draw. */
	public record Data(BlockState state, StorageLayout layout) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Data> CODEC = StreamCodec.composite(
				Block.BLOCK_STATE_REGISTRY_STREAM_CODEC, Data::state,
				ByteBufCodecs.idMapper(index -> StorageLayout.values()[index], StorageLayout::ordinal), Data::layout,
				Data::new);
	}
}
