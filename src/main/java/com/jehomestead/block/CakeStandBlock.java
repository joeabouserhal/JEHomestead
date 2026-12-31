package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A plate on a foot, under a glass dome. It also holds a few small foods of one kind, which are taken one by one, or all when sneaking. */
public class CakeStandBlock extends PlateBlock {
	/** How many pixels higher than on a plate the food is. */
	public static final float RAISED = 4;
	public static final int PILE = 4;

	private static final VoxelShape SHAPE = Shapes.or(Block.box(5, 0, 5, 11, 4, 11), Block.box(1, 4, 1, 15, 5.5, 15), Block.box(2, 5.5, 2, 14, 13, 14));

	public CakeStandBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof FoodBlockEntity stand) || !isPile(stand) || !ItemStack.isSameItemSameComponents(stand.getFood(), stack)
				|| stand.getFood().getCount() >= PILE) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		if (!level.isClientSide()) {
			stand.setFood(stand.getFood().copyWithCount(stand.getFood().getCount() + 1));
			stack.consume(1, player);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof FoodBlockEntity stand) || !isPile(stand) || stand.getFood().getCount() == 1 || player.isSecondaryUseActive()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}

		if (!level.isClientSide()) {
			ItemStack food = stand.getFood();
			stand.setFood(food.copyWithCount(food.getCount() - 1));
			give(player, food.copyWithCount(1));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	/** Whole baked goods stand alone. */
	private static boolean isPile(FoodBlockEntity stand) {
		return !stand.getFood().isEmpty() && stand.getSliceable() == null && !stand.getFood().is(PLATE_FOODS);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
