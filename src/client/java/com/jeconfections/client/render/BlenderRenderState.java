package com.jeconfections.client.render;

import java.util.List;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

public class BlenderRenderState extends BlockEntityRenderState {
	public final List<FoodRenderState> fruit = List.of(new FoodRenderState(), new FoodRenderState(), new FoodRenderState());
	public Direction facing = Direction.NORTH;
	public boolean running;
	/** In ticks. */
	public float time;
}
