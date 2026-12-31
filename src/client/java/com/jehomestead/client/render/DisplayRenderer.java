package com.jehomestead.client.render;

import com.jehomestead.block.BreadBasketBlock;
import com.jehomestead.block.DisplayBlockEntity;
import com.jehomestead.block.DisplayCaseBlock;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the food in display cases and bread baskets, which themselves are ordinary block models. */
public class DisplayRenderer implements BlockEntityRenderer<DisplayBlockEntity, DisplayRenderState> {
	private static final float CASE_SCALE = 0.6F;
	private static final float BASKET_SCALE = 0.55F;
	/** Everything lies a little differently in the basket: turned, and leaning to the front. */
	private static final float[] BASKET_ANGLES = {12, -16, 8, -10, 18, -6};
	private static final float BASKET_LEAN = 14;

	private final ItemModelResolver itemModelResolver;
	/** Whether it draws baskets, and not display cases. */
	private final boolean basket;

	public DisplayRenderer(BlockEntityRendererProvider.Context context, boolean basket) {
		itemModelResolver = context.itemModelResolver();
		this.basket = basket;
	}

	@Override
	public DisplayRenderState createRenderState() {
		return new DisplayRenderState();
	}

	@Override
	public void extractRenderState(DisplayBlockEntity display, DisplayRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(display, state, partialTick, cameraPos, crumbling);
		BlockState block = display.getBlockState();
		state.angle = basket ? 180 - block.getValue(BreadBasketBlock.FACING).toYRot() : -block.getValue(DisplayCaseBlock.FACING).toYRot();

		for (int place = 0; place < state.foods.size(); place++) {
			ItemStack stack = place < display.getContainerSize() ? display.getItem(place) : ItemStack.EMPTY;
			FoodRenderState food = state.foods.get(place);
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

			if (basket) {
				poseStack.pushPose();
				poseStack.translate((place % 3 - 1) * 3.9F / 16, (place < 3 ? 2.6F : 3.6F) / 16, (place < 3 ? 1.6F : -2) / 16);
				poseStack.rotateDegrees(Axis.XP, BASKET_LEAN);
				poseStack.rotateDegrees(Axis.YP, BASKET_ANGLES[place]);
				food.submit(poseStack, collector, 0, 0, 0, food.fit(BASKET_SCALE, 6, 4, 5));
				poseStack.popPose();
			} else {
				submitShelf(food, place < 2, (place % 2 * 2 - 1) * 3.6F, poseStack, collector);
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
