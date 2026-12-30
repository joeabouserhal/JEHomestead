package com.jehomestead.client.render;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;

public class FoodRenderState extends BlockEntityRenderState {
	public final ItemStackRenderState food = new ItemStackRenderState();
	/** Whether the food has its own 3D model, rather than being shown as its flat sprite. */
	public boolean hasModel;
	public Direction facing = Direction.NORTH;
	/** How much higher than on a plate it is. */
	public float raised;
}
