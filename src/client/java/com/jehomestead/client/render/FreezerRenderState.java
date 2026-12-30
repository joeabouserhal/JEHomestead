package com.jehomestead.client.render;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;

public class FreezerRenderState extends BlockEntityRenderState {
	public final ItemStackRenderState lid = new ItemStackRenderState();
	public Direction facing = Direction.NORTH;
	/** From 0, closed, to 1. */
	public float open;
}
