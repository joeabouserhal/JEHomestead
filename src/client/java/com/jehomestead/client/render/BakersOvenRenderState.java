package com.jehomestead.client.render;

import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.block.BakersOvenBlockEntity;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

public class BakersOvenRenderState extends BlockEntityRenderState {
	/** Behind the window. */
	public final FoodRenderState baking = new FoodRenderState();
	/** On the worktop. */
	public final List<FoodRenderState> cooling = Stream.generate(FoodRenderState::new).limit(BakersOvenBlockEntity.COOLING_PLACES).toList();
	public Direction facing = Direction.NORTH;
	public int lightAbove;
	/** Whether something else stands on the oven. */
	public boolean covered;
}
