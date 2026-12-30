package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.CounterBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.ModBlocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;

/** The sink, and the cabinets that hang above it. What they share with counters is in {@link CounterGameTests}. */
public class SinkGameTests {
	private static final BlockPos POS = new BlockPos(3, 3, 3);
	private static final Counters.Counter OAK = Counters.ALL.getFirst();

	@GameTest
	public void neverRunsDry(GameTestHelper helper) {
		helper.setBlock(POS, OAK.sink());
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(POS.above())));
		BlockState before = helper.getBlockState(POS);

		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET, 3));

		for (int i = 0; i < 3; i++) {
			use(helper, player);
		}

		helper.assertValueEqual(player.getInventory().countItem(Items.WATER_BUCKET), 3, "water buckets");
		helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 0, "buckets left");

		// Pouring it back only empties the bucket.
		player.getInventory().clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
		use(helper, player);
		helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket should be empty, not " + player.getMainHandItem());

		player.getInventory().clearContent();
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
		use(helper, player);
		helper.assertTrue(player.getMainHandItem().is(Items.POTION) && player.getMainHandItem().get(DataComponents.POTION_CONTENTS).is(Potions.WATER), "a bottle of water");
		helper.assertTrue(helper.getBlockState(POS) == before && helper.getBlockState(POS.above()).isAir(), "nothing should be spilled");
		player.discard();
		helper.succeed();
	}

	private static void use(GameTestHelper helper, ServerPlayer player) {
		BlockPos pos = helper.absolutePos(POS);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/** Nothing can stand over the basin, in any direction or bend. */
	@GameTest
	public void hasAHole(GameTestHelper helper) {
		OAK.sink().getStateDefinition().getPossibleStates().forEach(state -> {
			helper.assertTrue(!state.isFaceSturdy(helper.getLevel(), helper.absolutePos(POS), Direction.UP), "the top should have a hole");
			var shape = state.getShape(helper.getLevel(), helper.absolutePos(POS));
			helper.assertTrue(!Shapes.joinIsNotEmpty(shape, Block.box(4, 10, 4, 12, 16, 12), BooleanOp.AND), "the basin should be empty");
			helper.assertTrue(shape.max(Direction.Axis.Y) > 1, "the tap should stick out");
		});
		helper.setBlock(POS, OAK.sink());
		helper.assertTrue(!ModBlocks.PLATE.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(POS.above())), "a plate should not stand on a sink");
		helper.succeed();
	}

	/** On each side of a block, whichever way the player looks, and next to others in both corners. */
	@GameTest
	public void cabinetsHangOnWalls(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			BlockPos wall = POS.relative(facing.getOpposite());
			helper.setBlock(wall, Blocks.STONE);
			player.setYRot(facing.getClockWise().toYRot());
			hang(helper, player, wall, facing);
			check(helper, POS, facing, StairsShape.STRAIGHT);
			helper.setBlock(wall, Blocks.AIR);

			for (Direction side : List.of(facing.getClockWise(), facing.getCounterClockWise())) {
				// The end of a row continues it.
				hang(helper, player, POS, side);
				check(helper, POS.relative(side), facing, StairsShape.STRAIGHT);
				boolean right = side == facing.getClockWise();
				BlockState turned = OAK.wallCabinet().defaultBlockState().setValue(CounterBlock.FACING, side);
				helper.setBlock(POS.relative(side), Blocks.AIR);
				helper.setBlock(POS.relative(facing.getOpposite()), turned);
				check(helper, POS, facing, right ? StairsShape.OUTER_RIGHT : StairsShape.OUTER_LEFT);
				checkVolume(helper, 8 * 8 * 16);
				helper.setBlock(POS.relative(facing.getOpposite()), Blocks.AIR);
				helper.setBlock(POS.relative(side), OAK.wallCabinet().defaultBlockState().setValue(CounterBlock.FACING, facing));
				helper.setBlock(POS.relative(facing), turned);
				check(helper, POS, facing, right ? StairsShape.INNER_RIGHT : StairsShape.INNER_LEFT);
				checkVolume(helper, 16 * 16 * 16 - 8 * 8 * 16);
				// Counters are not part of the row.
				helper.setBlock(POS.relative(facing), OAK.plain().defaultBlockState().setValue(CounterBlock.FACING, side));
				check(helper, POS, facing, StairsShape.STRAIGHT);
				helper.setBlock(POS.relative(facing), Blocks.AIR);
				helper.setBlock(POS.relative(side), Blocks.AIR);
			}

			helper.setBlock(POS, Blocks.AIR);
		}

		player.discard();
		helper.succeed();
	}

	private static void hang(GameTestHelper helper, ServerPlayer player, BlockPos on, Direction side) {
		BlockPos pos = helper.absolutePos(on);
		ItemStack stack = new ItemStack(OAK.wallCabinet());
		((BlockItem) stack.getItem()).place(new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack,
				new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false)));
	}

	private static void check(GameTestHelper helper, BlockPos pos, Direction facing, StairsShape shape) {
		BlockState state = helper.getBlockState(pos);
		helper.assertTrue(state.is(OAK.wallCabinet()) && state.getValue(CounterBlock.FACING) == facing && state.getValue(CounterBlock.SHAPE) == shape,
				"expected a cabinet facing " + facing + ", " + shape + ", not " + state);
	}

	private static void checkVolume(GameTestHelper helper, double pixels) {
		double volume = helper.getBlockState(POS).getShape(helper.getLevel(), helper.absolutePos(POS), CollisionContext.empty()).toAabbs().stream()
				.mapToDouble(box -> box.getXsize() * box.getYsize() * box.getZsize() * 4096).sum();
		helper.assertValueEqual(Math.round(volume), Math.round(pixels), "size of the corner");
	}
}
