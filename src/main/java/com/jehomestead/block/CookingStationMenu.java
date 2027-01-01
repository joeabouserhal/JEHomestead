package com.jehomestead.block;

import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Makes the chosen dish at once, from food in the player's inventory. */
public class CookingStationMenu extends RecipeMenu {
	/** Where the panel with the player's inventory starts. The screen above it looks like the block. */
	public static final int INVENTORY_TOP = 118;
	public static final int MAKE = FIRST_ACTION;
	public static final int MAKE_ALL = MAKE + 1;
	private static final int HOTBAR_START = 27;
	private static final int END = HOTBAR_START + 9;

	private final ContainerLevelAccess access;

	/** Used on the client, where the server fills it in. */
	public CookingStationMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public CookingStationMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
		super(ModBlocks.COOKING_STATION_MENU, containerId, inventory, BatchRecipe.Kind.COOKING);
		this.access = access;
		addStandardInventorySlots(inventory, 8, INVENTORY_TOP + 18);
	}

	/** Whether there is enough for the chosen dish. */
	public boolean canMake() {
		return !getRecipes().isEmpty() && canPay(getChosen());
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		return switch (button) {
			case MAKE -> make(1);
			case MAKE_ALL -> make(stackOfChosen());
			default -> choose(button);
		};
	}

	private boolean make(int most) {
		// Only on the server.
		return access.evaluate((level, pos) -> {
			int made = 0;

			while (made < most && canMake() && make(getRecipes().get(getChosen()), made == 0)) {
				made++;
			}

			if (made > 0) {
				level.playSound(null, pos, SoundEvents.VILLAGER_WORK_BUTCHER, SoundSource.BLOCKS, 0.5F, 1.2F);
			}

			return made > 0;
		}, false);
	}

	/** @param spill whether the dish may fall on the ground when the inventory is full. Otherwise it isn't made. */
	private boolean make(RecipeHolder<BatchRecipe> recipe, boolean spill) {
		Inventory inventory = player.getInventory();
		List<ItemStack> ingredients = player.hasInfiniteMaterials() ? List.of()
				: Payment.pay(inventory, recipe.value()).map(Payment.Paid::ingredients).orElseThrow();
		ItemStack dish = recipe.value().result().create();
		List<ItemStack> remains = Payment.remains(ingredients, recipe.value());

		if (!spill && !hasRoom(inventory, dish, remains)) {
			ingredients.forEach(stack -> inventory.placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
			return false;
		}

		dish.onCraftedBy(player, dish.getCount());
		player.triggerRecipeCrafted(recipe, ingredients);
		inventory.placeItemBackInInventory(dish, Prediction.SERVER_ONLY);
		remains.forEach(stack -> inventory.placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
		return true;
	}

	private static boolean hasRoom(Inventory inventory, ItemStack dish, List<ItemStack> remains) {
		SimpleContainer copy = new SimpleContainer(inventory.getNonEquipmentItems().stream().map(ItemStack::copy).toArray(ItemStack[]::new));
		return Stream.concat(Stream.of(dish), remains.stream()).allMatch(stack -> copy.addItem(stack).isEmpty());
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, ModBlocks.COOKING_STATION);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);

		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();

		if (index < HOTBAR_START ? !moveItemStackTo(stack, HOTBAR_START, END, false) : !moveItemStackTo(stack, 0, HOTBAR_START, false)) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return before;
	}
}
