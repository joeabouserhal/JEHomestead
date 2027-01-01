package com.jehomestead.client.render;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.IconBlock;
import com.jehomestead.block.Icons;
import com.jehomestead.block.SmallIconsBlock;
import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws the icons that the block entity has with the models of the large ones, but smaller. */
public final class SmallIconsModel implements BlockStateModel {
	private static final float SCALE = (float) SmallIconsBlock.SCALE;

	private final Map<Look, BlockStateModelPart> icons;
	private final Material.Baked wood;

	/** One large icon as it hangs or stands. */
	private record Look(Item icon, boolean standing, Direction facing) {
		Variant model(Identifier hanging) {
			// Icons face north in their models.
			Quadrant turn = Quadrant.values()[(facing.get2DDataValue() + 2) % 4];
			return new Variant(standing ? hanging.withSuffix("_standing") : hanging).withYRot(turn);
		}
	}

	public record Unbaked() implements CustomUnbakedBlockStateModel {
		public static final Identifier ID = JEHomestead.id("small_icons");
		public static final MapCodec<Unbaked> CODEC = MapCodec.unit(Unbaked::new);

		@Override
		public MapCodec<Unbaked> codec() {
			return CODEC;
		}

		private static Map<Look, Variant> models() {
			Map<Look, Variant> models = new HashMap<>();

			for (Icons.Icon icon : Icons.ALL) {
				for (Direction facing : Direction.Plane.HORIZONTAL) {
					Stream.of(false, true).map(standing -> new Look(icon.small(), standing, facing))
							.forEach(look -> models.put(look, look.model(BuiltInRegistries.BLOCK.getKey(icon.block()).withPrefix("block/"))));
				}
			}

			return models;
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
			models().values().forEach(model -> model.resolveDependencies(resolver));
		}

		@Override
		public BlockStateModel bake(ModelBaker baker) {
			Map<Look, BlockStateModelPart> icons = new HashMap<>();
			models().forEach((look, model) -> icons.put(look, model.bake(baker)));
			return new SmallIconsModel(icons);
		}
	}

	private SmallIconsModel(Map<Look, BlockStateModelPart> icons) {
		this.icons = icons;
		wood = icons.values().iterator().next().particleMaterial();
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
		if (!(level.getBlockEntityRenderData(pos) instanceof List<?> shown)) {
			return;
		}

		for (int place = 0; place < shown.size(); place++) {
			BlockStateModelPart icon = icons.get(new Look((Item) shown.get(place), state.getValue(IconBlock.STANDING), state.getValue(IconBlock.FACING)));

			if (icon != null) {
				Vec3 middle = SmallIconsBlock.offset(state, place).add(0.5);
				emitter.pushTransform(quad -> {
					for (int corner = 0; corner < 4; corner++) {
						quad.pos(corner, (quad.x(corner) - 0.5F) * SCALE + (float) middle.x, (quad.y(corner) - 0.5F) * SCALE + (float) middle.y, (quad.z(corner) - 0.5F) * SCALE + (float) middle.z);
					}

					return true;
				});
				icon.emitQuads(emitter, cullTest);
				emitter.popTransform();
			}
		}
	}

	/** There are no icons without a block entity. They break at once, so they show no cracks either. */
	@Override
	public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
	}

	@Override
	public Material.Baked particleMaterial() {
		return wood;
	}

	@Override
	public int materialFlags() {
		return 0;
	}
}
