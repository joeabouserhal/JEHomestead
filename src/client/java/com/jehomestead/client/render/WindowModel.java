package com.jehomestead.client.render;

import java.util.List;
import java.util.function.Predicate;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.PatternedGlass;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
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
import net.fabricmc.fabric.api.util.TriState;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a window by looking at the blocks around it: the glass goes on into windows of the same design and trim,
 * and a frame runs around the outside. Block states for all of that would be too many.
 * Lengths are in pixels. The middle of the block is at 8.
 */
public final class WindowModel implements BlockStateModel {
	private static final float FRAME = 2;
	private static final float HALF_FRAME_DEPTH = 2;
	private static final float HALF_GLASS_DEPTH = 1;
	/** The inside of the frame is only a little darker than its front. */
	private static final int INSIDE = 0xFFEBEBEB;

	private final BlockState state;
	private final Material.Baked glass;
	private final Material.Baked top;
	private final Material.Baked frame;

	/** @param glass the name of its color, or "clear" */
	public record Unbaked(Windows.Shape shape, WindowDesign design, String glass) implements CustomUnbakedBlockStateModel {
		public static final Identifier ID = JEHomestead.id("window");
		public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Windows.Shape.CODEC.fieldOf("shape").forGetter(Unbaked::shape),
				WindowDesign.CODEC.fieldOf("design").forGetter(Unbaked::design),
				Codec.STRING.fieldOf("glass").forGetter(Unbaked::glass)).apply(instance, Unbaked::new));

		/** The textures are made from tools/window_art.py's palettes, one for each kind of glass and trim. */
		public static Material pattern(WindowDesign design, boolean top, String glass, Trim trim) {
			return new Material(JEHomestead.id("window/" + design.getSerializedName() + (top && design.hasTop() ? "_top" : "") + "_" + glass + "_" + trim.id()), true);
		}

		@Override
		public MapCodec<Unbaked> codec() {
			return CODEC;
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
		}

		@Override
		public BlockStateModel bake(ModelBaker baker) {
			throw new UnsupportedOperationException("Windows are baked for each block state");
		}

		@Override
		public BlockStateModel.UnbakedRoot asRoot() {
			return new Root(this);
		}

		private BlockStateModel bake(BlockState state, ModelBaker baker) {
			Trim trim = state.getValue(Trim.PROPERTY);
			Material.Baked side = baker.materials().get(pattern(design, false, glass, trim), ID::toString);
			Material.Baked top = baker.materials().get(pattern(design, true, glass, trim), ID::toString);
			Material.Baked frame = baker.materials().get(new Material(JEHomestead.id("block/window_frame_" + trim.id())), ID::toString);
			return shape == Windows.Shape.PANE ? new WindowModel(state, side, top, frame) : new GlassBlockModel(side, top, frame);
		}
	}

	private record Root(Unbaked model) implements BlockStateModel.UnbakedRoot {
		@Override
		public void resolveDependencies(Resolver resolver) {
		}

		@Override
		public BlockStateModel bake(BlockState state, ModelBaker baker) {
			return model.bake(state, baker);
		}

		@Override
		public Object visualEqualityGroup(BlockState state) {
			return List.of(model, state);
		}
	}

	/** What is next to it. */
	private interface Neighbors {
		/** Whether the window goes on there. */
		boolean joined(Direction side);

		/** Whether the block above or below goes on in one of the four directions, too. */
		boolean joined(Direction vertical, Direction arm);

		/** Whether vanilla would leave out faces on that side, as between two vanilla panes. */
		boolean same(Direction side);
	}

	private WindowModel(BlockState state, Material.Baked glass, Material.Baked top, Material.Baked frame) {
		this.state = state;
		this.glass = glass;
		this.top = top;
		this.frame = frame;
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
		draw(emitter, new Neighbors() {
			@Override
			public boolean joined(Direction side) {
				BlockState neighbor = level.getBlockState(pos.relative(side));
				return PatternedGlass.joins(state, neighbor) && (side.getAxis().isVertical() || arm(neighbor, side.getOpposite()));
			}

			@Override
			public boolean joined(Direction vertical, Direction arm) {
				return joined(vertical) && arm(level.getBlockState(pos.relative(vertical)), arm);
			}

			@Override
			public boolean same(Direction side) {
				return level.getBlockState(pos.relative(side)).is(state.getBlock());
			}
		});
	}

	/** Only for the cracks while breaking it, which don't need a frame. */
	@Override
	public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
		MutableMesh mesh = Renderer.get().mutableMesh();
		draw(mesh.emitter(), new Neighbors() {
			@Override
			public boolean joined(Direction side) {
				return true;
			}

			@Override
			public boolean joined(Direction vertical, Direction arm) {
				return true;
			}

			@Override
			public boolean same(Direction side) {
				return true;
			}
		});
		output.add(new SimpleModelWrapper(new MeshQuadCollection(mesh.immutableCopy()), true, glass));
	}

	@Override
	public Material.Baked particleMaterial() {
		return glass;
	}

	@Override
	public int materialFlags() {
		return BakedQuad.FLAG_TRANSLUCENT;
	}

	private static boolean arm(BlockState state, Direction direction) {
		return state.getValue(CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(direction));
	}

	private void draw(QuadEmitter emitter, Neighbors neighbors) {
		List<Direction> arms = Direction.Plane.HORIZONTAL.stream().filter(direction -> arm(state, direction)).toList();
		boolean straight = arms.size() == 2 && arms.getFirst() == arms.getLast().getOpposite();
		// A post stands at an open end, in a corner and where three or four windows meet.
		float post = straight ? 0 : arms.size() == 1 ? FRAME / 2 : HALF_FRAME_DEPTH;

		if (!straight) {
			Direction along = arms.isEmpty() ? Direction.NORTH : arms.getFirst();
			box(emitter, neighbors, along, -post, post, 0, 16, MutableQuadView.BAKE_ROTATE_90);
		}

		for (Direction arm : arms) {
			boolean above = neighbors.joined(Direction.UP, arm);
			boolean below = neighbors.joined(Direction.DOWN, arm);
			float end = neighbors.joined(arm) ? 8 : 8 - FRAME;
			float low = below ? 0 : FRAME;
			float high = above ? 16 : 16 - FRAME;

			if (end < 8) {
				box(emitter, neighbors, arm, end, 8, 0, 16, MutableQuadView.BAKE_ROTATE_90);
			}

			if (!below) {
				box(emitter, neighbors, arm, post, end, 0, FRAME, MutableQuadView.BAKE_ROTATE_NONE);
			}

			if (!above) {
				box(emitter, neighbors, arm, post, end, 16 - FRAME, 16, MutableQuadView.BAKE_ROTATE_NONE);
			}

			for (Direction face : List.of(arm.getClockWise(), arm.getCounterClockWise())) {
				face(emitter, neighbors.same(face), above ? glass : top, face, corners(arm, post, end, low, high, HALF_GLASS_DEPTH), MutableQuadView.BAKE_ROTATE_NONE, TriState.FALSE);
			}
		}
	}

	/**
	 * A piece of the frame, from one distance from the middle to another.
	 *
	 * @param rotation of the texture on the sides, turned for upright pieces, so that it always runs along the frame
	 */
	private void box(QuadEmitter emitter, Neighbors neighbors, Direction arm, float from, float to, float low, float high, int rotation) {
		int flat = arm.getAxis() == Direction.Axis.Z ? MutableQuadView.BAKE_ROTATE_90 : MutableQuadView.BAKE_ROTATE_NONE;

		for (Direction face : Direction.values()) {
			float[] corners = corners(arm, from, to, low, high, HALF_FRAME_DEPTH);
			boolean outside = face == Direction.UP && high == 16 || face == Direction.DOWN && low == 0;
			boolean corner = from == -HALF_FRAME_DEPTH;

			// Blocks are much lighter on top than on their sides, which would make the inside stand out from the front.
			if (outside) {
				emitter.shadeDirectionOverride(Direction.NORTH);
			} else if (face.getAxis().isVertical() || face.getAxis() == arm.getAxis() && !corner) {
				emitter.shadeDirectionOverride(arm.getClockWise()).multiplyColor(INSIDE);
			}

			// The shadows that the game draws in corners would make the front of a frame darker than its inside.
			face(emitter, neighbors.same(face), frame, face, corners, face.getAxis().isVertical() ? flat : rotation, TriState.FALSE);
		}
	}

	/** @return the lowest x, y and z, then the highest */
	private static float[] corners(Direction arm, float from, float to, float low, float high, float halfDepth) {
		float near = 8 + arm.getAxisDirection().getStep() * from;
		float far = 8 + arm.getAxisDirection().getStep() * to;
		float start = Math.min(near, far);
		float end = Math.max(near, far);
		return arm.getAxis() == Direction.Axis.X
				? new float[] {start, low, 8 - halfDepth, end, high, 8 + halfDepth}
				: new float[] {8 - halfDepth, low, start, 8 + halfDepth, high, end};
	}

	/**
	 * @param always  whether to draw it even if the block in front of it would hide it
	 * @param corners the lowest x, y and z of the box that it is a side of, then the highest
	 */
	static void face(QuadEmitter emitter, boolean always, Material.Baked material, Direction face, float[] corners, int rotation, TriState shadows) {
		float[] c = new float[6];

		for (int i = 0; i < 6; i++) {
			c[i] = corners[i] / 16;
		}

		switch (face) {
			case DOWN -> emitter.square(face, c[0], c[2], c[3], c[5], c[1]);
			case UP -> emitter.square(face, c[0], 1 - c[5], c[3], 1 - c[2], 1 - c[4]);
			case NORTH -> emitter.square(face, 1 - c[3], c[1], 1 - c[0], c[4], c[2]);
			case SOUTH -> emitter.square(face, c[0], c[1], c[3], c[4], 1 - c[5]);
			case WEST -> emitter.square(face, c[2], c[1], c[5], c[4], c[0]);
			case EAST -> emitter.square(face, 1 - c[5], c[1], 1 - c[2], c[4], 1 - c[3]);
		}

		if (always) {
			emitter.cullFace(null);
		}

		emitter.materialBake(material, MutableQuadView.BAKE_LOCK_UV | rotation).shadeMode(ShadeMode.VANILLA).ambientOcclusion(shadows).emit();
	}
}
