package com.jehomestead.block;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.jehomestead.recipe.BatchRecipe;
import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Bakes one batch after another of the same recipe. Players put them in with the menu, which takes the ingredients
 * from their inventory. The ingredients stay here until their batch is done, so they can be given back.
 */
public class BakersOvenBlockEntity extends FireBlockEntity {
	public static final int FUEL = 0;
	/** Finished goods, which cool on the worktop. */
	public static final int RESULTS = 1;
	public static final int COOLING_PLACES = 4;
	public static final int SLOTS = RESULTS + COOLING_PLACES;
	/** How many can be in line, with the one over the fire. */
	public static final int MAX_BATCHES = 64;
	/** What the menu needs to know after the fire: the progress and the time of the batch that is baking, and how many there are. */
	static final int PROGRESS = FIRE_DATA;
	static final int TIME = PROGRESS + 1;
	static final int BATCHES = TIME + 1;
	static final int DATA = BATCHES + 1;

	private static final int[] NO_SLOTS = {};
	private static final int[] FUEL_SLOTS = {FUEL};
	private static final int[] LOWER_SLOTS = {1, 2, 3, 4, FUEL};
	/** Without fire, a batch cools down this much faster than it bakes. */
	private static final int COOLING = 2;
	private static final Codec<List<List<ItemStack>>> BATCHES_CODEC = ItemStack.CODEC.listOf().listOf();
	private static final String RECIPE_KEY = "recipe";
	private static final String GOOD_KEY = "baking";
	private static final String BATCHES_KEY = "batches";
	private static final String EMPTIES_KEY = "empties";
	private static final String EXPERIENCE_KEY = "experience";

	private @Nullable ResourceKey<Recipe<?>> recipe;
	/** What the recipe makes, for clients, which see it through the window. */
	private ItemStack good = ItemStack.EMPTY;
	/** The ingredients of each batch, which are none in creative mode. The first one is baking. */
	private final List<List<ItemStack>> batches = new ArrayList<>();
	/** Buckets, bottles and unneeded pieces of food that wait for the next player who opens the menu. */
	private final List<ItemStack> empties = new ArrayList<>();
	private float experience;
	/** What clients see. */
	private List<ItemStack> shown = List.of();

	BakersOvenBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.BAKERS_OVEN_ENTITY, pos, state, SLOTS, FUEL, DATA, "oven");
	}

	public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, BakersOvenBlockEntity oven) {
		boolean burned = oven.burnDown();
		RecipeHolder<BatchRecipe> recipe = oven.findRecipe(level);
		boolean ready = recipe != null && fits(oven, recipe.value().result().create(), false);

		if (ready && oven.data[FIRE] == 0) {
			oven.lightFire(level, pos, PROGRESS, 1);
		}

		boolean burns = oven.data[FIRE] > 0;
		int progress = oven.data[PROGRESS];

		if (recipe == null) {
			oven.data[PROGRESS] = 0;
		} else if (burns && ready) {
			oven.data[TIME] = Mth.ceil(recipe.value().time() / oven.speed);
			oven.data[PROGRESS] = progress + 1;

			if (progress + 1 >= oven.data[TIME]) {
				oven.finish(recipe);
			}
		} else if (!burns) {
			oven.data[PROGRESS] = Math.max(0, progress - COOLING);
		}

		state = setLit(level, pos, state, burns);
		oven.showGoods();

		if (burned || burns || progress != oven.data[PROGRESS]) {
			setChanged(level, pos, state);
		}
	}

	private @Nullable RecipeHolder<BatchRecipe> findRecipe(ServerLevel level) {
		return batches.isEmpty() || recipe == null ? null : level.recipeAccess().byKey(recipe).flatMap(BatchRecipe::cast).orElse(null);
	}

	/** @param add whether to put it there too, if there is room for all of it */
	static boolean fits(Container worktop, ItemStack result, boolean add) {
		int left = result.getCount();

		for (int slot = RESULTS; slot < SLOTS && left > 0; slot++) {
			ItemStack there = worktop.getItem(slot);

			if (there.isEmpty() || ItemStack.isSameItemSameComponents(there, result)) {
				int added = Math.min(left, worktop.getMaxStackSize(result) - there.getCount());

				if (add && added > 0) {
					worktop.setItem(slot, result.copyWithCount(there.getCount() + added));
				}

				left -= Math.max(0, added);
			}
		}

		return left <= 0;
	}

	private void finish(RecipeHolder<BatchRecipe> recipe) {
		ItemStack result = recipe.value().result().create();
		fits(this, result, true);
		experience += recipe.value().experience();
		setRecipeUsed(recipe);

		empties.addAll(Payment.remains(batches.removeFirst(), recipe.value()));
		data[PROGRESS] = 0;
		data[BATCHES] = batches.size();
		forgetFinishedRecipe();

		// Someone has to come, for the food or to make room for more.
		if (batches.isEmpty() || !fits(this, result, false)) {
			level.playSound(null, worldPosition, ModBlocks.DONE_SOUND, SoundSource.BLOCKS);
		}
	}

	private void forgetFinishedRecipe() {
		if (batches.isEmpty()) {
			recipe = null;
			good = ItemStack.EMPTY;
		}
	}

	/** Only the same recipe can follow, until the oven is empty. */
	public boolean canAdd(RecipeHolder<BatchRecipe> added) {
		return batches.size() < MAX_BATCHES && (batches.isEmpty() || added.id().equals(recipe));
	}

	/** Takes the ingredients of one batch from the player. Creative mode is free. */
	public boolean add(RecipeHolder<BatchRecipe> added, Player player) {
		if (!canAdd(added)) {
			return false;
		}

		Optional<List<ItemStack>> ingredients = player.hasInfiniteMaterials() ? Optional.of(List.of())
				: Payment.pay(player.getInventory(), added.value()).map(Payment.Paid::ingredients);

		if (ingredients.isEmpty()) {
			return false;
		}

		recipe = added.id();
		good = added.value().result().create();
		batches.add(ingredients.get());
		changed();
		return true;
	}

	/** Returns the ingredients of every batch that hasn't started. */
	public boolean giveBack(Player player) {
		int started = data[PROGRESS] > 0 ? 1 : 0;

		if (batches.size() <= started) {
			return false;
		}

		while (batches.size() > started) {
			batches.removeLast().forEach(stack -> player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
		}

		forgetFinishedRecipe();
		changed();
		return true;
	}

	/** Gives the buckets, bottles and leftovers of finished batches to a player who has the menu open. */
	void giveEmpties(Player player) {
		if (!empties.isEmpty()) {
			empties.forEach(stack -> player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY));
			empties.clear();
			setChanged();
		}
	}

	private void changed() {
		data[BATCHES] = batches.size();
		setChanged();
	}

	/** Tells clients when they would see something else. */
	private void showGoods() {
		List<ItemStack> now = IntStream.range(0, COOLING_PLACES + 1)
				.mapToObj(place -> place < COOLING_PLACES ? getCooling(place).copyWithCount(1) : good.copyWithCount(1)).toList();

		if (!ItemStack.listMatches(now, shown)) {
			shown = now;
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** What is baking, or empty. */
	public ItemStack getGood() {
		return good;
	}

	public @Nullable ResourceKey<Recipe<?>> getRecipe() {
		return recipe;
	}

	/** What cools on one of the places on the worktop. */
	public ItemStack getCooling(int place) {
		return items.get(RESULTS + place);
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new BakersOvenMenu(containerId, inventory, this, menuData(), this);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		stack.limitSize(getMaxStackSize(stack));
		setChanged();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return slot == FUEL && isFuel(stack);
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (side) {
			case UP -> NO_SLOTS;
			case DOWN -> LOWER_SLOTS;
			default -> FUEL_SLOTS;
		};
	}

	/** Of the fuel, only empty buckets are taken out. */
	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot >= RESULTS || stack.is(ItemTags.FURNACE_FUEL_BOTTOM_TAKEABLE);
	}

	/** Vanilla only counts the experience of its own recipes. */
	@Override
	public List<RecipeHolder<?>> getRecipesToAwardAndPopExperience(ServerLevel level, Vec3 position) {
		int whole = Mth.floor(experience);
		ExperienceOrb.award(level, position, whole + (level.getRandom().nextFloat() < experience - whole ? 1 : 0));
		experience = 0;
		return super.getRecipesToAwardAndPopExperience(level, position);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);

		if (level != null) {
			// Up to a stack of everything is waiting, so it drops as stacks and not one by one.
			SimpleContainer ingredients = new SimpleContainer(batches.stream().mapToInt(List::size).sum());
			batches.forEach(batch -> batch.forEach(ingredients::addItem));
			Containers.dropContents(level, pos, ingredients);
			empties.forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
			batches.clear();
			empties.clear();
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		recipe = input.read(RECIPE_KEY, Recipe.KEY_CODEC).orElse(null);
		good = input.read(GOOD_KEY, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		batches.clear();
		input.read(BATCHES_KEY, BATCHES_CODEC).ifPresent(batches::addAll);
		empties.clear();
		input.read(EMPTIES_KEY, ItemStack.CODEC.listOf()).ifPresent(empties::addAll);
		experience = input.getFloatOr(EXPERIENCE_KEY, 0);
		data[BATCHES] = batches.size();
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);

		if (recipe != null) {
			output.store(RECIPE_KEY, Recipe.KEY_CODEC, recipe);
		}

		output.store(GOOD_KEY, ItemStack.OPTIONAL_CODEC, good);
		output.store(BATCHES_KEY, BATCHES_CODEC, batches);
		output.store(EMPTIES_KEY, ItemStack.CODEC.listOf(), empties);
		output.putFloat(EXPERIENCE_KEY, experience);
	}
}
