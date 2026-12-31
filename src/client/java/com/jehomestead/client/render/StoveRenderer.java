package com.jehomestead.client.render;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StoveBlock;
import com.jehomestead.block.StoveBlockEntity;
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
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Draws a pan with the food on every burner that is in use. The stove itself is an ordinary block model. */
public class StoveRenderer implements BlockEntityRenderer<StoveBlockEntity, StoveRenderState> {
	private static final Identifier PAN = JEHomestead.id("stove_pan");
	/** Fits foods from plates into the pan. */
	private static final float MODEL_SCALE = 0.5F;
	/** Those models start one pixel above the ground, which is where the floor of the pan is after shrinking them. */
	private static final float MODEL_HEIGHT = MODEL_SCALE / 2;
	private static final float SPRITE_SCALE = 5 / 16.0F;
	private static final float SPRITE_HEIGHT = (0.5F + SPRITE_SCALE / 2) / 16 + 0.001F;

	private final ItemModelResolver itemModelResolver;

	public StoveRenderer(BlockEntityRendererProvider.Context context) {
		itemModelResolver = context.itemModelResolver();
	}

	@Override
	public StoveRenderState createRenderState() {
		return new StoveRenderState();
	}

	@Override
	public void extractRenderState(StoveBlockEntity stove, StoveRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(stove, state, partialTick, cameraPos, crumbling);
		state.facing = stove.getBlockState().getValue(StoveBlock.FACING);
		state.covered = stove.getLevel() != null && StoveBlock.isCovered(stove.getLevel(), stove.getBlockPos());

		if (stove.getLevel() != null) {
			state.lightCoords = LightCoordsUtil.getLightCoords(stove.getLevel(), stove.getBlockPos().above());
		}

		ItemStack pan = new ItemStack(ModBlocks.STOVE_ITEM);
		pan.set(DataComponents.ITEM_MODEL, PAN);
		itemModelResolver.updateForTopItem(state.pan, pan, ItemDisplayContext.NONE, stove.getLevel(), null, 0);

		for (int burner = 0; burner < StoveBlockEntity.BURNERS; burner++) {
			FoodRenderer.extractFood(itemModelResolver, state.foods.get(burner), stove.getFood(burner), "plated", stove, burner);
		}
	}

	@Override
	public void submit(StoveRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		for (int burner = 0; burner < state.foods.size() && !state.covered; burner++) {
			FoodRenderState food = state.foods.get(burner);

			if (food.food.isEmpty()) {
				continue;
			}

			Vec3 place = StoveBlock.burner(burner, state.facing);
			poseStack.pushPose();
			poseStack.translate(0.5 + place.x, 0.5 + place.y, 0.5 + place.z);
			poseStack.rotateDegrees(Axis.YP, 180.0F - state.facing.toYRot());
			poseStack.pushPose();
			// The handles point to the sides of the stove.
			poseStack.rotateDegrees(Axis.YP, burner % 2 == 0 ? 180 : 0);
			poseStack.translate(0, 0.5F, 0);
			state.pan.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();

			if (food.hasModel) {
				poseStack.translate(0, MODEL_HEIGHT, 0);
				poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
			} else {
				poseStack.translate(0, SPRITE_HEIGHT, 0);
				poseStack.rotateDegrees(Axis.YP, 180);
				poseStack.rotateDegrees(Axis.XP, 90);
				poseStack.scale(SPRITE_SCALE, SPRITE_SCALE, SPRITE_SCALE);
			}

			food.food.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
	}
}
