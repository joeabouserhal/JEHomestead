package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.ChurchCandleBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.CurtainBlock;
import com.jehomestead.block.Curtains;
import com.jehomestead.block.Dining;
import com.jehomestead.block.IconBlock;
import com.jehomestead.block.Icons;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PendantLampBlock;
import com.jehomestead.block.SmallIconsBlockEntity;
import com.jehomestead.block.Trim;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Curtains, pendant lamps, icons and church candles. */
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

	/** On everything that a candle would stand on, placed one by one, lit, put out and broken again. */
	@GameTest
	public void churchCandles(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos pos = CORNER.above();
		Block block = ModBlocks.CHURCH_CANDLE;
		int most = ChurchCandleBlock.PLACES.size();

		for (Block surface : List.of(Blocks.STONE, Dining.ALL.getFirst().table(), Counters.ALL.getFirst().plain())) {
			helper.setBlock(CORNER, surface);
			use(helper, player, new ItemStack(block), CORNER, Direction.UP);
			helper.assertBlockPresent(block, pos);
			helper.assertBlockProperty(pos, ChurchCandleBlock.CANDLES, 1);
			helper.setBlock(pos, Blocks.AIR);
		}

		ItemStack candles = new ItemStack(block, 20);
		use(helper, player, candles, CORNER, Direction.UP);

		for (int count = 2; count <= most; count++) {
			use(helper, player, candles, pos, Direction.UP);
			helper.assertBlockProperty(pos, ChurchCandleBlock.CANDLES, count);

			if (count == 4) {
				use(helper, player, new ItemStack(Items.FLINT_AND_STEEL), pos, Direction.UP);
			}

			helper.assertBlockProperty(pos, ChurchCandleBlock.LIT, count >= 4);
			helper.assertValueEqual(helper.getBlockState(pos).getLightEmission(), count < 4 ? 0 : (3 * count + 1) / 2, "light of " + count);
			List<ItemStack> drops = drops(helper, helper.getBlockState(pos));
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == count, count + " drop " + drops);
		}

		helper.assertValueEqual(candles.getCount(), 20 - most, "candles left");
		use(helper, player, candles, pos, Direction.UP);
		helper.assertBlockProperty(pos, ChurchCandleBlock.CANDLES, most);
		use(helper, player, ItemStack.EMPTY, pos, Direction.UP);
		helper.assertBlockProperty(pos, ChurchCandleBlock.LIT, false);

		// Water puts them out, and keeps them from being lit.
		use(helper, player, new ItemStack(Items.FLINT_AND_STEEL), pos, Direction.UP);
		BlockState lit = helper.getBlockState(pos);
		helper.assertTrue(lit.getValue(ChurchCandleBlock.LIT), "should be lit again");
		((ChurchCandleBlock) block).placeLiquid(helper.getLevel(), helper.absolutePos(pos), lit, Fluids.WATER.getSource());
		helper.assertBlockProperty(pos, ChurchCandleBlock.LIT, false);
		helper.assertBlockProperty(pos, ChurchCandleBlock.WATERLOGGED, true);
		use(helper, player, new ItemStack(Items.FLINT_AND_STEEL), pos, Direction.UP);
		helper.assertBlockProperty(pos, ChurchCandleBlock.LIT, false);

		helper.setBlock(pos, block.defaultBlockState().setValue(ChurchCandleBlock.CANDLES, 5));
		helper.setBlock(CORNER, Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, pos);
		player.discard();
		helper.succeedWhen(() -> helper.assertItemEntityCountIs(block.asItem(), pos, 3, 5));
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

	/** They hang on a wall or stand on a surface, and fall when that is gone. */
	@GameTest
	public void icons(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos wall = CORNER.above().north();

		for (Icons.Icon icon : Icons.ALL) {
			Block block = icon.block();
			helper.assertTrue(block.getName().getString().equals("Icon of " + icon.title()), icon + " is called " + block.getName().getString());
			helper.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), icon + " should be broken with an axe");

			helper.setBlock(wall, Blocks.STONE);
			use(helper, player, new ItemStack(block), wall, Direction.SOUTH);
			helper.assertValueEqual(helper.getBlockState(CORNER.above()), block.defaultBlockState().setValue(IconBlock.FACING, Direction.SOUTH), "hanging icon");
			helper.setBlock(wall, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, CORNER.above());

			helper.setBlock(CORNER, Blocks.STONE);
			use(helper, player, new ItemStack(block), CORNER, Direction.UP);
			helper.assertValueEqual(helper.getBlockState(CORNER.above()),
					block.defaultBlockState().setValue(IconBlock.FACING, Direction.SOUTH).setValue(IconBlock.STANDING, true), "standing icon");
			helper.setBlock(CORNER, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, CORNER.above());
			helper.assertItemEntityCountIs(block.asItem(), CORNER, 6, 2);
		}

		// On furniture too, but not in the air.
		Block icon = Icons.ALL.getFirst().block();

		for (Block surface : List.of(Dining.ALL.getFirst().table(), Counters.ALL.getFirst().plain())) {
			helper.setBlock(CORNER, surface);
			use(helper, player, new ItemStack(icon), CORNER, Direction.UP);
			helper.assertBlockProperty(CORNER.above(), IconBlock.STANDING, true);
			helper.setBlock(CORNER.above(), Blocks.AIR);
		}

		helper.setBlock(CORNER, Blocks.AIR);
		helper.setBlock(CORNER.above(2), Blocks.STONE);
		use(helper, player, new ItemStack(icon), CORNER.above(2), Direction.DOWN);
		helper.assertBlockPresent(Blocks.AIR, CORNER.above());
		player.discard();
		helper.succeed();
	}

	/** Four fit in a block, each where the player points, and can be taken one by one. */
	@GameTest
	public void smallIcons(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		BlockPos pos = CORNER.above();

		for (Icons.Icon icon : Icons.ALL) {
			String name = new ItemStack(icon.small()).getHoverName().getString();
			helper.assertTrue(name.equals("Small Icon of " + icon.title()), icon + " is called " + name);
		}

		for (boolean standing : new boolean[] {false, true}) {
			BlockPos support = standing ? CORNER : pos.north();
			Direction side = standing ? Direction.UP : Direction.SOUTH;
			String where = standing ? "standing" : "hanging";
			helper.setBlock(support, Blocks.STONE);

			// From the last place to the first, so that it is not only the order that is right.
			for (int place = 3; place >= 0; place--) {
				ItemStack stack = new ItemStack(Icons.ALL.get(place).small(), 2);
				use(helper, player, stack, support, side, quarter(standing, place));
				helper.assertValueEqual(stack.getCount(), 1, "items left after placing a " + where + " icon");
			}

			helper.assertBlockProperty(pos, IconBlock.STANDING, standing);
			helper.assertBlockProperty(pos, IconBlock.FACING, Direction.SOUTH);
			check(helper, where, 0, 1, 2, 3);

			// There is no room for a fifth one.
			ItemStack fifth = new ItemStack(Icons.ALL.get(4).small());
			use(helper, player, fifth, support, side, quarter(standing, 1));
			helper.assertValueEqual(fifth.getCount(), 1, "fifth icon");
			check(helper, where + " with a fifth", 0, 1, 2, 3);

			// An empty hand takes the one that it points at, and a full hand takes none.
			use(helper, player, new ItemStack(Blocks.DIRT), pos, side, quarter(standing, 2));
			check(helper, where + " with dirt in the hand", 0, 1, 2, 3);
			helper.setBlock(pos.above(), Blocks.AIR);
			helper.setBlock(pos.south(), Blocks.AIR);
			player.getInventory().clearContent();
			use(helper, player, ItemStack.EMPTY, pos, side, quarter(standing, 2));
			helper.assertTrue(player.getInventory().hasAnyMatching(stack -> stack.is(Icons.ALL.get(2).small())), "took another icon");
			check(helper, where + " without the third", 0, 1, -1, 3);

			// Where there is one already, it goes to the free place.
			use(helper, player, new ItemStack(Icons.ALL.get(10).small()), pos, side, quarter(standing, 1));
			check(helper, where + " with another", 0, 1, 10, 3);
			BlockEntity loaded = BlockEntity.loadStatic(helper.absolutePos(pos), helper.getBlockState(pos),
					helper.getBlockEntity(pos, SmallIconsBlockEntity.class).saveWithFullMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
			helper.assertTrue(loaded instanceof SmallIconsBlockEntity icons && icons.get(2).is(Icons.ALL.get(10).small()), "icons should be saved");

			// All fall down without support.
			helper.setBlock(support, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, pos);

			for (int icon : new int[] {0, 1, 10, 3}) {
				helper.assertItemEntityCountIs(Icons.ALL.get(icon).small(), pos, 3, 1);
			}

			helper.killAllEntitiesOfClass(ItemEntity.class);

			// The last one that is taken leaves nothing behind.
			helper.setBlock(support, Blocks.STONE);
			use(helper, player, new ItemStack(Icons.ALL.get(5).small()), support, side, quarter(standing, 3));
			check(helper, where + " alone", -1, -1, -1, 5);
			use(helper, player, ItemStack.EMPTY, pos, side, quarter(standing, 0));
			check(helper, where + " after pointing past it", -1, -1, -1, 5);
			use(helper, player, ItemStack.EMPTY, pos, side, quarter(standing, 3));
			helper.assertBlockPresent(Blocks.AIR, pos);

			// Breaking them gives all back, but not in creative mode.
			for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
				player.setGameMode(mode);
				use(helper, player, new ItemStack(Icons.ALL.get(6).small()), support, side, quarter(standing, 0));
				use(helper, player, new ItemStack(Icons.ALL.get(6).small()), support, side, quarter(standing, 1));
				check(helper, where + " twice", 6, 6, -1, -1);
				player.gameMode.destroyBlock(helper.absolutePos(pos));
				helper.assertBlockPresent(Blocks.AIR, pos);
				helper.assertItemEntityCountIs(Icons.ALL.get(6).small(), pos, 3, mode == GameType.SURVIVAL ? 2 : 0);
				helper.killAllEntitiesOfClass(ItemEntity.class);
			}

			player.setGameMode(GameType.SURVIVAL);
			helper.setBlock(support, Blocks.AIR);
		}

		player.discard();
		helper.succeed();
	}

	/** From the middle of the side that is clicked to the middle of a place, seen by someone who looks north. */
	private static Vec3 quarter(boolean standing, int place) {
		double x = place % 2 == 0 ? -0.25 : 0.25;
		double row = place < 2 ? 0.25 : -0.25;
		return standing ? new Vec3(x, 0, -row) : new Vec3(x, row, 0);
	}

	/** @param icons which one is in each place, or -1 */
	private static void check(GameTestHelper helper, String where, int... icons) {
		SmallIconsBlockEntity found = helper.getBlockEntity(CORNER.above(), SmallIconsBlockEntity.class);

		for (int place = 0; place < icons.length; place++) {
			ItemStack icon = found.get(place);
			helper.assertTrue(icons[place] < 0 ? icon.isEmpty() : icon.is(Icons.ALL.get(icons[place]).small()), where + ": " + icon + " in place " + place);
		}
	}

	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		BlockPos behind = helper.absolutePos(CORNER.offset(1, 0, 3));
		player.snapTo(behind.getX() + 0.5, behind.getY(), behind.getZ() + 0.5, Direction.NORTH.toYRot(), 0);
		return player;
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction side) {
		use(helper, player, stack, pos, side, Vec3.ZERO);
	}

	private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos, Direction side, Vec3 offset) {
		BlockPos clicked = helper.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(clicked).relative(side, 0.5).add(offset), side, clicked, false));
	}
}
