package com.jehomestead.client.datagen;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BarStoolBlock;
import com.jehomestead.block.BlenderBlock;
import com.jehomestead.block.CabinetBlock;
import com.jehomestead.block.ChairBlock;
import com.jehomestead.block.Chests;
import com.jehomestead.block.ChurchCandleBlock;
import com.jehomestead.block.CounterBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.Countertop;
import com.jehomestead.block.CurtainBlock;
import com.jehomestead.block.Curtains;
import com.jehomestead.block.Cushion;
import com.jehomestead.block.Dining;
import com.jehomestead.block.DisplayCaseBlock;
import com.jehomestead.block.IconBlock;
import com.jehomestead.block.Icons;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PendantLampBlock;
import com.jehomestead.block.RangeHoodBlock;
import com.jehomestead.block.SinkBlock;
import com.jehomestead.block.TableBlock;
import com.jehomestead.block.Tableware;
import com.jehomestead.block.TallCabinetBlock;
import com.jehomestead.block.TrayBlock;
import com.jehomestead.block.Trim;
import com.jehomestead.block.Windows;
import com.jehomestead.client.JEHomesteadClient;
import com.jehomestead.client.render.ChestTrimRenderer;
import com.jehomestead.client.render.CountertopModel;
import com.jehomestead.client.render.SmallIconsModel;
import com.jehomestead.client.render.TableclothModel;
import com.jehomestead.client.render.WindowItemModel;
import com.jehomestead.client.render.WindowModel;
import com.jehomestead.item.ModItems;
import com.jehomestead.picture.PictureFrames;
import com.jehomestead.plant.Fruit;
import com.jehomestead.plant.FruitLeavesBlock;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.RiceBlock;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.BlockModelDefinitionGenerator;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher;
import net.minecraft.client.renderer.block.dispatch.multipart.Selector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.special.ChestSpecialRenderer;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.StairsShape;

public class ModModelProvider extends FabricModelProvider {
	private static final Identifier SINK_BASIN = JEHomestead.id("block/sink_basin");
	private static final Identifier SINK_TAP = JEHomestead.id("block/sink_tap");
	private static final Identifier CURTAIN_ROD = JEHomestead.id("block/curtain_rod");
	private static final int[] STAGES = {0, 0, 1, 1, 2, 2, 2, 3};
	/** The colors that vanilla gives its leaves in the inventory. */
	private static final int FOLIAGE_COLOR = -12012264;
	private static final int BIRCH_COLOR = -8345771;
	private static final Vegetable CORN = ModPlants.VEGETABLES.stream().filter(vegetable -> vegetable.food() == ModItems.CORN).findFirst().orElseThrow();

	private static final TextureSlot BOTTOM = TextureSlot.create("lower");
	private static final TextureSlot TOP = TextureSlot.create("upper");
	private static final TextureSlot OVERLAY = TextureSlot.create("overlay");
	private static final TextureSlot BLENDER_BASE = TextureSlot.create("base");
	private static final ModelTemplate TALL_CROP = template("tall_crop", BOTTOM, TOP);
	private static final ModelTemplate TALL_CROSS = template("tall_cross", BOTTOM, TOP);
	private static final ModelTemplate FRUIT_LEAVES = template("fruit_leaves", TextureSlot.ALL, OVERLAY);
	private static final ModelTemplate FRUIT_SAPLING = template("fruit_sapling", TextureSlot.CROSS, OVERLAY);
	private static final ModelTemplate POTTED_FRUIT_SAPLING = template("potted_fruit_sapling", TextureSlot.PLANT, OVERLAY);

	private static final TextureSlot PLANKS = TextureSlot.create("planks");
	private static final TextureSlot COUNTERTOP = TextureSlot.create("top");
	private static final TextureSlot WOOL = TextureSlot.create("wool");
	private static final TextureSlot SHADE = TextureSlot.create("shade");
	private static final TextureSlot PLATE = TextureSlot.create("plate");
	private static final TextureSlot TRAY = TextureSlot.create("tray");
	private static final TextureSlot FIRE = TextureSlot.create("fire");
	private static final TextureSlot FRAME = TextureSlot.create("frame");

	private static ModelTemplate template(String name, TextureSlot... slots) {
		return new ModelTemplate(Optional.of(JEHomestead.id("block/template_" + name)), Optional.empty(), slots);
	}

	public ModModelProvider(FabricPackOutput output) {
		super(output);
	}

	@Override
	public void generateBlockStateModels(BlockModelGenerators generators) {
		// The models themselves are made in Blockbench: tools/tableware, tools/glass_cutter.bbmodel
		generators.createNonTemplateHorizontalBlock(ModBlocks.CUTTING_BOARD);
		generators.createNonTemplateHorizontalBlock(ModBlocks.GLASS_CUTTER);
		generators.createNonTemplateHorizontalBlock(ModBlocks.FURNITURE_WORKBENCH);
		generators.createNonTemplateHorizontalBlock(ModBlocks.COOKING_STATION);
		generators.createNonTemplateHorizontalBlock(ModBlocks.BREAD_BASKET);
		generators.createNonTemplateHorizontalBlock(ModBlocks.UTENSIL_RAIL);
		// The light on it always comes from the same side, as on plates.
		generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(ModBlocks.CAKE_STAND,
				BlockModelGenerators.plainVariant(ModelLocationUtils.getModelLocation(ModBlocks.CAKE_STAND))));
		blender(generators);
		// The food is drawn by FoodRenderer. These only give the breaking particles.
		generators.createParticleOnlyBlock(ModBlocks.PLACED_BOWL, Blocks.OAK_PLANKS);
		generators.createParticleOnlyBlock(ModBlocks.PLACED_JAR, Blocks.GLASS);
		generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(ModBlocks.PLACED_GOOD, BlockModelGenerators.plainVariant(ModelTemplates.PARTICLE_ONLY.create(ModBlocks.PLACED_GOOD,
				TextureMapping.particle(new Material(JEHomestead.id("block/plated/jehomestead/pie_crust"))), generators.modelOutput))));

		Map<Countertop, Identifier> stoneTops = stoneTops(generators, "countertop");
		Map<Countertop, Identifier> stoneSinkTops = stoneTops(generators, "sink_top");
		Counters.ALL.forEach(counter -> {
			counter(generators, counter, stoneTops, stoneSinkTops);
			wallCabinet(generators, counter);
			displayCase(generators, counter);
			pantry(generators, counter);
			drinksRack(generators, counter);
		});
		dining(generators);
		Curtains.ALL.forEach(curtain -> curtain(generators, curtain));
		Icons.ALL.forEach(icon -> icon(generators, icon));
		generators.blockStateOutput.accept(own(Icons.SMALL, new SmallIconsModel.Unbaked()));
		pendantLamp(generators);
		churchCandles(generators);
		tableware(generators);
		stove(generators, ModBlocks.STOVE);
		bakersOven(generators);
		rangeHood(generators);
		fridge(generators);
		freezer(generators);
		Chests.ALL.forEach(chest -> chest(generators, chest));
		Windows.ALL.forEach(window -> window(generators, window));
		ModPlants.VEGETABLES.forEach(vegetable -> vegetable(generators, vegetable));
		generators.registerSimpleFlatItemModel(ModPlants.VANILLA_BEANS);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModPlants.VANILLA_ORCHID)
				.with(PropertyDispatch.initial(CocoaBlock.AGE).generate(age -> BlockModelGenerators.plainVariant(ModelLocationUtils.getModelLocation(ModPlants.VANILLA_ORCHID, "_stage" + age))))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING_ALT));
		ModPlants.FRUITS.forEach(fruit -> {
			fruitLeaves(generators, fruit);
			fruitSapling(generators, fruit);
		});
	}

	/** The model itself is made in Blockbench: tools/blender.bbmodel. While it runs, its button lights up. */
	private static void blender(BlockModelGenerators generators) {
		Identifier off = ModelLocationUtils.getModelLocation(ModBlocks.BLENDER);
		Identifier on = new ModelTemplate(Optional.of(off), Optional.empty(), BLENDER_BASE).createWithSuffix(ModBlocks.BLENDER, "_on",
				new TextureMapping().put(BLENDER_BASE, TextureMapping.getBlockTexture(ModBlocks.BLENDER, "_base_on")), generators.modelOutput);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.BLENDER)
				.with(BlockModelGenerators.createBooleanModelDispatch(BlenderBlock.LIT, BlockModelGenerators.plainVariant(on), BlockModelGenerators.plainVariant(off)))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
	}

	/** The models open in Blockbench. While they burn, their burners and the oven glow. The pans of the stove are drawn by StoveRenderer. */
	private static void stove(BlockModelGenerators generators, Block stove) {
		Identifier off = ModelLocationUtils.getModelLocation(stove);
		Identifier on = new ModelTemplate(Optional.of(off), Optional.empty(), TextureSlot.FRONT, TextureSlot.TOP).createWithSuffix(stove, "_on",
				new TextureMapping().put(TextureSlot.FRONT, TextureMapping.getBlockTexture(stove, "_front_on"))
						.put(TextureSlot.TOP, TextureMapping.getBlockTexture(stove, "_top_on")), generators.modelOutput);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(stove)
				.with(BlockModelGenerators.createBooleanModelDispatch(AbstractFurnaceBlock.LIT, BlockModelGenerators.plainVariant(on), BlockModelGenerators.plainVariant(off)))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
	}

	/** The model opens in Blockbench. While the oven burns, its inside glows. What it bakes is drawn by BakersOvenRenderer. */
	private static void bakersOven(BlockModelGenerators generators) {
		Identifier off = ModelLocationUtils.getModelLocation(ModBlocks.BAKERS_OVEN);
		Identifier on = new ModelTemplate(Optional.of(off), Optional.empty(), TextureSlot.INSIDE, FIRE).createWithSuffix(ModBlocks.BAKERS_OVEN, "_on",
				new TextureMapping().put(TextureSlot.INSIDE, TextureMapping.getBlockTexture(ModBlocks.BAKERS_OVEN, "_inside_on"))
						.put(FIRE, TextureMapping.getBlockTexture(ModBlocks.BAKERS_OVEN, "_fire")), generators.modelOutput);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.BAKERS_OVEN)
				.with(BlockModelGenerators.createBooleanModelDispatch(AbstractFurnaceBlock.LIT, BlockModelGenerators.plainVariant(on), BlockModelGenerators.plainVariant(off)))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
	}

	/** The light below it glows. */
	private static void rangeHood(BlockModelGenerators generators) {
		Identifier off = ModelLocationUtils.getModelLocation(ModBlocks.RANGE_HOOD);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.RANGE_HOOD)
				.with(BlockModelGenerators.createBooleanModelDispatch(RangeHoodBlock.LIT, BlockModelGenerators.plainVariant(off.withSuffix("_on")), BlockModelGenerators.plainVariant(off)))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
	}

	private static void pantry(BlockModelGenerators generators, Counters.Counter counter) {
		Function<String, Identifier> models = models(generators, counter);
		tallCabinet(generators, counter.pantry(), suffix -> models.apply("pantry" + suffix));
		generators.itemModelOutput.accept(counter.pantry().asItem(), tinted(models.apply("pantry")));
	}

	/** The drinks are drawn by DisplayRenderer. */
	private static void drinksRack(BlockModelGenerators generators, Counters.Counter counter) {
		Identifier model = models(generators, counter).apply("drinks_rack");
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(counter.drinksRack(), BlockModelGenerators.plainVariant(model))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		generators.itemModelOutput.accept(counter.drinksRack().asItem(), tinted(model));
	}

	/** The models themselves are made in Blockbench: tools/fridge. */
	private static void fridge(BlockModelGenerators generators) {
		tallCabinet(generators, ModBlocks.FRIDGE, suffix -> ModelLocationUtils.getModelLocation(ModBlocks.FRIDGE, suffix));
		generators.itemModelOutput.accept(ModBlocks.FRIDGE_ITEM, ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(ModBlocks.FRIDGE)));
	}

	private static void tallCabinet(BlockModelGenerators generators, Block cabinet, Function<String, Identifier> models) {
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(cabinet)
				.with(PropertyDispatch.initial(TallCabinetBlock.HALF, CabinetBlock.OPEN).generate((half, open) -> BlockModelGenerators.plainVariant(
						models.apply((half == DoubleBlockHalf.LOWER ? "_bottom" : "_top") + (open ? "_open" : "")))))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
	}

	/** Made in Blockbench too: tools/chest_freezer. The lid is drawn by FreezerRenderer, except on the item. */
	private static void freezer(BlockModelGenerators generators) {
		Identifier body = ModelLocationUtils.getModelLocation(ModBlocks.FREEZER);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.FREEZER)
				.with(PropertyDispatch.initial(ChestBlock.TYPE).generate(type -> BlockModelGenerators.plainVariant(
						type == ChestType.SINGLE ? body : body.withSuffix("_" + type.getSerializedName()))))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		generators.itemModelOutput.accept(ModBlocks.FREEZER_ITEM,
				ItemModelUtils.composite(ItemModelUtils.plainModel(body), ItemModelUtils.plainModel(body.withSuffix("_lid"))));
	}

	/** TierChestRenderer draws the block. The item is vanilla's chest with the metal on it. */
	private static void chest(BlockModelGenerators generators, Chests.Chest chest) {
		generators.createParticleOnlyBlock(chest.block(), Blocks.OAK_PLANKS);
		Identifier base = ModelLocationUtils.getModelLocation(Items.CHEST);
		ItemModel.Unbaked wood = ItemModelUtils.isXmas(ItemModelUtils.specialModel(base, new ChestSpecialRenderer.Unbaked(ChestSpecialRenderer.CHRISTMAS.single())),
				ItemModelUtils.specialModel(base, new ChestSpecialRenderer.Unbaked(ChestSpecialRenderer.REGULAR.single())));
		generators.itemModelOutput.accept(chest.block().asItem(), ItemModelUtils.composite(wood, ItemModelUtils.specialModel(base, new ChestTrimRenderer.Unbaked(chest.tier()))));
	}

	/** WindowModel and GlassBlockModel draw the block, and WindowItemModel the item. */
	private static void window(BlockModelGenerators generators, Windows.Window window) {
		generators.blockStateOutput.accept(own(window.block(), new WindowModel.Unbaked(window.shape(), window.design(), window.glass())));
		generators.itemModelOutput.accept(window.block().asItem(), new WindowItemModel.Unbaked(window.shape(), window.design(), window.glass()));
	}

	private static Map<Countertop, Identifier> stoneTops(BlockModelGenerators generators, String name) {
		return Countertop.stones().collect(Collectors.toMap(Function.identity(), top -> template("stone_" + name, COUNTERTOP)
				.create(JEHomestead.id("block/" + top.getSerializedName() + "_" + name), new TextureMapping().put(COUNTERTOP,
						new Material(stoneTexture(top))), generators.modelOutput)));
	}

	private static Identifier stoneTexture(Countertop top) {
		return Identifier.withDefaultNamespace("block/" + Countertop.texture(top.block(Counters.ALL.getFirst())));
	}

	/** The shapes are made in Blockbench: tools/counters. All of them use vanilla's own textures of the wood. */
	private static void counter(BlockModelGenerators generators, Counters.Counter counter, Map<Countertop, Identifier> stoneTops,
			Map<Countertop, Identifier> stoneSinkTops) {
		Function<String, Identifier> models = models(generators, counter);
		Identifier top = models.apply("countertop");
		Identifier topCorner = models.apply("countertop_corner");
		Identifier plain = models.apply("counter");
		Identifier corner = models.apply("counter_corner");
		BiConsumer<MultiPartGenerator, Direction> body = (parts, facing) -> {
			parts.with(straight(facing), turned(plain, facing));

			for (StairsShape shape : List.of(StairsShape.OUTER_LEFT, StairsShape.OUTER_RIGHT)) {
				parts.with(at(facing, shape), turned(corner, CounterBlock.cornerDirection(facing, shape)));
			}
		};
		counter(generators, counter.plain(), top, topCorner, stoneTops, body, plain);
		counter(generators, counter.sink(), models.apply("sink_top"), models.apply("sink_top_corner"), stoneSinkTops, body.andThen((parts, facing) -> {
			// The light on the basin always comes from the same side, as on plates.
			if (facing == Direction.NORTH) {
				parts.with(BlockModelGenerators.plainVariant(SINK_BASIN));
			}

			parts.with(BlockModelGenerators.condition(CounterBlock.FACING, facing), turned(SINK_TAP, facing));
		}), plain, SINK_BASIN, SINK_TAP);

		Identifier cabinet = models.apply("counter_cabinet");
		Identifier left = models.apply("counter_cabinet_left");
		Identifier right = models.apply("counter_cabinet_right");

		for (Block block : List.of(counter.drawers(), counter.doors())) {
			String front = block == counter.drawers() ? "counter_drawers" : "counter_doors";
			Identifier closed = models.apply(front);
			Identifier open = models.apply(front + "_open");
			counter(generators, block, top, topCorner, stoneTops, (parts, facing) -> parts
					.with(straight(facing), turned(cabinet, facing))
					.with(at(facing, StairsShape.OUTER_LEFT), turned(left, facing))
					.with(at(facing, StairsShape.OUTER_RIGHT), turned(right, facing))
					.with(BlockModelGenerators.condition(CounterBlock.FACING, facing).term(CabinetBlock.OPEN, false), turned(closed, facing))
					.with(BlockModelGenerators.condition(CounterBlock.FACING, facing).term(CabinetBlock.OPEN, true), turned(open, facing)), cabinet, closed);
		}
	}

	/** The models of one wood. */
	private static Function<String, Identifier> models(BlockModelGenerators generators, Counters.Counter counter) {
		TextureMapping textures = new TextureMapping()
				.put(PLANKS, TextureMapping.getBlockTexture(counter.planks()))
				.put(COUNTERTOP, TextureMapping.getBlockTexture(counter.strippedLog()));
		return name -> template(name, PLANKS, COUNTERTOP).create(JEHomestead.id("block/" + counter.wood().name() + "_" + name), textures, generators.modelOutput);
	}

	/** Made in Blockbench too: tools/kitchen. */
	private static void wallCabinet(BlockModelGenerators generators, Counters.Counter counter) {
		Function<String, Identifier> models = models(generators, counter);
		MultiPartGenerator parts = MultiPartGenerator.multiPart(counter.wallCabinet());
		Identifier closed = models.apply("wall_cabinet");

		for (String kind : List.of("", "_outer", "_inner")) {
			for (boolean open : new boolean[] {false, true}) {
				Identifier model = kind.isEmpty() && !open ? closed : models.apply("wall_cabinet" + kind + (open ? "_open" : ""));

				for (Direction facing : Direction.Plane.HORIZONTAL) {
					for (StairsShape shape : StairsShape.values()) {
						if (shape == StairsShape.STRAIGHT ? kind.isEmpty() : !kind.isEmpty() && shape.getSerializedName().startsWith(kind.substring(1))) {
							parts.with(at(facing, shape).term(CabinetBlock.OPEN, open), turned(model, CounterBlock.cornerDirection(facing, shape)));
						}
					}
				}
			}
		}

		generators.blockStateOutput.accept(parts);
		generators.itemModelOutput.accept(counter.wallCabinet().asItem(), tinted(closed));
	}

	/** The models open in Blockbench. The food is drawn by DisplayRenderer. */
	private static void displayCase(BlockModelGenerators generators, Counters.Counter counter) {
		Function<String, Identifier> models = models(generators, counter);
		MultiPartGenerator parts = MultiPartGenerator.multiPart(counter.displayCase());
		Identifier middle = models.apply("display_case");
		Identifier left = models.apply("display_case_left");
		Identifier right = models.apply("display_case_right");

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			parts.with(BlockModelGenerators.condition(DisplayCaseBlock.FACING, facing), turned(middle, facing))
					.with(BlockModelGenerators.condition(DisplayCaseBlock.FACING, facing).term(DisplayCaseBlock.LEFT, false), turned(left, facing))
					.with(BlockModelGenerators.condition(DisplayCaseBlock.FACING, facing).term(DisplayCaseBlock.RIGHT, false), turned(right, facing));
		}

		generators.blockStateOutput.accept(parts);
		generators.itemModelOutput.accept(counter.displayCase().asItem(), ItemModelUtils.composite(tinted(middle), tinted(left), tinted(right)));
	}

	/** The top is a model of its own, because it runs around bends. Stone lies the same way everywhere, so its model is never turned. CountertopModel draws stones with a border. */
	private static void counter(BlockModelGenerators generators, Block block, Identifier top, Identifier topCorner, Map<Countertop, Identifier> stoneTops,
			BiConsumer<MultiPartGenerator, Direction> body, Identifier... itemBody) {
		MultiPartGenerator parts = MultiPartGenerator.multiPart(block);

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			body.accept(parts, facing);

			for (StairsShape shape : StairsShape.values()) {
				parts.with(at(facing, shape).term(Countertop.PROPERTY, Countertop.WOOD), turned(shape == StairsShape.STRAIGHT ? top : topCorner, CounterBlock.cornerDirection(facing, shape)));
			}
		}

		Countertop.stones().filter(stone -> !stone.hasBorder())
				.forEach(stone -> parts.with(BlockModelGenerators.condition(Countertop.PROPERTY, stone), BlockModelGenerators.plainVariant(stoneTops.get(stone))));
		Stream<Selector> joined = Countertop.stones().filter(Countertop::hasBorder).map(stone -> new Selector(
				Optional.of(BlockModelGenerators.condition(Countertop.PROPERTY, stone).build()), new CountertopModel.Unbaked(stoneTexture(stone), block instanceof SinkBlock)));
		generators.blockStateOutput.accept(withOwn(block, parts, joined));
		ItemModel.Unbaked itemTop = ItemModelUtils.selectBlockItemProperty(Countertop.PROPERTY, tinted(top),
				Countertop.stones().collect(Collectors.toMap(Function.identity(), stone -> tinted(stoneTops.get(stone)), (a, b) -> a, TreeMap::new)));
		generators.itemModelOutput.accept(block.asItem(), ItemModelUtils.composite(
				Stream.concat(Stream.of(itemBody).map(ModModelProvider::tinted), Stream.of(itemTop)).toArray(ItemModel.Unbaked[]::new)));
	}

	/** The shapes are made in Blockbench: tools/furniture. These use vanilla's own textures too. */
	private static void dining(BlockModelGenerators generators) {
		Map<Cushion, Function<String, Identifier>> cushions = new EnumMap<>(Cushion.class);
		Map<Cushion, Identifier> stoolCushions = new EnumMap<>(Cushion.class);

		for (Cushion cushion : Cushion.values()) {
			if (cushion != Cushion.NONE) {
				TextureMapping textures = new TextureMapping().put(WOOL, TextureMapping.getBlockTexture(Block.byItem(cushion.wool())));
				Map<String, Identifier> models = Stream.of("cushion", "cushion_left", "cushion_right", "cushion_middle").collect(Collectors.toMap(Function.identity(),
						name -> template(name, WOOL).create(JEHomestead.id("block/" + cushion.getSerializedName() + "_" + name), textures, generators.modelOutput)));
				cushions.put(cushion, models::get);
				stoolCushions.put(cushion, template("stool_cushion", WOOL).create(JEHomestead.id("block/" + cushion.getSerializedName() + "_stool_cushion"), textures, generators.modelOutput));
			}
		}

		for (Dining.Set set : Dining.ALL) {
			Function<String, Identifier> models = models(generators, set.counter());
			table(generators, set.table(), models);
			chair(generators, set.chair(), models, cushions);
			stool(generators, set.stool(), models.apply("bar_stool"), stoolCushions);
		}
	}

	/** The shapes are made in Blockbench: tools/tableware. The light on plates always comes from the same side, so they are never turned. */
	private static void tableware(BlockModelGenerators generators) {
		Tableware.blocks().filter(block -> !(block instanceof TrayBlock)).forEach(plate -> {
			boolean square = BuiltInRegistries.BLOCK.getKey(plate).getPath().startsWith("square_");
			Identifier model = template(square ? "square_plate" : "plate", PLATE).create(plate,
					new TextureMapping().put(PLATE, TextureMapping.getBlockTexture(plate)), generators.modelOutput);
			generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(plate, BlockModelGenerators.plainVariant(model)));
			generators.registerSimpleItemModel(plate, model);
		});

		for (Tableware.Wooden wooden : Tableware.WOODEN) {
			Block tray = wooden.tray();
			TextureMapping textures = new TextureMapping().put(TRAY, TextureMapping.getBlockTexture(tray));
			Function<String, Identifier> models = suffix -> template("tray" + suffix, TRAY).createWithSuffix(tray, suffix, textures, generators.modelOutput);
			Identifier single = models.apply("");
			Identifier left = models.apply("_left");
			Identifier right = models.apply("_right");
			Identifier middle = models.apply("_middle");
			generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(tray)
					.with(PropertyDispatch.initial(TrayBlock.LEFT, TrayBlock.RIGHT).generate((joinsLeft, joinsRight) ->
							BlockModelGenerators.plainVariant(joinsLeft ? joinsRight ? middle : left : joinsRight ? right : single)))
					.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
			generators.registerSimpleItemModel(tray, single);
		}
	}

	/** One model for each place, so that the candles there are add up. */
	private static void churchCandles(BlockModelGenerators generators) {
		MultiPartGenerator parts = MultiPartGenerator.multiPart(ModBlocks.CHURCH_CANDLE);

		for (boolean lit : new boolean[] {false, true}) {
			for (int place = 0; place < ChurchCandleBlock.PLACES.size(); place++) {
				Identifier model = ModelLocationUtils.getModelLocation(ModBlocks.CHURCH_CANDLE, "_" + (place + 1) + (lit ? "_lit" : ""));
				JsonObject json = churchCandle(ChurchCandleBlock.PLACES.get(place), TextureMapping.getBlockTexture(ModBlocks.CHURCH_CANDLE, lit ? "_lit" : ""));
				generators.modelOutput.accept(model, () -> json);
				var condition = BlockModelGenerators.condition(ChurchCandleBlock.LIT, lit);

				// The first one is always there.
				if (place > 0) {
					condition.term(ChurchCandleBlock.CANDLES, place + 1, IntStream.rangeClosed(place + 2, ChurchCandleBlock.PLACES.size()).boxed().toArray(Integer[]::new));
				}

				parts.with(condition, BlockModelGenerators.plainVariant(model));
			}
		}

		generators.blockStateOutput.accept(parts);
	}

	/** A candle one pixel thick on a drop of wax, with a wick like vanilla's. */
	private static JsonObject churchCandle(ChurchCandleBlock.Candle candle, Material texture) {
		double x = candle.x(), z = candle.z();
		int height = candle.height();
		JsonObject textures = new JsonObject();
		textures.addProperty("all", texture.sprite().toString());
		textures.addProperty("particle", texture.sprite().toString());
		JsonArray elements = new JsonArray();
		JsonObject wax = box(x - 0.5, 0, z - 0.5, x + 0.5, height, z + 0.5);
		JsonObject foot = box(x - 1, 0, z - 1, x + 1, 0.5, z + 1);

		for (int side = 0; side < 4; side++) {
			String name = List.of("north", "east", "south", "west").get(side);
			face(wax, name, side, 1, side + 1, height + 1);
			face(foot, name, 8, 2, 10, 2.5);
		}

		face(wax, "up", 6, 0, 7, 1);
		face(foot, "up", 8, 0, 10, 2);
		face(foot, "down", 8, 0, 10, 2);
		elements.add(wax);
		elements.add(foot);

		for (int angle : new int[] {45, -45}) {
			JsonObject wick = box(x - 0.5, height, z, x + 0.5, height + 1, z);
			JsonObject rotation = new JsonObject();
			rotation.addProperty("angle", angle);
			rotation.addProperty("axis", "y");
			rotation.add("origin", numbers(x, height, z));
			wick.add("rotation", rotation);
			face(wick, "north", 5, 0, 6, 1);
			face(wick, "south", 6, 0, 5, 1);
			elements.add(wick);
		}

		JsonObject model = new JsonObject();
		model.addProperty("parent", "minecraft:block/block");
		model.add("textures", textures);
		model.add("elements", elements);
		return model;
	}

	private static JsonObject box(double x0, double y0, double z0, double x1, double y1, double z1) {
		JsonObject box = new JsonObject();
		box.add("from", numbers(x0, y0, z0));
		box.add("to", numbers(x1, y1, z1));
		box.add("faces", new JsonObject());
		return box;
	}

	private static void face(JsonObject box, String side, double... uv) {
		JsonObject face = new JsonObject();
		face.add("uv", numbers(uv));
		face.addProperty("texture", "#all");
		box.getAsJsonObject("faces").add(side, face);
	}

	private static JsonArray numbers(double... values) {
		JsonArray numbers = new JsonArray();
		Arrays.stream(values).forEach(numbers::add);
		return numbers;
	}

	/** For blocks that are drawn by a model of the mod's own type alone. */
	private static BlockModelDefinitionGenerator own(Block block, BlockStateModel.Unbaked model) {
		return new BlockModelDefinitionGenerator() {
			@Override
			public Block block() {
				return block;
			}

			@Override
			public BlockStateModelDispatcher create() {
				return new BlockStateModelDispatcher(Optional.of(new BlockStateModelDispatcher.SimpleModelSelectors(Map.of("", model))), Optional.empty());
			}
		};
	}

	/** Adds models of the mod's own types to those of a block. */
	private static BlockModelDefinitionGenerator withOwn(Block block, MultiPartGenerator parts, Stream<Selector> own) {
		return new BlockModelDefinitionGenerator() {
			@Override
			public Block block() {
				return block;
			}

			@Override
			public BlockStateModelDispatcher create() {
				return new BlockStateModelDispatcher(Optional.empty(), Optional.of(new BlockStateModelDispatcher.MultiPartDefinition(
						Stream.concat(parts.create().multiPart().orElseThrow().selectors().stream(), own).toList())));
			}
		};
	}

	/** Legs at the outer corners, and boards under the outer edges, which go on where the table does. */
	private static void table(BlockModelGenerators generators, Block table, Function<String, Identifier> models) {
		MultiPartGenerator parts = MultiPartGenerator.multiPart(table).with(BlockModelGenerators.plainVariant(models.apply("table_top")));
		Identifier leg = models.apply("table_leg");
		Identifier apron = models.apply("table_apron");
		Identifier apronLeft = models.apply("table_apron_left");
		Identifier apronRight = models.apply("table_apron_right");
		Identifier bend = models.apply("table_inner_corner");

		for (Direction side : Direction.Plane.HORIZONTAL) {
			BooleanProperty here = TableBlock.SIDES.get(side);
			BooleanProperty next = TableBlock.SIDES.get(side.getClockWise());
			// The corner models are made for the corner before their side.
			parts.with(BlockModelGenerators.condition(here, false).term(next, false), turned(leg, side.getClockWise()))
					.with(BlockModelGenerators.condition(TableBlock.BENDS.get(side), true), turned(bend, side.getClockWise()))
					.with(BlockModelGenerators.condition(here, false), turned(apron, side))
					.with(BlockModelGenerators.condition(here, false).term(TableBlock.SIDES.get(side.getCounterClockWise()), true), turned(apronLeft, side))
					.with(BlockModelGenerators.condition(here, false).term(next, true), turned(apronRight, side));
		}

		generators.blockStateOutput.accept(withOwn(table, parts, Stream.of(new Selector(
				Optional.of(BlockModelGenerators.condition(TableBlock.CLOTH, true).build()), new TableclothModel.Unbaked()))));
		generators.registerSimpleItemModel(table, models.apply("table"));
	}

	private static void chair(BlockModelGenerators generators, Block chair, Function<String, Identifier> models, Map<Cushion, Function<String, Identifier>> cushions) {
		MultiPartGenerator parts = MultiPartGenerator.multiPart(chair);
		Identifier middle = models.apply("chair_middle");
		Map<BooleanProperty, Identifier> ends = Map.of(ChairBlock.LEFT, models.apply("chair_left_end"), ChairBlock.RIGHT, models.apply("chair_right_end"));
		Map<BooleanProperty, Identifier> joints = Map.of(ChairBlock.LEFT, models.apply("chair_left_joined"), ChairBlock.RIGHT, models.apply("chair_right_joined"));

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			parts.with(BlockModelGenerators.condition(ChairBlock.FACING, facing), turned(middle, facing));

			for (BooleanProperty side : List.of(ChairBlock.LEFT, ChairBlock.RIGHT)) {
				parts.with(BlockModelGenerators.condition(ChairBlock.FACING, facing).term(side, false), turned(ends.get(side), facing))
						.with(BlockModelGenerators.condition(ChairBlock.FACING, facing).term(side, true), turned(joints.get(side), facing));
			}

			cushions.forEach((cushion, shapes) -> {
				for (boolean left : new boolean[] {false, true}) {
					for (boolean right : new boolean[] {false, true}) {
						String shape = left ? right ? "cushion_middle" : "cushion_left" : right ? "cushion_right" : "cushion";
						parts.with(BlockModelGenerators.condition(ChairBlock.FACING, facing).term(ChairBlock.CUSHION, cushion)
								.term(ChairBlock.LEFT, left).term(ChairBlock.RIGHT, right), turned(shapes.apply(shape), facing));
					}
				}
			});
		}

		generators.blockStateOutput.accept(parts);
		generators.registerSimpleItemModel(chair, models.apply("chair"));
	}

	private static void stool(BlockModelGenerators generators, Block stool, Identifier model, Map<Cushion, Identifier> cushions) {
		MultiPartGenerator parts = MultiPartGenerator.multiPart(stool);

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			parts.with(BlockModelGenerators.condition(BarStoolBlock.FACING, facing), turned(model, facing));
		}

		cushions.forEach((cushion, shape) -> parts.with(BlockModelGenerators.condition(BarStoolBlock.CUSHION, cushion), BlockModelGenerators.plainVariant(shape)));
		generators.blockStateOutput.accept(parts);
		generators.registerSimpleItemModel(stool, model);
	}

	/** Cloth with folds, or what is gathered at the ends, and a rod where nothing hangs above. */
	private static void curtain(BlockModelGenerators generators, Curtains.Curtain curtain) {
		TextureMapping textures = new TextureMapping().put(WOOL, TextureMapping.getBlockTexture(Block.byItem(curtain.wool())));
		Function<String, Identifier> cloth = suffix -> template("curtain" + suffix, WOOL).createWithSuffix(curtain.block(), suffix, textures, generators.modelOutput);
		Map<BooleanProperty, String> ends = Map.of(CurtainBlock.LEFT, "_left", CurtainBlock.RIGHT, "_right");
		Map<Boolean, Identifier> closed = new TreeMap<>(Map.of(false, cloth.apply(""), true, cloth.apply("_below")));
		MultiPartGenerator parts = MultiPartGenerator.multiPart(curtain.block());

		for (Direction facing : Direction.Plane.HORIZONTAL) {
			parts.with(BlockModelGenerators.condition(CurtainBlock.FACING, facing).term(CurtainBlock.ABOVE, false), turned(CURTAIN_ROD, facing));
			closed.forEach((above, model) -> parts.with(BlockModelGenerators.condition(CurtainBlock.FACING, facing).term(CurtainBlock.OPEN, false)
					.term(CurtainBlock.ABOVE, above), turned(model, facing)));
		}

		for (BooleanProperty side : List.of(CurtainBlock.LEFT, CurtainBlock.RIGHT)) {
			Map<Boolean, Identifier> open = new TreeMap<>(Map.of(false, cloth.apply("_open" + ends.get(side)), true, cloth.apply("_open_below" + ends.get(side))));

			for (Direction facing : Direction.Plane.HORIZONTAL) {
				parts.with(BlockModelGenerators.condition(CurtainBlock.FACING, facing).term(CurtainBlock.ABOVE, false).term(side, false),
						turned(CURTAIN_ROD.withSuffix(ends.get(side)), facing));
				open.forEach((above, model) -> parts.with(BlockModelGenerators.condition(CurtainBlock.FACING, facing).term(CurtainBlock.OPEN, true)
						.term(CurtainBlock.ABOVE, above).term(side, false), turned(model, facing)));
			}
		}

		generators.blockStateOutput.accept(parts);
		generators.itemModelOutput.accept(curtain.block().asItem(), tinted(cloth.apply("_item")));
	}

	/** The models come from tools/icon_art.py. */
	private static void icon(BlockModelGenerators generators, Icons.Icon icon) {
		Identifier hanging = ModelLocationUtils.getModelLocation(icon.block());
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(icon.block())
				.with(PropertyDispatch.initial(IconBlock.FACING, IconBlock.STANDING).generate((facing, standing) -> turned(standing ? hanging.withSuffix("_standing") : hanging, facing))));
		generators.itemModelOutput.accept(icon.block().asItem(), ItemModelUtils.plainModel(hanging.withSuffix("_item")));
		generators.itemModelOutput.accept(icon.small(), ItemModelUtils.plainModel(hanging.withSuffix("_small")));
	}

	/** While it is lit, its bulb and the inside of its shade glow. */
	private static void pendantLamp(BlockModelGenerators generators) {
		Map<Trim, Map<Boolean, Identifier>> models = new EnumMap<>(Trim.class);

		for (Trim trim : Trim.values()) {
			TextureMapping textures = new TextureMapping().put(SHADE, TextureMapping.getBlockTexture(ModBlocks.PENDANT_LAMP, "_" + trim.id()));
			models.put(trim, Map.of(
					false, template("pendant_lamp", SHADE).createWithSuffix(ModBlocks.PENDANT_LAMP, "_" + trim.id(), textures, generators.modelOutput),
					true, template("pendant_lamp_on", SHADE).createWithSuffix(ModBlocks.PENDANT_LAMP, "_" + trim.id() + "_on", textures, generators.modelOutput)));
		}

		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.PENDANT_LAMP)
				.with(PropertyDispatch.initial(PendantLampBlock.TRIM, PendantLampBlock.LIT).generate((trim, lit) -> BlockModelGenerators.plainVariant(models.get(trim).get(lit)))));
		generators.itemModelOutput.accept(ModBlocks.PENDANT_LAMP_ITEM, ItemModelUtils.selectBlockItemProperty(PendantLampBlock.TRIM,
				ItemModelUtils.plainModel(models.get(Trim.BLACK).get(true)), Arrays.stream(Trim.values()).filter(trim -> trim != Trim.BLACK)
						.collect(Collectors.toMap(Function.identity(), trim -> ItemModelUtils.plainModel(models.get(trim).get(true)), (a, b) -> a, TreeMap::new))));
	}

	/** The front of an inward bend is hidden, so it needs no body of its own. */
	private static ConditionBuilder straight(Direction facing) {
		return BlockModelGenerators.condition(CounterBlock.FACING, facing)
				.term(CounterBlock.SHAPE, StairsShape.STRAIGHT, StairsShape.INNER_LEFT, StairsShape.INNER_RIGHT);
	}

	private static ConditionBuilder at(Direction facing, StairsShape shape) {
		return BlockModelGenerators.condition(CounterBlock.FACING, facing).term(CounterBlock.SHAPE, shape);
	}

	private static MultiVariant turned(Identifier model, Direction direction) {
		return BlockModelGenerators.plainVariant(model).with(switch (direction) {
			case EAST -> BlockModelGenerators.Y_ROT_90;
			case SOUTH -> BlockModelGenerators.Y_ROT_180;
			case WEST -> BlockModelGenerators.Y_ROT_270;
			default -> BlockModelGenerators.NOP;
		});
	}

	private static ItemModel.Unbaked tinted(Identifier model) {
		return ItemModelUtils.tintedModel(model, Arrays.stream(JEHomesteadClient.COUNTER_SHADES).mapToObj(ItemModelUtils::constantTint).toArray(ItemTintSource[]::new));
	}

	/** Four pictures for eight ages, like vanilla's carrots. The wild plant looks like the ripe crop. */
	private static void vegetable(BlockModelGenerators generators, Vegetable vegetable) {
		Block crop = vegetable.crop();
		Block wild = vegetable.wild();

		if (vegetable.growsInWater()) {
			rice(generators, crop, wild);
			return;
		}

		if (crop != CORN.crop()) {
			generators.createCropBlock(crop, CropBlock.AGE, STAGES);
			generators.createCrossBlock(wild, BlockModelGenerators.PlantType.NOT_TINTED,
					TextureMapping.cross(TextureMapping.getBlockTexture(crop, "_stage3")));
			return;
		}

		generators.registerSimpleFlatItemModel(crop.asItem());
		List<Identifier> models = List.of(
				ModelTemplates.CROP.createWithSuffix(crop, "_stage0", TextureMapping.crop(TextureMapping.getBlockTexture(crop, "_stage0")), generators.modelOutput),
				ModelTemplates.CROP.createWithSuffix(crop, "_stage1", TextureMapping.crop(TextureMapping.getBlockTexture(crop, "_stage1")), generators.modelOutput),
				TALL_CROP.createWithSuffix(crop, "_stage2", tall(crop, "_stage2"), generators.modelOutput),
				TALL_CROP.createWithSuffix(crop, "_stage3", tall(crop, "_stage3"), generators.modelOutput));
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(crop).with(PropertyDispatch.initial(CropBlock.AGE)
				.generate(age -> BlockModelGenerators.plainVariant(models.get(STAGES[age])))));
		generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(wild,
				BlockModelGenerators.plainVariant(TALL_CROSS.create(wild, tall(crop, "_stage3"), generators.modelOutput))));
	}

	/** Below the water all stages but the first look the same. The leaves and grains are in the block above. */
	private static void rice(BlockModelGenerators generators, Block crop, Block wild) {
		Material stems = TextureMapping.getBlockTexture(crop, "_bottom");
		Material ripe = TextureMapping.getBlockTexture(crop, "_stage3_top");
		Identifier sprout = waterCrop(generators, crop, "_stage0");
		Identifier lower = waterCrop(generators, crop, "_bottom");
		List<Identifier> upper = List.of(sprout, waterCrop(generators, crop, "_stage1_top"), waterCrop(generators, crop, "_stage2_top"), waterCrop(generators, crop, "_stage3_top"));
		generators.registerSimpleFlatItemModel(crop.asItem());
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(crop).with(PropertyDispatch.initial(CropBlock.AGE, RiceBlock.HALF)
				.generate((age, half) -> BlockModelGenerators.plainVariant(
						half == DoubleBlockHalf.UPPER ? upper.get(STAGES[age]) : STAGES[age] == 0 ? sprout : lower))));
		generators.createDoubleBlock(wild,
				BlockModelGenerators.plainVariant(ModelTemplates.CROSS.createWithSuffix(wild, "_top", TextureMapping.cross(ripe), generators.modelOutput)),
				BlockModelGenerators.plainVariant(ModelTemplates.CROSS.createWithSuffix(wild, "_bottom", TextureMapping.cross(stems), generators.modelOutput)));
	}

	/** Four planes like vanilla's crops, but not sunk into farmland. */
	private static Identifier waterCrop(BlockModelGenerators generators, Block crop, String suffix) {
		return ModelTemplates.SEAGRASS.createWithSuffix(crop, suffix, TextureMapping.defaultTexture(TextureMapping.getBlockTexture(crop, suffix)), generators.modelOutput);
	}

	private static TextureMapping tall(Block crop, String stage) {
		return new TextureMapping()
				.put(BOTTOM, TextureMapping.getBlockTexture(crop, stage + "_bottom"))
				.put(TOP, TextureMapping.getBlockTexture(crop, stage + "_top"));
	}

	/** Vanilla's own leaves, with flowers or fruit drawn on top. */
	private static void fruitLeaves(BlockModelGenerators generators, Fruit fruit) {
		Identifier bare = ModelLocationUtils.getModelLocation(fruit.treeLeaves());
		Identifier flowering = overlay(generators, fruit, "_flowering");
		Identifier ripe = overlay(generators, fruit, "_ripe");
		List<Identifier> models = List.of(bare, flowering, ripe);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(fruit.leaves()).with(PropertyDispatch.initial(FruitLeavesBlock.AGE)
				.generate(age -> BlockModelGenerators.plainVariant(models.get(age)))));

		if (fruit.treeLeaves() == Blocks.CHERRY_LEAVES) {
			generators.registerSimpleItemModel(fruit.leaves(), ripe);
		} else {
			generators.registerSimpleTintedItemModel(fruit.leaves(), ripe,
					ItemModelUtils.constantTint(fruit.treeLeaves() == Blocks.BIRCH_LEAVES ? BIRCH_COLOR : FOLIAGE_COLOR));
		}
	}

	/** Vanilla's own sapling, with fruit drawn on top. */
	private static void fruitSapling(BlockModelGenerators generators, Fruit fruit) {
		Material sapling = TextureMapping.getBlockTexture(fruit.treeSapling());
		Material drawnFruit = TextureMapping.getBlockTexture(fruit.sapling(), "_fruit");
		Identifier model = FRUIT_SAPLING.create(fruit.sapling(), new TextureMapping()
				.put(TextureSlot.CROSS, sapling)
				.put(OVERLAY, drawnFruit), generators.modelOutput);
		generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(fruit.sapling(), BlockModelGenerators.plainVariant(model)));
		Identifier potted = POTTED_FRUIT_SAPLING.create(fruit.pottedSapling(), new TextureMapping()
				.put(TextureSlot.PLANT, sapling)
				.put(OVERLAY, drawnFruit), generators.modelOutput);
		generators.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(fruit.pottedSapling(), BlockModelGenerators.plainVariant(potted)));
		generators.registerSimpleItemModel(fruit.sapling().asItem(), generators.createTwoLayeredItemModel(fruit.sapling().asItem(), sapling, drawnFruit));
	}

	private static Identifier overlay(BlockModelGenerators generators, Fruit fruit, String stage) {
		return FRUIT_LEAVES.createWithSuffix(fruit.leaves(), stage, new TextureMapping()
				.put(TextureSlot.ALL, TextureMapping.getBlockTexture(fruit.treeLeaves()))
				.put(OVERLAY, TextureMapping.getBlockTexture(fruit.leaves(), stage)), generators.modelOutput);
	}

	@Override
	public void generateItemModels(ItemModelGenerators generators) {
		ModItems.ALL.forEach(item -> generators.generateFlatItem(item, ModelTemplates.FLAT_ITEM));
		Chests.ALL.forEach(chest -> generators.generateFlatItem(chest.upgrade(), ModelTemplates.FLAT_ITEM));
		generators.generateFlatItem(ModItems.KNIFE, ModelTemplates.FLAT_HANDHELD_ITEM);
		generators.generateFlatItem(ModBlocks.CHURCH_CANDLE_ITEM, ModelTemplates.FLAT_HANDHELD_ITEM);
		PictureFrames.ALL.forEach(style -> generators.itemModelOutput.accept(style.item(), ItemModelUtils.plainModel(template("picture_frame", FRAME)
				.create(ModelLocationUtils.getModelLocation(style.item()), new TextureMapping().put(FRAME, new Material(style.texture())), generators.modelOutput))));
	}
}
