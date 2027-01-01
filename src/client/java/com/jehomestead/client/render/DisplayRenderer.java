package com.jehomestead.client.render;

import com.jehomestead.block.BreadBasketBlock;
import com.jehomestead.block.CuttingBoardBlock;
import com.jehomestead.block.DisplayBlock;
import com.jehomestead.block.DisplayBlockEntity;
import com.jehomestead.block.PlacedFoodBlock;
import com.jehomestead.item.Sliceable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws what is in display cases and bread baskets, and on drinks racks and utensil rails. They themselves are ordinary block models. */
public class DisplayRenderer implements BlockEntityRenderer<DisplayBlockEntity, DisplayRenderState> {
	public enum Kind {
		CASE, BASKET, DRINKS, UTENSILS
	}

	private static final float CASE_SCALE = 0.6F;
	private static final float BASKET_SCALE = 0.55F;
	/** Everything lies a little differently in the basket: turned, and leaning to the front. */
	private static final float[] BASKET_ANGLES = {12, -16, 8, -10, 18, -6};
	private static final float BASKET_LEAN = 14;
	private static final float DRINK_SCALE = 0.85F;
	/** Tools hang by their handles, so they are turned around and can be larger. */
	private static final float TOOL_SCALE = 0.5F;
	private static final float TOOL_TURN = 135;
	private static final float ITEM_SCALE = 0.34F;

	private final ItemModelResolver itemModelResolver;
	private final Kind kind;

	public DisplayRenderer(BlockEntityRendererProvider.Context context, Kind kind) {
		itemModelResolver = context.itemModelResolver();
		this.kind = kind;
	}

	@Override
	public DisplayRenderState createRenderState() {
		return new DisplayRenderState();
	}

	@Override
	public void extractRenderState(DisplayBlockEntity display, DisplayRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(display, state, partialTick, cameraPos, crumbling);
		BlockState block = display.getBlockState();
		state.angle = kind == Kind.BASKET ? 180 - block.getValue(BreadBasketBlock.FACING).toYRot() : -block.getValue(DisplayBlock.FACING).toYRot();

		for (int place = 0; place < state.foods.size(); place++) {
			ItemStack stack = place < display.getContainerSize() ? display.getItem(place) : ItemStack.EMPTY;
			FoodRenderState food = state.foods.get(place);

			if (kind == Kind.UTENSILS) {
				state.hangs[place] = stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON) || stack.is(CuttingBoardBlock.KNIVES);
				itemModelResolver.updateForTopItem(food.food, stack, ItemDisplayContext.FIXED, display.getLevel(), null, (int) display.getBlockPos().asLong() + place);
				continue;
			}

			// Bowls and jars have no model for plates.
			boolean onPlate = Sliceable.of(stack) != null || PlacedFoodBlock.forItem(stack) == null;
			food.count = stack.getCount();
			food.base = onPlate ? 1 : 0;
			FoodRenderer.extractFood(itemModelResolver, food, stack, onPlate ? "plated" : "placed", display, place);
		}
	}

	@Override
	public void submit(DisplayRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		poseStack.translate(0.5F, 0, 0.5F);
		poseStack.rotateDegrees(Axis.YP, state.angle);

		for (int place = 0; place < state.foods.size(); place++) {
			FoodRenderState food = state.foods.get(place);
			food.lightCoords = state.lightCoords;

			if (food.food.isEmpty()) {
				continue;
			}

			switch (kind) {
				case CASE -> submitShelf(food, place < 2, (place % 2 * 2 - 1) * 3.6F, poseStack, collector);
				case BASKET -> {
					poseStack.pushPose();
					poseStack.translate((place % 3 - 1) * 3.9F / 16, (place < 3 ? 2.6F : 3.6F) / 16, (place < 3 ? 1.6F : -2) / 16);
					poseStack.rotateDegrees(Axis.XP, BASKET_LEAN);
					poseStack.rotateDegrees(Axis.YP, BASKET_ANGLES[place]);
					food.submit(poseStack, collector, 0, 0, 0, food.fit(BASKET_SCALE, 6, 4, 5));
					poseStack.popPose();
				}
				case DRINKS -> food.submit(poseStack, collector, (place % 3 - 1) * 4.6F, place < 3 ? 9 : 1, -5, food.fit(DRINK_SCALE, 4.4F, 6.8F, 3.8F));
				case UTENSILS -> {
					poseStack.pushPose();
					// Neighbors can overlap, so every second one hangs a bit further to the front.
					poseStack.translate((place * 4 - 6) / 16F, (state.hangs[place] ? 5.9F : 7.2F) / 16, (place % 2 * 0.6F - 4) / 16);
					// As in item frames, their front is towards negative z.
					poseStack.rotateDegrees(Axis.YP, 180);
					float scale = state.hangs[place] ? TOOL_SCALE : ITEM_SCALE;

					if (state.hangs[place]) {
						poseStack.rotateDegrees(Axis.ZP, TOOL_TURN);
					}

					poseStack.scale(scale, scale, scale);
					food.food.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
					poseStack.popPose();
				}
			}
		}

		poseStack.popPose();
	}

	/** A stack shows two of its items, one behind the other. The upper shelf is not as deep. */
	private static void submitShelf(FoodRenderState food, boolean upper, float x, PoseStack poseStack, SubmitNodeCollector collector) {
		float y = upper ? 10.5F : 5;
		float middle = upper ? -2 : 0;
		float distance = food.count == 1 ? 0 : upper ? 4.8F : 6.4F;
		float scale = food.fit(CASE_SCALE, 6.8F, 4.8F, distance == 0 ? 9 : distance);
		food.submit(poseStack, collector, x, y, middle + distance / 2, scale);

		if (food.count > 1) {
			food.submit(poseStack, collector, x, y, middle - distance / 2, scale);
		}
	}
}
