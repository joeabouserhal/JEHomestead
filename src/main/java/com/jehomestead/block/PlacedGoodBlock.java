package com.jehomestead.block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.jehomestead.item.Sliceable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A pie, pizza, cake or loaf standing on its own. It gets smaller with every slice. */
public class PlacedGoodBlock extends PlacedFoodBlock {
	/** By how many slices are left, starting with one. */
	private static final Map<Sliceable.Form, List<Map<Direction, VoxelShape>>> SHAPES = new EnumMap<>(Sliceable.Form.class);
	private static final VoxelShape DEFAULT = Block.box(2, 0, 2, 14, 3, 14);

	static {
		for (Sliceable good : Sliceable.ALL) {
			SHAPES.computeIfAbsent(good.form(), form -> {
				List<Map<Direction, VoxelShape>> shapes = new ArrayList<>();

				for (int left = 1; left <= good.slices(); left++) {
					shapes.add(Shapes.rotateHorizontal(form.isQuartered() ? quarters(left, form.height()) : fromTheRight((double) left / good.slices(), form)));
				}

				return shapes;
			});
		}
	}

	public PlacedGoodBlock(Properties properties) {
		super(DEFAULT, properties);
	}

	/** The front right goes first, seen by the player who put it down, and the back left stays for last. */
	private static VoxelShape quarters(int left, int height) {
		VoxelShape shape = Block.box(1.5, 0, 1.5, 8, height, 8);
		shape = left > 1 ? Shapes.or(shape, Block.box(8, 0, 1.5, 14.5, height, 8)) : shape;
		shape = left > 2 ? Shapes.or(shape, Block.box(1.5, 0, 8, 8, height, 14.5)) : shape;
		return left > 3 ? Shapes.or(shape, Block.box(8, 0, 8, 14.5, height, 14.5)) : shape;
	}

	private static VoxelShape fromTheRight(double part, Sliceable.Form form) {
		double west = 8 - form.width() / 2.0;
		return Block.box(west, 0, 8 - form.depth() / 2.0, west + form.width() * part, form.height(), 8 + form.depth() / 2.0);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (level.getBlockEntity(pos) instanceof FoodBlockEntity holder && holder.getSliceable() != null) {
			return SHAPES.get(holder.getSliceable().form()).get(holder.getSlicesLeft() - 1).get(state.getValue(FACING));
		}

		return DEFAULT;
	}
}
