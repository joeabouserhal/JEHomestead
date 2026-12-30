package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.GlassCutterMenu;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.WindowBlock;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class WindowGameTests {
	private static final BlockPos CORNER = new BlockPos(1, 1, 1);

	@GameTest
	public void everyWindowIsComplete(GameTestHelper helper) {
		helper.assertValueEqual(Windows.ALL.size(), 6 * 17, "number of windows");

		for (Windows.Window window : Windows.ALL) {
			BlockState state = window.block().defaultBlockState();
			helper.assertTrue(Windows.cut(new ItemStack(window.pane()), window.design()).orElseThrow() == window, window.block() + " can't be made");
			List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(CORNER), null, null, ItemStack.EMPTY);
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(window.block().asItem()), window.block() + " drops " + drops);
			helper.assertTrue(!window.block().getName().getString().startsWith("block."), window.block() + " has no name");
			helper.assertTrue(!state.getValue(WindowBlock.WHITE_FRAME) && !state.getValue(IronBarsBlock.NORTH), window.block() + " starts with " + state);

			if (window.color() != null) {
				helper.assertValueEqual(((BeaconBeamBlock) window.block()).getColor(), ((BeaconBeamBlock) window.pane()).getColor(), "beam through " + window.block());
			}
		}

		helper.succeed();
	}

	/** Chooses a design once, and cuts panes of two colors with it. */
	@GameTest
	public void cutsPanes(GameTestHelper helper) {
		RecipeGameTests.craft(helper, ModBlocks.GLASS_CUTTER_ITEM, 1, List.of(),
				Items.IRON_INGOT, Items.GLASS, Items.AIR, Items.OAK_PLANKS, Items.CHERRY_PLANKS, Items.AIR, Items.OAK_PLANKS, Items.OAK_PLANKS);
		helper.setBlock(CORNER, ModBlocks.GLASS_CUTTER);
		// Only real players get their panes back.
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(CORNER)));
		Inventory inventory = player.getInventory();
		inventory.setItem(0, new ItemStack(Items.GLASS_PANE, 40));
		inventory.setItem(1, new ItemStack(Items.STAINED_GLASS_PANE.pick(DyeColor.RED), 3));
		inventory.setItem(2, new ItemStack(Items.GLASS, 5));
		GlassCutterMenu menu = (GlassCutterMenu) helper.getBlockState(CORNER).getMenuProvider(helper.getLevel(), helper.absolutePos(CORNER))
				.createMenu(1, inventory, player);
		helper.assertTrue(menu.stillValid(player), "the menu should stay open");
		int hotbar = 2 + 27;

		click(menu, player, hotbar + 2);
		helper.assertTrue(menu.getPane().isEmpty(), "only panes fit");
		click(menu, player, hotbar);
		helper.assertValueEqual(menu.getPane().getCount(), 40, "panes in the cutter");
		helper.assertTrue(result(menu).isEmpty(), "no design is chosen yet");
		helper.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 6), "there are only six designs");
		helper.assertTrue(menu.clickMenuButton(player, WindowDesign.GOTHIC.ordinal()), "Gothic can be chosen");
		helper.assertTrue(result(menu).is(window(WindowDesign.GOTHIC, null)), "a Gothic window, not " + result(menu));

		// One by hand, which leaves the next one in the slot.
		menu.clicked(GlassCutterMenu.RESULT, 0, ContainerInput.PICKUP, player);
		helper.assertTrue(menu.getCarried().is(window(WindowDesign.GOTHIC, null)) && menu.getCarried().getCount() == 1, "holds " + menu.getCarried());
		helper.assertTrue(menu.getPane().getCount() == 39 && result(menu).getCount() == 1, "one pane is used up");
		menu.setCarried(ItemStack.EMPTY);

		click(menu, player, GlassCutterMenu.RESULT);
		helper.assertValueEqual(inventory.countItem(window(WindowDesign.GOTHIC, null)), 39, "windows from one shift-click");
		helper.assertTrue(menu.getPane().isEmpty() && result(menu).isEmpty(), "all panes are used up");

		click(menu, player, hotbar + 1);
		helper.assertTrue(result(menu).is(window(WindowDesign.GOTHIC, DyeColor.RED)), "the design stays chosen for red glass, not " + result(menu));
		menu.clickMenuButton(player, WindowDesign.ROSE.ordinal());
		helper.assertTrue(result(menu).is(window(WindowDesign.ROSE, DyeColor.RED)), "a red Rose window, not " + result(menu));

		// With a full inventory, nothing may get lost.
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
		}

		click(menu, player, GlassCutterMenu.RESULT);
		helper.assertTrue(menu.getPane().getCount() == 3 && result(menu).getCount() == 1, "nothing is cut without room");
		inventory.setItem(4, ItemStack.EMPTY);
		menu.removed(player);
		helper.assertValueEqual(inventory.countItem(Items.STAINED_GLASS_PANE.pick(DyeColor.RED)), 3, "panes given back");
		helper.assertValueEqual(inventory.countItem(window(WindowDesign.ROSE, DyeColor.RED)), 0, "windows given for free");
		helper.setBlock(CORNER, Blocks.AIR);
		helper.assertTrue(!menu.stillValid(player), "the menu should close with the block gone");
		player.discard();
		helper.succeed();
	}

	private static void click(GlassCutterMenu menu, Player player, int slot) {
		menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
	}

	private static ItemStack result(GlassCutterMenu menu) {
		return menu.slots.get(GlassCutterMenu.RESULT).getItem();
	}

	private static Item window(WindowDesign design, DyeColor color) {
		return Windows.of(design).stream().filter(window -> window.color() == color).findFirst().orElseThrow().block().asItem();
	}

	/** Dyes a window of mixed colors with a bend in it, which must not reach the other window next to it. */
	@GameTest
	public void dyesTheWholeFrame(GameTestHelper helper) {
		List<Windows.Window> grids = Windows.of(WindowDesign.GRID);

		for (int y = 0; y < 3; y++) {
			for (int i = 0; i < 4; i++) {
				helper.setBlock(CORNER.offset(i, y, 0), grids.get(y * 4 + i).block());
				helper.setBlock(CORNER.offset(0, y, i), grids.get(y).block());
			}

			helper.setBlock(CORNER.offset(4, y, 0), Windows.of(WindowDesign.STAR).getFirst().block());
		}

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack white = new ItemStack(Items.DYE.white(), 5);
		use(helper, player, white, CORNER.offset(3, 2, 0));
		helper.assertValueEqual(white.getCount(), 4, "white dye left");
		checkFrames(helper, true);
		use(helper, player, white, CORNER.offset(0, 0, 3));
		helper.assertValueEqual(white.getCount(), 4, "white dye left when it is white already");

		// A new part takes on the frame of the window it is added to.
		helper.setBlock(CORNER.offset(1, 2, 0), Blocks.AIR);
		ItemStack part = new ItemStack(grids.getLast().block());
		player.setItemInHand(InteractionHand.MAIN_HAND, part);
		part.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, CORNER.offset(1, 1, 0))));
		BlockState added = helper.getBlockState(CORNER.offset(1, 2, 0));
		helper.assertTrue(added.is(grids.getLast().block()) && added.getValue(IronBarsBlock.EAST) && added.getValue(IronBarsBlock.WEST), "placed " + added);
		checkFrames(helper, true);

		ItemStack black = new ItemStack(Items.DYE.black(), 1);
		use(helper, player, black, CORNER);
		helper.assertTrue(black.isEmpty(), "the black dye should be used up");
		checkFrames(helper, false);
		helper.succeed();
	}

	private static void checkFrames(GameTestHelper helper, boolean white) {
		for (int y = 0; y < 3; y++) {
			for (int i = 0; i < 4; i++) {
				for (BlockPos pos : List.of(CORNER.offset(i, y, 0), CORNER.offset(0, y, i))) {
					helper.assertTrue(helper.getBlockState(pos).getValue(WindowBlock.WHITE_FRAME) == white, pos + " should " + (white ? "" : "not ") + "be white");
				}
			}

			helper.assertTrue(!helper.getBlockState(CORNER.offset(4, y, 0)).getValue(WindowBlock.WHITE_FRAME), "the other window should stay dark");
		}
	}

	private static void use(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		helper.getBlockState(pos).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper, pos));
	}

	private static BlockHitResult hit(GameTestHelper helper, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		return new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false);
	}
}
