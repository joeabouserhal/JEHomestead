package com.jehomestead.client.render;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.StorageTier;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.level.block.state.properties.ChestType;

/** The metal on the chests: vanilla's chest model, but a bit larger, so that it lies on the wood. */
public final class ChestTrimModel {
	public static final MultiblockChestResources<ModelLayerLocation> LAYERS = new MultiblockChestResources<>(layer("single"), layer("left"), layer("right"));
	/** In pixels. Enough to never flicker, even far away. */
	private static final float LARGER = 0.1F;

	private ChestTrimModel() {
	}

	public static void register() {
		ModelLayerRegistry.registerModelLayer(LAYERS.single(), () -> model(1, 14, 7, 2, 0));
		ModelLayerRegistry.registerModelLayer(LAYERS.left(), () -> model(0, 15, 0, 1, 1));
		ModelLayerRegistry.registerModelLayer(LAYERS.right(), () -> model(1, 15, 15, 1, -1));
	}

	public static SpriteId sprite(StorageTier tier, ChestType type) {
		String half = type == ChestType.SINGLE ? "" : "_" + type.getSerializedName();
		return Sheets.CHEST_MAPPER.apply(JEHomestead.id(tier.getSerializedName() + half));
	}

	private static ModelLayerLocation layer(String name) {
		return new ModelLayerLocation(JEHomestead.id("chest_trim"), name);
	}

	/**
	 * The same numbers as in vanilla's ChestModel. The texture is see-through where two halves join.
	 *
	 * @param outside which way the outer side of a half faces, or 0 for both
	 */
	private static LayerDefinition model(int x, int width, int lockX, int lockWidth, int outside) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartPose hinge = PartPose.offset(0, 9, 1);
		root.addOrReplaceChild("bottom", box(0, 19, x, 0, 1, width, 10, 14, outside), PartPose.ZERO);
		root.addOrReplaceChild("lid", box(0, 0, x, 0, 0, width, 5, 14, outside), hinge);
		root.addOrReplaceChild("lock", box(0, 0, lockX, -2, 14, lockWidth, 4, 1, outside), hinge);
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** A half only grows outwards, so that it still ends exactly where the other one starts. */
	private static CubeListBuilder box(int u, int v, int x, int y, int z, int width, int height, int depth, int outside) {
		float growX = outside == 0 ? LARGER : LARGER / 2;
		return CubeListBuilder.create().texOffs(u, v)
				.addBox(x + outside * growX, y, z, width, height, depth, new CubeDeformation(growX, LARGER, LARGER));
	}
}
