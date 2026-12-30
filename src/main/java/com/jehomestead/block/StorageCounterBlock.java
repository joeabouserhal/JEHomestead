package com.jehomestead.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A counter with drawers or doors. It goes around bends like a {@link CounterBlock}. */
public class StorageCounterBlock extends CabinetBlock {
	public StorageCounterBlock(StorageLayout layout, SoundEvent openSound, SoundEvent closeSound, Properties properties) {
		super(layout, openSound, closeSound, properties);
		registerDefaultState(defaultBlockState().setValue(CounterBlock.SHAPE, StairsShape.STRAIGHT).setValue(Countertop.PROPERTY, Countertop.WOOD));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return CounterBlock.shaped(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		return side.getAxis().isHorizontal() ? CounterBlock.shaped(state, level, pos) : super.updateShape(state, level, ticks, pos, side, neighborPos, neighbor, random);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CounterBlock.outline(state);
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return CounterBlock.mirrorShape(super.mirror(state, mirror), mirror);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return Countertop.pick(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(CounterBlock.SHAPE, Countertop.PROPERTY);
	}
}
