package com.jehomestead.block;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The player chooses a wood, a piece and its style: the top of a counter, or the color of a plate. Taking the result pays for it from the player's inventory. */
public class FurnitureWorkbenchMenu extends AbstractContainerMenu {
	/** Where the panel with the player's inventory starts. The screen above it looks like the block. */
	public static final int INVENTORY_TOP = 136;
	public static final int RESULT = 0;
	/** Buttons below this number are woods, then come the pieces, and then the styles. */
	public static final int PIECE_BUTTONS = 100;
	public static final int STYLE_BUTTONS = 200;
	private static final int INVENTORY_START = 1;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int END = HOTBAR_START + 9;

	private final ContainerLevelAccess access;
	private final Inventory inventory;
	private final ResultContainer results = new ResultContainer();
	private final DataSlot wood = DataSlot.standalone();
	private final DataSlot piece = DataSlot.standalone();
	private final DataSlot style = DataSlot.standalone();
	private long lastSoundTime;

	/** Used on the client, where the server fills it in. */
	public FurnitureWorkbenchMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public FurnitureWorkbenchMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
		super(ModBlocks.FURNITURE_WORKBENCH_MENU, containerId);
		this.access = access;
		this.inventory = inventory;
		// Starts with a wood that the player has.
		wood.set(Math.max(0, Counters.ALL.stream().map(counter -> inventory.countItem(counter.planks().asItem()) > 0).toList().indexOf(true)));
		addSlot(new ResultSlot());
		addDataSlot(wood);
		addDataSlot(piece);
		addDataSlot(style);
		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
		update();
	}

	public int getWood() {
		return Math.clamp(wood.get(), 0, Counters.ALL.size() - 1);
	}

	public int getPiece() {
		return Math.clamp(piece.get(), 0, Furniture.PIECES.size() - 1);
	}

	public int getStyle() {
		return Math.clamp(style.get(), 0, Furniture.PIECES.get(getPiece()).styles() - 1);
	}

	/** The chosen piece in the chosen wood. */
	public Furniture.Make getMake() {
		return Furniture.PIECES.get(getPiece()).in(getWood(), getStyle());
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button >= STYLE_BUTTONS) {
			return choose(style, button - STYLE_BUTTONS, Furniture.PIECES.get(getPiece()).styles());
		}

		return button >= PIECE_BUTTONS ? choose(piece, button - PIECE_BUTTONS, Furniture.PIECES.size()) : choose(wood, button, Counters.ALL.size());
	}

	private boolean choose(DataSlot choice, int index, int size) {
		if (index < 0 || index >= size || index == choice.get()) {
			return false;
		}

		choice.set(index);
		broadcastChanges();
		return true;
	}

	/** Runs every tick, so the result also follows what comes into the inventory. */
	@Override
	public void broadcastChanges() {
		update();
		super.broadcastChanges();
	}

	private void update() {
		results.setItem(0, getMake().affordable(inventory) ? getMake().result() : ItemStack.EMPTY);
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, ModBlocks.FURNITURE_WORKBENCH);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
		return target.container != results && super.canTakeItemForPickAll(carried, target);
	}

	/** Shift-clicking the result repeats this until something runs out. In creative mode nothing does, so there it runs once. */
	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);

		if (!slot.hasItem() || !slot.mayPickup(player)) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = index == RESULT ? moveItemStackTo(stack, INVENTORY_START, END, true)
				: index < HOTBAR_START ? moveItemStackTo(stack, HOTBAR_START, END, false)
				: moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false);

		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (index == RESULT) {
			slot.onTake(player, before);
			// Only a part of it may have fit in.
			player.drop(stack, false, Prediction.PREDICTED);

			if (player.hasInfiniteMaterials()) {
				return ItemStack.EMPTY;
			}
		} else if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return before;
	}

	private class ResultSlot extends Slot {
		ResultSlot() {
			super(results, 0, 145, 84, Section.RESULT);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return getMake().affordable(inventory);
		}

		@Override
		public void onTake(Player player, ItemStack taken) {
			taken.onCraftedBy(player, taken.getCount());
			getMake().pay(inventory);
			access.execute((level, pos) -> {
				long time = level.getGameTime();

				if (lastSoundTime != time) {
					level.playSound(null, pos, SoundEvents.VILLAGER_WORK_FLETCHER, SoundSource.BLOCKS);
					lastSoundTime = time;
				}
			});
			super.onTake(player, taken);
			update();
		}
	}
}
