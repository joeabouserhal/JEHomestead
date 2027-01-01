package com.jehomestead.block;

import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The player chooses a recipe and puts in batches of it, which takes the ingredients from the player's inventory. */
public class BakersOvenMenu extends RecipeMenu {
	public static final int FUEL_X = 12;
	public static final int FUEL_Y = 112;
	/** The four places on the oven's worktop, two in each row. */
	public static final int RESULTS_X = 134;
	public static final int RESULTS_Y = 93;
	public static final int INVENTORY_TOP = 136;
	public static final int BAKE = FIRST_ACTION;
	public static final int BAKE_ALL = BAKE + 1;
	public static final int GIVE_BACK = BAKE + 2;
	private static final int NOTHING = -1;
	private static final int INVENTORY_START = BakersOvenBlockEntity.SLOTS;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int END = HOTBAR_START + 9;

	private final Container container;
	private final ContainerData data;
	/** Only on the server. */
	private final @Nullable BakersOvenBlockEntity oven;
	private final DataSlot baking = DataSlot.standalone();

	/** Used on the client, where the server fills it in. */
	public BakersOvenMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(BakersOvenBlockEntity.SLOTS), new SimpleContainerData(BakersOvenBlockEntity.DATA), null);
	}

	BakersOvenMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable BakersOvenBlockEntity oven) {
		super(ModBlocks.BAKERS_OVEN_MENU, containerId, inventory, BatchRecipe.Kind.BAKING);
		this.container = container;
		this.data = data;
		this.oven = oven;
		addSlot(new FuelSlot(container, FUEL_X, FUEL_Y));

		for (int place = 0; place < BakersOvenBlockEntity.COOLING_PLACES; place++) {
			addSlot(new FurnaceResultSlot(player, container, BakersOvenBlockEntity.RESULTS + place, RESULTS_X + place % 2 * 18, RESULTS_Y + place / 2 * 18));
		}

		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
		addDataSlots(data);
		addDataSlot(baking);
		baking.set(findBaking());

		// Starts with what is in the oven.
		if (baking.get() != NOTHING) {
			choose(baking.get());
		}
	}

	private int findBaking() {
		return oven == null || oven.getRecipe() == null ? NOTHING
				: IntStream.range(0, getRecipes().size()).filter(index -> getRecipes().get(index).id().equals(oven.getRecipe())).findFirst().orElse(NOTHING);
	}

	/** What is in the oven, or empty. */
	public ItemStack getBaking() {
		int index = baking.get();
		return index < 0 || index >= getRecipes().size() || getBatches() == 0 ? ItemStack.EMPTY : getRecipes().get(index).value().result().create();
	}

	/** How many batches are in the oven, with the one that is baking. */
	public int getBatches() {
		return data.get(BakersOvenBlockEntity.BATCHES);
	}

	/** Whether another batch of the chosen recipe can go in now. */
	public boolean canBake() {
		return !getRecipes().isEmpty() && getBatches() < BakersOvenBlockEntity.MAX_BATCHES && !isBusy() && canPay(getChosen());
	}

	/** Something else has to be finished or taken back before the chosen recipe can go in. */
	public boolean isBusy() {
		return getBatches() > 0 && baking.get() != getChosen();
	}

	/** Whether the next batch waits because there is no room for it on the worktop. */
	public boolean isFull() {
		return !getBaking().isEmpty() && !BakersOvenBlockEntity.fits(container, getBaking(), false);
	}

	/** Whether something waits for fuel. */
	public boolean needsFuel() {
		return getBatches() > 0 && getFire() == 0 && container.getItem(BakersOvenBlockEntity.FUEL).isEmpty() && !isFull();
	}

	/** Until everything is done, if the fuel lasts. 0 if nothing is getting on. */
	public int getTicksLeft() {
		return getBaking().isEmpty() || getFire() == 0 || isFull() ? 0
				: Math.max(0, getBatches() * data.get(BakersOvenBlockEntity.TIME) - data.get(BakersOvenBlockEntity.PROGRESS));
	}

	/** How much of the fuel is left, from 0 to 1. */
	public float getFire() {
		return share(BakersOvenBlockEntity.FIRE, BakersOvenBlockEntity.FIRE_AT_FIRST);
	}

	/** How far the first batch is, from 0 to 1. */
	public float getProgress() {
		return share(BakersOvenBlockEntity.PROGRESS, BakersOvenBlockEntity.TIME);
	}

	private float share(int part, int whole) {
		return data.get(whole) == 0 ? 0 : Math.clamp((float) data.get(part) / data.get(whole), 0, 1);
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (oven == null || button < FIRST_ACTION || getRecipes().isEmpty()) {
			return choose(button);
		}

		return switch (button) {
			case BAKE -> add(1);
			case BAKE_ALL -> add(Math.min(stackOfChosen(), BakersOvenBlockEntity.MAX_BATCHES));
			case GIVE_BACK -> oven.giveBack(player);
			default -> false;
		};
	}

	private boolean add(int most) {
		int added = 0;

		while (added < most && oven.add(getRecipes().get(getChosen()), player)) {
			added++;
		}

		if (added > 0) {
			player.level().playSound(null, oven.getBlockPos(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 1.2F);
		}

		return added > 0;
	}

	/** Runs every tick on the server. */
	@Override
	public void broadcastChanges() {
		if (oven != null) {
			if (!player.isSpectator()) {
				oven.giveEmpties(player);
			}

			baking.set(findBaking());
		}

		super.broadcastChanges();
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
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
			moved = moveItemStackTo(stack, INVENTORY_START, END, index >= BakersOvenBlockEntity.RESULTS);
			slot.onQuickCraft(stack, before);
		} else {
			moved = FireBlockEntity.isFuel(stack) && moveItemStackTo(stack, BakersOvenBlockEntity.FUEL, BakersOvenBlockEntity.FUEL + 1, false)
					|| (index < HOTBAR_START ? moveItemStackTo(stack, HOTBAR_START, END, false) : moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false));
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

	private static class FuelSlot extends Slot {
		FuelSlot(Container container, int x, int y) {
			super(container, BakersOvenBlockEntity.FUEL, x, y, Section.FUEL);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return FireBlockEntity.isFuel(stack);
		}

		@Override
		public Component getNarrationName() {
			return Component.translatable("narration.slot.name.fuel");
		}
	}
}
