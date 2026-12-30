package com.jehomestead.client.render;

import java.util.function.Consumer;

import org.joml.Vector3fc;

import com.jehomestead.block.StorageTier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.ChestType;

/** The metal on a chest in the inventory. Vanilla draws the wood. */
public record ChestTrimRenderer(SpriteGetter sprites, ChestModel model, SpriteId sprite) implements NoDataSpecialModelRenderer {
	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean glint, int outline) {
		collector.submitModel(model, 0F, poseStack, light, overlay, -1, sprite, sprites, outline);
	}

	@Override
	public void getExtents(Consumer<Vector3fc> output) {
		model.setupAnim(0F);
		model.root().getExtentsForGui(new PoseStack(), output);
	}

	public record Unbaked(StorageTier tier) implements NoDataSpecialModelRenderer.Unbaked {
		public static final MapCodec<Unbaked> CODEC = StringRepresentable.fromEnum(StorageTier::values).fieldOf("tier").xmap(Unbaked::new, Unbaked::tier);

		@Override
		public MapCodec<Unbaked> type() {
			return CODEC;
		}

		@Override
		public ChestTrimRenderer bake(SpecialModelRenderer.BakingContext context) {
			return new ChestTrimRenderer(context.sprites(), new ChestModel(context.entityModelSet().bakeLayer(ChestTrimModel.LAYERS.single())),
					ChestTrimModel.sprite(tier, ChestType.SINGLE));
		}
	}
}
