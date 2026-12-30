package com.jehomestead.client.render;

import com.jehomestead.block.LiddedBlockEntity;
import com.jehomestead.block.StorageTier;
import com.jehomestead.block.TierChestBlock;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.world.phys.Vec3;

/** Draws vanilla's chest, and the metal on it. */
public class TierChestRenderer extends ChestRenderer<LiddedBlockEntity> {
	private final SpriteGetter sprites;
	private final MultiblockChestResources<ChestModel> trims;

	public TierChestRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
		sprites = context.sprites();
		trims = ChestTrimModel.LAYERS.map(layer -> new ChestModel(context.bakeLayer(layer)));
	}

	private static class State extends ChestRenderState {
		private StorageTier tier = StorageTier.IRON;
	}

	@Override
	public ChestRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(LiddedBlockEntity chest, ChestRenderState state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		super.extractRenderState(chest, state, partialTick, cameraPos, crumbling);
		((State) state).tier = ((TierChestBlock) chest.getBlockState().getBlock()).tier();
	}

	@Override
	public void submit(ChestRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		float closed = 1 - state.open;
		poseStack.pushPose();
		poseStack.mulPose(modelTransformation(state.facing));
		collector.submitModel(trims.select(state.type), 1 - closed * closed * closed, poseStack, state.lightCoords, OverlayTexture.NO_OVERLAY, -1,
				ChestTrimModel.sprite(((State) state).tier, state.type), sprites, 0);
		poseStack.popPose();
	}
}
