package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.block.FoodHolderBlock;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.Tableware;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Whole baked goods: eating and cutting slices, picking them up, and splitting them by crafting. Slices never get lost. */
public class SliceGameTests {
	private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
	private static final BlockPos ABOVE = FLOOR.above();

	private interface Check {
		void run(Sliceable good, Block surface);
	}

	/** On a plate, on a tray and, except for vanilla's cake, on its own. */
	private static void everywhere(GameTestHelper helper, Check check) {
		helper.setBlock(FLOOR, Blocks.STONE);

		for (Sliceable good : Sliceable.ALL) {
			for (Block surface : List.of(ModBlocks.PLATE, Tableware.WOODEN.getFirst().tray(), ModBlocks.PLACED_GOOD)) {
				if (surface != ModBlocks.PLACED_GOOD || good.whole() != Items.CAKE) {
					check.run(good, surface);
					helper.setBlock(ABOVE, Blocks.AIR);
					helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
				}
			}
		}
	}

	private static FoodBlockEntity serve(GameTestHelper helper, Sliceable good, Block surface) {
		helper.setBlock(ABOVE, surface);
		FoodBlockEntity holder = (FoodBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(ABOVE));
		holder.setFood(new ItemStack(good.whole()));
		return holder;
	}

	private static Player player(GameTestHelper helper, int food, ItemStack held) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getFoodData().setFoodLevel(food);
		player.getFoodData().setSaturation(0);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	@GameTest
	public void slicesAreEatenAndCut(GameTestHelper helper) {
		everywhere(helper, (good, surface) -> {
			String name = good.whole() + " on " + surface;
			FoodBlockEntity holder = serve(helper, good, surface);
			Player player = player(helper, 1, ItemStack.EMPTY);
			ItemStack knife = new ItemStack(ModItems.KNIFE);
			int eaten = 0;

			for (int left = good.slices(); left > 0; left--) {
				helper.assertTrue(holder.getFood().is(good.whole()), name + " is gone with " + left + " slices left");
				helper.assertValueEqual(holder.getSlicesLeft(), left, "slices left of " + name);
				boolean eat = left % 2 == 0;
				player.setItemInHand(InteractionHand.MAIN_HAND, eat ? ItemStack.EMPTY : knife);
				helper.useBlock(ABOVE, player);
				eaten += eat ? 1 : 0;
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				helper.assertValueEqual(player.getInventory().countItem(good.slice()) + eaten, good.slices() - left + 1, "slices taken of " + name);
			}

			int cuts = good.slices() - eaten;
			helper.assertValueEqual(knife.getDamageValue(), cuts, "wear of the knife");
			helper.assertValueEqual(player.getFoodData().getFoodLevel(), 1 + eaten * new ItemStack(good.slice()).get(DataComponents.FOOD).nutrition(), "hunger after " + name);
			helper.assertTrue(holder.getFood().isEmpty(), name + " should be finished");
			helper.assertBlockPresent(surface == ModBlocks.PLACED_GOOD ? Blocks.AIR : surface, ABOVE);
			helper.assertTrue(drops(helper).isEmpty(), "nothing should drop, but got " + drops(helper));
		});
		helper.succeed();
	}

	/** Eating a placed slice has to be worth as much as eating one from the hand. */
	@GameTest
	public void aSliceIsWorthTheSameEverywhere(GameTestHelper helper) {
		everywhere(helper, (good, surface) -> {
			serve(helper, good, surface);
			Player there = player(helper, 5, ItemStack.EMPTY);
			helper.useBlock(ABOVE, there);
			Player hand = player(helper, 5, ItemStack.EMPTY);
			new ItemStack(good.slice()).finishUsingItem(helper.getLevel(), hand);
			helper.assertTrue(there.getFoodData().getFoodLevel() > 5, good.slice() + " did not fill");
			helper.assertValueEqual(there.getFoodData().getFoodLevel(), hand.getFoodData().getFoodLevel(), "hunger from " + good.slice());
			helper.assertValueEqual(there.getFoodData().getSaturationLevel(), hand.getFoodData().getSaturationLevel(), "saturation from " + good.slice());
			helper.assertValueEqual(List.copyOf(there.getActiveEffects()), List.copyOf(hand.getActiveEffects()), "effects of " + good.slice());
		});
		helper.succeed();
	}

	@GameTest
	public void fullPlayersDoNotEat(GameTestHelper helper) {
		everywhere(helper, (good, surface) -> {
			FoodBlockEntity holder = serve(helper, good, surface);
			Player player = player(helper, 20, ItemStack.EMPTY);
			helper.useBlock(ABOVE, player);
			helper.assertValueEqual(holder.getSlicesLeft(), good.slices(), "slices left of " + good.whole());
			helper.assertTrue(player.getInventory().isEmpty(), "nothing should be picked up without sneaking");
		});
		helper.succeed();
	}

	/** Whole if untouched, otherwise what is left. The same goes for breaking it, and nothing drops twice. */
	@GameTest
	public void theRestCanBePickedUpOrBroken(GameTestHelper helper) {
		everywhere(helper, (good, surface) -> {
			for (int left = good.slices(); left > 0; left--) {
				Item rest = left == good.slices() ? good.whole() : good.slice();
				int count = left == good.slices() ? 1 : left;
				FoodBlockEntity holder = serve(helper, good, surface);
				take(holder, good.slices() - left);
				Player player = player(helper, 1, ItemStack.EMPTY);
				player.setShiftKeyDown(true);
				helper.useBlock(ABOVE, player);
				helper.assertValueEqual(player.getInventory().countItem(rest), count, "picked up " + rest);
				helper.assertValueEqual(player.getFoodData().getFoodLevel(), 1, "hunger after picking up");
				helper.assertBlockPresent(surface == ModBlocks.PLACED_GOOD ? Blocks.AIR : surface, ABOVE);
				helper.assertTrue(holder.getFood().isEmpty() && drops(helper).isEmpty(), rest + " was doubled");

				take(serve(helper, good, surface), good.slices() - left);
				helper.getLevel().destroyBlock(helper.absolutePos(ABOVE), true);
				List<ItemStack> dropped = drops(helper).stream().filter(stack -> !stack.is(surface.asItem())).toList();
				helper.assertTrue(dropped.stream().allMatch(stack -> stack.is(rest)) && dropped.stream().mapToInt(ItemStack::getCount).sum() == count,
						"expected " + count + " " + rest + " to drop, got " + dropped);
				helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
			}
		});
		helper.succeed();
	}

	private static void take(FoodBlockEntity holder, int slices) {
		for (int i = 0; i < slices; i++) {
			holder.takeSlice();
		}
	}

	@GameTest
	public void slicesDropWhenTheInventoryIsFull(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		FoodBlockEntity holder = serve(helper, Sliceable.of(new ItemStack(ModItems.APPLE_PIE)), ModBlocks.PLACED_GOOD);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.snapTo(helper.absoluteVec(Vec3.atCenterOf(ABOVE)));

		for (int slot = 0; slot < 36; slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.STICK, 64));
		}

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.KNIFE));
		helper.useBlock(ABOVE, player);
		helper.assertValueEqual(holder.getSlicesLeft(), 3, "slices left");
		helper.assertTrue(drops(helper).size() == 1 && drops(helper).getFirst().is(ModItems.APPLE_PIE_SLICE), "the slice should drop, got " + drops(helper));
		player.discard();
		helper.succeed();
	}

	@GameTest
	public void startedGoodsAreSaved(GameTestHelper helper) {
		everywhere(helper, (good, surface) -> {
			FoodBlockEntity holder = serve(helper, good, surface);
			take(holder, 2);
			var registries = helper.getLevel().registryAccess();
			BlockEntity copy = BlockEntity.loadStatic(holder.getBlockPos(), holder.getBlockState(), holder.saveWithFullMetadata(registries), registries);
			helper.assertTrue(copy instanceof FoodBlockEntity loaded && loaded.getFood().is(good.whole()) && loaded.getSlicesLeft() == good.slices() - 2,
					good.whole() + " changed after reloading");
			// Something new is whole again.
			holder.setFood(new ItemStack(good.whole()));
			helper.assertValueEqual(holder.getSlicesLeft(), good.slices(), "slices of a new " + good.whole());
		});
		helper.succeed();
	}

	/** Pumpkin pie can be eaten from the hand, so it takes sneaking. The others are put down either way. */
	@GameTest
	public void wholeGoodsArePlaced(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);

		for (Sliceable good : Sliceable.ALL) {
			for (boolean sneaking : new boolean[] {false, true}) {
				if (good.whole() == Items.CAKE) {
					continue;
				}

				Player player = player(helper, 10, new ItemStack(good.whole(), 2));
				player.setShiftKeyDown(sneaking);
				use(helper, player, FLOOR);
				boolean placed = sneaking || good.whole() != Items.PUMPKIN_PIE;
				helper.assertBlockPresent(placed ? ModBlocks.PLACED_GOOD : Blocks.AIR, ABOVE);
				helper.assertValueEqual(player.getMainHandItem().getCount(), placed ? 1 : 2, good.whole() + " left in hand");
				helper.assertTrue(new ItemStack(good.whole()).has(DataComponents.FOOD) == (good.whole() == Items.PUMPKIN_PIE), "edibility of " + good.whole());

				if (placed) {
					helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(ABOVE)) instanceof FoodBlockEntity holder && holder.getFood().is(good.whole()), good.whole() + " is not there");
				}

				helper.setBlock(ABOVE, Blocks.AIR);
				helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
			}
		}

		helper.succeed();
	}

	/** As the game does it: first the mods, then the item. */
	private static void use(GameTestHelper helper, Player player, BlockPos on) {
		BlockPos pos = helper.absolutePos(on);
		BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(pos.above()), Direction.UP, pos, false);

		if (UseBlockCallback.EVENT.invoker().interact(player, helper.getLevel(), InteractionHand.MAIN_HAND, hit) == InteractionResult.PASS) {
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		}
	}

	@GameTest
	public void theShapeShrinks(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);

		for (Sliceable good : Sliceable.ALL) {
			if (good.whole() == Items.CAKE) {
				continue;
			}

			for (Direction facing : Direction.Plane.HORIZONTAL) {
				FoodBlockEntity holder = serve(helper, good, ModBlocks.PLACED_GOOD);
				helper.getLevel().setBlockAndUpdate(holder.getBlockPos(), holder.getBlockState().setValue(FoodHolderBlock.FACING, facing));
				double before = 1;

				for (int left = good.slices(); left > 0; left--) {
					double volume = volume(helper);
					helper.assertTrue(volume > 0 && volume < before, good.whole() + " with " + left + " slices has the volume " + volume + " after " + before);
					before = volume;
					holder.takeSlice();
				}
			}
		}

		helper.succeed();
	}

	private static double volume(GameTestHelper helper) {
		BlockPos pos = helper.absolutePos(ABOVE);
		return helper.getLevel().getBlockState(pos).getShape(helper.getLevel(), pos).toAabbs().stream()
				.mapToDouble(box -> box.getXsize() * box.getYsize() * box.getZsize()).sum();
	}

	@GameTest
	public void everyStateHasA3dModel(GameTestHelper helper) {
		for (Sliceable good : Sliceable.ALL) {
			String name = BuiltInRegistries.ITEM.getKey(good.whole()).toString().replace(':', '/');

			for (String folder : good.whole() == Items.CAKE ? List.of("plated") : List.of("plated", "placed")) {
				for (int left = 1; left <= good.slices(); left++) {
					String model = folder + "/" + name + (left == good.slices() ? "" : "_" + left) + ".json";
					helper.assertTrue(getClass().getResource("/assets/jehomestead/items/" + model) != null
							&& getClass().getResource("/assets/jehomestead/models/block/" + model) != null, "no 3D model " + model);
				}
			}
		}

		helper.succeed();
	}

	/** In the inventory's own grid and in a crafting table, with a click and with a shift-click for all of them. */
	@GameTest
	public void craftingSplitsIntoSlices(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();

		for (Sliceable good : Sliceable.ALL) {
			for (int grid = 0; grid < 2; grid++) {
				AbstractContainerMenu menu = grid == 0 ? player.inventoryMenu
						: new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(FLOOR)));
				player.getInventory().clearContent();
				menu.getSlot(1).set(new ItemStack(good.whole(), 3));
				ItemStack result = menu.getSlot(0).getItem();
				helper.assertTrue(result.is(good.slice()) && result.getCount() == good.slices(), good.whole() + " splits into " + result);
				menu.getSlot(0).onTake(player, menu.getSlot(0).remove(good.slices()));
				helper.assertValueEqual(menu.getSlot(1).getItem().getCount(), 2, good.whole() + " left in the grid");

				while (!menu.quickMoveStack(player, 0).isEmpty()) {
				}

				helper.assertValueEqual(player.getInventory().countItem(good.slice()), 2 * good.slices(), "slices of two " + good.whole());
				helper.assertTrue(menu.getSlot(1).getItem().isEmpty(), good.whole() + " should be used up");
			}
		}

		player.discard();
		helper.succeed();
	}

	@GameTest
	public void theKnifeCutsVanillasCake(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		helper.setBlock(ABOVE, Blocks.CAKE);
		ItemStack knife = new ItemStack(ModItems.KNIFE);
		Player player = player(helper, 20, knife);

		for (int cut = 1; cut <= 7; cut++) {
			use(helper, player, ABOVE);
			helper.assertValueEqual(player.getInventory().countItem(ModItems.CAKE_SLICE), cut, "slices");
			BlockState state = helper.getBlockState(ABOVE);
			helper.assertTrue(cut < 7 ? state.is(Blocks.CAKE) && state.getValue(CakeBlock.BITES) == cut : state.isAir(), "after " + cut + " cuts there is " + state);
		}

		helper.assertValueEqual(knife.getDamageValue(), 7, "wear of the knife");
		// The candle comes off, as when eating.
		helper.setBlock(ABOVE, Blocks.CANDLE_CAKE);
		use(helper, player, ABOVE);
		helper.assertTrue(helper.getBlockState(ABOVE).is(Blocks.CAKE) && helper.getBlockState(ABOVE).getValue(CakeBlock.BITES) == 1, "a cake with one slice missing should be left");
		helper.assertTrue(drops(helper).size() == 1 && drops(helper).getFirst().is(Items.CANDLE), "the candle should drop, got " + drops(helper));
		helper.succeed();
	}

	/** Nothing drops from breaking in creative mode, and middle-clicking gives the same good. */
	@GameTest
	public void creativeMode(GameTestHelper helper) {
		helper.setBlock(FLOOR, Blocks.STONE);
		FoodBlockEntity holder = serve(helper, Sliceable.of(new ItemStack(ModItems.PIZZA)), ModBlocks.PLACED_GOOD);
		BlockPos pos = holder.getBlockPos();
		BlockState state = holder.getBlockState();
		helper.assertTrue(state.getCloneItemStack(helper.getLevel(), pos, true).is(ModItems.PIZZA), "middle-clicking should give a pizza");
		holder.takeSlice();
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
		state.getBlock().playerWillDestroy(helper.getLevel(), pos, state, player);
		helper.getLevel().removeBlock(pos, false);
		helper.assertTrue(drops(helper).isEmpty(), "nothing should drop, but got " + drops(helper));
		helper.succeed();
	}

	private static List<ItemStack> drops(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream().map(ItemEntity::getItem).toList();
	}
}
