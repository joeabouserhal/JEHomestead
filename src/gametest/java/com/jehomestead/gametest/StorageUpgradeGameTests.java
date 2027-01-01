package com.jehomestead.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.jehomestead.block.Chests;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.TallCabinetBlock;
import com.jehomestead.block.LiddedBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageGrid;
import com.jehomestead.block.StorageLayout;
import com.jehomestead.block.StorageMenu;
import com.jehomestead.block.StorageTier;
import com.jehomestead.block.UpgradeableStorage;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Upgrading storage that is already placed. Above all, nothing may get lost or doubled. */
public class StorageUpgradeGameTests {
	static final BlockPos ONE = new BlockPos(3, 2, 3);
	static final BlockPos TWO = ONE.east();

	/** Everything that can be upgraded, turned to the east and with a stone top where there is one. */
	static List<BlockState> kinds() {
		Counters.Counter oak = Counters.ALL.getFirst();
		List<BlockState> kinds = new ArrayList<>();
		kinds.add(Blocks.CHEST.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true));
		kinds.add(ModBlocks.FREEZER.defaultBlockState().setValue(ChestBlock.WATERLOGGED, true));
		kinds.add(ModBlocks.FRIDGE.defaultBlockState());
		kinds.add(oak.pantry().defaultBlockState());
		kinds.add(oak.wallCabinet().defaultBlockState());
		Counters.storageBlocks().limit(2).forEach(block -> kinds.add(block.defaultBlockState().setValue(Countertop.PROPERTY, Countertop.GRANITE)));
		return kinds.stream().map(state -> state.setValue(ChestBlock.FACING, Direction.EAST)).toList();
	}

	/** One step after the other, from nothing to netherite, with something different in every slot. */
	@GameTest
	public void keepsEverything(GameTestHelper helper) {
		ServerPlayer player = player(helper);

		for (BlockState kind : kinds()) {
			place(helper, kind);
			ItemStack named = new ItemStack(kind.getBlock());
			named.set(DataComponents.CUSTOM_NAME, Component.literal("Ores"));
			storage(helper, ONE).applyComponentsFromItemStack(named);
			List<Integer> sizes = kind.hasProperty(TallCabinetBlock.HALF) ? List.of(108, 144, 180, 252) : List.of(72, 108, 162, 216);

			for (Chests.Chest chest : Chests.ALL) {
				String what = kind.getBlock() + " with " + chest.tier();
				List<ItemStack> before = fill(storage(helper, ONE));
				// Fridges and pantries also take it at their upper half.
				BlockPos clicked = kind.hasProperty(TallCabinetBlock.HALF) && chest.tier() == StorageTier.GOLD ? ONE.above() : ONE;
				helper.assertValueEqual(upgrade(helper, player, chest.tier(), 3, clicked), 2, "upgrades left for " + what);
				int size = sizes.get(Chests.ALL.indexOf(chest));
				BaseContainerBlockEntity after = storage(helper, ONE);
				helper.assertValueEqual(after.getContainerSize(), size, "slots of " + what);
				helper.assertTrue(((UpgradeableStorage) after).getTier() == chest.tier(), "tier of " + what);
				helper.assertValueEqual(after.getName().getString(), "Ores", "name of " + what);
				same(helper, before, after, what);
				var registries = helper.getLevel().registryAccess();
				CompoundTag saved = after.saveWithFullMetadata(registries);
				BlockEntity loaded = BlockEntity.loadStatic(after.getBlockPos(), after.getBlockState(), saved, registries);
				helper.assertValueEqual(((BaseContainerBlockEntity) loaded).getContainerSize(), size, "slots after loading " + what);
				same(helper, before, (BaseContainerBlockEntity) loaded, what + " after loading");
				BlockState state = helper.getBlockState(ONE);
				helper.assertTrue(state.getBlock() == (kind.is(Blocks.CHEST) ? chest.block() : kind.getBlock()), "block of " + what);
				helper.assertTrue(state.getValue(ChestBlock.FACING) == Direction.EAST
						&& state.getValueOrElse(ChestBlock.WATERLOGGED, true) && state.getValueOrElse(Countertop.PROPERTY, Countertop.GRANITE) == Countertop.GRANITE, "state of " + what);
			}

			helper.assertValueEqual(helper.getEntities(EntityTypes.ITEM).size(), 0, "things that dropped from " + kind.getBlock());
			clear(helper);
		}

		player.discard();
		helper.succeed();
	}

	/** Both halves at once, whichever one is clicked. */
	@GameTest
	public void doubleChestsStayTogether(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		join(helper, Blocks.CHEST);

		for (Chests.Chest chest : Chests.ALL) {
			List<ItemStack> one = fill(storage(helper, ONE));
			List<ItemStack> two = fill(storage(helper, TWO));
			helper.assertValueEqual(upgrade(helper, player, chest.tier(), 1, ONE), 1, "one upgrade isn't enough, so nothing may be used");
			same(helper, one, storage(helper, ONE), "one half after nothing happened");
			helper.assertValueEqual(upgrade(helper, player, chest.tier(), 3, chest.tier().ordinal() % 2 == 0 ? ONE : TWO), 1, "upgrades left");

			for (BlockPos half : List.of(ONE, TWO)) {
				helper.assertBlockPresent(chest.block(), half);
				helper.assertValueEqual(helper.getBlockState(half).getValue(ChestBlock.TYPE), half == ONE ? ChestType.LEFT : ChestType.RIGHT, "type");
				same(helper, half == ONE ? one : two, storage(helper, half), "one half with " + chest.tier());
			}
		}

		use(helper, player, ItemStack.EMPTY, ONE, false);
		helper.assertValueEqual(((StorageMenu) player.containerMenu).getSlotCount(), 432, "slots in the screen");
		player.closeContainer();
		helper.assertValueEqual(helper.getEntities(EntityTypes.ITEM).size(), 0, "things that dropped");
		clear(helper);
		player.discard();
		helper.succeed();
	}

	/** One half at a time. They stay joined, and the screen shows what both hold together. */
	@GameTest
	public void freezersInHalves(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		join(helper, ModBlocks.FREEZER);
		List<ItemStack> two = fill(storage(helper, TWO));
		upgrade(helper, player, StorageTier.IRON, 1, ONE);
		upgrade(helper, player, StorageTier.GOLD, 1, ONE);
		helper.assertTrue(helper.getBlockState(ONE).getValue(ChestBlock.TYPE) == ChestType.LEFT && helper.getBlockState(TWO).getValue(ChestBlock.TYPE) == ChestType.RIGHT, "they should stay joined");
		same(helper, two, storage(helper, TWO), "the other freezer");
		use(helper, player, ItemStack.EMPTY, TWO, false);
		StorageMenu menu = (StorageMenu) player.containerMenu;
		helper.assertTrue(menu.getSlotCount() == 108 + 27 && menu.getTier() == StorageTier.GOLD && menu.getLayout() == StorageLayout.LARGE_FREEZER, "screen of both");
		player.closeContainer();
		clear(helper);
		player.discard();
		helper.succeed();
	}

	/** Wrong order, the best one already, a lock, and blocks that aren't for this. Nothing changes and nothing is used. */
	@GameTest
	public void refuses(GameTestHelper helper) {
		ServerPlayer player = player(helper);

		for (BlockState kind : kinds()) {
			place(helper, kind);
			List<ItemStack> before = fill(storage(helper, ONE));
			helper.assertValueEqual(upgrade(helper, player, StorageTier.GOLD, 2, ONE), 2, "gold can't come first");
			storage(helper, ONE).applyComponentsFromItemStack(new ItemStack(kind.getBlock()));
			before = fill(storage(helper, ONE));
			upgrade(helper, player, StorageTier.IRON, 1, ONE);
			helper.assertValueEqual(upgrade(helper, player, StorageTier.IRON, 2, ONE), 2, "iron can't come twice");
			same(helper, before, storage(helper, ONE), "storage that was refused");
			upgrade(helper, player, StorageTier.GOLD, 1, ONE);
			upgrade(helper, player, StorageTier.DIAMOND, 1, ONE);
			upgrade(helper, player, StorageTier.NETHERITE, 1, ONE);
			helper.assertValueEqual(upgrade(helper, player, StorageTier.NETHERITE, 2, ONE), 2, "there is nothing better than netherite");
			clear(helper);
		}

		for (Block block : List.of(Blocks.TRAPPED_CHEST, Blocks.BARREL, Blocks.STONE, ModBlocks.BLENDER)) {
			helper.setBlock(ONE, block);
			helper.assertValueEqual(upgrade(helper, player, StorageTier.IRON, 2, ONE), 2, block + " isn't for this");
			helper.assertBlockPresent(block, ONE);
			clear(helper);
		}

		place(helper, Blocks.CHEST.defaultBlockState());
		CompoundTag lock = new CompoundTag();
		CompoundTag key = new CompoundTag();
		key.putString("items", "minecraft:stick");
		lock.put("lock", key);
		helper.getLevel().getServer().getCommands().performPrefixedCommand(helper.getLevel().getServer().createCommandSourceStack().withLevel(helper.getLevel()).withSuppressedOutput(),
				"data merge block " + command(helper, ONE) + " " + lock);
		helper.assertTrue(storage(helper, ONE).isLocked(), "the chest should be locked");
		helper.assertValueEqual(upgrade(helper, player, StorageTier.IRON, 2, ONE), 2, "locked chests can't be upgraded");
		helper.assertBlockPresent(Blocks.CHEST, ONE);
		clear(helper);
		player.discard();
		helper.succeed();
	}

	/** Without sneaking it opens. In creative mode nothing is used up. */
	@GameTest
	public void opensWithoutSneaking(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(ONE, ModBlocks.FREEZER);
		ItemStack stack = new ItemStack(Chests.of(StorageTier.IRON).upgrade());
		use(helper, player, stack, ONE, false);
		helper.assertTrue(player.containerMenu instanceof StorageMenu && stack.getCount() == 1 && tier(helper) == StorageTier.NONE, "it should open");
		player.closeContainer();
		player.setGameMode(GameType.CREATIVE);
		helper.assertValueEqual(upgrade(helper, player, StorageTier.IRON, 1, ONE), 1, "upgrades left in creative mode");
		helper.assertTrue(tier(helper) == StorageTier.IRON, "it should be upgraded");
		clear(helper);
		join(helper, Blocks.CHEST);
		upgrade(helper, player, StorageTier.IRON, 1, ONE);
		helper.assertBlockPresent(Chests.of(StorageTier.IRON).block(), TWO);
		clear(helper);
		player.discard();
		helper.succeed();
	}

	/** Loot that no one has seen yet is still made when it is opened for the first time. */
	@GameTest
	public void lootStaysHidden(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(ONE, Blocks.CHEST);
		((RandomizableContainer) storage(helper, ONE)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 5);
		upgrade(helper, player, StorageTier.IRON, 1, ONE);
		LiddedBlockEntity chest = helper.getBlockEntity(ONE, LiddedBlockEntity.class);
		helper.assertTrue(chest.getLootTable() == BuiltInLootTables.SIMPLE_DUNGEON && chest.getLootTableSeed() == 5, "the loot should still be there");
		helper.assertValueEqual(helper.getEntities(EntityTypes.ITEM).size(), 0, "loot that dropped");
		use(helper, player, ItemStack.EMPTY, ONE, false);
		helper.assertTrue(chest.getLootTable() == null && !chest.isEmpty(), "there should be loot inside now");
		player.closeContainer();
		clear(helper);
		player.discard();
		helper.succeed();
	}

	/** Another player looks inside meanwhile. The screen closes, so that nothing can be taken from the old one. */
	@GameTest
	public void closesOpenScreens(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ServerPlayer other = player(helper);

		for (BlockState kind : kinds()) {
			place(helper, kind);
			List<ItemStack> before = fill(storage(helper, ONE));
			use(helper, other, ItemStack.EMPTY, ONE, false);
			helper.assertTrue(other.containerMenu != other.inventoryMenu, "it should be open");
			upgrade(helper, player, StorageTier.IRON, 1, ONE);
			helper.assertTrue(other.containerMenu == other.inventoryMenu, "the screen should close");
			helper.assertFalse(helper.getBlockState(ONE).getValueOrElse(TallCabinetBlock.OPEN, false), "it should be shut");
			same(helper, before, storage(helper, ONE), kind.getBlock() + " that was open");
			clear(helper);
		}

		player.discard();
		other.discard();
		helper.succeed();
	}

	/** Broken furniture drops once, keeps its tier, top and name, and is just as large when it is placed again. */
	@GameTest
	public void furnitureKeepsItsTier(GameTestHelper helper) {
		ServerPlayer player = player(helper);

		for (BlockState kind : kinds().subList(1, kinds().size())) {
			for (StorageTier tier : StorageTier.values()) {
				place(helper, kind);

				for (StorageTier step : StorageTier.values()) {
					if (step != StorageTier.NONE && step.compareTo(tier) <= 0) {
						upgrade(helper, player, step, 1, ONE);
					}
				}

				int size = storage(helper, ONE).getContainerSize();
				storage(helper, ONE).setItem(size - 1, new ItemStack(Items.APPLE, 7));
				// Fridges and pantries can be broken at their upper half too.
				helper.getLevel().destroyBlock(helper.absolutePos(kind.hasProperty(TallCabinetBlock.HALF) && tier == StorageTier.IRON ? ONE.above() : ONE), true);
				List<ItemStack> drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
				String what = kind.getBlock() + " with " + tier + ": " + drops;
				helper.assertTrue(count(drops, Items.APPLE) == 7 && count(drops, kind.getBlock().asItem()) == 1 && drops.size() == 2, "drops of " + what);
				ItemStack item = drops.stream().filter(stack -> stack.is(kind.getBlock().asItem())).findFirst().orElseThrow().copy();
				helper.assertTrue(item.getOrDefault(ModBlocks.STORAGE_TIER, StorageTier.NONE) == tier, "tier of the item of " + what);
				List<String> tooltip = item.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), player, TooltipFlag.NORMAL).stream().map(Component::getString).toList();
				helper.assertTrue(tooltip.stream().anyMatch(line -> line.endsWith("Storage Upgrade")) == (tier != StorageTier.NONE), "tooltip " + tooltip);
				clear(helper);

				if (tier == StorageTier.NONE && !kind.hasProperty(Countertop.PROPERTY)) {
					helper.assertTrue(ItemStack.matches(item, new ItemStack(kind.getBlock())), "it should stack with new ones: " + item.getComponentsPatch());
				}

				helper.setBlock(ONE.below(), Blocks.STONE);
				use(helper, player, item, ONE.below(), false);
				helper.assertBlockPresent(kind.getBlock(), ONE);
				helper.assertValueEqual(storage(helper, ONE).getContainerSize(), size, "slots when placed again: " + what);
				helper.assertTrue(storage(helper, ONE).isEmpty(), "it should be empty");
				clear(helper);
			}
		}

		player.discard();
		helper.succeed();
	}

	/** A hopper that already worked with the small one reaches the new slots. */
	@GameTest(maxTicks = 80)
	public void hoppersNoticeTheNewSlots(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		helper.setBlock(ONE, ModBlocks.FREEZER);
		helper.setBlock(ONE.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));

		for (int slot = 0; slot < 27; slot++) {
			storage(helper, ONE).setItem(slot, new ItemStack(Items.STONE, 64));
		}

		helper.getBlockEntity(ONE.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 1));
		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(storage(helper, ONE).countItem(Items.CARROT), 0, "carrots in the full freezer");
			upgrade(helper, player, StorageTier.IRON, 1, ONE);
		});
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(storage(helper, ONE).getItem(27).is(Items.CARROT), "the carrot should be in the first new slot");
			clear(helper);
			player.discard();
			helper.succeed();
		});
	}

	/** Every screen has all slots, each in a place of its own above the inventory. */
	@GameTest
	public void screensHaveEverySlot(GameTestHelper helper) {
		ServerPlayer player = player(helper);

		for (BlockState kind : kinds()) {
			place(helper, kind);

			for (Chests.Chest chest : Chests.ALL) {
				upgrade(helper, player, chest.tier(), 1, ONE);
				use(helper, player, ItemStack.EMPTY, ONE, false);
				StorageMenu menu = (StorageMenu) player.containerMenu;
				StorageLayout layout = menu.getLayout();
				String what = layout + " with " + chest.tier();
				int slots = storage(helper, ONE).getContainerSize();
				helper.assertTrue(menu.getSlotCount() == slots && menu.slots.size() == slots + 36 && menu.getTier() == chest.tier(), "screen of " + what);
				helper.assertTrue(menu.getGrid().rows() == (layout.isTall() ? 12 : slots == 72 ? 6 : 9), "rows in " + what);
				List<String> places = new ArrayList<>();

				for (Slot slot : menu.slots) {
					helper.assertTrue(slot.x >= 0 && slot.x + 16 <= menu.getGrid().width() && slot.y + 16 <= menu.getGrid().height(menu.getGrid().rows()), "slot " + slot.index + " of " + what);
					helper.assertTrue(slot.index < slots == slot.y < menu.getGrid().inventoryTop(menu.getGrid().rows()), "slot " + slot.index + " of " + what + " is in the wrong part");
					places.add(slot.x + " " + slot.y);
				}

				helper.assertValueEqual(places.stream().distinct().count(), (long) menu.slots.size(), "places in " + what);
				player.closeContainer();
			}

			clear(helper);
		}

		player.discard();
		helper.succeed();
	}

	/** Any amount of slots in any window: full rows, whole drawers, shelves and baskets, and never larger than the window. */
	@GameTest
	public void gridsFillEveryWindow(GameTestHelper helper) {
		List<Integer> single = List.of(72, 108, 162, 216);
		Map<StorageLayout, List<Integer>> sizes = Map.of(
				StorageLayout.CHEST, List.of(72, 108, 144, 162, 216, 324, 432),
				StorageLayout.DEEP_DRAWERS, single,
				StorageLayout.HIGH_SHELVES, single,
				StorageLayout.FRIDGE, List.of(108, 144, 180, 252),
				StorageLayout.PANTRY, List.of(108, 144, 180, 252),
				// Joined ones can have different tiers.
				StorageLayout.LARGE_FREEZER, List.of(72, 99, 108, 135, 144, 162, 180, 189, 216, 234, 243, 270, 288, 324, 378, 432));

		for (StorageLayout layout : sizes.keySet()) {
			for (int slots : sizes.get(layout)) {
				for (int width = 320; width <= 1920; width += 53) {
					for (int height = 240; height <= 1080; height += 30) {
						StorageGrid grid = StorageGrid.of(layout, StorageTier.IRON, slots, width, height);
						int rows = grid.visibleRows(height);
						String what = grid + " with " + slots + " slots in " + width + " x " + height;
						helper.assertValueEqual(grid.columns() * grid.rows(), slots, "places in " + what);
						helper.assertTrue(grid.rows() % grid.groupSize() == 0 && rows % grid.groupSize() == 0, "whole groups in " + what);
						helper.assertTrue(grid.width() + 30 <= width && grid.height(rows) <= height, "size of " + what);
						helper.assertTrue(width < 480 || layout == StorageLayout.LARGE_FREEZER || layout.isTall() || grid.columns() >= grid.rows(), "wider than tall: " + what);
						helper.assertTrue(width < 860 || height < 380 || grid.rows() <= 12 && rows == grid.rows(), "everything should be seen without scrolling in " + what);
					}
				}
			}
		}

		helper.succeed();
	}

	private static StorageTier tier(GameTestHelper helper) {
		return ((UpgradeableStorage) storage(helper, ONE)).getTier();
	}

	private static String command(GameTestHelper helper, BlockPos pos) {
		BlockPos there = helper.absolutePos(pos);
		return there.getX() + " " + there.getY() + " " + there.getZ();
	}

	/** Uses the upgrade while sneaking, and tells how many are left. */
	static int upgrade(GameTestHelper helper, ServerPlayer player, StorageTier tier, int count, BlockPos pos) {
		ItemStack stack = new ItemStack(Chests.of(tier).upgrade(), count);
		use(helper, player, stack, pos, true);
		return stack.getCount();
	}

	static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, boolean sneaking) {
		BlockPos clicked = helper.absolutePos(pos);
		player.setShiftKeyDown(sneaking);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false));
		player.setShiftKeyDown(false);
	}

	static void place(GameTestHelper helper, BlockState state) {
		helper.setBlock(ONE, state);

		if (state.hasProperty(TallCabinetBlock.HALF)) {
			helper.setBlock(ONE.above(), state.setValue(TallCabinetBlock.HALF, DoubleBlockHalf.UPPER));
			// The lower half is gone if it was placed without the upper one.
			helper.setBlock(ONE, state);
		}
	}

	static void join(GameTestHelper helper, Block block) {
		// Facing north, the left half has the other one to the east.
		helper.setBlock(ONE, block.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(TWO, block.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
		helper.setBlock(ONE, block.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
	}

	static void clear(GameTestHelper helper) {
		for (BlockPos pos : List.of(ONE, TWO)) {
			if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BaseContainerBlockEntity storage) {
				storage.clearContent();
			}
		}

		for (BlockPos pos : List.of(ONE.above(), ONE, TWO)) {
			helper.setBlock(pos, Blocks.AIR);
		}

		helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
	}

	static BaseContainerBlockEntity storage(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, BaseContainerBlockEntity.class);
	}

	private static List<ItemStack> fill(BaseContainerBlockEntity storage) {
		List<ItemStack> stacks = new ArrayList<>();

		for (int slot = 0; slot < storage.getContainerSize(); slot++) {
			ItemStack stack = new ItemStack(Items.STONE, slot % 64 + 1);
			stack.set(DataComponents.CUSTOM_NAME, Component.literal("Slot " + slot));
			storage.setItem(slot, stack);
			stacks.add(stack.copy());
		}

		return stacks;
	}

	/** The new slots at the end are empty. */
	private static void same(GameTestHelper helper, List<ItemStack> expected, BaseContainerBlockEntity storage, String what) {
		for (int slot = 0; slot < storage.getContainerSize(); slot++) {
			ItemStack there = slot < expected.size() ? expected.get(slot) : ItemStack.EMPTY;
			helper.assertTrue(ItemStack.matches(there, storage.getItem(slot)), "slot " + slot + " of " + what + " has " + storage.getItem(slot));
		}
	}

	static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(ONE.west(2))));
		player.setYRot(Direction.WEST.toYRot());
		return player;
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}
}
