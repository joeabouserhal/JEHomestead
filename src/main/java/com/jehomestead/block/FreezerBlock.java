package com.jehomestead.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A chest freezer. */
public class FreezerBlock extends LiddedBlock {
	public static final String LARGE_TITLE_KEY = "container.jehomestead.large_chest_freezer";
	/** Without gaps at the sides, unlike a chest, to stand between counters. */
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 0, 1, 16, 14, 16));

	public FreezerBlock(Properties properties) {
		super(() -> ModBlocks.FREEZER_ENTITY, SoundEvents.COPPER_CHEST_OPEN, SoundEvents.COPPER_CHEST_CLOSE, properties);
	}

	@Override
	public StorageLayout layout(boolean joined) {
		return joined ? StorageLayout.LARGE_FREEZER : StorageLayout.FREEZER;
	}

	@Override
	public StorageTier tier() {
		return StorageTier.NONE;
	}

	@Override
	protected Component largeTitle() {
		return Component.translatable(LARGE_TITLE_KEY);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LiddedBlockEntity(ModBlocks.FREEZER_ENTITY, pos, state);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}
}
