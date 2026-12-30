package com.jehomestead.block;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A chest's menu with the slots in other places. Vanilla only counts players with a
 * {@link ChestMenu} when it checks whether a container is still open.
 */
public class StorageMenu extends ChestMenu {
	/** The only button. */
	public static final int SORT = 0;
	/** What vanilla puts above the inventory besides the rows of slots. */
	private static final int INVENTORY_GAP = 18 + 13;
	/** Between the top of the inventory's panel and its first slot. */
	private static final int PANEL_TOP = 18;

	private final Data data;
	private final StorageGrid grid;

	/** Used on the client, where the server fills it in. */
	public StorageMenu(int containerId, Inventory inventory, Data data) {
		this(containerId, inventory, new SimpleContainer(data.slots()), data);
	}

	public StorageMenu(int containerId, Inventory inventory, Container container, Data data) {
		// Needed by addSlot, which the constructor of ChestMenu calls.
		this.data = data;
		grid = StorageGrid.of(data.layout(), data.tier(), data.slots());
		super(ModBlocks.STORAGE_MENU, containerId, inventory, container, getRowCount(data));
	}

	public StorageLayout getLayout() {
		return data.layout();
	}

	/** The furniture that this belongs to. */
	public BlockState getState() {
		return data.state();
	}

	public StorageTier getTier() {
		return data.tier();
	}

	/** Without the player's inventory. */
	public int getSlotCount() {
		return data.slots();
	}

	/** In a window with enough room. The screen arranges the slots differently in a small one. */
	public StorageGrid getGrid() {
		return grid;
	}

	/** Sorts the storage, with both halves as one. The player's inventory stays as it is. */
	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button != SORT) {
			return false;
		}

		StorageSorter.sort(getContainer());
		return true;
	}

	@Override
	protected Slot addSlot(Slot slot) {
		int index = slots.size();
		boolean inside = index < data.slots();
		int x = inside ? grid.columnLeft(index) : slot.x + grid.inventoryLeft();
		int y = inside ? grid.rowTop(index / grid.columns()) : slot.y - getRowCount(data) * 18 - INVENTORY_GAP + grid.inventoryTop(grid.rows()) + PANEL_TOP;
		return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), x, y,
				inside ? Slot.Section.CONTAINER : index < data.slots() + 27 ? Slot.Section.INVENTORY : Slot.Section.HOTBAR));
	}

	/** How many rows vanilla counts. It always puts nine slots in one. */
	private static int getRowCount(Data data) {
		return data.slots() / 9;
	}

	/** Tells the client which furniture to draw. */
	public record Data(BlockState state, StorageLayout layout, StorageTier tier, int slots) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Data> CODEC = StreamCodec.composite(
				Block.BLOCK_STATE_REGISTRY_STREAM_CODEC, Data::state,
				ByteBufCodecs.idMapper(index -> StorageLayout.values()[index], StorageLayout::ordinal), Data::layout,
				StorageTier.STREAM_CODEC, Data::tier,
				ByteBufCodecs.VAR_INT, Data::slots,
				Data::new);
	}
}
