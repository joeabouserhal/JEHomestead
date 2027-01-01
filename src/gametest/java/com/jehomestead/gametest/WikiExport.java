package com.jehomestead.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.gson.GsonBuilder;
import com.jehomestead.JEHomestead;
import com.jehomestead.block.Chests;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.CuttingBoardBlock;
import com.jehomestead.block.Furniture;
import com.jehomestead.block.ChurchCandleBlock;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PendantLampBlock;
import com.jehomestead.block.PlacedFoodBlock;
import com.jehomestead.block.PlateBlock;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;
import com.jehomestead.item.ModItems;
import com.jehomestead.item.Sliceable;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;
import com.jehomestead.recipe.BatchRecipe;
import com.jehomestead.recipe.BlendingRecipe;
import com.jehomestead.recipe.CuttingRecipe;
import com.jehomestead.worldgen.ModWorldGen;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadView;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CocoaBlock;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Not a test: writes what the web wiki is made from to build/wiki. tools/wiki.py starts it and makes the files in wiki/data from that.
 * Everything comes from the lists and recipes of the running game, so that the wiki can't differ from it.
 */
public class WikiExport implements FabricClientGameTest {
	private static final int ICON_SCALE = 4;
	/** Icons are 16 pixels wide, with a gap between them. */
	private static final int ICON_STEP = 18;
	/** On the finished sheets, in pixels. */
	private static final int SHEET_COLUMNS = 32;
	private static final int SHEET_GAP = 4;
	private static final int ATLAS_WIDTH = 1024;
	private static final int WHITE = 0xFFFFFFFF;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private final Map<String, ItemStack> items = new LinkedHashMap<>();
	private final Map<String, TextureAtlasSprite> sprites = new TreeMap<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		// The game runs in build/run/clientGameTest.
		Path folder = Path.of("../../wiki").toAbsolutePath().normalize();

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			Files.createDirectories(folder);
			Map<String, Object> out = new LinkedHashMap<>();
			out.put("recipes", world.getServer().computeOnServer(this::recipes));
			out.put("plants", world.getServer().computeOnServer(this::plants));
			out.put("foods", ModItems.ALL.stream().map(this::key).toList());
			out.put("furniture", furniture());
			out.put("windows", windows());
			out.put("chests", Chests.ALL.stream().map(chest -> Map.of("chest", key(chest.block()), "upgrade", key(chest.upgrade()), "slots", chest.tier().slots())).toList());
			out.put("tools", Stream.of(ModBlocks.FURNITURE_WORKBENCH_ITEM, ModBlocks.COOKING_STATION_ITEM, ModBlocks.BLENDER_ITEM,
					ModBlocks.CUTTING_BOARD_ITEM, ModItems.KNIFE, ModBlocks.GLASS_CUTTER_ITEM).map(this::key).toList());
			out.put("slices", Sliceable.ALL.stream().map(good -> Map.of("whole", key(good.whole()), "slice", key(good.slice()), "slices", good.slices())).toList());
			Stream.of(Items.CRAFTING_TABLE, Items.FURNACE, Items.SMOKER, Items.CAMPFIRE).forEach(this::key);
			context.waitTicks(20);
			out.put("models", context.computeOnClient(this::models));
			out.put("items", context.computeOnClient(minecraft -> facts()));
			out.put("sprites", context.computeOnClient(minecraft -> writeSprites(folder.resolve("models.png"))));
			out.put("icons", icons(context, folder));
			Files.writeString(folder.resolve("raw.json"), new GsonBuilder().disableHtmlEscaping().create().toJson(out));
		} catch (IOException exception) {
			throw new RuntimeException(exception);
		}
	}

	// --- Items ---

	private String key(ItemLike item) {
		return key(new ItemStack(item));
	}

	/** The item's id without the mod's own name, and with the top of a counter or the trim of a lamp or window. Remembers the item. */
	private String key(ItemStack stack) {
		Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		Countertop top = Countertop.of(stack);
		Trim trim = trim(stack);
		String key = (id.getNamespace().equals(JEHomestead.id("").getNamespace()) ? id.getPath() : id.toString())
				+ (top == Countertop.WOOD ? "" : "/" + top.getSerializedName()) + (trim == Trim.BLACK ? "" : "/" + trim.id());
		items.putIfAbsent(key, stack.copyWithCount(1));
		return key;
	}

	private static Trim trim(ItemStack stack) {
		return Trim.of(stack, stack.is(ModBlocks.PENDANT_LAMP_ITEM) ? PendantLampBlock.TRIM : Trim.PROPERTY);
	}

	private Map<String, Object> facts() {
		Map<String, Object> out = new LinkedHashMap<>();
		// Empty bowls and bottles that come back are added on the way.
		List.copyOf(items.values()).forEach(this::remainder);

		items.forEach((key, stack) -> {
			Map<String, Object> facts = new LinkedHashMap<>();
			facts.put("name", stack.getHoverName().getString());
			FoodProperties food = stack.get(DataComponents.FOOD);
			Consumable consumable = stack.get(DataComponents.CONSUMABLE);

			if (food != null) {
				facts.put("hunger", food.nutrition());
				facts.put("saturation", food.saturation());
			}

			if (consumable != null) {
				facts.put("drink", consumable.animation() == ItemUseAnimation.DRINK);
				facts.put("effects", consumable.onConsumeEffects().stream().filter(ApplyStatusEffectsConsumeEffect.class::isInstance)
						.map(ApplyStatusEffectsConsumeEffect.class::cast)
						.flatMap(given -> given.effects().stream().map(effect -> Map.of("name", effect.getEffect().value().getDisplayName().getString(),
								"seconds", effect.getDuration() / 20, "chance", given.probability()))).toList());
			}

			String remainder = remainder(stack);

			if (remainder != null) {
				facts.put("remainder", remainder);
			}

			out.put(key, facts);
		});
		return out;
	}

	private String remainder(ItemStack stack) {
		UseRemainder remainder = stack.get(DataComponents.USE_REMAINDER);
		return remainder == null ? null : key(remainder.convertInto().item().value());
	}

	private List<Object> furniture() {
		List<Object> out = new ArrayList<>();
		Furniture.GROUPS.forEach((group, pieces) -> pieces.forEach(piece -> {
			List<Object> makes = new ArrayList<>();

			for (int wood = 0; wood < (piece.wooden() ? piece.makes().size() : 1); wood++) {
				for (int style = 0; style < piece.styles(); style++) {
					Furniture.Make make = piece.in(wood, style);
					makes.add(Map.of("item", key(make.result()), "count", make.count(), "top", make.top().getSerializedName(), "trim", make.trim().title().getString(),
							"costs", make.costs().stream().map(cost -> slot(cost.stacks())).toList()));
				}
			}

			out.add(Map.of("name", piece.name(), "title", Component.translatable(piece.translationKey()).getString(), "group", group,
					"groupTitle", Component.translatable("jehomestead.furniture_workbench." + group).getString(),
					"wooden", piece.wooden(), "styles", piece.styles(), "makes", makes));
		}));
		return out;
	}

	private List<Object> windows() {
		List<Object> out = new ArrayList<>();

		for (Windows.Shape shape : Windows.Shape.values()) {
			for (WindowDesign design : WindowDesign.values()) {
				out.add(Map.of("shape", shape.getSerializedName(), "windows", Windows.of(shape, design).stream()
						.map(window -> Map.of("glass", window.glass(), "plain", key(window.plain()), "trims", Arrays.stream(Trim.values()).map(trim -> trimmed(window, trim)).toList())).toList()));
			}
		}

		return out;
	}

	private Map<String, String> trimmed(Windows.Window window, Trim trim) {
		Map<String, String> out = new LinkedHashMap<>();
		out.put("title", trim.title().getString());
		out.put("item", key(window.with(trim)));

		if (trim.nugget() != null) {
			out.put("nugget", key(trim.nugget()));
		}

		return out;
	}

	// --- Recipes ---

	private List<Object> recipes(MinecraftServer server) {
		ContextMap context = SlotDisplayContext.fromLevel(server.overworld());
		return server.getRecipeManager().getRecipes().stream()
				.filter(recipe -> recipe.id().identifier().getNamespace().equals(JEHomestead.id("").getNamespace()))
				.sorted(Comparator.comparing(recipe -> recipe.id().identifier().toString()))
				.<Object>map(recipe -> recipe(recipe, context)).toList();
	}

	private Map<String, Object> recipe(RecipeHolder<?> holder, ContextMap context) {
		Map<String, Object> out = new LinkedHashMap<>();
		Recipe<?> recipe = holder.value();
		out.put("id", holder.id().identifier().getPath());
		out.put("type", BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType()).getPath());
		List<Object> in = new ArrayList<>();
		ItemStack result;

		switch (recipe) {
			case BlendingRecipe blending -> {
				blending.ingredients().forEach(ingredient -> in.add(slot(stacks(ingredient))));
				in.add(slot(List.of(new ItemStack(Items.GLASS_BOTTLE))));
				out.put("fallback", blending.fallback());
				result = blending.result().create();
			}
			case BatchRecipe batch -> {
				for (BatchRecipe.Portion portion : batch.ingredients()) {
					Map<String, Object> slot = slot(portion.stacks());
					slot.put("or", portion.substitutes().stream().map(substitute -> slot(substitute.stacks(portion.count()))).toList());
					in.add(slot);
				}

				out.put("tab", batch.tab().getSerializedName());
				out.put("tabTitle", Component.translatable("jehomestead." + batch.kind().block + "." + batch.tab().getSerializedName()).getString());
				out.put("time", batch.time());
				result = batch.result().create();
			}
			case CuttingRecipe cutting -> {
				in.add(slot(stacks(cutting.input())));
				out.put("knives", BuiltInRegistries.ITEM.get(CuttingBoardBlock.KNIVES).map(knives -> knives.stream().map(knife -> key(knife.value())).toList()).orElseThrow());
				result = cutting.assemble(new SingleRecipeInput(ItemStack.EMPTY));
			}
			case AbstractCookingRecipe cooking -> {
				in.add(slot(stacks(cooking.input())));
				out.put("time", cooking.cookingTime());
				result = recipe.display().getFirst().result().resolveForFirstStack(context);
			}
			case CraftingRecipe crafting -> {
				RecipeDisplay display = crafting.display().getFirst();
				List<SlotDisplay> ingredients = switch (display) {
					case ShapedCraftingRecipeDisplay shaped -> shaped.ingredients();
					case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients();
					default -> throw new IllegalStateException(holder.id().toString());
				};
				ingredients.forEach(ingredient -> in.add(slot(ingredient.resolveForStacks(context))));
				out.put("width", display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.width() : 0);
				result = display.result().resolveForFirstStack(context);
			}
			default -> throw new IllegalStateException(holder.id().toString());
		}

		out.put("in", in);
		out.put("out", key(result));
		out.put("count", result.getCount());
		return out;
	}

	private static List<ItemStack> stacks(Ingredient ingredient) {
		return ingredient.items().map(ItemStack::new).toList();
	}

	/** Any of these items. Nothing for an empty place in a crafting grid. */
	private Map<String, Object> slot(List<ItemStack> stacks) {
		Map<String, Object> slot = new LinkedHashMap<>();
		slot.put("items", stacks.stream().map(this::key).toList());
		slot.put("count", stacks.isEmpty() ? 0 : stacks.getFirst().getCount());
		return slot;
	}

	// --- Plants ---

	private List<Object> plants(MinecraftServer server) {
		List<Object> out = new ArrayList<>();

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			List<Object> places = new ArrayList<>();

			for (Vegetable.Rarity rarity : Vegetable.Rarity.ALL) {
				// Most patches on a riverbank fail.
				int chunks = (rarity == Vegetable.Rarity.RIVERBANK ? Vegetable.Rarity.COMMON : rarity).chunksPerPatch();
				places.add(place(server, vegetable.biomes(rarity), "chunks", chunks));
			}

			out.add(Map.of("food", key(vegetable.food()), "from", key(vegetable.seeds()), "places", places,
					"about", (vegetable.growsInWater() ? "Grows at the water's edge. Plant seeds on dirt under one block of water." : "Wild plants drop seeds for farmland.")
							+ " Farmers and wandering traders may sell seeds."));
		}

		out.add(Map.of("food", key(ModPlants.VANILLA_BEANS), "from", key(ModPlants.VANILLA_BEANS),
				"places", List.of(place(server, ModWorldGen.GROWS_VANILLA, "jungle trees", ModWorldGen.ORCHID_TREES)),
				"about", "The orchid climbs up jungle trees. Plant the beans on the side of any log, and pick the ripe pods by hand. They grow back. Wandering traders may sell beans."));

		for (Fruit fruit : ModPlants.FRUITS) {
			out.add(Map.of("food", key(fruit.food()), "from", key(fruit.sapling()), "leaves", key(fruit.leaves()),
					"places", List.of(place(server, fruit.commonBiomes(), "trees", Fruit.COMMON_TREES), place(server, fruit.uncommonBiomes(), "trees", Fruit.UNCOMMON_TREES)),
					"about", "Found among " + fruit.treeLeaves().getName().getString() + ". Pick ripe fruit by hand. It grows back."));
		}

		return out;
	}

	private static Map<String, Object> place(MinecraftServer server, TagKey<Biome> tag, String unit, int of) {
		List<String> names = new ArrayList<>();
		server.registryAccess().lookupOrThrow(Registries.BIOME).getTagOrEmpty(tag).forEach((Holder<Biome> biome) ->
				names.add(Component.translatable(biome.unwrapKey().orElseThrow().identifier().toLanguageKey("biome")).getString()));
		return Map.of("chance", "1 in " + of + " " + unit, "biomes", names.stream().sorted().toList());
	}

	// --- 3D models ---

	/** Each model is a list of faces: the texture, the color, whether it glows, then x, y, z, u and v of its four corners. */
	private Map<String, List<Object[]>> models(Minecraft minecraft) {
		Map<String, List<Object[]>> out = new LinkedHashMap<>();
		List.copyOf(items.values()).forEach(this::remainder);
		List<Object[]> plate = model(minecraft, new ItemStack(ModBlocks.PLATE_ITEM), null);

		items.forEach((key, stack) -> {
			List<Object[]> quads = new ArrayList<>();
			boolean placed = PlacedFoodBlock.forItem(stack) != null;
			Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
			Identifier food = JEHomestead.id((placed ? "placed/" : "plated/") + id.getNamespace() + "/" + id.getPath());

			if ((placed || PlateBlock.canHold(stack)) && !(minecraft.getModelManager().getItemModel(food) instanceof MissingItemModel)) {
				if (!placed) {
					quads.addAll(plate);
				}

				quads.addAll(model(minecraft, stack, food));
			} else {
				quads.addAll(model(minecraft, stack, null));
			}

			out.put(key, quads);
		});

		// Seeds and saplings are shown as what grows from them, candles in a group, and windows as they look in a wall.
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			BlockState ripe = vegetable.crop().defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE);
			List<Object[]> quads = model(minecraft, ripe, 0);

			if (ripe.hasProperty(DoublePlantBlock.HALF)) {
				quads.addAll(model(minecraft, ripe.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 1));
			}

			out.put(key(vegetable.seeds()), quads);
		}

		out.put(key(ModPlants.VANILLA_BEANS), model(minecraft, ModPlants.VANILLA_ORCHID.defaultBlockState().setValue(CocoaBlock.FACING, Direction.SOUTH).setValue(CocoaBlock.AGE, CocoaBlock.MAX_AGE), 0));
		ModPlants.FRUITS.forEach(fruit -> out.put(key(fruit.sapling()), model(minecraft, fruit.sapling().defaultBlockState(), 0)));
		out.put(key(ModBlocks.CHURCH_CANDLE_ITEM), model(minecraft, ModBlocks.CHURCH_CANDLE.defaultBlockState().setValue(ChurchCandleBlock.CANDLES, ChurchCandleBlock.PLACES.size()), 0));

		for (Windows.Window window : Windows.ALL) {
			for (Trim trim : Trim.values()) {
				out.put(key(window.with(trim)), glass(minecraft, window, trim));
			}
		}

		return out;
	}

	private List<Object[]> model(Minecraft minecraft, ItemStack stack, Identifier model) {
		ItemStack shown = stack.copy();

		if (model != null) {
			shown.set(DataComponents.ITEM_MODEL, model);
		}

		ItemStackRenderState state = new ItemStackRenderState();
		minecraft.getItemModelResolver().updateForTopItem(state, shown, ItemDisplayContext.NONE, minecraft.level, null, 0);
		List<Object[]> out = new ArrayList<>();
		Object[] layers = (Object[]) get(state, "layers");

		for (int i = 0; i < (int) get(state, "activeLayerCount"); i++) {
			Matrix4f transform = (Matrix4f) get(layers[i], "localTransform");
			@SuppressWarnings("unchecked")
			SpecialModelRenderer<Object> special = (SpecialModelRenderer<Object>) get(layers[i], "specialRenderer");

			if (special != null) {
				PoseStack pose = new PoseStack();
				pose.mulPose(transform);
				special.submit(get(layers[i], "argumentForSpecialRendering"), pose, recorder(out), 0, 0, false, 0);
				continue;
			}

			List<?> tints = (List<?>) get(layers[i], "tintLayers");

			for (BakedQuad quad : ((ItemQuads) get(layers[i], "quads")).all()) {
				int tint = quad.materialInfo().tintIndex();
				out.add(quad(quad, transform, tints != null && tint >= 0 && tint < tints.size() ? (int) tints.get(tint) : WHITE));
			}
		}

		return out;
	}

	private List<Object[]> model(Minecraft minecraft, BlockState state, int y) {
		List<BlockStateModelPart> parts = new ArrayList<>();
		minecraft.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0), parts);
		Matrix4f transform = new Matrix4f().translation(0, y, 0);
		List<Object[]> out = new ArrayList<>();

		for (BlockStateModelPart part : parts) {
			part.getQuads(null).forEach(quad -> out.add(quad(quad, transform, WHITE)));

			for (Direction side : Direction.values()) {
				part.getQuads(side).forEach(quad -> out.add(quad(quad, transform, WHITE)));
			}
		}

		return out;
	}

	/** Two by two windows that join, or eight glass blocks. */
	private List<Object[]> glass(Minecraft minecraft, Windows.Window window, Trim trim) {
		boolean pane = window.shape() == Windows.Shape.PANE;
		BlockState trimmed = window.block().defaultBlockState().setValue(Trim.PROPERTY, trim);
		BlockState state = pane ? trimmed.setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true) : trimmed;
		BlockBox inside = BlockBox.of(BlockPos.ZERO, new BlockPos(1, 1, pane ? 0 : 1));
		BlockStateModel model = minecraft.getModelManager().getBlockStateModelSet().get(state);
		BlockAndTintGetter level = (BlockAndTintGetter) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {BlockAndTintGetter.class}, (proxy, method, arguments) -> {
			if (method.getName().equals("getBlockState")) {
				return inside.contains((BlockPos) arguments[0]) ? state : AIR;
			}

			return method.invoke(BlockAndTintGetter.EMPTY, arguments);
		});
		List<Object[]> out = new ArrayList<>();

		for (BlockPos pos : inside) {
			Vector3f offset = new Vector3f(pos.getX(), pos.getY(), pos.getZ());
			MutableMesh mesh = Renderer.get().mutableMesh();
			model.emitQuads(mesh.emitter(), level, pos.immutable(), state, RandomSource.create(0), side -> false);
			mesh.immutableCopy().forEach(quad -> out.add(quad(model, quad, offset)));
		}

		return out;
	}

	private Object[] quad(BakedQuad quad, Matrix4f transform, int color) {
		TextureAtlasSprite sprite = quad.materialInfo().sprite();
		return quad(sprite, color, quad.materialInfo().lightEmission() > 0, corner -> {
			Vector3fc position = transform.transformPosition(quad.position(corner), new Vector3f());
			long uv = quad.packedUV(corner);
			return new float[] {position.x(), position.y(), position.z(), UVPair.unpackU(uv), UVPair.unpackV(uv)};
		});
	}

	private Object[] quad(BlockStateModel window, QuadView quad, Vector3f offset) {
		// Such a face only knows its place in the atlas, so this looks which of the window's textures is there.
		float u = (quad.u(0) + quad.u(2)) / 2;
		float v = (quad.v(0) + quad.v(2)) / 2;
		TextureAtlasSprite sprite = Stream.of("glass", "top", "frame").map(field -> ((Material.Baked) get(window, field)).sprite())
				.min(Comparator.comparing(entry -> Math.abs(u - (entry.getU0() + entry.getU1()) / 2) + Math.abs(v - (entry.getV0() + entry.getV1()) / 2))).orElseThrow();
		return quad(sprite, quad.color(0), quad.emissive(), corner ->
				new float[] {quad.x(corner) + offset.x, quad.y(corner) + offset.y, quad.z(corner) + offset.z, quad.u(corner), quad.v(corner)});
	}

	/** @param corners x, y and z in blocks, then the place in the atlas */
	private Object[] quad(TextureAtlasSprite sprite, int color, boolean glows, Function<Integer, float[]> corners) {
		String name = sprite.contents().name().toString();
		sprites.put(name, sprite);
		Object[] out = new Object[23];
		out[0] = name;
		out[1] = color & 0xFFFFFF;
		out[2] = glows ? 1 : 0;

		for (int i = 0; i < 4; i++) {
			float[] corner = corners.apply(i);
			out[3 + i * 5] = corner[0];
			out[4 + i * 5] = corner[1];
			out[5 + i * 5] = corner[2];
			out[6 + i * 5] = (corner[3] - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
			out[7 + i * 5] = (corner[4] - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
		}

		return out;
	}

	/** Writes down the faces of models that code draws, such as chests. */
	private SubmitNodeCollector recorder(List<Object[]> out) {
		return (SubmitNodeCollector) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {SubmitNodeCollector.class}, (proxy, method, arguments) -> {
			if (method.isDefault() && !method.getName().equals("submitModel")) {
				return InvocationHandler.invokeDefault(proxy, method, arguments);
			}

			TextureAtlasSprite sprite = null;

			for (int i = 0; i < arguments.length; i++) {
				if (arguments[i] instanceof SpriteId id) {
					sprite = ((SpriteGetter) arguments[i + 1]).get(id);
				}
			}

			if (sprite == null) {
				throw new IllegalStateException("Can't record " + method);
			}

			@SuppressWarnings("unchecked")
			Model<Object> model = (Model<Object>) arguments[0];
			model.setupAnim(arguments[1]);
			List<float[]> corners = new ArrayList<>();
			TextureAtlasSprite texture = sprite;
			model.renderToBuffer((PoseStack) arguments[2], vertices(corners, texture), 0, 0, WHITE);

			for (int i = 0; i < corners.size(); i += 4) {
				int first = i;
				out.add(quad(texture, WHITE, false, corner -> corners.get(first + corner)));
			}

			return null;
		});
	}

	private static VertexConsumer vertices(List<float[]> out, TextureAtlasSprite sprite) {
		return (VertexConsumer) Proxy.newProxyInstance(WikiExport.class.getClassLoader(), new Class<?>[] {VertexConsumer.class}, (Object proxy, Method method, Object[] arguments) -> {
			if (method.getName().equals("addVertex") && arguments.length > 3 && method.isDefault() && method.getReturnType() == void.class) {
				out.add(new float[] {(float) arguments[0], (float) arguments[1], (float) arguments[2], sprite.getU((float) arguments[4]), sprite.getV((float) arguments[5])});
				return null;
			}

			if (method.isDefault()) {
				return InvocationHandler.invokeDefault(proxy, method, arguments);
			}

			if (method.getName().equals("addVertex")) {
				out.add(new float[] {(float) arguments[0], (float) arguments[1], (float) arguments[2], 0, 0});
			} else if (method.getName().equals("setUv")) {
				out.getLast()[3] = sprite.getU((float) arguments[0]);
				out.getLast()[4] = sprite.getV((float) arguments[1]);
			}

			return proxy;
		});
	}

	private static Object get(Object object, String field) {
		try {
			Field found = object.getClass().getDeclaredField(field);
			found.setAccessible(true);
			return found.get(object);
		} catch (ReflectiveOperationException exception) {
			throw new RuntimeException(exception);
		}
	}

	// --- Pictures ---

	/** Puts all textures of the models into one picture. Each has its outermost pixels twice, so that no neighbor shines through. */
	private Map<String, Object> writeSprites(Path file) throws IOException {
		Map<String, Object> out = new LinkedHashMap<>();
		List<Map.Entry<String, TextureAtlasSprite>> sorted = sprites.entrySet().stream()
				.sorted(Comparator.comparing(entry -> -entry.getValue().contents().height())).toList();
		int x = 0;
		int y = 0;
		int row = 0;

		for (Map.Entry<String, TextureAtlasSprite> entry : sorted) {
			SpriteContents contents = entry.getValue().contents();

			if (x + contents.width() + 2 > ATLAS_WIDTH) {
				x = 0;
				y += row;
				row = 0;
			}

			out.put(entry.getKey(), Map.of("x", x + 1, "y", y + 1, "width", contents.width(), "height", contents.height(), "translucent", contents.transparency().hasTranslucent()));
			x += contents.width() + 2;
			row = Math.max(row, contents.height() + 2);
		}

		try (NativeImage atlas = new NativeImage(ATLAS_WIDTH, y + row, true)) {
			for (Map.Entry<String, TextureAtlasSprite> entry : sorted) {
				SpriteContents contents = entry.getValue().contents();
				NativeImage image = (NativeImage) get(contents, "originalImage");
				Map<?, ?> place = (Map<?, ?>) out.get(entry.getKey());

				for (int u = -1; u <= contents.width(); u++) {
					for (int v = -1; v <= contents.height(); v++) {
						atlas.setPixel((int) place.get("x") + u, (int) place.get("y") + v,
								image.getPixel(Math.clamp(u, 0, contents.width() - 1), Math.clamp(v, 0, contents.height() - 1)));
					}
				}
			}

			atlas.writeToFile(file);
		}

		return out;
	}

	/** What the pickers lead to is on sheets of its own, which the site's list doesn't need. */
	private static String sheet(ItemStack stack) {
		for (Windows.Window window : Windows.ALL) {
			if (stack.is(window.block().asItem())) {
				return window.color() == null && trim(stack) == Trim.BLACK ? "icons" : "windows";
			}
		}

		return Countertop.of(stack) != Countertop.WOOD || trim(stack) != Trim.BLACK || Furniture.PIECES.stream().map(Furniture.Piece::makes)
				.anyMatch(makes -> !stack.is(makes.getFirst().item().asItem()) && makes.stream().anyMatch(make -> stack.is(make.item().asItem()))) ? "variants" : "icons";
	}

	private Map<String, Object> icons(ClientGameTestContext context, Path folder) throws IOException {
		Map<String, Object> out = new LinkedHashMap<>();
		Map<String, List<Map.Entry<String, ItemStack>>> sheets = items.entrySet().stream().collect(Collectors.groupingBy(entry -> sheet(entry.getValue())));
		// Larger than players can choose in a window of this size.
		context.runOnClient(minecraft -> minecraft.getWindow().setGuiScale(ICON_SCALE));

		for (String name : List.of("icons", "variants", "windows")) {
			writeIcons(context, folder, name + ".png", sheets.get(name).stream().map(Map.Entry::getValue).toList());
			out.put(name, sheets.get(name).stream().map(Map.Entry::getKey).toList());
		}

		context.setScreen(() -> null);
		return out;
	}

	/** Takes pictures of the items twice, on black and on white, which shows how see-through each pixel is. */
	private static void writeIcons(ClientGameTestContext context, Path folder, String file, List<ItemStack> shown) throws IOException {
		int size = 16 * ICON_SCALE;
		int step = size + 2 * SHEET_GAP;
		int columns = context.computeOnClient(minecraft -> minecraft.getWindow().getGuiScaledWidth()) / ICON_STEP;
		int perPage = columns * (context.computeOnClient(minecraft -> minecraft.getWindow().getGuiScaledHeight()) / ICON_STEP);

		try (NativeImage sheet = new NativeImage(SHEET_COLUMNS * step, Math.ceilDiv(shown.size(), SHEET_COLUMNS) * step, true)) {
			for (int start = 0; start < shown.size(); start += perPage) {
				List<ItemStack> part = shown.subList(start, Math.min(start + perPage, shown.size()));

				try (NativeImage black = picture(context, folder, part, columns, 0xFF000000); NativeImage white = picture(context, folder, part, columns, WHITE)) {
					for (int i = 0; i < part.size(); i++) {
						int toX = (start + i) % SHEET_COLUMNS * step + SHEET_GAP;
						int toY = (start + i) / SHEET_COLUMNS * step + SHEET_GAP;

						for (int x = 0; x < size; x++) {
							for (int y = 0; y < size; y++) {
								int fromX = i % columns * ICON_STEP * ICON_SCALE + x;
								int fromY = i / columns * ICON_STEP * ICON_SCALE + y;
								sheet.setPixel(toX + x, toY + y, clear(black.getPixel(fromX, fromY), white.getPixel(fromX, fromY)));
							}
						}
					}
				}
			}

			sheet.writeToFile(folder.resolve(file));
		}
	}

	private static NativeImage picture(ClientGameTestContext context, Path folder, List<ItemStack> shown, int columns, int background) throws IOException {
		context.setScreen(() -> new IconScreen(shown, columns, background));
		context.waitTick();
		Path file = context.takeScreenshot(TestScreenshotOptions.of("items").disableCounterPrefix().withDestinationDir(folder));

		try (InputStream stream = Files.newInputStream(file)) {
			return NativeImage.read(stream);
		} finally {
			Files.delete(file);
		}
	}

	/** The color that looks like this on black and like that on white. */
	private static int clear(int black, int white) {
		int alpha = 255 - Math.clamp(ARGB.green(white) - ARGB.green(black), 0, 255);
		return alpha == 0 ? 0 : ARGB.color(alpha, Math.min(255, ARGB.red(black) * 255 / alpha), Math.min(255, ARGB.green(black) * 255 / alpha), Math.min(255, ARGB.blue(black) * 255 / alpha));
	}

	private static class IconScreen extends Screen {
		private final List<ItemStack> shown;
		private final int columns;
		private final int background;

		IconScreen(List<ItemStack> shown, int columns, int background) {
			super(Component.empty());
			this.shown = shown;
			this.columns = columns;
			this.background = background;
		}

		@Override
		public void extractBackground(GuiGraphicsExtractor graphics) {
			graphics.fill(0, 0, width, height, background);
		}

		@Override
		public void extractRenderState(GuiGraphicsExtractor graphics) {
			for (int i = 0; i < shown.size(); i++) {
				graphics.fakeItem(shown.get(i), i % columns * ICON_STEP, i / columns * ICON_STEP);
			}
		}
	}
}
