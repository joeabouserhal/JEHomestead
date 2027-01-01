package com.jehomestead.block;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

/**
 * Four smokers over one fire: every burner cooks its own food, and one piece of fuel heats all of them.
 *
 * <p>Vanilla's class can only cook one food, so the cooking is done here.
 */
public class StoveBlockEntity extends FireBlockEntity {
	public static final int BURNERS = 4;
	/** The first slots are the burners. The finished food of each comes after the fuel, in the same order. */
	public static final int FUEL = BURNERS;
	public static final int RESULTS = FUEL + 1;
	public static final int SLOTS = RESULTS + BURNERS;
	/** What the menu needs to know after the fire: the progress and the time of each burner. */
	static final int PROGRESS = FIRE_DATA;
	static final int TIME = PROGRESS + BURNERS;
	static final int DATA = TIME + BURNERS;

	private static final int[] BURNER_SLOTS = {0, 1, 2, 3};
	private static final int[] FUEL_SLOTS = {FUEL};
	private static final int[] LOWER_SLOTS = {5, 6, 7, 8, FUEL};
	/** Without fire, food cools down this much faster than it cooks. */
	private static final int COOLING = 2;

	/** What clients see in the pans. */
	private Item[] shown = new Item[0];
	/** Each only remembers its last recipe, so every burner has its own. */
	private final List<RecipeManager.CachedCheck<SingleRecipeInput, SmokingRecipe>> recipes =
			Stream.generate(() -> RecipeManager.createCheck(RecipeType.SMOKING)).limit(BURNERS).toList();

	public StoveBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.STOVE_ENTITY, pos, state, SLOTS, FUEL, DATA, "stove");
	}

	public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
		boolean burned = stove.burnDown();

		List<@Nullable RecipeHolder<SmokingRecipe>> next = Arrays.stream(BURNER_SLOTS).mapToObj(burner -> stove.nextRecipe(level, burner)).toList();

		if (stove.data[FIRE] == 0 && next.stream().anyMatch(recipe -> recipe != null)) {
			stove.lightFire(level, pos, PROGRESS, BURNERS);
		}

		boolean burns = stove.data[FIRE] > 0;
		boolean changed = burned || burns;
		boolean finished = false;

		for (int burner = 0; burner < BURNERS; burner++) {
			RecipeHolder<SmokingRecipe> recipe = next.get(burner);
			int progress = stove.data[PROGRESS + burner];
			// None tells the menu that what is there can't cook now.
			stove.data[TIME + burner] = recipe == null ? 0 : stove.cookingTime(recipe.value());

			if (recipe == null) {
				stove.data[PROGRESS + burner] = 0;
			} else if (burns) {
				stove.data[PROGRESS + burner] = progress + 1;

				if (progress + 1 >= stove.data[TIME + burner]) {
					stove.data[PROGRESS + burner] = 0;
					stove.finish(burner, recipe);
					finished = true;
				}
			} else {
				stove.data[PROGRESS + burner] = Math.max(0, progress - COOLING);
			}

			changed |= progress != stove.data[PROGRESS + burner];
		}

		// Someone has to come, for the food or to make room for more.
		if (finished && Arrays.stream(BURNER_SLOTS).allMatch(burner -> stove.nextRecipe(level, burner) == null)) {
			level.playSound(null, pos, ModBlocks.DONE_SOUND, SoundSource.BLOCKS);
		}

		state = setLit(level, pos, state, burns);
		Item[] shown = stove.currentFood();

		if (!Arrays.equals(shown, stove.shown)) {
			stove.shown = shown;
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}

		if (changed) {
			setChanged(level, pos, state);
		}
	}

	/** What a burner would cook now, or null if there is nothing to cook or no room for more of it. */
	private @Nullable RecipeHolder<SmokingRecipe> nextRecipe(ServerLevel level, int burner) {
		if (items.get(burner).isEmpty()) {
			return null;
		}

		SingleRecipeInput input = new SingleRecipeInput(items.get(burner));
		return recipes.get(burner).getRecipeFor(input, level).filter(recipe -> fits(burner, recipe.value().assemble(input))).orElse(null);
	}

	private boolean fits(int burner, ItemStack food) {
		ItemStack result = items.get(RESULTS + burner);
		return !food.isEmpty() && (result.isEmpty() || ItemStack.isSameItemSameComponents(result, food)
				&& result.getCount() + food.getCount() <= getMaxStackSize(result));
	}

	private void finish(int burner, RecipeHolder<SmokingRecipe> recipe) {
		ItemStack input = items.get(burner);
		ItemStack food = recipe.value().assemble(new SingleRecipeInput(input));
		ItemStack result = items.get(RESULTS + burner);

		if (result.isEmpty()) {
			items.set(RESULTS + burner, food.copy());
		} else {
			result.grow(food.getCount());
		}

		input.shrink(1);
		setRecipeUsed(recipe);
	}

	private int cookingTime(AbstractCookingRecipe recipe) {
		return (int) Math.ceil(recipe.cookingTime() / speed);
	}

	/** What lies in the pan on a burner: the food that is cooking, or else what is done. */
	public ItemStack getFood(int burner) {
		return items.get(burner).isEmpty() ? items.get(RESULTS + burner) : items.get(burner);
	}

	private Item[] currentFood() {
		return Arrays.stream(BURNER_SLOTS).mapToObj(burner -> getFood(burner).getItem()).toArray(Item[]::new);
	}

	static boolean isFood(@Nullable Level level, ItemStack stack) {
		return level != null && level.recipeAccess().propertySet(RecipePropertySet.SMOKER_INPUT).test(stack);
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new StoveMenu(containerId, inventory, this, menuData());
	}

	/** Another food on a burner starts over. */
	@Override
	public void setItem(int slot, ItemStack stack) {
		if (slot < BURNERS && (stack.isEmpty() || !ItemStack.isSameItemSameComponents(items.get(slot), stack))) {
			data[PROGRESS + slot] = 0;
		}

		items.set(slot, stack);
		stack.limitSize(getMaxStackSize(stack));
		setChanged();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot < BURNERS ? isFood(level, stack) : slot == FUEL && isFuel(stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (side) {
			case UP -> BURNER_SLOTS;
			case DOWN -> LOWER_SLOTS;
			default -> FUEL_SLOTS;
		};
	}

	/** Hoppers spread food over the burners, so that all of them cook. */
	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return canPlaceItem(slot, stack) && (slot >= BURNERS || slot == BlenderBlockEntity.emptiestSlot(items.subList(0, BURNERS), stack));
	}

	/** Of the fuel, only empty buckets are taken out. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= RESULTS || slot == FUEL && stack.is(ItemTags.FURNACE_FUEL_BOTTOM_TAKEABLE);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		shown = currentFood();
	}
}
