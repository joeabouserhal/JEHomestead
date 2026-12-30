package com.jehomestead.client.render;

import java.util.List;
import java.util.function.Predicate;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Countertop;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.ShadeMode;
import net.fabricmc.fabric.api.client.renderer.v1.model.MeshQuadCollection;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a top of polished or smooth stone. Vanilla's textures of these have a border, which is only drawn
 * around the outside of all counters that are joined. Where the top goes on, the border is covered with stone
 * from the middle of the same texture. Lengths are in pixels.
 */
public final class CountertopModel implements BlockStateModel {
	private static final int BOTTOM = 14;
	/**
	 * From one border over the middle to the other border. The borders are only one pixel wide, but a faint line
	 * would show where stone from right next to them ends, so one more pixel is covered with them.
	 */
	private static final int[] BANDS = {0, 2, 14, 16};
	/** Where the stone comes from that covers a border: other pixels on each side, so that no seam shows. */
	private static final int[] COVERS = {9, 2, 5};
	/** The tint for parts in the shade, as in the other models of the counters. */
	private static final int SHADE = 1;
	/** Where the basin of a sink is, from the middle band's edge at 2 to the one at 14. */
	private static final int BASIN = 3;
	private static final int BASIN_END = 13;

	private final Material.Baked stone;
	private final boolean sink;

	/** @param sink leaves a hole for the basin */
	public record Unbaked(Identifier texture, boolean sink) implements CustomUnbakedBlockStateModel {
		public static final Identifier ID = JEHomestead.id("countertop");
		public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Identifier.CODEC.fieldOf("texture").forGetter(Unbaked::texture),
				Codec.BOOL.optionalFieldOf("sink", false).forGetter(Unbaked::sink)).apply(instance, Unbaked::new));

		@Override
		public MapCodec<Unbaked> codec() {
			return CODEC;
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
		}

		@Override
		public BlockStateModel bake(ModelBaker baker) {
			return new CountertopModel(baker.materials().get(new Material(texture), ID::toString), sink);
		}
	}

	/** Whether the top goes on at an offset from this block. */
	private interface Neighbors {
		boolean joined(int x, int z);
	}

	private CountertopModel(Material.Baked stone, boolean sink) {
		this.stone = stone;
		this.sink = sink;
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
		draw(emitter, (x, z) -> Countertop.joins(state, level.getBlockState(pos.offset(x, 0, z))));
	}

	/** Only for the cracks while breaking it. */
	@Override
	public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
		MutableMesh mesh = Renderer.get().mutableMesh();
		draw(mesh.emitter(), (x, z) -> false);
		output.add(new SimpleModelWrapper(new MeshQuadCollection(mesh.immutableCopy()), true, stone));
	}

	@Override
	public Material.Baked particleMaterial() {
		return stone;
	}

	@Override
	public int materialFlags() {
		return 0;
	}

	private void draw(QuadEmitter emitter, Neighbors neighbors) {
		for (int column = 0; column < 3; column++) {
			for (int row = 0; row < 3; row++) {
				boolean joinedX = neighbors.joined(column - 1, 0);
				boolean joinedZ = neighbors.joined(0, row - 1);
				// Where the outline bends inwards, the borders of the two neighbors meet in this corner.
				boolean bend = column != 1 && row != 1 && joinedX && joinedZ && !neighbors.joined(column - 1, row - 1);
				int x = BANDS[column];
				int z = BANDS[row];
				int u = joinedX ? COVERS[column] : x;
				int v = joinedZ ? COVERS[row] : z;

				if (sink && column == 1 && row == 1) {
					int border = BASIN - x;
					int length = BASIN_END - BASIN;
					top(emitter, x, z, length + 2 * border, border, x, z);
					top(emitter, x, BASIN_END, length + 2 * border, border, x, BASIN_END);
					top(emitter, x, BASIN, border, length, x, BASIN);
					top(emitter, BASIN_END, BASIN, border, length, BASIN_END, BASIN);
				} else if (bend) {
					int outerX = column / 2;
					int outerZ = row / 2;
					// Only the pixel in the corner is a border: 0 or 15 in both directions.
					top(emitter, x + outerX, z + outerZ, 1, 1, x + outerX, z + outerZ);
					top(emitter, x + 1 - outerX, z + outerZ, 1, 1, u + 1 - outerX, v + outerZ);
					top(emitter, x, z + 1 - outerZ, 2, 1, u, v + 1 - outerZ);
				} else {
					top(emitter, x, z, BANDS[column + 1] - x, BANDS[row + 1] - z, u, v);
				}
			}
		}

		face(emitter, Direction.DOWN, 0, 0, 16, 16, 0, 0);

		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (neighbors.joined(side.getStepX(), side.getStepZ())) {
				continue;
			}

			// Seen from outside, the left end of a side is the next one clockwise from above.
			Direction left = side.getClockWise();

			for (int column = 0; column < 3; column++) {
				int step = 1 - column;
				boolean joined = column != 1 && neighbors.joined(left.getStepX() * step, left.getStepZ() * step);
				face(emitter, side, BANDS[column], BOTTOM, BANDS[column + 1], 16, joined ? COVERS[column] : BANDS[column], 0);
			}
		}
	}

	private void top(QuadEmitter emitter, int x, int z, int width, int depth, int u, int v) {
		face(emitter, Direction.UP, x, 16 - z - depth, x + width, 16 - z, u, v);
	}

	/** @param u and v: the upper left corner of its part of the texture */
	private void face(QuadEmitter emitter, Direction face, int left, int bottom, int right, int top, int u, int v) {
		emitter.square(face, left / 16F, bottom / 16F, right / 16F, top / 16F, face == Direction.DOWN ? BOTTOM / 16F : 0);
		float u0 = u / 16F;
		float v0 = v / 16F;
		float u1 = (u + right - left) / 16F;
		float v1 = (v + top - bottom) / 16F;
		emitter.uv(0, u0, v0).uv(1, u0, v1).uv(2, u1, v1).uv(3, u1, v0);
		emitter.tintIndex(face == Direction.DOWN ? SHADE : -1).materialBake(stone, MutableQuadView.BAKE_NORMALIZED).shadeMode(ShadeMode.VANILLA).emit();
	}
}
