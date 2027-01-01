package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.CurtainBlock;
import com.jehomestead.block.Curtains;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PendantLampBlock;
import com.jehomestead.block.Trim;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Curtains and pendant lamps. */
public class RoomGameTests {
	private static final BlockPos CORNER = new BlockPos(2, 2, 3);
	private static final Block CURTAIN = Curtains.ALL.getFirst().block();

	@GameTest
	public void everythingIsComplete(GameTestHelper helper) {
		helper.assertValueEqual(Curtains.ALL.size(), 16, "number of curtains");

		for (Curtains.Curtain curtain : Curtains.ALL) {
			List<ItemStack> drops = drops(helper, curtain.block().defaultBlockState());
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(curtain.block().asItem()), curtain + " drops " + drops);
			helper.assertTrue(curtain.block().defaultBlockState().ignitedByLava(), curtain + " should burn like wool");
			helper.assertTrue(!curtain.block().getName().getString().startsWith("block."), curtain + " has no name");
		}

		for (Trim trim : Trim.values()) {
			List<ItemStack> drops = drops(helper, ModBlocks.PENDANT_LAMP.defaultBlockState().setValue(PendantLampBlock.TRIM, trim).setValue(PendantLampBlock.LIT, false));
			helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst(), trim.on(new ItemStack(ModBlocks.PENDANT_LAMP), PendantLampBlock.TRIM)), trim + " drops " + drops);
		}

		helper.assertTrue(ModBlocks.PENDANT_LAMP.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "lamps should be broken with a pickaxe");
		helper.succeed();
	}

	private static List<ItemStack> drops(GameTestHelper helper, BlockState state) {
		return Block.getDrops(state, helper.getLevel(), helper.absolutePos(CORNER), null, null, ItemStack.EMPTY);
	}

	/** Three wide and two high, on a wall in the north. */
	@GameTest
	public void curtainsOpenTogether(GameTestHelper helper) {
		ServerPlayer player = player(helper);

		for (int x = 0; x < 3; x++) {
			for (int y = 1; y >= 0; y--) {
				BlockPos pos = CORNER.offset(x, y, 0);
				helper.setBlock(pos.north(), Blocks.STONE);
				use(helper, player, new ItemStack(CURTAIN), pos.north(), Direction.SOUTH);
				helper.assertBlockProperty(pos, CurtainBlock.FACING, Direction.SOUTH);
			}
		}

		for (int x = 0; x < 3; x++) {
			for (int y = 0; y < 2; y++) {
				// Someone behind it, who looks south, has the east on the left.
				check(helper, CORNER.offset(x, y, 0), false, x < 2, x > 0, y == 0);
			}
		}

		// The same color on another wall, and another color next to it, are not a part of it.
		BlockPos other = CORNER.offset(3, 0, 0);
		helper.setBlock(other, CURTAIN.defaultBlockState().setValue(CurtainBlock.FACING, Direction.WEST));
		helper.setBlock(CORNER.above(2), Curtains.ALL.get(5).block().defaultBlockState().setValue(CurtainBlock.FACING, Direction.SOUTH));
		use(helper, player, ItemStack.EMPTY, CORNER.east(), Direction.SOUTH);

		for (int x = 0; x < 3; x++) {
			for (int y = 0; y < 2; y++) {
				check(helper, CORNER.offset(x, y, 0), true, x < 2, x > 0, y == 0);
			}
		}

		helper.assertBlockProperty(other, CurtainBlock.OPEN, false);
		helper.assertBlockProperty(CORNER.above(2), CurtainBlock.OPEN, false);
		BlockPos middle = helper.absolutePos(CORNER.east());
		helper.assertTrue(helper.getBlockState(CORNER.east()).getShape(helper.getLevel(), middle).isEmpty(), "nothing should be between the ends");
		helper.assertTrue(!helper.getBlockState(CORNER).getShape(helper.getLevel(), helper.absolutePos(CORNER)).isEmpty(), "the ends should be there");
		helper.assertTrue(helper.getBlockState(CORNER).getCollisionShape(helper.getLevel(), helper.absolutePos(CORNER)).isEmpty(), "open curtains should let players through");

		// What is added to an open curtain is open too. With another curtain in the hand, its edge does not close it.
		helper.setBlock(other, Blocks.AIR);
		use(helper, player, new ItemStack(CURTAIN), CORNER.offset(2, 0, 0), Direction.EAST);
		check(helper, other, true, false, true, false);
		helper.setBlock(other, Blocks.AIR);

		// Breaking a part makes new ends.
		helper.setBlock(CORNER.east(), Blocks.AIR);
		check(helper, CORNER, true, false, false, true);
		check(helper, CORNER.offset(2, 0, 0), true, false, false, true);
		use(helper, player, ItemStack.EMPTY, CORNER, Direction.SOUTH);
		check(helper, CORNER.offset(2, 0, 0), false, false, false, true);
		helper.setBlock(CORNER.above(), Blocks.AIR);
		check(helper, CORNER, false, false, false, false);
		player.discard();
		helper.succeed();
	}

	private static void check(GameTestHelper helper, BlockPos pos, boolean open, boolean left, boolean right, boolean above) {
		BlockState expected = CURTAIN.defaultBlockState().setValue(CurtainBlock.FACING, Direction.SOUTH).setValue(CurtainBlock.OPEN, open)
				.setValue(CurtainBlock.LEFT, left).setValue(CurtainBlock.RIGHT, right).setValue(CurtainBlock.ABOVE, above);
		helper.assertValueEqual(helper.getBlockState(pos), expected, "curtain at " + pos);
	}

	@GameTest
	public void lamps(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos ceiling = CORNER.above(3);
		BlockPos lamp = ceiling.below();
		ItemStack gold = Trim.GOLD.on(new ItemStack(ModBlocks.PENDANT_LAMP, 3), PendantLampBlock.TRIM);
		helper.setBlock(CORNER, Blocks.STONE);
		use(helper, player, gold, CORNER, Direction.UP);
		helper.assertBlockPresent(Blocks.AIR, CORNER.above());
		helper.setBlock(ceiling, Blocks.STONE);
		use(helper, player, gold, ceiling, Direction.DOWN);
		helper.assertBlockProperty(lamp, PendantLampBlock.TRIM, Trim.GOLD);
		helper.assertValueEqual(gold.getCount(), 2, "lamps left");
		helper.assertValueEqual(helper.getBlockState(lamp).getLightEmission(), Blocks.LANTERN.defaultBlockState().getLightEmission(), "light");
		use(helper, player, ItemStack.EMPTY, lamp, Direction.SOUTH);
		helper.assertValueEqual(helper.getBlockState(lamp).getLightEmission(), 0, "light when it is off");
		use(helper, player, ItemStack.EMPTY, lamp, Direction.SOUTH);
		helper.assertBlockProperty(lamp, PendantLampBlock.LIT, true);
		helper.setBlock(ceiling, Blocks.IRON_CHAIN);
		helper.assertBlockPresent(ModBlocks.PENDANT_LAMP, lamp);
		helper.setBlock(ceiling, Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, lamp);
		helper.assertItemEntityCountIs(ModBlocks.PENDANT_LAMP_ITEM, lamp, 4, 1);
		player.discard();
		helper.succeed();
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos behind = helper.absolutePos(CORNER.offset(1, 0, 3));
		player.snapTo(behind.getX() + 0.5, behind.getY(), behind.getZ() + 0.5, Direction.NORTH.toYRot(), 0);
		return player;
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction side) {
		BlockPos clicked = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked).relative(side, 0.5), side, clicked, false));
	}
}
