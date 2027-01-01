package com.jehomestead.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hangs on a wall, with two shelves for three drinks or jars each. */
public class DrinksRackBlock extends DisplayBlock implements WallHung {
	public static final int PLACES = 6;
	/** The height of the upper shelf in pixels. */
	private static final int SHELF = 8;
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(0, 0, 10, 16, 16, 16));

	public DrinksRackBlock(Properties properties) {
		super(PLACES / 2, SHELF, 1, properties);
	}

	/** Drinks, jams and honey: everything that can also be placed as a glass or a jar. */
	@Override
	protected boolean canHold(ItemStack stack) {
		return PlacedFoodBlock.forItem(stack) == ModBlocks.PLACED_JAR;
	}

	@Override
	protected BlockEntityType<DisplayBlockEntity> entityType() {
		return ModBlocks.DRINKS_RACK_ENTITY;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}
}
