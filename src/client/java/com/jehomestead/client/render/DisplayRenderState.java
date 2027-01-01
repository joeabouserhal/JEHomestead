package com.jehomestead.client.render;

import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.block.BreadBasketBlock;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class DisplayRenderState extends BlockEntityRenderState {
	/** The basket and the drinks rack have the most places. */
	public final List<FoodRenderState> foods = Stream.generate(FoodRenderState::new).limit(BreadBasketBlock.PLACES).toList();
	/** Whether it is a tool that hangs by its handle. */
	public final boolean[] hangs = new boolean[BreadBasketBlock.PLACES];
	/** How far it is turned. */
	public float angle;
}
