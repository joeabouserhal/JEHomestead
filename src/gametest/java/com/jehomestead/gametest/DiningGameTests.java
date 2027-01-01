package com.jehomestead.gametest;

import java.util.List;
import java.util.function.UnaryOperator;

import com.jehomestead.block.ChairBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Cushion;
import com.jehomestead.block.Dining;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.SeatBlock;
import com.jehomestead.block.SeatEntity;
import com.jehomestead.block.TableBlock;
import com.jehomestead.block.TableclothBlockEntity;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Tables with cloths, chairs and bar stools. */
public class DiningGameTests {
	private static final BlockPos MIDDLE = new BlockPos(3, 2, 3);
	private static final Block TABLE = Dining.ALL.getFirst().table();
	private static final Block CHAIR = Dining.ALL.getFirst().chair();
	private static final Block STOOL = Dining.ALL.getFirst().stool();

	@GameTest
	public void everyWoodIsComplete(GameTestHelper helper) {
		helper.assertValueEqual(Dining.ALL.size(), 13, "number of woods");

		for (Dining.Set set : Dining.ALL) {
			for (Block block : List.of(set.table(), set.chair(), set.stool())) {
				BlockState state = block.defaultBlockState();
				helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_AXE), block + " should be broken with an axe");
				helper.assertValueEqual(state.ignitedByLava(), set.counter().planks().defaultBlockState().ignitedByLava(), block + " burns");
				helper.assertTrue(!block.getName().getString().startsWith("block."), block + " has no name");
				List<ItemStack> drops = drops(helper, state);
				helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), block + " drops " + drops);
			}

			for (Cushion cushion : Cushion.values()) {
				if (cushion != Cushion.NONE) {
					for (Block seat : List.of(set.chair(), set.stool())) {
						List<ItemStack> drops = drops(helper, seat.defaultBlockState().setValue(SeatBlock.CUSHION, cushion));
						helper.assertTrue(drops.size() == 2 && drops.get(0).is(seat.asItem()) && drops.get(1).is(cushion.wool()), cushion + " drops " + drops);
					}
				}
			}
		}

		helper.succeed();
	}

	private static List<ItemStack> drops(GameTestHelper helper, BlockState state) {
		return Block.getDrops(state, helper.getLevel(), helper.absolutePos(MIDDLE), null, null, ItemStack.EMPTY);
	}

	/** An L, which becomes a square and an L again. Then the same L turned and mirrored in every way. */
	@GameTest
	public void tablesJoin(GameTestHelper helper) {
		BlockPos east = MIDDLE.east();
		BlockPos south = MIDDLE.south();
		List.of(MIDDLE, east, south).forEach(pos -> helper.setBlock(pos, TABLE));
		BlockState bent = helper.getBlockState(MIDDLE);
		helper.assertValueEqual(bent, sides(Direction.EAST, Direction.SOUTH).setValue(TableBlock.BENDS.get(Direction.EAST), true), "the middle of an L");
		helper.assertValueEqual(helper.getBlockState(east), sides(Direction.WEST), "the end of an L");

		helper.setBlock(east.south(), TABLE);
		helper.assertValueEqual(helper.getBlockState(MIDDLE), sides(Direction.EAST, Direction.SOUTH), "the corner of a square");
		helper.setBlock(east.south(), Blocks.AIR);
		helper.assertValueEqual(helper.getBlockState(MIDDLE), bent, "an L again");
		helper.setBlock(MIDDLE.west(), Dining.ALL.get(1).table());
		helper.assertValueEqual(helper.getBlockState(MIDDLE), bent, "next to another wood");
		helper.setBlock(MIDDLE.west(), Blocks.AIR);

		for (Rotation rotation : Rotation.values()) {
			checkTurned(helper, bent.rotate(rotation), rotation::rotate, rotation.toString());
		}

		for (Mirror mirror : Mirror.values()) {
			checkTurned(helper, bent.mirror(mirror), mirror::mirror, mirror.toString());
		}

		helper.succeed();
	}

	private static void checkTurned(GameTestHelper helper, BlockState turned, UnaryOperator<Direction> turn, String how) {
		Direction.Plane.HORIZONTAL.forEach(side -> helper.setBlock(MIDDLE.relative(side), Blocks.AIR));
		helper.setBlock(MIDDLE.relative(turn.apply(Direction.EAST)), TABLE);
		helper.setBlock(MIDDLE.relative(turn.apply(Direction.SOUTH)), TABLE);
		helper.assertValueEqual(turned, helper.getBlockState(MIDDLE), "an L after " + how);
	}

	private static BlockState sides(Direction... sides) {
		BlockState state = TABLE.defaultBlockState();

		for (Direction side : sides) {
			state = state.setValue(TableBlock.SIDES.get(side), true);
		}

		return state;
	}

	/** Placed like a player does, in all four directions. */
	@GameTest
	public void chairsJoin(GameTestHelper helper) {
		for (Direction looking : Direction.Plane.HORIZONTAL) {
			ServerPlayer player = player(helper, looking);
			Direction left = looking.getClockWise();
			BlockPos leftPos = MIDDLE.relative(left);
			BlockPos rightPos = MIDDLE.relative(left.getOpposite());
			List<BlockPos> row = List.of(MIDDLE, leftPos, rightPos);
			row.forEach(pos -> helper.setBlock(pos.below(), Blocks.STONE));
			row.forEach(pos -> place(helper, player, pos));
			checkChair(helper, MIDDLE, looking.getOpposite(), true, true);
			checkChair(helper, leftPos, looking.getOpposite(), false, true);
			checkChair(helper, rightPos, looking.getOpposite(), true, false);

			helper.setBlock(leftPos, Blocks.AIR);
			checkChair(helper, MIDDLE, looking.getOpposite(), false, true);
			player.setShiftKeyDown(true);
			place(helper, player, leftPos);
			player.setShiftKeyDown(false);
			checkChair(helper, leftPos, looking.getOpposite(), false, false);
			checkChair(helper, MIDDLE, looking.getOpposite(), false, true);

			// A chair at a table faces it, and not the player.
			row.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
			helper.setBlock(leftPos, TABLE);
			place(helper, player, MIDDLE);
			checkChair(helper, MIDDLE, left, false, false);
			row.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
			player.discard();
		}

		helper.succeed();
	}

	private static void checkChair(GameTestHelper helper, BlockPos pos, Direction facing, boolean left, boolean right) {
		helper.assertValueEqual(helper.getBlockState(pos), CHAIR.defaultBlockState().setValue(ChairBlock.FACING, facing)
				.setValue(ChairBlock.LEFT, left).setValue(ChairBlock.RIGHT, right), "chair at " + pos);
	}

	@GameTest
	public void cushions(GameTestHelper helper) {
		ServerPlayer player = player(helper, Direction.NORTH);
		helper.setBlock(MIDDLE, CHAIR);
		Item red = Items.WOOL.pick(DyeColor.RED);
		ItemStack wool = new ItemStack(red, 5);
		use(helper, player, wool, MIDDLE);
		helper.assertBlockProperty(MIDDLE, ChairBlock.CUSHION, Cushion.RED);
		helper.assertValueEqual(wool.getCount(), 4, "wool left");
		// The same color again only sits down.
		use(helper, player, wool, MIDDLE);
		helper.assertValueEqual(wool.getCount(), 4, "wool left after the same color");
		player.stopRiding();
		use(helper, player, new ItemStack(Items.WOOL.pick(DyeColor.BLUE)), MIDDLE);
		helper.assertBlockProperty(MIDDLE, ChairBlock.CUSHION, Cushion.BLUE);
		helper.assertItemEntityCountIs(red, MIDDLE, 2, 1);
		ItemStack shears = new ItemStack(Items.SHEARS);
		use(helper, player, shears, MIDDLE);
		helper.assertBlockProperty(MIDDLE, ChairBlock.CUSHION, Cushion.NONE);
		helper.assertItemEntityCountIs(Items.WOOL.pick(DyeColor.BLUE), MIDDLE, 2, 1);
		helper.assertValueEqual(shears.getDamageValue(), 1, "wear of the shears");
		player.setGameMode(GameType.ADVENTURE);
		use(helper, player, wool, MIDDLE);
		helper.assertBlockProperty(MIDDLE, ChairBlock.CUSHION, Cushion.NONE);
		helper.assertValueEqual(wool.getCount(), 4, "wool left in adventure mode");
		helper.setBlock(MIDDLE.east(), CHAIR);
		use(helper, player, wool, MIDDLE.east());
		helper.assertTrue(player.isPassenger(), "sitting works in adventure mode");
		player.stopRiding();
		player.discard();
		helper.succeed();
	}

	/** Stools turn to every kind of counter, and someone on them sits higher than on a chair. */
	@GameTest
	public void barStools(GameTestHelper helper) {
		ServerPlayer player = player(helper, Direction.NORTH);
		helper.setBlock(MIDDLE.below(), Blocks.STONE);
		Counters.Counter wood = Counters.ALL.getFirst();

		for (Block counter : List.of(wood.plain(), wood.drawers(), wood.sink(), TABLE)) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(MIDDLE.relative(side), counter);
				use(helper, player, new ItemStack(STOOL), MIDDLE.below());
				helper.assertBlockProperty(MIDDLE, SeatBlock.FACING, side);
				helper.setBlock(MIDDLE, Blocks.AIR);
				helper.setBlock(MIDDLE.relative(side), Blocks.AIR);
			}
		}

		use(helper, player, new ItemStack(STOOL), MIDDLE.below());
		helper.assertBlockProperty(MIDDLE, SeatBlock.FACING, Direction.SOUTH);
		use(helper, player, new ItemStack(Items.WOOL.pick(DyeColor.RED)), MIDDLE);
		helper.assertBlockProperty(MIDDLE, SeatBlock.CUSHION, Cushion.RED);
		use(helper, player, ItemStack.EMPTY, MIDDLE);
		helper.assertTrue(player.getVehicle() instanceof SeatEntity, "the player should sit");
		helper.assertValueEqual(player.getVehicle().getY() - helper.absolutePos(MIDDLE).getY(), 13.5 / 16, "height of the seat");
		player.stopRiding();
		use(helper, player, new ItemStack(Items.SHEARS), MIDDLE);
		helper.assertBlockProperty(MIDDLE, SeatBlock.CUSHION, Cushion.NONE);
		player.discard();
		helper.succeed();
	}

	/** Every carpet comes back exactly once. */
	@GameTest
	public void tablecloths(GameTestHelper helper) {
		ServerPlayer player = player(helper, Direction.NORTH);
		BlockPos east = MIDDLE.east();
		Item red = Items.CARPET.pick(DyeColor.RED);
		Item blue = Items.CARPET.pick(DyeColor.BLUE);
		helper.setBlock(MIDDLE, TABLE);
		helper.setBlock(east, TABLE);
		helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(MIDDLE)) == null, "a bare table needs no block entity");
		ItemStack carpet = new ItemStack(red, 5);
		use(helper, player, carpet, MIDDLE);
		checkCloth(helper, MIDDLE, DyeColor.RED);
		checkCloth(helper, east, null);
		helper.assertValueEqual(carpet.getCount(), 4, "carpets left");
		use(helper, player, carpet, MIDDLE);
		helper.assertValueEqual(carpet.getCount(), 4, "carpets left after the same color");
		helper.assertBlockPresent(Blocks.AIR, MIDDLE.above());

		use(helper, player, new ItemStack(blue), MIDDLE);
		checkCloth(helper, MIDDLE, DyeColor.BLUE);
		helper.assertItemEntityCountIs(red, MIDDLE, 2, 1);
		ItemStack shears = new ItemStack(Items.SHEARS);
		use(helper, player, shears, MIDDLE);
		checkCloth(helper, MIDDLE, null);
		helper.assertItemEntityCountIs(blue, MIDDLE, 2, 1);
		helper.assertValueEqual(shears.getDamageValue(), 1, "wear of the shears");
		helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(MIDDLE)) == null, "the block entity should be gone");
		player.setGameMode(GameType.ADVENTURE);
		use(helper, player, carpet, MIDDLE);
		checkCloth(helper, MIDDLE, null);
		player.setGameMode(GameType.SURVIVAL);

		// The cloth stays when the tables join, and a plate stands on it.
		use(helper, player, carpet, MIDDLE);
		use(helper, player, new ItemStack(ModBlocks.PLATE), MIDDLE);
		helper.assertBlockPresent(ModBlocks.PLATE, MIDDLE.above());
		helper.setBlock(east, Blocks.AIR);
		checkCloth(helper, MIDDLE, DyeColor.RED);
		helper.getLevel().destroyBlock(helper.absolutePos(MIDDLE), true);
		helper.assertItemEntityCountIs(red, MIDDLE, 2, 2);
		helper.assertItemEntityCountIs(TABLE.asItem(), MIDDLE, 2, 1);

		// Nobody gets a carpet back for free in creative mode.
		helper.killAllEntitiesOfClass(ItemEntity.class);
		player.setGameMode(GameType.CREATIVE);
		helper.setBlock(MIDDLE, TABLE);
		use(helper, player, new ItemStack(red), MIDDLE);
		use(helper, player, new ItemStack(Items.SHEARS), MIDDLE);
		helper.assertItemEntityCountIs(red, MIDDLE, 2, 0);
		player.discard();
		helper.succeed();
	}

	private static void checkCloth(GameTestHelper helper, BlockPos pos, DyeColor color) {
		helper.assertBlockProperty(pos, TableBlock.CLOTH, color != null);

		if (color != null) {
			helper.assertValueEqual(helper.getBlockEntity(pos, TableclothBlockEntity.class).getColor(), color, "color of the cloth");
		}
	}

	/** The cloth is saved, and tables of older worlds, which have no such property, stay bare. */
	@GameTest
	public void clothsAreSaved(GameTestHelper helper) {
		HolderLookup.Provider registries = helper.getLevel().registryAccess();
		TableclothBlockEntity cloth = new TableclothBlockEntity(helper.absolutePos(MIDDLE), TABLE.defaultBlockState().setValue(TableBlock.CLOTH, true));
		cloth.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, colorTag("green")));
		helper.assertValueEqual(cloth.getColor(), DyeColor.GREEN, "loaded color");
		helper.assertValueEqual(cloth.getUpdateTag(registries).getStringOr("color", ""), "green", "saved color");
		CompoundTag old = new CompoundTag();
		old.putString("id", "jehomestead:oak_table");
		BlockState state = BlockState.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow();
		helper.assertTrue(state.is(TABLE) && !state.getValue(TableBlock.CLOTH), "an old table is " + state);
		helper.succeed();
	}

	private static CompoundTag colorTag(String color) {
		CompoundTag tag = new CompoundTag();
		tag.putString("color", color);
		return tag;
	}

	/** They keep the water when they join, and leave it behind when they break. */
	@GameTest
	public void standInWater(GameTestHelper helper) {
		ServerPlayer player = player(helper, Direction.NORTH);

		for (Block block : List.of(TABLE, CHAIR)) {
			BlockPos east = MIDDLE.east();

			for (BlockPos pos : List.of(MIDDLE, east)) {
				helper.setBlock(pos.below(), Blocks.STONE);
				helper.setBlock(pos, Blocks.WATER);
				use(helper, player, new ItemStack(block), pos.below());
				helper.assertBlockPresent(block, pos);
			}

			BooleanProperty joined = block == TABLE ? TableBlock.SIDES.get(Direction.EAST) : ChairBlock.LEFT;
			helper.assertBlockProperty(MIDDLE, joined, true);
			helper.assertBlockProperty(MIDDLE, BlockStateProperties.WATERLOGGED, true);
			helper.assertTrue(helper.getBlockState(MIDDLE).getFluidState().isSource(), block + " should be in water");
			helper.setBlock(east, Blocks.AIR);
			helper.assertBlockProperty(MIDDLE, joined, false);
			helper.assertBlockProperty(MIDDLE, BlockStateProperties.WATERLOGGED, true);

			if (block == CHAIR) {
				use(helper, player, ItemStack.EMPTY, MIDDLE);
				helper.assertTrue(player.getVehicle() instanceof SeatEntity, "the player should sit in water");
				player.stopRiding();
			}

			ItemStack bucket = ((SimpleWaterloggedBlock) block).pickupBlock(player, helper.getLevel(), helper.absolutePos(MIDDLE), helper.getBlockState(MIDDLE));
			helper.assertTrue(bucket.is(Items.WATER_BUCKET), "a bucket should take the water");
			helper.assertBlockProperty(MIDDLE, BlockStateProperties.WATERLOGGED, false);
			helper.setBlock(MIDDLE, helper.getBlockState(MIDDLE).setValue(BlockStateProperties.WATERLOGGED, true));
			helper.getLevel().destroyBlock(helper.absolutePos(MIDDLE), false);
			helper.assertBlockPresent(Blocks.WATER, MIDDLE);
			helper.setBlock(MIDDLE, Blocks.AIR);
		}

		player.discard();
		helper.succeed();
	}

	@GameTest
	public void sitting(GameTestHelper helper) {
		ServerPlayer player = player(helper, Direction.NORTH);
		ServerPlayer other = player(helper, Direction.NORTH);
		helper.setBlock(MIDDLE.below(), Blocks.STONE);
		helper.setBlock(MIDDLE.south().below(), Blocks.STONE);
		helper.setBlock(MIDDLE, CHAIR.defaultBlockState().setValue(ChairBlock.FACING, Direction.SOUTH));
		helper.setBlock(MIDDLE.above(), Blocks.STONE);
		use(helper, player, ItemStack.EMPTY, MIDDLE);
		helper.assertTrue(!player.isPassenger(), "nobody should sit inside a wall");
		helper.setBlock(MIDDLE.above(), Blocks.AIR);
		use(helper, player, ItemStack.EMPTY, MIDDLE);
		helper.assertTrue(player.getVehicle() instanceof SeatEntity, "the player should sit");
		use(helper, other, ItemStack.EMPTY, MIDDLE);
		helper.assertTrue(!other.isPassenger(), "the chair is taken");

		player.stopRiding();
		Vec3 front = Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE.south()));
		helper.assertTrue(player.position().distanceTo(front) < 0.01, "stands up at " + player.position() + " and not " + front);

		helper.runAfterDelay(2, () -> {
			helper.assertValueEqual(seats(helper), 0, "seats after standing up");
			use(helper, player, ItemStack.EMPTY, MIDDLE);
			helper.assertValueEqual(seats(helper), 1, "seats with a player");
			helper.setBlock(MIDDLE, Blocks.AIR);
		});
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(!player.isPassenger(), "breaking the chair should end sitting");
			helper.assertValueEqual(seats(helper), 0, "seats without a chair");
			player.discard();
			other.discard();
			helper.succeed();
		});
	}

	private static int seats(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(SeatEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(1)).size();
	}

	private static ServerPlayer player(GameTestHelper helper, Direction looking) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos behind = helper.absolutePos(MIDDLE.relative(looking.getOpposite(), 2));
		player.snapTo(behind.getX() + 0.5, behind.getY(), behind.getZ() + 0.5, looking.toYRot(), 30);
		return player;
	}

	private static void place(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		use(helper, player, new ItemStack(CHAIR), pos.below());
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
		BlockPos clicked = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false));
	}
}
