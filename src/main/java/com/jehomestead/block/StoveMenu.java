package com.jehomestead.block;

import java.util.stream.IntStream;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Four burners side by side, the finished food below each, and the fuel under the fire on the left. */
public class StoveMenu extends AbstractContainerMenu {
	/** The first burner. The others follow to its right. */
	public static final int BURNERS_X = 54;
	public static final int BURNER_DISTANCE = 30;
	public static final int BURNERS_Y = 22;
	public static final int RESULTS_Y = 60;
	public static final int FUEL_X = 16;
	public static final int INVENTORY_TOP = 86;
	private static final int INVENTORY_START = StoveBlockEntity.SLOTS;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int END = HOTBAR_START + 9;

	private final Container stove;
	private final ContainerData data;
	private final Level level;

	/** Used on the client, where the server fills it in. */
	public StoveMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(StoveBlockEntity.SLOTS), new SimpleContainerData(StoveBlockEntity.DATA));
	}

	public StoveMenu(int containerId, Inventory inventory, Container stove, ContainerData data) {
		super(ModBlocks.STOVE_MENU, containerId);
		checkContainerSize(stove, StoveBlockEntity.SLOTS);
		checkContainerDataCount(data, StoveBlockEntity.DATA);
		this.stove = stove;
		this.data = data;
		level = inventory.player.level();

		for (int burner = 0; burner < StoveBlockEntity.BURNERS; burner++) {
			addSlot(new InputSlot(burner, BURNERS_X + burner * BURNER_DISTANCE, BURNERS_Y, Slot.Section.INPUT, "ingredient"));
		}

		addSlot(new InputSlot(StoveBlockEntity.FUEL, FUEL_X, RESULTS_Y, Slot.Section.FUEL, "fuel"));

		for (int burner = 0; burner < StoveBlockEntity.BURNERS; burner++) {
			addSlot(new FurnaceResultSlot(inventory.player, stove, StoveBlockEntity.RESULTS + burner, BURNERS_X + burner * BURNER_DISTANCE, RESULTS_Y));
		}

		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
		addDataSlots(data);
	}

	/** How much of the fuel is left, from 0 to 1. */
	public float getFire() {
		return share(data.get(StoveBlockEntity.FIRE), data.get(StoveBlockEntity.FIRE_AT_FIRST));
	}

	/** How far the food on a burner is, from 0 to 1. */
	public float getProgress(int burner) {
		return share(data.get(StoveBlockEntity.PROGRESS + burner), data.get(StoveBlockEntity.TIME + burner));
	}

	/** Whether the food on a burner waits because there is no room below it. */
	public boolean isFull(int burner) {
		return stove.getItem(burner).getCount() > 0 && !stove.getItem(StoveBlockEntity.RESULTS + burner).isEmpty() && data.get(StoveBlockEntity.TIME + burner) == 0;
	}

	/** Whether something waits for fuel. */
	public boolean needsFuel() {
		return getFire() == 0 && stove.getItem(StoveBlockEntity.FUEL).isEmpty()
				&& IntStream.range(0, StoveBlockEntity.BURNERS).anyMatch(burner -> !stove.getItem(burner).isEmpty() && !isFull(burner));
	}

	/** Until all the food on a burner is done, if the fuel lasts. 0 if nothing is getting on. */
	public int getTicksLeft(int burner) {
		return getFire() == 0 ? 0
				: Math.max(0, stove.getItem(burner).getCount() * data.get(StoveBlockEntity.TIME + burner) - data.get(StoveBlockEntity.PROGRESS + burner));
	}

	private static float share(int part, int whole) {
		return whole == 0 ? 0 : Math.clamp((float) part / whole, 0, 1);
	}

	@Override
	public boolean stillValid(Player player) {
		return stove.stillValid(player);
	}

	/** Every stack goes on a burner of its own, so that different foods cook side by side. Dragging a stack over the burners spreads it. */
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
			moved = moveItemStackTo(stack, INVENTORY_START, END, index >= StoveBlockEntity.RESULTS);
			slot.onQuickCraft(stack, before);
		} else if (StoveBlockEntity.isFood(level, stack)) {
			moved = moveItemStackTo(stack, 0, StoveBlockEntity.BURNERS, false);
		} else if (StoveBlockEntity.isFuel(stack)) {
			moved = moveItemStackTo(stack, StoveBlockEntity.FUEL, StoveBlockEntity.FUEL + 1, false);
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
		} else {
			slot.setChanged();
		}

		slot.onTake(player, stack);
		return before;
	}

	private class InputSlot extends Slot {
		private final int slot;
		private final String name;

		InputSlot(int slot, int x, int y, Section section, String name) {
			super(stove, slot, x, y, section);
			this.slot = slot;
			this.name = name;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return slot == StoveBlockEntity.FUEL ? StoveBlockEntity.isFuel(stack) : StoveBlockEntity.isFood(level, stack);
		}

		@Override
		public Component getNarrationName() {
			return Component.translatable("narration.slot.name." + name);
		}
	}
}
