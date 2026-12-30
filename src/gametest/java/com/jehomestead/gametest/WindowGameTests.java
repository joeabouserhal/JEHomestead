package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.WindowBlock;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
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
			List<Item> cut = helper.getLevel().recipeAccess().getRecipes().stream()
					.filter(recipe -> recipe.value().getType() == RecipeType.STONECUTTING)
					.map(recipe -> (StonecutterRecipe) recipe.value())
					.filter(recipe -> recipe.matches(new SingleRecipeInput(new ItemStack(window.pane())), helper.getLevel()))
					.map(recipe -> recipe.assemble(new SingleRecipeInput(new ItemStack(window.pane()))).getItem())
					.toList();
			helper.assertValueEqual(cut.size(), 6, "designs for " + window.pane());
			helper.assertTrue(cut.contains(window.block().asItem()), window.block() + " can't be made");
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
