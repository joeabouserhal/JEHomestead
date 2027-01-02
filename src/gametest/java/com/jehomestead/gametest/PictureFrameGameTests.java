package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.picture.FrameContents;
import com.jehomestead.picture.FramePackets;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrameEntity;
import com.jehomestead.picture.PictureFrames;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Hanging up, standing, resizing, taking down and protecting picture frames. */
public class PictureFrameGameTests {
	/** The block of the wall that is clicked. The wall is seven blocks wide and six high. */
	private static final BlockPos WALL = new BlockPos(4, 3, 1);

	/** Every style in every size on a wall, and what it drops. */
	@GameTest
	public void hangsInEveryStyleAndSize(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = player(helper, GameType.SURVIVAL);

		for (PictureFrames.Style style : PictureFrames.ALL) {
			for (FrameSize size : FrameSize.values()) {
				ItemStack stack = new ItemStack(style.item());

				if (size != FrameSize.SMALL_SQUARE) {
					stack.set(PictureFrames.CONTENTS, new FrameContents(size));
				}

				ItemStack before = stack.copy();
				PictureFrameEntity frame = use(helper, player, stack, WALL, Direction.SOUTH);
				String name = style.name() + " " + size.getSerializedName();
				helper.assertTrue(stack.isEmpty(), name + " should be used up");
				helper.assertTrue(frame.getStyle() == style && frame.getSize() == size && !frame.isStanding(), name + " is " + frame.getStyle().name() + " " + frame.getSize());
				AABB box = frame.getBoundingBox();
				helper.assertTrue(box.getXsize() == size.width() && box.getYsize() == size.height(), name + " covers " + box);
				helper.assertTrue(box.inflate(0.01).contains(Vec3.atCenterOf(helper.absolutePos(WALL.south())).subtract(0, 0, 0.45)), name + " should cover the clicked block");
				helper.assertTrue(ItemStack.matches(frame.getPickResult(), before), name + " is picked as " + frame.getPickResult());
				frame.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
				helper.assertTrue(frame.isRemoved(), name + " should break");
				List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM);
				helper.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), before), name + " drops " + drops);
				drops.forEach(ItemEntity::discard);
			}
		}

		helper.succeed();
	}

	/** Something is in the way on one side, then on all sides, and then it is small again in the old place. */
	@GameTest
	public void movesOverForLargeSizes(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		BlockPos front = WALL.south();
		PictureFrameEntity frame = hang(helper, player);
		AABB small = frame.getBoundingBox();
		// On the floor of the room, and with a block to the right.
		for (int x = 1; x <= 7; x++) {
			helper.setBlock(new BlockPos(x, 2, 2), Blocks.STONE);
		}

		helper.setBlock(front.east(), Blocks.STONE);
		resize(player, frame, FrameSize.LARGE_SQUARE);
		AABB box = frame.getBoundingBox();
		BlockPos corner = helper.absolutePos(front);
		helper.assertTrue(frame.getSize() == FrameSize.LARGE_SQUARE, "there is room above and to the left");
		helper.assertTrue(box.minY == corner.getY() && box.maxX == corner.getX() + 1, "should have moved up and to the left: " + box + " from " + corner);
		helper.assertTrue(frame.survives(), "should hang there");
		resize(player, frame, FrameSize.SMALL_SQUARE);
		helper.assertValueEqual(frame.getBoundingBox(), small, "small again in the old place");
		helper.setBlock(front.west(), Blocks.STONE);

		for (FrameSize size : FrameSize.values()) {
			helper.assertTrue((frame.findRoom(size) != null) == (size.width() == 1), size + " next to two blocks");
		}

		resize(player, frame, FrameSize.SQUARE);
		helper.assertTrue(frame.getSize() == FrameSize.SMALL_SQUARE, "no room for two blocks");
		helper.succeed();
	}

	/** Also with another frame and a painting in the way, and without a part of the wall. */
	@GameTest(maxTicks = 130)
	public void needsAFreeWall(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		PictureFrameEntity frame = hang(helper, player);
		helper.assertTrue(use(helper, player, new ItemStack(PictureFrames.ALL.getFirst().item()), WALL, Direction.SOUTH) == null, "two in the same place");
		PictureFrameEntity other = use(helper, player, new ItemStack(PictureFrames.ALL.getLast().item()), WALL.east(), Direction.SOUTH);
		helper.assertTrue(other != null, "two next to each other");
		resize(player, frame, FrameSize.SMALL_WIDE);
		helper.assertTrue(frame.getBoundingBox().maxX == helper.absolutePos(WALL).getX() + 1, "should grow away from the other frame");
		helper.setBlock(WALL.west(), Blocks.AIR);
		helper.assertTrue(!frame.survives() && frame.findRoom(FrameSize.SMALL_WIDE) == null && frame.findRoom(FrameSize.SMALL_LONG) != null, "without a part of the wall");
		helper.succeedWhen(() -> {
			helper.assertTrue(frame.isRemoved() && !other.isRemoved(), "should fall down without its wall");
			helper.assertTrue(helper.getEntities(EntityTypes.ITEM).getFirst().getItem().get(PictureFrames.CONTENTS).size() == FrameSize.SMALL_WIDE, "should keep its size");
		});
	}

	@GameTest
	public void standsOnBlocks(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		BlockPos table = new BlockPos(4, 1, 4);
		helper.setBlock(table, Blocks.OAK_FENCE);

		for (Direction look : Direction.Plane.HORIZONTAL) {
			player.setYRot(look.toYRot());
			ItemStack stack = new ItemStack(PictureFrames.METAL.getFirst().item());
			stack.set(PictureFrames.CONTENTS, new FrameContents(FrameSize.LARGE_WIDE));
			PictureFrameEntity frame = use(helper, player, stack, table, Direction.UP);
			helper.assertTrue(frame != null && frame.isStanding() && frame.getDirection() == look.getOpposite(), "should stand and look at the player");
			helper.assertTrue(frame.getSize() == FrameSize.SMALL_SQUARE, "only small ones stand");
			helper.assertTrue(frame.findRoom(FrameSize.SMALL_SQUARE) != null && frame.findRoom(FrameSize.SMALL_WIDE) == null, "stays small");
			frame.discard();
		}

		PictureFrameEntity frame = use(helper, player, new ItemStack(PictureFrames.METAL.getFirst().item()), table, Direction.UP);
		helper.assertTrue(use(helper, player, new ItemStack(PictureFrames.METAL.getFirst().item()), table, Direction.DOWN) == null, "not on ceilings");
		helper.setBlock(table, Blocks.AIR);
		helper.assertFalse(frame.survives(), "should not float");
		helper.succeed();
	}

	/** Others can't change it, and neither can the owner from afar or without the right to build. */
	@GameTest
	public void onlyItsOwnerChangesIt(GameTestHelper helper) {
		wall(helper);
		ServerPlayer owner = player(helper, GameType.SURVIVAL);
		ServerPlayer other = player(helper, GameType.SURVIVAL);
		PictureFrameEntity frame = hang(helper, owner);
		resize(other, frame, FrameSize.SQUARE);
		helper.assertTrue(frame.getSize() == FrameSize.SMALL_SQUARE && !frame.canBeChangedBy(other), "somebody else's frame");
		Vec3 place = owner.position();
		owner.setPos(place.add(0, 0, 30));
		resize(owner, frame, FrameSize.SQUARE);
		helper.assertTrue(frame.getSize() == FrameSize.SMALL_SQUARE, "from afar");
		owner.setPos(place);
		owner.getAbilities().mayBuild = false;
		resize(owner, frame, FrameSize.SQUARE);
		helper.assertTrue(frame.getSize() == FrameSize.SMALL_SQUARE, "in adventure mode");
		owner.getAbilities().mayBuild = true;
		resize(owner, frame, FrameSize.SQUARE);
		helper.assertTrue(frame.getSize() == FrameSize.SQUARE, "the owner");
		FramePackets.resize(owner, new FramePackets.Resize(-5, FrameSize.SQUARE));
		FramePackets.resize(owner, new FramePackets.Resize(owner.getId(), FrameSize.SQUARE));

		// It belongs to whoever hangs it up.
		frame.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(other), 1);
		ItemStack stack = helper.getEntities(EntityTypes.ITEM).getFirst().getItem();
		PictureFrameEntity again = use(helper, other, stack, WALL, Direction.SOUTH);
		helper.assertTrue(again.canBeChangedBy(other) && !again.canBeChangedBy(owner) && again.getSize() == FrameSize.SQUARE, "the new owner");
		helper.succeed();
	}

	@GameTest
	public void isSaved(GameTestHelper helper) {
		wall(helper);
		ServerPlayer owner = player(helper, GameType.SURVIVAL);
		PictureFrameEntity frame = use(helper, owner, new ItemStack(PictureFrames.METAL.get(2).item()), WALL, Direction.SOUTH);
		helper.setBlock(WALL.south().east(), Blocks.STONE);
		resize(owner, frame, FrameSize.LARGE_LONG);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		frame.saveWithoutId(output);
		PictureFrameEntity loaded = new PictureFrameEntity(PictureFrames.ENTITY, helper.getLevel());
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
		helper.assertTrue(loaded.getStyle() == frame.getStyle() && loaded.getSize() == FrameSize.LARGE_LONG && loaded.getDirection() == Direction.SOUTH, "style, size and direction");
		helper.assertValueEqual(loaded.getBoundingBox(), frame.getBoundingBox(), "place");
		frame.discard();
		helper.assertTrue(loaded.canBeChangedBy(owner) && !loaded.canBeChangedBy(player(helper, GameType.SURVIVAL)), "owner");
		helper.assertValueEqual(loaded.findRoom(FrameSize.SMALL_SQUARE), helper.absolutePos(WALL.south()), "where it was put up");
		helper.succeed();
	}

	private static void wall(GameTestHelper helper) {
		for (int x = 1; x <= 7; x++) {
			for (int y = 1; y <= 6; y++) {
				helper.setBlock(new BlockPos(x, y, 1), Blocks.STONE);
			}
		}
	}

	private static PictureFrameEntity hang(GameTestHelper helper, Player player) {
		return use(helper, player, new ItemStack(PictureFrames.ALL.getFirst().item()), WALL, Direction.SOUTH);
	}

	/** @return the new frame, or null if there is none */
	private static PictureFrameEntity use(GameTestHelper helper, Player player, ItemStack stack, BlockPos block, Direction side) {
		List<PictureFrameEntity> before = helper.getEntities(PictureFrames.ENTITY);
		BlockPos pos = helper.absolutePos(block);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false)));
		return helper.getEntities(PictureFrames.ENTITY).stream().filter(frame -> !before.contains(frame)).findFirst().orElse(null);
	}

	private static void resize(ServerPlayer player, PictureFrameEntity frame, FrameSize size) {
		FramePackets.resize(player, new FramePackets.Resize(frame.getId(), size));
	}

	private static ServerPlayer player(GameTestHelper helper, GameType mode) {
		ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(mode);
		player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 5))));
		return player;
	}
}
