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

/**
 * Works like a stonecutter, but the design and the trim stay chosen when other glass is put in.
 * The nugget that some trims need comes straight from the inventory.
 */
public class GlassCutterMenu extends AbstractContainerMenu {
	/** Where the panel with the player's inventory starts. The screen above it looks like the block. */
	public static final int INVENTORY_TOP = 86;
	/** Buttons have the numbers of the designs, and from this one on those of the trims. */
	public static final int TRIM_BUTTONS = 100;
	public static final int GLASS = 0;
	public static final int RESULT = 1;
	private static final int INVENTORY_START = 2;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int END = HOTBAR_START + 9;

	private final ContainerLevelAccess access;
	private final Inventory inventory;
	private final Container glass = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			slotsChanged(this);
		}
	};
	private final ResultContainer results = new ResultContainer();
	/** The number of the chosen design, or -1. */
	private final DataSlot design = DataSlot.standalone();
	private final DataSlot trim = DataSlot.standalone();
	private long lastSoundTime;

	/** Used on the client, where the server fills it in. */
	public GlassCutterMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public GlassCutterMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
		super(ModBlocks.GLASS_CUTTER_MENU, containerId);
		this.access = access;
		this.inventory = inventory;
		design.set(-1);
		addSlot(new Slot(glass, 0, 20, 27, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return Windows.isGlass(stack);
			}
		});
		addSlot(new ResultSlot());
		addDataSlot(design);
		addDataSlot(trim);
		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
	}

	public ItemStack getGlass() {
		return slots.get(GLASS).getItem();
	}

	public Optional<WindowDesign> getDesign() {
		int index = design.get();
		return index < 0 || index >= WindowDesign.values().length ? Optional.empty() : Optional.of(WindowDesign.values()[index]);
	}

	public Trim getTrim() {
		return Trim.values()[Math.clamp(trim.get(), 0, Trim.values().length - 1)];
	}

	/** What the glass becomes, even if the nugget for it is missing. */
	public ItemStack getCut() {
		return getDesign().map(chosen -> Windows.cut(getGlass(), chosen, getTrim())).orElse(ItemStack.EMPTY);
	}

	/** Glass that already has the trim keeps it for free. */
	private boolean needsNugget() {
		return getTrim().nugget() != null && Trim.of(getGlass()) != getTrim() && !inventory.player.hasInfiniteMaterials();
	}

	private boolean isNugget(ItemStack stack) {
		return stack.is(getTrim().nugget());
	}

	public boolean isNuggetMissing() {
		return needsNugget() && Payment.owned(inventory, this::isNugget) == 0;
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		return button >= TRIM_BUTTONS ? choose(trim, button - TRIM_BUTTONS, Trim.values().length) : choose(design, button, WindowDesign.values().length);
	}

	private boolean choose(DataSlot choice, int index, int size) {
		if (index < 0 || index >= size || index == choice.get()) {
			return false;
		}

		choice.set(index);
		broadcastChanges();
		return true;
	}

	@Override
	public void slotsChanged(Container container) {
		broadcastChanges();
	}

	/** Runs every tick, so the result also follows the nuggets in the inventory. */
	@Override
	public void broadcastChanges() {
		update();
		super.broadcastChanges();
	}

	private void update() {
		results.setItem(0, isNuggetMissing() ? ItemStack.EMPTY : getCut());
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, ModBlocks.GLASS_CUTTER);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
		return target.container != results && super.canTakeItemForPickAll(carried, target);
	}

	/** Shift-clicking the result repeats this until the glass or the nuggets are used up. */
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
		} else if (index == GLASS) {
			moved = moveItemStackTo(stack, INVENTORY_START, END, false);
		} else if (Windows.isGlass(stack)) {
			moved = moveItemStackTo(stack, GLASS, GLASS + 1, false);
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

	/** Gives the glass back. */
	@Override
	public void removed(Player player) {
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, glass));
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

			if (needsNugget()) {
				Payment.take(inventory.getNonEquipmentItems(), GlassCutterMenu.this::isNugget, 1);
				inventory.setChanged();
			}

			// This also puts the next window in the slot.
			glass.removeItem(0, 1);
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
