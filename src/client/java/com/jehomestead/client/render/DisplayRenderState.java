package com.jehomestead.client.render;

import java.util.List;
import java.util.stream.Stream;

import com.jehomestead.block.BreadBasketBlock;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class DisplayRenderState extends BlockEntityRenderState {
	/** The basket has the most places. */
	public final List<FoodRenderState> foods = Stream.generate(FoodRenderState::new).limit(BreadBasketBlock.PLACES).toList();
	/** How far it is turned. */
	public float angle;
}
