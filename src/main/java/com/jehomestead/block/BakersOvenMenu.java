package com.jehomestead.block;

import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.jehomestead.recipe.BakingRecipe;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** The player chooses a recipe and puts batches of it in the oven, which takes the ingredients from the player's inventory. */
public class BakersOvenMenu extends AbstractContainerMenu {
	public static final int FUEL_X = 12;
	public static final int FUEL_Y = 112;
	/** The four places on the worktop, two in each row. */
	public static final int RESULTS_X = 134;
	public static final int RESULTS_Y = 93;
	public static final int INVENTORY_TOP = 136;
	/** Buttons below these numbers are recipes. */
	public static final int BAKE = 1000;
	public static final int BAKE_ALL = 1001;
	public static final int GIVE_BACK = 1002;
	private static final int NOTHING = -1;
	private static final int INVENTORY_START = BakersOvenBlockEntity.SLOTS;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int END = HOTBAR_START + 9;

	private final Container container;
	private final ContainerData data;
	/** Only on the server. */
	private final @Nullable BakersOvenBlockEntity oven;
	private final Player player;
	private final List<RecipeHolder<BakingRecipe>> recipes;
	private final DataSlot chosen = DataSlot.standalone();
	private final DataSlot baking = DataSlot.standalone();

	/** Used on the client, where the server fills it in. */
	public BakersOvenMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, new SimpleContainer(BakersOvenBlockEntity.SLOTS), new SimpleContainerData(BakersOvenBlockEntity.DATA), null);
	}

	BakersOvenMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable BakersOvenBlockEntity oven) {
		super(ModBlocks.BAKERS_OVEN_MENU, containerId);
		this.container = container;
		this.data = data;
		this.oven = oven;
		player = inventory.player;
		recipes = BakingRecipe.all(player.level());
		addSlot(new FuelSlot(container));

		for (int place = 0; place < BakersOvenBlockEntity.COOLING_PLACES; place++) {
			addSlot(new FurnaceResultSlot(player, container, BakersOvenBlockEntity.RESULTS + place, RESULTS_X + place % 2 * 18, RESULTS_Y + place / 2 * 18));
		}

		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
		addDataSlots(data);
		addDataSlot(chosen);
		addDataSlot(baking);
		baking.set(findBaking());
		// Starts with what is in the oven, or else with something that the player can bake.
		chosen.set(Math.max(0, baking.get() != NOTHING ? baking.get()
				: IntStream.range(0, recipes.size()).filter(this::canPay).findFirst().orElse(0)));
	}

	private int findBaking() {
		return oven == null || oven.getRecipe() == null ? NOTHING
				: IntStream.range(0, recipes.size()).filter(index -> recipes.get(index).id().equals(oven.getRecipe())).findFirst().orElse(NOTHING);
	}

	public List<RecipeHolder<BakingRecipe>> getRecipes() {
		return recipes;
	}

	/** The number of the chosen recipe. */
	public int getChosen() {
		return Math.clamp(chosen.get(), 0, Math.max(0, recipes.size() - 1));
	}

	/** What is in the oven, or empty. */
	public ItemStack getBaking() {
		int index = baking.get();
		return index < 0 || index >= recipes.size() || getBatches() == 0 ? ItemStack.EMPTY : recipes.get(index).value().result().create();
	}

	/** How many batches are in the oven, with the one that is baking. */
	public int getBatches() {
		return data.get(BakersOvenBlockEntity.BATCHES);
	}

	public boolean canPay(int recipe) {
		return player.hasInfiniteMaterials() || Payment.canPay(player.getInventory(), recipes.get(recipe).value());
	}

	/** Whether another batch of the chosen recipe can go in now. */
	public boolean canBake() {
		return !recipes.isEmpty() && getBatches() < BakersOvenBlockEntity.MAX_BATCHES
				&& (getBatches() == 0 || baking.get() == getChosen()) && canPay(getChosen());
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
		if (button >= 0 && button < Math.min(BAKE, recipes.size())) {
			chosen.set(button);
			return true;
		}

		if (oven == null || recipes.isEmpty()) {
			return false;
		}

		return switch (button) {
			case BAKE -> bake(1);
			case BAKE_ALL -> bake(BakersOvenBlockEntity.MAX_BATCHES);
			case GIVE_BACK -> oven.giveBack(player);
			default -> false;
		};
	}

	private boolean bake(int most) {
		int added = 0;

		while (added < most && oven.add(recipes.get(getChosen()), player)) {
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
		FuelSlot(Container container) {
			super(container, BakersOvenBlockEntity.FUEL, FUEL_X, FUEL_Y, Section.FUEL);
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
