package com.jehomestead.client.render;

import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.block.StoveBlockEntity;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;

public class StoveRenderState extends BlockEntityRenderState {
	public final List<FoodRenderState> foods = Stream.generate(FoodRenderState::new).limit(StoveBlockEntity.BURNERS).toList();
	public final ItemStackRenderState pan = new ItemStackRenderState();
	public Direction facing = Direction.NORTH;
	/** Whether something else stands on the stove. */
	public boolean covered;
}
