package com.jehomestead.block;

import java.util.Map;

import com.jehomestead.item.Sliceable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A basket for up to six small foods of any kind. An empty hand takes out the last one, or all of them when sneaking. */
public class BreadBasketBlock extends FoodHolderBlock {
	public static final int PLACES = 6;

	private static final VoxelShape SHAPE = Block.box(1, 0, 3, 15, 5, 13);
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(SHAPE);

	public BreadBasketBlock(Properties properties) {
		super(SHAPE, properties);
	}

	/** What fits on a plate, but no big round goods. */
	private static boolean canHold(ItemStack stack) {
		Sliceable good = Sliceable.of(stack);
		return PlateBlock.canHold(stack) && !stack.is(PlateBlock.PLATE_FOODS) && (good == null || good.form() == Sliceable.Form.LOAF);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (!canHold(stack) || !(level.getBlockEntity(pos) instanceof DisplayBlockEntity basket) || basket.count() == PLACES) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}

		if (!level.isClientSide()) {
			int place = 0;

			while (!basket.getItem(place).isEmpty()) {
				place++;
			}

			basket.setItem(place, stack.consumeAndReturn(1, player));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof DisplayBlockEntity basket) || basket.isEmpty()) {
			return InteractionResult.PASS;
		}

		if (!level.isClientSide()) {
			for (int place = PLACES - 1; place >= 0; place--) {
				ItemStack food = basket.removeItem(place, 1);

				if (!food.isEmpty()) {
					give(player, food);

					if (!player.isSecondaryUseActive()) {
						break;
					}
				}
			}

			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
			level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new DisplayBlockEntity(ModBlocks.BREAD_BASKET_ENTITY, pos, state, PLACES, 1, BreadBasketBlock::canHold);
	}
}
