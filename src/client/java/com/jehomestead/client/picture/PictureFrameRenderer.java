package com.jehomestead.client.picture;

import java.util.function.IntUnaryOperator;

import com.jehomestead.JEHomestead;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrameEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a frame in any size, in the same way as tools/frame_art.py makes the smallest one for items. All parts are cut at
 * the edges of blocks, because each of them repeats the texture. Everything is in pixels of a block:
 * x from the left edge as one looks at it, y from the lower edge, and z from the wall.
 */
public class PictureFrameRenderer extends EntityRenderer<PictureFrameEntity, PictureFrameRenderState> {
	private static final Identifier PAPER = JEHomestead.id("block/picture_frame_paper");
	private static final int WHITE = 0xFFFFFFFF;
	/** The inner edge lies in the shade of the outer one. */
	private static final int SHADED = 0xFFD2D2D2;
	private static final float RIM = 1.5F;
	private static final float LIP = 1;
	private static final float PICTURE = 0.5F;
	private static final float PHOTO = 0.7F;
	/** How far a standing one leans back, and its leg. */
	private static final float LEAN = 22.5F;
	private static final float LEG_LEAN = -12;
	private static final float LEG_TOP = 11;

	private final TextureAtlas atlas;

	public PictureFrameRenderer(EntityRendererProvider.Context context) {
		super(context);
		atlas = context.getAtlas(AtlasIds.BLOCKS);
	}

	@Override
	public PictureFrameRenderState createRenderState() {
		return new PictureFrameRenderState();
	}

	@Override
	public void extractRenderState(PictureFrameEntity frame, PictureFrameRenderState state, float partialTick) {
		super.extractRenderState(frame, state, partialTick);
		FrameSize size = frame.getSize();
		state.facing = frame.getDirection();
		state.style = frame.getStyle();
		state.size = size;
		state.standing = frame.isStanding();
		state.photo = Photos.isHidden(frame) ? null : Photos.get(frame.getPhoto());

		if (state.light.length != size.width() * size.height()) {
			state.light = new int[size.width() * size.height()];
		}

		Direction left = state.facing.getClockWise();
		Vec3 corner = frame.getBoundingBox().getCenter().relative(left, size.width() / 2.0).relative(Direction.DOWN, size.height() / 2.0);

		for (int i = 0; i < state.light.length; i++) {
			Vec3 middle = corner.relative(left, -0.5 - i % size.width()).relative(Direction.UP, 0.5 + i / size.width());
			state.light[i] = LightCoordsUtil.getLightCoords(frame.level(), BlockPos.containing(middle));
		}
	}

	@Override
	public void submit(PictureFrameRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		TextureAtlasSprite material = atlas.getSprite(state.style.texture());
		TextureAtlasSprite paper = atlas.getSprite(PAPER);
		int width = 16 * state.size.width();
		int height = 16 * state.size.height();
		poseStack.pushPose();
		poseStack.rotateDegrees(Axis.YP, 180 - state.facing.get2DDataValue() * 90);
		poseStack.scale(1 / 16.0F, 1 / 16.0F, 1 / 16.0F);

		if (state.standing) {
			poseStack.translate(0, -7.5F, -2.5F);
			poseStack.rotateDegrees(Axis.XP, LEAN);
			poseStack.translate(0, height / 2.0F, 0);
		} else {
			poseStack.translate(0, 0, RIM / 2);
		}

		collector.submitCustomGeometry(poseStack, RenderTypes.entitySolidZOffsetForward(material.atlasLocation()), (pose, buffer) -> {
			Painter painter = new Painter(pose, buffer, material, width, height, state.light);
			painter.frame(0, 1, RIM, WHITE);
			painter.frame(1, FrameSize.BORDER, LIP, SHADED);
			painter.sheet(paper, FrameSize.BORDER, PICTURE, false);

			if (state.standing) {
				painter.sheet(material, 0, 0, true);
			}
		});

		if (state.photo != null) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entitySolidZOffsetForward(state.photo.id()),
					(pose, buffer) -> new Painter(pose, buffer, material, width, height, state.light).photo(state.photo));
		}

		if (state.standing) {
			poseStack.translate(0, LEG_TOP - height / 2.0F, 0);
			poseStack.rotateDegrees(Axis.XP, LEG_LEAN - LEAN);
			collector.submitCustomGeometry(poseStack, RenderTypes.entitySolidZOffsetForward(material.atlasLocation()),
					(pose, buffer) -> new Painter(pose, buffer, material, width, 0, state.light).leg());
		}

		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}

	private record Painter(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite material, int width, int height, int[] light) {
		/** Four bars around the picture. Those above and below go all the way to the sides. */
		void frame(int near, int far, float depth, int color) {
			for (int x = 0; x < width; x += 16) {
				float x0 = Math.max(x, near);
				float x1 = Math.min(x + 16, width - near);
				float inner0 = Math.max(x, far);
				float inner1 = Math.min(x + 16, width - far);
				acrossFront(x0, x1, height - far, height - near, height, depth, color);
				acrossFront(x0, x1, near, far, 0, depth, color);
				acrossSide(x0, x1, height - near, depth, 1, color);
				acrossSide(inner0, inner1, height - far, depth, -1, color);
				acrossSide(x0, x1, near, depth, -1, color);
				acrossSide(inner0, inner1, far, depth, 1, color);
			}

			for (int y = 0; y < height; y += 16) {
				float y0 = Math.max(y, far);
				float y1 = Math.min(y + 16, height - far);
				upFront(near, far, y0, y1, 0, depth, color);
				upFront(width - far, width - near, y0, y1, width, depth, color);
				upSide(near, Math.max(y, near), Math.min(y + 16, height - near), depth, 1, color);
				upSide(far, y0, y1, depth, -1, color);
				upSide(width - near, Math.max(y, near), Math.min(y + 16, height - near), depth, -1, color);
				upSide(width - far, y0, y1, depth, 1, color);
			}
		}

		/** The paper, or the back. */
		void sheet(TextureAtlasSprite sprite, int border, float depth, boolean back) {
			// Also in the middle of each block, where its own light is.
			for (int i = 0; i < width; i += 8) {
				for (int j = 0; j < height; j += 8) {
					int x = i / 16 * 16;
					int y = j / 16 * 16;
					float x0 = Math.max(i, border);
					float x1 = Math.min(i + 8, width - border);
					float y0 = Math.max(j, border);
					float y1 = Math.min(j + 8, height - border);
					int side = back ? 1 : -1;
					float first = back ? x1 : x0;
					float last = back ? x0 : x1;
					vertex(sprite, first, y0, depth, first - x, 16 - y0 + y, WHITE, 0, 0, side);
					vertex(sprite, last, y0, depth, last - x, 16 - y0 + y, WHITE, 0, 0, side);
					vertex(sprite, last, y1, depth, last - x, 16 - y1 + y, WHITE, 0, 0, side);
					vertex(sprite, first, y1, depth, first - x, 16 - y1 + y, WHITE, 0, 0, side);
				}
			}
		}

		/** All of it, in the middle. Lit from above, because the game makes walls darker than photos should be. */
		void photo(PhotoTexture photo) {
			float photoWidth = photo.widthIn(width - 2 * FrameSize.BORDER, height - 2 * FrameSize.BORDER);
			float photoHeight = photo.heightIn(width - 2 * FrameSize.BORDER, height - 2 * FrameSize.BORDER);
			float left = (width - photoWidth) / 2;
			float bottom = (height - photoHeight) / 2;

			for (int i = 0; i < width; i += 8) {
				for (int j = 0; j < height; j += 8) {
					float x0 = Math.max(i, left);
					float x1 = Math.min(i + 8, left + photoWidth);
					float y0 = Math.max(j, bottom);
					float y1 = Math.min(j + 8, bottom + photoHeight);

					if (x0 < x1 && y0 < y1) {
						float u0 = (x0 - left) / photoWidth;
						float u1 = (x1 - left) / photoWidth;
						float v0 = 1 - (y0 - bottom) / photoHeight;
						float v1 = 1 - (y1 - bottom) / photoHeight;
						place(x0, y0, PHOTO, u0, v0, WHITE, 0, 1, 0);
						place(x1, y0, PHOTO, u1, v0, WHITE, 0, 1, 0);
						place(x1, y1, PHOTO, u1, v1, WHITE, 0, 1, 0);
						place(x0, y1, PHOTO, u0, v1, WHITE, 0, 1, 0);
					}
				}
			}
		}

		/** Hangs down from where it is fixed to the back, which is the origin. */
		void leg() {
			float x0 = width / 2.0F - 1;
			float x1 = x0 + 2;
			float end = -LEG_TOP + 0.4F;

			for (int side : new int[] {-1, 1}) {
				float z = side < 0 ? 0 : -1;
				float first = side < 0 ? x0 : x1;
				float last = side < 0 ? x1 : x0;
				vertex(material, first, end, z, 0, 16, WHITE, 0, 0, side);
				vertex(material, last, end, z, 2, 16, WHITE, 0, 0, side);
				vertex(material, last, 0, z, 2, 16 + end, WHITE, 0, 0, side);
				vertex(material, first, 0, z, 0, 16 + end, WHITE, 0, 0, side);
				float x = side < 0 ? x1 : x0;
				vertex(material, x, end, side < 0 ? 0 : -1, 0, 16, WHITE, side, 0, 0);
				vertex(material, x, end, side < 0 ? -1 : 0, 1, 16, WHITE, side, 0, 0);
				vertex(material, x, 0, side < 0 ? -1 : 0, 1, 16 + end, WHITE, side, 0, 0);
				vertex(material, x, 0, side < 0 ? 0 : -1, 0, 16 + end, WHITE, side, 0, 0);
			}
		}

		private void acrossFront(float x0, float x1, float y0, float y1, float edge, float depth, int color) {
			vertex(material, x0, y0, depth, Math.abs(y0 - edge), along(x0, x0), color, 0, 0, -1);
			vertex(material, x1, y0, depth, Math.abs(y0 - edge), along(x1, x0), color, 0, 0, -1);
			vertex(material, x1, y1, depth, Math.abs(y1 - edge), along(x1, x0), color, 0, 0, -1);
			vertex(material, x0, y1, depth, Math.abs(y1 - edge), along(x0, x0), color, 0, 0, -1);
		}

		private void upFront(float x0, float x1, float y0, float y1, float edge, float depth, int color) {
			vertex(material, x0, y0, depth, Math.abs(x0 - edge), along(y0, y0), color, 0, 0, -1);
			vertex(material, x1, y0, depth, Math.abs(x1 - edge), along(y0, y0), color, 0, 0, -1);
			vertex(material, x1, y1, depth, Math.abs(x1 - edge), along(y1, y0), color, 0, 0, -1);
			vertex(material, x0, y1, depth, Math.abs(x0 - edge), along(y1, y0), color, 0, 0, -1);
		}

		/** @param up 1 if it looks up, and -1 if it looks down */
		private void acrossSide(float x0, float x1, float y, float depth, int up, int color) {
			float near = up > 0 ? depth : 0;
			float far = up > 0 ? 0 : depth;
			vertex(material, x0, y, near, near, along(x0, x0), color, 0, up, 0);
			vertex(material, x1, y, near, near, along(x1, x0), color, 0, up, 0);
			vertex(material, x1, y, far, far, along(x1, x0), color, 0, up, 0);
			vertex(material, x0, y, far, far, along(x0, x0), color, 0, up, 0);
		}

		/** @param left 1 if it looks to the left, and -1 if it looks to the right */
		private void upSide(float x, float y0, float y1, float depth, int left, int color) {
			float near = left > 0 ? 0 : depth;
			float far = left > 0 ? depth : 0;
			vertex(material, x, y0, near, near, along(y0, y0), color, left, 0, 0);
			vertex(material, x, y0, far, far, along(y0, y0), color, left, 0, 0);
			vertex(material, x, y1, far, far, along(y1, y0), color, left, 0, 0);
			vertex(material, x, y1, near, near, along(y1, y0), color, left, 0, 0);
		}

		/** Where a place is in the texture, which starts again in every block. */
		private static float along(float place, float start) {
			return place - 16 * (float) Math.floor(start / 16);
		}

		/** Blends the light of the blocks around a place, so that there are no edges between them in a picture. */
		private int lightAt(float x, float y) {
			int columns = width / 16;
			float column = Math.clamp(x / 16 - 0.5F, 0, columns - 1);
			float row = Math.clamp(y / 16 - 0.5F, 0, light.length / columns - 1);
			int first = (int) row * columns + (int) column;
			int right = column > (int) column ? 1 : 0;
			int above = row > (int) row ? columns : 0;
			float across = column - (int) column;
			float up = row - (int) row;
			return LightCoordsUtil.smoothPack(
					blend(LightCoordsUtil::smoothBlock, first, right, above, across, up), blend(LightCoordsUtil::smoothSky, first, right, above, across, up));
		}

		private int blend(IntUnaryOperator kind, int first, int right, int above, float across, float up) {
			return (int) Mth.lerp2(across, up, kind.applyAsInt(light[first]), kind.applyAsInt(light[first + right]), kind.applyAsInt(light[first + above]), kind.applyAsInt(light[first + above + right]));
		}

		/** The frame looks to negative z, so its left is where x is positive. */
		private void vertex(TextureAtlasSprite sprite, float x, float y, float depth, float u, float v, int color, int nx, int ny, int nz) {
			place(x, y, depth, sprite.getU(u / 16), sprite.getV(v / 16), color, nx, ny, nz);
		}

		private void place(float x, float y, float depth, float u, float v, int color, int nx, int ny, int nz) {
			buffer.addVertex(pose, width / 2.0F - x, y - height / 2.0F, -depth).setColor(color).setUv(u, v)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(lightAt(x, y)).setNormal(pose, nx, ny, nz);
		}
	}
}
