package com.jehomestead.client.render;

import java.util.List;
import java.util.function.Predicate;

import com.jehomestead.block.PatternedGlass;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.model.MeshQuadCollection;
import net.fabricmc.fabric.api.util.TriState;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws a block of glass with a pattern by looking at the blocks around it. Those of the same design and trim look like one big piece
 * with bars along its outer edges. Lengths are in pixels.
 */
public final class GlassBlockModel implements BlockStateModel {
	private static final float BAR = 2;
	private static final List<Direction> X = List.of(Direction.WEST, Direction.EAST);
	private static final List<Direction> Y = List.of(Direction.DOWN, Direction.UP);
	private static final List<Direction> Z = List.of(Direction.NORTH, Direction.SOUTH);

	private final Material.Baked glass;
	private final Material.Baked top;
	private final Material.Baked frame;

	GlassBlockModel(Material.Baked glass, Material.Baked top, Material.Baked frame) {
		this.glass = glass;
		this.top = top;
		this.frame = frame;
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
		draw(emitter, new Piece((x, y, z) -> PatternedGlass.joins(state, level.getBlockState(pos.offset(x, y, z)))));
	}

	/** For where no other blocks are, such as the cracks while breaking it. */
	@Override
	public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
		MutableMesh mesh = Renderer.get().mutableMesh();
		draw(mesh.emitter(), new Piece((x, y, z) -> false));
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

	private interface Joined {
		boolean test(int x, int y, int z);
	}

	/** The big piece of glass that the block is a part of. Blocks have a number, and a step in a direction changes it by a fixed amount. */
	private static final class Piece {
		private static final int SIZE = 5;
		static final int HERE = (SIZE * SIZE * SIZE - 1) / 2;

		private final Joined joined;
		/** Each block is only looked up once: 1 if it is a part, 2 if not. */
		private final byte[] known = new byte[SIZE * SIZE * SIZE];

		Piece(Joined joined) {
			this.joined = joined;
			known[HERE] = 1;
		}

		static int step(Direction direction) {
			return direction.getStepX() * SIZE * SIZE + direction.getStepY() * SIZE + direction.getStepZ();
		}

		boolean has(int block) {
			if (known[block] == 0) {
				known[block] = (byte) (joined.test(block / (SIZE * SIZE) - 2, block / SIZE % SIZE - 2, block % SIZE - 2) ? 1 : 2);
			}

			return known[block] == 1;
		}

		boolean has(Direction side) {
			return has(HERE + step(side));
		}

		/** Whether a bar runs along the edge between two sides. */
		boolean bar(int block, Direction a, Direction b) {
			return !has(block + step(a)) && !has(block + step(b));
		}

		/** Whether a bar reaches this corner, from this block or from one next to it. */
		boolean corner(int block, Direction x, Direction y, Direction z) {
			return bar(block, x, y) || bar(block, y, z) || bar(block, x, z)
					|| reaches(block + step(x), y, z) || reaches(block + step(y), x, z) || reaches(block + step(z), x, y);
		}

		private boolean reaches(int neighbor, Direction a, Direction b) {
			return has(neighbor) && bar(neighbor, a, b);
		}
	}

	private void draw(QuadEmitter emitter, Piece piece) {
		for (Direction face : Direction.values()) {
			if (!piece.has(face)) {
				glass(emitter, piece, face);
			}
		}

		bars(emitter, piece, X, Y, MutableQuadView.BAKE_ROTATE_NONE, MutableQuadView.BAKE_ROTATE_90);
		bars(emitter, piece, Y, Z, MutableQuadView.BAKE_ROTATE_NONE, MutableQuadView.BAKE_ROTATE_NONE);
		bars(emitter, piece, X, Z, MutableQuadView.BAKE_ROTATE_90, MutableQuadView.BAKE_ROTATE_90);

		for (Direction x : X) {
			for (Direction y : Y) {
				for (Direction z : Z) {
					if (piece.corner(Piece.HERE, x, y, z)) {
						corner(emitter, piece, x, y, z);
					}
				}
			}
		}
	}

	/** The glass of one side, which leaves out the frame. */
	private void glass(QuadEmitter emitter, Piece piece, Direction face) {
		List<Direction> across = face.getAxis() == Direction.Axis.X ? Z : X;
		List<Direction> along = face.getAxis() == Direction.Axis.Y ? Z : Y;
		float left = piece.has(across.getFirst()) ? 0 : BAR;
		float right = piece.has(across.getLast()) ? 16 : 16 - BAR;
		float low = piece.has(along.getFirst()) ? 0 : BAR;
		float high = piece.has(along.getLast()) ? 16 : 16 - BAR;
		// Where bars of two neighbors meet in a corner, without one in this block.
		boolean[] corners = new boolean[4];

		for (int i = 0; i < 4; i++) {
			Direction a = across.get(i % 2);
			Direction b = along.get(i / 2);
			corners[i] = piece.has(a) && piece.has(b) && corner(piece, face, a, b);
		}

		if (!corners[0] && !corners[1] && !corners[2] && !corners[3]) {
			pane(emitter, piece, face, left, right, low, high);
			return;
		}

		if (low == 0) {
			pane(emitter, piece, face, corners[0] ? BAR : left, corners[1] ? 16 - BAR : right, 0, BAR);
		}

		pane(emitter, piece, face, left, right, BAR, 16 - BAR);

		if (high == 16) {
			pane(emitter, piece, face, corners[2] ? BAR : left, corners[3] ? 16 - BAR : right, 16 - BAR, 16);
		}
	}

	private static boolean corner(Piece piece, Direction face, Direction across, Direction along) {
		return switch (face.getAxis()) {
			case X -> piece.corner(Piece.HERE, face, along, across);
			case Y -> piece.corner(Piece.HERE, across, face, along);
			case Z -> piece.corner(Piece.HERE, across, along, face);
		};
	}

	private void pane(QuadEmitter emitter, Piece piece, Direction face, float left, float right, float low, float high) {
		float[] box = switch (face.getAxis()) {
			case X -> new float[] {0, low, left, 16, high, right};
			case Y -> new float[] {left, 0, low, right, 16, high};
			case Z -> new float[] {left, low, 0, right, high, 16};
		};
		boolean upper = face.getAxis().isHorizontal() && !piece.has(Direction.UP);
		WindowModel.face(emitter, false, upper ? top : glass, face, box, MutableQuadView.BAKE_ROTATE_NONE, TriState.DEFAULT);
	}

	/**
	 * The bars in one direction, without their ends.
	 *
	 * @param flat    the rotation of the texture on their upper and lower sides, which makes it run along the bar
	 * @param upright the same for their other sides
	 */
	private void bars(QuadEmitter emitter, Piece piece, List<Direction> first, List<Direction> second, int flat, int upright) {
		for (Direction a : first) {
			for (Direction b : second) {
				if (piece.bar(Piece.HERE, a, b)) {
					float[] box = {BAR, BAR, BAR, 16 - BAR, 16 - BAR, 16 - BAR};
					reach(box, a);
					reach(box, b);

					for (Direction face : List.of(a, b, a.getOpposite(), b.getOpposite())) {
						WindowModel.face(emitter, false, frame, face, box, face.getAxis().isVertical() ? flat : upright, face == a || face == b ? TriState.DEFAULT : TriState.FALSE);
					}
				}
			}
		}
	}

	/** The small cube where bars meet. */
	private void corner(QuadEmitter emitter, Piece piece, Direction x, Direction y, Direction z) {
		float[] box = {BAR, BAR, BAR, 16 - BAR, 16 - BAR, 16 - BAR};
		reach(box, x);
		reach(box, y);
		reach(box, z);

		// Where a bar only passes through on its way to the next block, the texture follows it.
		int flat = piece.bar(Piece.HERE, x, y) && piece.has(z) ? MutableQuadView.BAKE_ROTATE_90 : MutableQuadView.BAKE_ROTATE_NONE;
		int upright = piece.bar(Piece.HERE, x, z) && piece.has(y) ? MutableQuadView.BAKE_ROTATE_90 : MutableQuadView.BAKE_ROTATE_NONE;

		for (Direction face : List.of(x, y, z)) {
			int rotation = face == y ? flat : upright;
			boolean goesOn = piece.has(face);
			int neighbor = Piece.HERE + Piece.step(face);

			if (!goesOn || !piece.corner(neighbor, face == x ? x.getOpposite() : x, face == y ? y.getOpposite() : y, face == z ? z.getOpposite() : z)) {
				WindowModel.face(emitter, goesOn, frame, face, box, rotation, goesOn ? TriState.FALSE : TriState.DEFAULT);
			}

			if (!(face == x ? piece.bar(Piece.HERE, y, z) : face == y ? piece.bar(Piece.HERE, x, z) : piece.bar(Piece.HERE, x, y))) {
				WindowModel.face(emitter, false, frame, face.getOpposite(), box, rotation, TriState.FALSE);
			}
		}
	}

	/** Moves a box from the middle to a side of the block, as thick as a bar. */
	private static void reach(float[] box, Direction side) {
		int axis = side.getAxis().ordinal();
		boolean far = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
		box[axis] = far ? 16 - BAR : 0;
		box[axis + 3] = far ? 16 : BAR;
	}
}
