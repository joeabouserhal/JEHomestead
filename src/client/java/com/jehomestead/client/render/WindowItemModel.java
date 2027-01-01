package com.jehomestead.client.render;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Windows and glass blocks in an inventory, which look like their trim. All of them have the same two shapes with other textures,
 * so this fills those in. Otherwise every glass, design and trim would need a model file, which are more than a thousand.
 */
public record WindowItemModel(Map<Trim, ItemModel> models) implements ItemModel {
	@Override
	public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext displayContext,
			@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
		models.get(Trim.of(stack)).update(output, stack, resolver, displayContext, level, owner, seed);
	}

	public record Unbaked(Windows.Shape shape, WindowDesign design, String glass) implements ItemModel.Unbaked {
		public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				Windows.Shape.CODEC.fieldOf("shape").forGetter(Unbaked::shape),
				WindowDesign.CODEC.fieldOf("design").forGetter(Unbaked::design),
				Codec.STRING.fieldOf("glass").forGetter(Unbaked::glass)).apply(instance, Unbaked::new));
		/** Flat, like vanilla's panes, but its frame doesn't lie behind the glass, which would tint it. */
		private static final Identifier PANE = JEHomestead.id("block/template_window_item");
		private static final Identifier BLOCK = JEHomestead.id("block/template_patterned_glass");

		@Override
		public MapCodec<Unbaked> type() {
			return CODEC;
		}

		private Identifier template() {
			return shape == Windows.Shape.PANE ? PANE : BLOCK;
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
			resolver.markDependency(template());
		}

		@Override
		public ItemModel bake(BakingContext context, Matrix4fc transformation) {
			Map<Trim, ItemModel> models = new EnumMap<>(Trim.class);

			for (Trim trim : Trim.values()) {
				ModelBaker baker = new TexturedBaker(context.blockModelBaker(), textures(trim));
				models.put(trim, new CuboidItemModelWrapper.Unbaked(template(), Optional.empty(), List.of()).bake(new BakingContext(baker, context.entityModelSet(),
						context.sprites(), context.playerSkinRenderCache(), context.missingItemModel(), context.contextSwapper()), transformation));
			}

			return new WindowItemModel(models);
		}

		private TextureSlots.Data textures(Trim trim) {
			TextureSlots.Data.Builder textures = new TextureSlots.Data.Builder();
			Material top = WindowModel.Unbaked.pattern(design, true, glass, trim);

			if (shape == Windows.Shape.PANE) {
				return textures.addTexture("pattern", top).addTexture("frame", new Material(JEHomestead.id("block/window_item_frame_" + trim.id()))).build();
			}

			return textures.addTexture("glass", WindowModel.Unbaked.pattern(design, false, glass, trim)).addTexture("top", top)
					.addTexture("frame", new Material(JEHomestead.id("block/window_frame_" + trim.id()))).build();
		}
	}

	/** Gives every model these textures. */
	private record TexturedBaker(ModelBaker baker, TextureSlots.Data textures) implements ModelBaker {
		@Override
		public ResolvedModel getModel(Identifier id) {
			return new Textured(baker.getModel(id), textures);
		}

		@Override
		public BlockStateModelPart missingBlockModelPart() {
			return baker.missingBlockModelPart();
		}

		@Override
		public MaterialBaker materials() {
			return baker.materials();
		}

		@Override
		public Interner interner() {
			return baker.interner();
		}

		@Override
		public <T> T compute(SharedOperationKey<T> key) {
			return baker.compute(key);
		}
	}

	private record Textured(ResolvedModel parent, TextureSlots.Data textures) implements ResolvedModel {
		@Override
		public UnbakedModel wrapped() {
			return new UnbakedModel() {
				@Override
				public TextureSlots.Data textureSlots() {
					return textures;
				}
			};
		}

		@Override
		public String debugName() {
			return parent.debugName();
		}
	}
}
