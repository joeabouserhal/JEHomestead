package com.jehomestead.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.jehomestead.JEHomestead;
import com.jehomestead.recipe.BlendingInput;
import com.jehomestead.recipe.BlendingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Holds three fruits or scoops of ice cream, glass bottles and the finished drinks, and does the blending. */
public class BlenderBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	/** Fruit and scoops of ice cream. */
	public static final TagKey<Item> BLENDABLE = TagKey.create(Registries.ITEM, JEHomestead.id("blendable"));
	public static final TagKey<Item> BLENDABLE_FRUIT = TagKey.create(Registries.ITEM, JEHomestead.id("blendable_fruit"));
	public static final TagKey<Item> ICE_CREAM = TagKey.create(Registries.ITEM, JEHomestead.id("ice_cream"));

	/** The first slots are for fruit. */
	public static final int FRUITS = BlendingRecipe.FRUITS;
	public static final int BOTTLE = FRUITS;
	public static final int RESULT = FRUITS + 1;
	public static final int SLOTS = FRUITS + 2;
	/** How many ticks one drink takes. */
	public static final int BLENDING_TIME = 100;

	private static final int[] FRUIT_SLOTS = {0, 1, 2};
	private static final int[] BOTTLE_SLOTS = {BOTTLE};
	private static final int[] RESULT_SLOTS = {RESULT};
	/** The sound is a little longer than this, so it doesn't stop in between. */
	private static final int SOUND_INTERVAL = 20;
	private static final String PROGRESS_KEY = "progress";

	private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
	/** The fruit that clients see and that the progress belongs to. */
	private Item[] mix = emptyMix();
	private int progress;

	/** Sends the progress to players who have the menu open. */
	private final ContainerData data = new ContainerData() {
		@Override
		public int get(int index) {
			return progress;
		}

		@Override
		public void set(int index, int value) {
			progress = value;
		}

		@Override
		public int getCount() {
			return 1;
		}
	};

	public BlenderBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlocks.BLENDER_ENTITY, pos, state);
	}

	private static Item[] emptyMix() {
		Item[] mix = new Item[FRUITS];
		Arrays.fill(mix, Items.AIR);
		return mix;
	}

	private Item[] currentMix() {
		return items.stream().limit(FRUITS).map(ItemStack::getItem).toArray(Item[]::new);
	}

	public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, BlenderBlockEntity blender) {
		Item[] mix = blender.currentMix();

		if (!Arrays.equals(mix, blender.mix)) {
			blender.mix = mix;
			blender.progress = 0;
			blender.setChanged();
			level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
		}

		Optional<ItemStack> drink = blender.nextDrink(level);

		if (drink.isPresent()) {
			if (blender.progress % SOUND_INTERVAL == 0) {
				level.playSound(null, pos, ModBlocks.BLENDER_SOUND, SoundSource.BLOCKS);
			}

			if (++blender.progress >= BLENDING_TIME) {
				blender.progress = 0;
				blender.finish(drink.get());
				level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS);
				drink = blender.nextDrink(level);
			}

			blender.setChanged();
		} else if (blender.progress > 0) {
			blender.progress = 0;
			blender.setChanged();
		}

		if (state.getValue(BlenderBlock.LIT) != drink.isPresent()) {
			level.setBlock(pos, state.setValue(BlenderBlock.LIT, drink.isPresent()), Block.UPDATE_ALL);
		}
	}

	/** What the blender would make now, if it has all the fruit and a bottle, and room for the drink. */
	private Optional<ItemStack> nextDrink(ServerLevel level) {
		if (items.subList(0, RESULT).stream().anyMatch(ItemStack::isEmpty)) {
			return Optional.empty();
		}

		BlendingInput input = new BlendingInput(new ArrayList<>(items.subList(0, FRUITS)));
		return BlendingRecipe.find(level, input).map(recipe -> recipe.assemble(input)).filter(this::fits);
	}

	private boolean fits(ItemStack drink) {
		ItemStack result = items.get(RESULT);
		return result.isEmpty() || ItemStack.isSameItemSameComponents(result, drink)
				&& result.getCount() + drink.getCount() <= getMaxStackSize(result);
	}

	private void finish(ItemStack drink) {
		items.subList(0, RESULT).forEach(stack -> stack.shrink(1));
		ItemStack result = items.get(RESULT);

		if (result.isEmpty()) {
			items.set(RESULT, drink);
		} else {
			result.grow(drink.getCount());
		}
	}

	public List<ItemStack> getFruit() {
		return items.subList(0, FRUITS);
	}

	public int getProgress() {
		return progress;
	}

	@Override
	protected Component getDefaultName() {
		return getBlockState().getBlock().getName();
	}

	@Override
	public int getContainerSize() {
		return SLOTS;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
		return new BlenderMenu(containerId, inventory, this, data);
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		return switch (slot) {
			case BOTTLE -> stack.is(Items.GLASS_BOTTLE);
			case RESULT -> false;
			default -> stack.is(BLENDABLE);
		};
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (side) {
			case UP -> FRUIT_SLOTS;
			case DOWN -> RESULT_SLOTS;
			default -> BOTTLE_SLOTS;
		};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
		return canPlaceItem(slot, stack) && (slot >= FRUITS || slot == emptiestSlot(items.subList(0, FRUITS), stack));
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot == RESULT;
	}

	/** Fruit is spread over the slots, because every drink needs one from each. Returns -1 if there is no room. */
	static int emptiestSlot(List<ItemStack> slots, ItemStack added) {
		int emptiest = -1;

		for (int slot = 0; slot < slots.size(); slot++) {
			ItemStack stack = slots.get(slot);
			boolean room = stack.isEmpty() || ItemStack.isSameItemSameComponents(stack, added) && stack.getCount() < stack.getMaxStackSize();

			if (room && (emptiest < 0 || stack.getCount() < slots.get(emptiest).getCount())) {
				emptiest = slot;
			}
		}

		return emptiest;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, items);
		mix = currentMix();
		progress = input.getIntOr(PROGRESS_KEY, 0);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, items);
		output.putInt(PROGRESS_KEY, progress);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
