package com.jehomestead.client.render;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.TableBlock;
import com.mojang.serialization.MapCodec;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.ShadeMode;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the cloth on a table in the color that its block entity has. It hangs down where the table ends. Lengths are in pixels. */
public final class TableclothModel implements BlockStateModel {
	/** So thin that plates can stand on it. */
	private static final float THICK = 0.25F;
	private static final int TABLE = 16;
	/** Where the cloth ends, and how far its points hang down from there. */
	private static final int HEM = 11;
	private static final int POINT = 1;

	private final Map<DyeColor, Material.Baked> wool;

	public record Unbaked() implements CustomUnbakedBlockStateModel {
		public static final Identifier ID = JEHomestead.id("tablecloth");
		public static final MapCodec<Unbaked> CODEC = MapCodec.unit(Unbaked::new);

		@Override
		public MapCodec<Unbaked> codec() {
			return CODEC;
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
		}

		@Override
		public BlockStateModel bake(ModelBaker baker) {
			Map<DyeColor, Material.Baked> wool = new EnumMap<>(DyeColor.class);

			for (DyeColor color : DyeColor.values()) {
				wool.put(color, baker.materials().get(new Material(Identifier.withDefaultNamespace("block/" + color.getSerializedName() + "_wool")), ID::toString));
			}

			return new TableclothModel(wool);
		}
	}

	private TableclothModel(Map<DyeColor, Material.Baked> wool) {
		this.wool = wool;
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
		if (!(level.getBlockEntityRenderData(pos) instanceof DyeColor color)) {
			return;
		}

		Material.Baked cloth = wool.get(color);
		// Tables of another wood don't join, but there is no room for the cloth to hang down between them.
		Predicate<Direction> ends = side -> !(level.getBlockState(pos.relative(side)).getBlock() instanceof TableBlock);
		float west = ends.test(Direction.WEST) ? -THICK : 0;
		float east = ends.test(Direction.EAST) ? 16 + THICK : 16;
		float north = ends.test(Direction.NORTH) ? -THICK : 0;
		float south = ends.test(Direction.SOUTH) ? 16 + THICK : 16;
		face(emitter, cloth, Direction.UP, west, 16 - south, east, 16 - north, -THICK);

		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (ends.test(side)) {
				// Seen from outside, the left end of a side is the next one clockwise from above.
				float left = ends.test(side.getClockWise()) ? -THICK : 0;
				float right = ends.test(side.getCounterClockWise()) ? 16 + THICK : 16;
				face(emitter, cloth, side, left, HEM, right, TABLE + THICK, -THICK);
				face(emitter, cloth, side.getOpposite(), 16 - right, HEM, 16 - left, TABLE, 16 + THICK);

				for (int x = 1; x < 16; x += 4) {
					face(emitter, cloth, side, x, HEM - POINT, x + 2, HEM, -THICK);
					face(emitter, cloth, side.getOpposite(), 14 - x, HEM - POINT, 16 - x, HEM, 16 + THICK);
				}
			}
		}
	}

	/** There is no color without a block entity, and the cracks while breaking the table are on its wood. */
	@Override
	public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
	}

	@Override
	public Material.Baked particleMaterial() {
		return wool.get(DyeColor.WHITE);
	}

	@Override
	public int materialFlags() {
		return 0;
	}

	/** @param depth how far it is behind that side of the block */
	private static void face(QuadEmitter emitter, Material.Baked cloth, Direction face, float left, float bottom, float right, float top, float depth) {
		emitter.square(face, left / 16, bottom / 16, right / 16, top / 16, depth / 16);
		float u0 = Math.max(left, 0) / 16;
		float u1 = Math.min(right, 16) / 16;
		float v0 = 1 - Math.min(top, 16) / 16;
		float v1 = 1 - Math.max(bottom, 0) / 16;
		emitter.uv(0, u0, v0).uv(1, u0, v1).uv(2, u1, v1).uv(3, u1, v0);
		emitter.materialBake(cloth, MutableQuadView.BAKE_NORMALIZED).shadeMode(ShadeMode.VANILLA).emit();
	}
}
