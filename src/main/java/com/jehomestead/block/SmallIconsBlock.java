package com.jehomestead.block;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Up to four small icons, which hang on a wall or stand on a surface in two rows of two. They go where the player points,
 * and an empty hand takes one of them. This block has no item of its own: see {@link SmallIconItem}.
 */
public class SmallIconsBlock extends IconBlock implements EntityBlock {
	public static final int PLACES = 4;
	/** Compared to a large icon. There is a pixel between two of them, also in the next block. */
	public static final double SCALE = 7 / 16.0;
	private static final int COLUMNS = 2;
	/** From the middle of the block to the middle of a place. */
	private static final double QUARTER = 0.25;

	public SmallIconsBlock(Properties properties) {
		super(16, properties);
	}

	/** How far the middle of a small icon is from the middle of the block. The upper row, or the one in the back, comes first, from left to right. */
	public static Vec3 offset(BlockState state, int place) {
		Direction front = state.getValue(FACING);
		double right = place % COLUMNS == 0 ? -QUARTER : QUARTER;
		double first = place < COLUMNS ? QUARTER : -QUARTER;
		// At the wall, or on the ground.
		double edge = (1 - SCALE) / 2;
		boolean standing = state.getValue(STANDING);
		return new Vec3(front.getCounterClockWise().getUnitVec3i()).scale(right)
				.add(0, standing ? -edge : first, 0)
				.subtract(new Vec3(front.getUnitVec3i()).scale(standing ? first : edge));
	}

	/** The place that is meant with a point in this block. */
	private static int place(BlockState state, BlockPos pos, Vec3 point) {
		Vec3 offset = point.subtract(Vec3.atCenterOf(pos));
		Direction front = state.getValue(FACING);
		boolean right = offset.dot(new Vec3(front.getCounterClockWise().getUnitVec3i())) > 0;
		boolean second = state.getValue(STANDING) ? offset.dot(new Vec3(front.getUnitVec3i())) > 0 : offset.y < 0;
		return (right ? 1 : 0) + (second ? COLUMNS : 0);
	}

	/** Puts an icon where the player points, or next to it if there is one already. */
	static boolean add(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();

		if (!(context.getLevel().getBlockEntity(pos) instanceof SmallIconsBlockEntity icons)) {
			return false;
		}

		int place = place(context.getLevel().getBlockState(pos), pos, context.getClickLocation());

		// Its neighbor in the same row, and then the other row.
		for (int other = 0; other < PLACES; other++) {
			if (icons.get(place ^ other).isEmpty()) {
				icons.set(place ^ other, context.getItemInHand().copyWithCount(1));
				return true;
			}
		}

		return false;
	}

	@Override
	protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		return context.getItemInHand().getItem() instanceof SmallIconItem
				&& context.getLevel().getBlockEntity(context.getClickedPos()) instanceof SmallIconsBlockEntity icons
				&& !icons.isFull();
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = context.getLevel().getBlockState(context.getClickedPos());
		return state.is(this) ? state : super.getStateForPlacement(context);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.PASS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		int place = place(state, pos, hit.getLocation());

		if (!(level.getBlockEntity(pos) instanceof SmallIconsBlockEntity icons) || icons.get(place).isEmpty()) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			FoodHolderBlock.give(player, icons.get(place));
			icons.set(place, ItemStack.EMPTY);

			if (icons.isEmpty()) {
				level.removeBlock(pos, false);
			}

			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return level.getBlockEntity(pos) instanceof SmallIconsBlockEntity icons && !icons.isEmpty() ? icons.getShape() : super.getShape(state, level, pos, context);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		// Like other blocks, it drops nothing when broken in creative mode.
		if (!level.isClientSide() && player.preventsBlockDrops() && level.getBlockEntity(pos) instanceof SmallIconsBlockEntity icons) {
			icons.clear();
		}

		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return level.getBlockEntity(pos) instanceof SmallIconsBlockEntity icons ? icons.first().copy() : ItemStack.EMPTY;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new SmallIconsBlockEntity(pos, state);
	}
}
