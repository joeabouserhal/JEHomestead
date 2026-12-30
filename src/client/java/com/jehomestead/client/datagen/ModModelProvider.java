package com.jehomestead.client.datagen;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BlenderBlock;
import com.jehomestead.block.Counters;
import com.jehomestead.block.FridgeBlock;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.CabinetBlock;
import com.jehomestead.client.JEHomesteadClient;
import com.jehomestead.item.ModItems;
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
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public class ModModelProvider extends FabricModelProvider {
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

	private static final TextureSlot PLANKS = TextureSlot.create("planks");
	private static final TextureSlot COUNTERTOP = TextureSlot.create("top");

	private static ModelTemplate template(String name, TextureSlot... slots) {
		return new ModelTemplate(Optional.of(JEHomestead.id("block/template_" + name)), Optional.empty(), slots);
	}

	public ModModelProvider(FabricPackOutput output) {
		super(output);
	}

	@Override
	public void generateBlockStateModels(BlockModelGenerators generators) {
		// The model itself is made in Blockbench: tools/plate.bbmodel
		generators.createNonTemplateHorizontalBlock(ModBlocks.PLATE);
		generators.createNonTemplateHorizontalBlock(ModBlocks.CUTTING_BOARD);
		blender(generators);
		// The food is drawn by FoodRenderer. These only give the breaking particles.
		generators.createParticleOnlyBlock(ModBlocks.PLACED_BOWL, Blocks.OAK_PLANKS);
		generators.createParticleOnlyBlock(ModBlocks.PLACED_JAR, Blocks.GLASS);

		Counters.ALL.forEach(counter -> counter(generators, counter));
		fridge(generators);
		freezer(generators);
		ModPlants.VEGETABLES.forEach(vegetable -> vegetable(generators, vegetable));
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

	/** The models themselves are made in Blockbench: tools/fridge. */
	private static void fridge(BlockModelGenerators generators) {
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(ModBlocks.FRIDGE)
				.with(PropertyDispatch.initial(FridgeBlock.HALF, CabinetBlock.OPEN).generate((half, open) -> BlockModelGenerators.plainVariant(
						ModelLocationUtils.getModelLocation(ModBlocks.FRIDGE, (half == DoubleBlockHalf.LOWER ? "_bottom" : "_top") + (open ? "_open" : "")))))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		generators.itemModelOutput.accept(ModBlocks.FRIDGE_ITEM, ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(ModBlocks.FRIDGE)));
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

	/** The shapes are made in Blockbench: tools/counters. All of them use vanilla's own textures of the wood. */
	private static void counter(BlockModelGenerators generators, Counters.Counter counter) {
		TextureMapping textures = new TextureMapping()
				.put(PLANKS, TextureMapping.getBlockTexture(counter.planks()))
				.put(COUNTERTOP, TextureMapping.getBlockTexture(counter.strippedLog()));
		Identifier plain = template("counter", PLANKS, COUNTERTOP).create(counter.plain(), textures, generators.modelOutput);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(counter.plain(), BlockModelGenerators.plainVariant(plain))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		counterItem(generators, counter.plain(), plain);
		storageCounter(generators, counter.drawers(), "counter_with_drawers", textures);
		storageCounter(generators, counter.doors(), "counter_with_doors", textures);
	}

	private static void storageCounter(BlockModelGenerators generators, Block block, String shape, TextureMapping textures) {
		Identifier closed = template(shape, PLANKS, COUNTERTOP).create(block, textures, generators.modelOutput);
		Identifier open = template(shape + "_open", PLANKS, COUNTERTOP).createWithSuffix(block, "_open", textures, generators.modelOutput);
		generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
				.with(BlockModelGenerators.createBooleanModelDispatch(CabinetBlock.OPEN, BlockModelGenerators.plainVariant(open), BlockModelGenerators.plainVariant(closed)))
				.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
		counterItem(generators, block, closed);
	}

	private static void counterItem(BlockModelGenerators generators, Block block, Identifier model) {
		generators.itemModelOutput.accept(block.asItem(), ItemModelUtils.tintedModel(model,
				Arrays.stream(JEHomesteadClient.COUNTER_SHADES).mapToObj(ItemModelUtils::constantTint).toArray(ItemTintSource[]::new)));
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
		generators.generateFlatItem(ModItems.GUIDEBOOK, ModelTemplates.FLAT_ITEM);
		generators.generateFlatItem(ModItems.KNIFE, ModelTemplates.FLAT_HANDHELD_ITEM);
	}
}
