package com.jehomestead.gametest;

import java.util.ArrayList;
import java.util.List;

import com.jehomestead.block.Chests;
import com.jehomestead.block.LiddedBlockEntity;
import com.jehomestead.block.StorageLayout;
import com.jehomestead.block.StorageMenu;
import com.jehomestead.block.StorageTier;
import com.jehomestead.block.TierChestBlock;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TierChestGameTests {
	private static final BlockPos ONE = new BlockPos(3, 2, 3);
	private static final BlockPos TWO = ONE.east();

	@GameTest
	public void areComplete(GameTestHelper helper) {
		List<String> names = List.of("Iron Chest", "Golden Chest", "Diamond Chest", "Netherite Chest");
		List<String> upgrades = List.of("Iron Storage Upgrade", "Gold Storage Upgrade", "Diamond Storage Upgrade", "Netherite Storage Upgrade");

		for (Chests.Chest chest : Chests.ALL) {
			int index = Chests.ALL.indexOf(chest);
			helper.assertValueEqual(chest.block().getName().getString(), names.get(index), "name");
			helper.assertValueEqual(new ItemStack(chest.upgrade()).getHoverName().getString(), upgrades.get(index), "name");
			helper.assertTrue(chest.block().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE) && chest.block().defaultBlockState().is(BlockTags.GUARDED_BY_PIGLINS),
					"tags of " + names.get(index));
			helper.setBlock(ONE, chest.block());
			helper.assertValueEqual(chest(helper, ONE).getContainerSize(), List.of(72, 108, 162, 216).get(index), "slots of " + names.get(index));
		}

		helper.succeed();
	}

	/** Each upgrade, and each chest from the one before it. */
	@GameTest
	public void recipes(GameTestHelper helper) {
		Item plank = Items.BIRCH_PLANKS;

		for (Chests.Chest chest : Chests.ALL) {
			Item metal = chest.tier().material();
			boolean netherite = chest.tier() == StorageTier.NETHERITE;
			Item corner = netherite ? Items.OBSIDIAN : metal;
			RecipeGameTests.craft(helper, chest.upgrade(), 1, List.of(), corner, plank, corner, plank, netherite ? metal : Items.AIR, plank, corner, plank, corner);
			RecipeGameTests.craft(helper, chest.block().asItem(), 1, List.of(), chest.previous(), chest.upgrade());
		}

		helper.assertTrue(Chests.of(StorageTier.IRON).previous() == Items.CHEST, "the first one starts from a normal chest");
		helper.succeed();
	}

	/** Every slot of every tier, after saving and loading. */
	@GameTest
	public void keepsEverySlot(GameTestHelper helper) {
		for (Chests.Chest tier : Chests.ALL) {
			helper.setBlock(ONE, tier.block());
			LiddedBlockEntity chest = chest(helper, ONE);
			List<ItemStack> before = fill(chest);
			var registries = helper.getLevel().registryAccess();
			BlockEntity loaded = BlockEntity.loadStatic(chest.getBlockPos(), chest.getBlockState(), chest.saveWithFullMetadata(registries), registries);
			helper.assertTrue(loaded instanceof LiddedBlockEntity, "should load again");
			same(helper, before, (LiddedBlockEntity) loaded, tier.tier() + " after loading");
			chest.clearContent();
		}

		helper.succeed();
	}

	/** Only with the same tier, whichever way the player looks. */
	@GameTest
	public void joinsOnlyTheSameTier(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		TierChestBlock iron = Chests.of(StorageTier.IRON).block();

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			BlockPos other = ONE.relative(facing.getClockWise());
			player.setYRot(facing.getOpposite().toYRot());
			helper.setBlock(ONE.below(), Blocks.STONE);
			helper.setBlock(other.below(), Blocks.STONE);
			place(helper, player, iron, ONE, false);

			for (Block block : List.of(Blocks.CHEST, Chests.of(StorageTier.GOLD).block())) {
				place(helper, player, block, other, false);
				helper.assertTrue(type(helper, ONE) == ChestType.SINGLE && type(helper, other) == ChestType.SINGLE, "should not join with " + block);
				helper.setBlock(other, Blocks.AIR);
			}

			place(helper, player, iron, other, true);
			helper.assertValueEqual(type(helper, other), ChestType.SINGLE, "type when placed while sneaking");
			helper.setBlock(other, Blocks.AIR);
			place(helper, player, iron, other, false);
			helper.assertTrue(type(helper, ONE) == ChestType.LEFT && type(helper, other) == ChestType.RIGHT, "they should join when facing " + facing);
			helper.setBlock(other, Blocks.AIR);
			helper.assertValueEqual(type(helper, ONE), ChestType.SINGLE, "type of the one that is left");
			helper.setBlock(ONE, Blocks.AIR);
		}

		player.discard();
		helper.succeed();
	}

	/** The right screen for each tier, alone and joined, with every slot in its place and in reach of shift-clicks. */
	@GameTest
	public void opensAloneAndJoined(GameTestHelper helper) {
		ServerPlayer player = player(helper);

		for (Chests.Chest tier : Chests.ALL) {
			int slots = tier.tier().slots();
			helper.setBlock(TWO, Blocks.AIR);
			helper.setBlock(ONE, tier.block());
			check(helper, player, tier, slots, tier.block().getName().getString());
			join(helper, tier.block());
			check(helper, player, tier, slots * 2, "Large " + tier.block().getName().getString());
		}

		helper.setBlock(TWO.above(), Blocks.STONE);
		use(helper, player, ItemStack.EMPTY, ONE);
		helper.assertTrue(player.containerMenu == player.inventoryMenu, "a solid block above one half should keep both shut");
		player.discard();
		helper.succeed();
	}

	private static void check(GameTestHelper helper, ServerPlayer player, Chests.Chest tier, int slots, String title) {
		use(helper, player, ItemStack.EMPTY, ONE);
		helper.assertTrue(player.containerMenu instanceof StorageMenu, title + " should open");
		StorageMenu menu = (StorageMenu) player.containerMenu;
		StorageLayout layout = menu.getLayout();
		helper.assertTrue(layout == StorageLayout.CHEST && menu.getTier() == tier.tier() && menu.getSlotCount() == slots, "wrong screen for " + title);
		helper.assertValueEqual(menu.slots.size(), slots + 36, "slots of " + title);
		helper.assertValueEqual(menu.getGrid().rows() * menu.getGrid().columns(), slots, "places for slots in " + title);
		List<String> places = new ArrayList<>();

		for (Slot slot : menu.slots) {
			helper.assertTrue(slot.x >= 0 && slot.x + 16 <= menu.getGrid().width() && slot.y + 16 <= menu.getGrid().height(menu.getGrid().rows()),
					"slot " + slot.index + " of " + title + " is outside");
			helper.assertTrue(slot.index < slots == slot.y < menu.getGrid().inventoryTop(menu.getGrid().rows()), "slot " + slot.index + " of " + title + " is in the wrong part");
			places.add(slot.x + " " + slot.y);
		}

		helper.assertValueEqual(places.stream().distinct().count(), (long) menu.slots.size(), "places of slots of " + title);

		// Only the last slot is free, so that the shift-click has to find it.
		for (int slot = 0; slot < slots - 1; slot++) {
			menu.getSlot(slot).set(new ItemStack(Items.STONE, 64));
		}

		player.getInventory().setItem(0, new ItemStack(Items.APPLE, 7));
		menu.quickMoveStack(player, slots + 27);
		helper.assertTrue(menu.getSlot(slots - 1).getItem().is(Items.APPLE) && menu.getSlot(slots - 1).getItem().getCount() == 7, "the last slot of " + title + " should be used");
		menu.quickMoveStack(player, slots - 1);
		helper.assertTrue(player.getInventory().countItem(Items.APPLE) == 7 && menu.getSlot(slots - 1).getItem().isEmpty(), "the apples should be back");
		menu.getContainer().clearContent();
		player.closeContainer();
		player.getInventory().clearContent();
		var provider = helper.getBlockState(ONE).getMenuProvider(helper.getLevel(), helper.absolutePos(ONE));
		helper.assertValueEqual(provider.getDisplayName().getString(), title, "title");
	}

	/** Breaking one half drops exactly what was in it. The other half keeps the rest. */
	@GameTest
	public void breaksInHalves(GameTestHelper helper) {
		TierChestBlock block = Chests.of(StorageTier.NETHERITE).block();
		join(helper, block);
		ItemStack named = new ItemStack(block);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Ores"));
		chest(helper, ONE).applyComponentsFromItemStack(named);
		fill(chest(helper, ONE));
		List<ItemStack> kept = fill(chest(helper, TWO));
		helper.getLevel().destroyBlock(helper.absolutePos(ONE), true);
		List<ItemStack> drops = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
		helper.assertValueEqual(count(drops, Items.STONE), expected(216), "stone dropped");
		helper.assertTrue(count(drops, block.asItem()) == 1 && drops.stream().anyMatch(stack -> stack.getHoverName().getString().equals("Ores")), "one chest should drop, with its name");
		helper.assertValueEqual(type(helper, TWO), ChestType.SINGLE, "type of the one that is left");
		same(helper, kept, chest(helper, TWO), "the other half");
		chest(helper, TWO).clearContent();
		helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);
		helper.succeed();
	}

	/** Hoppers fill and empty even the last slot, and comparators count all of them. */
	@GameTest(maxTicks = 60)
	public void hoppersReachTheLastSlot(GameTestHelper helper) {
		helper.setBlock(ONE, Chests.of(StorageTier.NETHERITE).block());
		LiddedBlockEntity chest = chest(helper, ONE);

		for (int slot = 0; slot < 215; slot++) {
			chest.setItem(slot, new ItemStack(Items.STONE, 64));
		}

		helper.setBlock(ONE.above(), Blocks.HOPPER);
		helper.getBlockEntity(ONE.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.CARROT, 1));
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(chest.getItem(215).is(Items.CARROT), "the carrot should be in the last slot");
			helper.setBlock(ONE.above(), Blocks.AIR);
			chest.setItem(215, new ItemStack(Items.CARROT, 64));
			helper.assertValueEqual(helper.getBlockState(ONE).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(ONE), Direction.NORTH), 15, "signal when full");
			chest.clearContent();
			chest.setItem(215, new ItemStack(Items.CARROT));
			helper.assertValueEqual(helper.getBlockState(ONE).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(ONE), Direction.NORTH), 1, "signal with one carrot");
			helper.setBlock(ONE.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
		});
		helper.runAfterDelay(45, () -> {
			helper.assertTrue(chest.isEmpty(), "the hopper should take the carrot from the last slot");
			helper.succeed();
		});
	}

	/** Only the netherite one. What is inside the others lies on the ground, as with any chest. */
	@GameTest(maxTicks = 60)
	public void netheriteSurvivesTntAndLava(GameTestHelper helper) {
		BlockPos strong = new BlockPos(2, 2, 3);
		BlockPos weak = new BlockPos(4, 2, 3);
		helper.setBlock(strong, Chests.of(StorageTier.NETHERITE).block());
		helper.setBlock(weak, Chests.of(StorageTier.DIAMOND).block());
		List<ItemStack> before = fill(chest(helper, strong));
		Vec3 middle = Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
		helper.getLevel().explode(null, middle.x, middle.y, middle.z, 4, Level.ExplosionInteraction.TNT);
		helper.assertBlockPresent(Blocks.AIR, weak);
		helper.assertBlockPresent(Chests.of(StorageTier.NETHERITE).block(), strong);
		same(helper, before, chest(helper, strong), "netherite chest after TNT");
		chest(helper, strong).clearContent();
		helper.getEntities(EntityTypes.ITEM).forEach(ItemEntity::discard);

		for (Chests.Chest chest : Chests.ALL) {
			for (Item item : List.of(chest.block().asItem(), chest.upgrade())) {
				ItemEntity entity = new ItemEntity(helper.getLevel(), middle.x, middle.y, middle.z, new ItemStack(item));
				entity.hurtServer(helper.getLevel(), helper.getLevel().damageSources().lava(), 100);
				helper.assertTrue(entity.isRemoved() != (chest.tier() == StorageTier.NETHERITE), BuiltInRegistries.ITEM.getKey(item) + " in lava");
			}
		}

		helper.succeed();
	}

	/** Something different in every slot. */
	private static List<ItemStack> fill(LiddedBlockEntity chest) {
		List<ItemStack> stacks = new ArrayList<>();

		for (int slot = 0; slot < chest.getContainerSize(); slot++) {
			ItemStack stack = new ItemStack(Items.STONE, slot % 64 + 1);
			stack.set(DataComponents.CUSTOM_NAME, Component.literal("Slot " + slot));
			chest.setItem(slot, stack);
			stacks.add(stack.copy());
		}

		return stacks;
	}

	private static int expected(int slots) {
		int sum = 0;

		for (int slot = 0; slot < slots; slot++) {
			sum += slot % 64 + 1;
		}

		return sum;
	}

	private static void same(GameTestHelper helper, List<ItemStack> expected, LiddedBlockEntity chest, String what) {
		helper.assertValueEqual(chest.getContainerSize(), expected.size(), "slots of " + what);

		for (int slot = 0; slot < expected.size(); slot++) {
			helper.assertTrue(ItemStack.matches(expected.get(slot), chest.getItem(slot)), "slot " + slot + " of " + what + " has " + chest.getItem(slot));
		}
	}

	private static void join(GameTestHelper helper, Block block) {
		// Facing north, the left half has the other one to the east.
		helper.setBlock(ONE, block.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
		helper.setBlock(TWO, block.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
		helper.setBlock(ONE, block.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
	}

	private static LiddedBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos, LiddedBlockEntity.class);
	}

	private static ChestType type(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).getValue(ChestBlock.TYPE);
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(ONE.north(2))));
		return player;
	}

	private static void place(GameTestHelper helper, ServerPlayer player, Block block, BlockPos pos, boolean sneaking) {
		player.setShiftKeyDown(sneaking);
		use(helper, player, new ItemStack(block), pos.below());
		player.setShiftKeyDown(false);
		helper.assertBlockPresent(block, pos);
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
		BlockPos clicked = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false));
	}

	private static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}
}
