package com.jeconfections.gametest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import com.jeconfections.item.ModItems;
import com.jeconfections.plant.Fruit;
import com.jeconfections.plant.FruitLeavesBlock;
import com.jeconfections.plant.ModPlants;
import com.jeconfections.plant.Vegetable;
import com.jeconfections.worldgen.ModWorldGen;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Crops, wild plants, fruit leaves and fruit saplings. */
public class PlantGameTests {
	private static final BlockPos GROUND = new BlockPos(3, 1, 3);
	private static final BlockPos PLANT = GROUND.above();
	private static final int TRIES = 60;

	@GameTest(skyAccess = true)
	public void seedsGrowIntoRipeCrops(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);
		helper.setBlock(GROUND, Blocks.FARMLAND);

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			helper.setBlock(PLANT, Blocks.AIR);
			helper.placeAt(helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(vegetable.seeds()), GROUND, Direction.UP);
			helper.assertBlockPresent(vegetable.crop(), PLANT);
			CropBlock crop = (CropBlock) vegetable.crop();
			helper.assertTrue(crop.isValidBonemealTarget(level, pos, level.getBlockState(pos), BonemealSource.INTERACTION), vegetable.name() + " takes no bone meal");

			for (int tick = 0; tick < 2000 && !crop.isMaxAge(level.getBlockState(pos)); tick++) {
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
			}

			helper.assertTrue(crop.isMaxAge(level.getBlockState(pos)), vegetable.name() + " did not ripen");
			helper.assertTrue(level.getBlockState(pos.below()).is(Blocks.FARMLAND), vegetable.name() + " does not keep farmland");
		}

		helper.succeed();
	}

	@GameTest
	public void cropsDropVegetablesOnlyWhenRipe(GameTestHelper helper) {
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			CropBlock crop = (CropBlock) vegetable.crop();

			for (int age = 0; age < CropBlock.MAX_AGE; age++) {
				BlockState state = crop.getStateForAge(age);
				assertDrops(helper, state, vegetable.food(), 0, 0);
				assertDrops(helper, state, vegetable.seeds(), 1, 1);
			}

			assertDrops(helper, crop.getStateForAge(CropBlock.MAX_AGE), vegetable.food(), 1, 2);
			assertDrops(helper, crop.getStateForAge(CropBlock.MAX_AGE), vegetable.seeds(), 1, 4);
		}

		helper.succeed();
	}

	@GameTest
	public void wildPlantsDropSeedsAndNeedSoil(GameTestHelper helper) {
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			BlockState wild = vegetable.wild().defaultBlockState();
			assertDrops(helper, wild, vegetable.food(), 1, 2);
			assertDrops(helper, wild, vegetable.seeds(), 1, 2);

			helper.setBlock(GROUND, Blocks.GRASS_BLOCK);
			helper.setBlock(PLANT, wild);
			helper.assertBlockPresent(vegetable.wild(), PLANT);
			helper.setBlock(GROUND, Blocks.STONE);
			helper.assertBlockPresent(Blocks.AIR, PLANT);
		}

		helper.succeed();
	}

	@GameTest
	public void pickingDropsFruitThatGrowsBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);

		for (Fruit fruit : ModPlants.FRUITS) {
			Set<Integer> amounts = new HashSet<>();

			for (int i = 0; i < 20; i++) {
				helper.killAllEntities();
				helper.setBlock(GROUND, fruit.log());
				helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.RIPE));
				helper.useBlock(PLANT, helper.makeMockPlayer(GameType.SURVIVAL));
				assertAge(helper, FruitLeavesBlock.BARE);
				List<ItemEntity> dropped = helper.getEntities(EntityTypes.ITEM);
				helper.assertTrue(dropped.size() == 1 && dropped.getFirst().getItem().is(fruit.food()), "picking " + fruit.name() + " dropped " + dropped);
				amounts.add(dropped.getFirst().getItem().getCount());
			}

			helper.assertValueEqual(amounts, Set.of(1, 2), "amounts picked of " + fruit.name());
			helper.killAllEntities();

			// Nothing happens until it is ripe again.
			helper.useBlock(PLANT, helper.makeMockPlayer(GameType.SURVIVAL));
			helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "bare " + fruit.name() + " leaves gave fruit");

			int ticks = 0;

			while (level.getBlockState(pos).getValue(FruitLeavesBlock.AGE) < FruitLeavesBlock.RIPE && ticks++ < 1000) {
				helper.assertTrue(level.getBlockState(pos).isRandomlyTicking(), fruit.name() + " leaves stopped growing");
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
			}

			assertAge(helper, FruitLeavesBlock.RIPE);
		}

		helper.killAllEntities();
		helper.succeed();
	}

	/** Each step should take about 10 minutes, so 9 random ticks. */
	@GameTest
	public void fruitTakesAboutTwentyMinutes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);
		RandomSource random = RandomSource.create(1);
		Fruit fruit = ModPlants.FRUITS.getFirst();
		helper.setBlock(GROUND, fruit.log());
		int ticks = 0;

		for (int i = 0; i < 300; i++) {
			helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.BARE));

			while (level.getBlockState(pos).getValue(FruitLeavesBlock.AGE) < FruitLeavesBlock.RIPE) {
				level.getBlockState(pos).randomTick(level, pos, random);
				ticks++;
			}
		}

		// 3 random ticks for the 4096 blocks of a section, 20 times a second.
		double minutes = ticks / 300.0 * 4096 / 3 / 20 / 60;
		helper.assertTrue(minutes > 18 && minutes < 23, "fruit takes " + minutes + " minutes");
		helper.succeed();
	}

	@GameTest
	public void boneMealMovesFruitOneStep(GameTestHelper helper) {
		for (Fruit fruit : ModPlants.FRUITS) {
			helper.setBlock(GROUND, fruit.log());
			helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.BARE));

			for (int age : new int[] {FruitLeavesBlock.FLOWERING, FruitLeavesBlock.RIPE}) {
				Player player = helper.makeMockPlayer(GameType.SURVIVAL);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE_MEAL, 2));
				helper.useBlock(PLANT, player);
				assertAge(helper, age);
				helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "bone meal left");
			}
		}

		helper.succeed();
	}

	@GameTest
	public void leavesWithoutATreeGrowNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(PLANT);

		for (Fruit fruit : ModPlants.FRUITS) {
			BlockState placed = fruit.leaves().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
			helper.setBlock(PLANT, placed);
			helper.assertFalse(placed.isRandomlyTicking(), "lone " + fruit.name() + " leaves grow");
			helper.assertFalse(fruit.leaves().isValidBonemealTarget(level, pos, placed, BonemealSource.INTERACTION), "lone " + fruit.name() + " leaves take bone meal");

			for (int i = 0; i < 200; i++) {
				level.getBlockState(pos).randomTick(level, pos, level.getRandom());
			}

			assertAge(helper, FruitLeavesBlock.BARE);
		}

		helper.succeed();
	}

	@GameTest
	public void fruitLeavesDecayWithoutTheirLog(GameTestHelper helper) {
		Fruit fruit = ModPlants.FRUITS.getFirst();
		helper.setBlock(GROUND, fruit.log());
		helper.setBlock(PLANT, nearLog(fruit, FruitLeavesBlock.RIPE));
		helper.setBlock(GROUND, Blocks.AIR);
		helper.runAfterDelay(5, () -> {
			BlockPos pos = helper.absolutePos(PLANT);
			BlockState state = helper.getLevel().getBlockState(pos);
			helper.assertValueEqual(state.getValue(LeavesBlock.DISTANCE), LeavesBlock.DECAY_DISTANCE, "distance to a log");
			state.randomTick(helper.getLevel(), pos, helper.getLevel().getRandom());
			helper.assertBlockPresent(Blocks.AIR, PLANT);
			helper.killAllEntities();
			helper.succeed();
		});
	}

	@GameTest
	public void breakingFruitLeavesDropsTheRightThings(GameTestHelper helper) {
		for (Fruit fruit : ModPlants.FRUITS) {
			assertDrops(helper, nearLog(fruit, FruitLeavesBlock.RIPE), fruit.food(), 1, 2);
			assertDrops(helper, nearLog(fruit, FruitLeavesBlock.FLOWERING), fruit.food(), 0, 0);
			assertDrops(helper, nearLog(fruit, FruitLeavesBlock.BARE), fruit.food(), 0, 0);

			// 5 % of the leaves, like vanilla's.
			int saplings = 0;

			for (int i = 0; i < 2000; i++) {
				saplings += count(helper, nearLog(fruit, FruitLeavesBlock.BARE), ItemStack.EMPTY, fruit.sapling().asItem());
			}

			helper.assertTrue(saplings > 60 && saplings < 145, saplings + " saplings from 2000 " + fruit.name() + " leaves");
			ItemStack shears = new ItemStack(Items.SHEARS);
			helper.assertValueEqual(count(helper, nearLog(fruit, FruitLeavesBlock.RIPE), shears, fruit.leaves().asItem()), 1, "sheared leaves");
		}

		helper.succeed();
	}

	/** High above the other tests, so that the trees have room. */
	@GameTest(maxTicks = 200)
	public void everySaplingGrowsATreeWithFruit(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos ground = helper.absolutePos(new BlockPos(3, 60, 3));

		for (Fruit fruit : ModPlants.FRUITS) {
			for (int round = 0; round < 5; round++) {
				BlockPos.betweenClosed(ground.offset(-1, 0, -1), ground.offset(1, 0, 1)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState()));
				BlockPos trunk = ground.above();
				level.setBlockAndUpdate(trunk, fruit.sapling().defaultBlockState());

				for (int i = 0; i < 100 && level.getBlockState(trunk).is(fruit.sapling()); i++) {
					((SaplingBlock) fruit.sapling()).advanceTree(level, trunk, level.getBlockState(trunk), level.getRandom());
				}

				helper.assertTrue(level.getBlockState(trunk).is(fruit.log()), "the " + fruit.name() + " sapling did not grow");
				int leaves = 0;
				int fruitLeaves = 0;

				for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-9, 0, -9), ground.offset(9, 18, 9))) {
					BlockState state = level.getBlockState(pos);
					leaves += state.is(fruit.treeLeaves()) ? 1 : 0;

					if (state.is(fruit.leaves())) {
						fruitLeaves++;
						helper.assertTrue(state.getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE && !state.getValue(LeavesBlock.PERSISTENT),
								fruit.name() + " leaves would decay or last forever: " + state);
					}
				}

				helper.assertTrue(fruitLeaves >= 2 && fruitLeaves < leaves, fruit.name() + " tree has " + fruitLeaves + " fruit leaves and " + leaves + " others");
				BlockPos.betweenClosed(ground.offset(-9, 0, -9), ground.offset(9, 18, 9))
						.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
			}
		}

		helper.succeed();
	}

	@GameTest
	public void plantsGrowInTheirBiomesOnly(GameTestHelper helper) {
		helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().forEach(biome -> {
			Predicate<ResourceKey<PlacedFeature>> has = key -> biome.value().getGenerationSettings().features().stream()
					.anyMatch(step -> step.stream().anyMatch(feature -> feature.is(key)));

			for (Vegetable vegetable : ModPlants.VEGETABLES) {
				int chances = 0;

				for (Vegetable.Rarity rarity : Vegetable.Rarity.ALL) {
					boolean listed = biome.is(vegetable.biomes(rarity));
					chances += listed ? 1 : 0;
					helper.assertValueEqual(has.test(vegetable.patch(rarity)), listed, vegetable.name() + " " + rarity + " in " + biome.key());
				}

				helper.assertTrue(chances <= 1, vegetable.name() + " is listed twice for " + biome.key());
			}

			boolean fruit = ModPlants.FRUITS.stream().anyMatch(entry -> biome.is(entry.commonBiomes()) || biome.is(entry.uncommonBiomes()));
			helper.assertValueEqual(has.test(ModWorldGen.PLACED_FRUIT_TREES), fruit, "fruit trees in " + biome.key());
			helper.assertFalse(fruit && !biome.is(BiomeTags.IS_OVERWORLD), "fruit trees outside of the Overworld in " + biome.key());
		});

		for (Fruit fruit : ModPlants.FRUITS) {
			assertUsed(helper, fruit.commonBiomes());
		}

		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			Vegetable.Rarity.ALL.stream()
					.filter(rarity -> rarity != Vegetable.Rarity.RIVERBANK || vegetable.food() == ModItems.CUCUMBER || vegetable.food() == ModItems.RICE)
					.forEach(rarity -> assertUsed(helper, vegetable.biomes(rarity)));
		}

		helper.succeed();
	}

	@GameTest
	public void plantsCanBeComposted(GameTestHelper helper) {
		for (Vegetable vegetable : ModPlants.VEGETABLES) {
			assertCompostable(helper, vegetable.food());
			assertCompostable(helper, vegetable.seeds());
		}

		for (Fruit fruit : ModPlants.FRUITS) {
			assertCompostable(helper, fruit.food());
			assertCompostable(helper, fruit.sapling().asItem());
			assertCompostable(helper, fruit.leaves().asItem());
		}

		helper.succeed();
	}

	private static BlockState nearLog(Fruit fruit, int age) {
		return fruit.leaves().defaultBlockState().setValue(LeavesBlock.DISTANCE, 1).setValue(FruitLeavesBlock.AGE, age);
	}

	private static void assertAge(GameTestHelper helper, int age) {
		BlockState state = helper.getLevel().getBlockState(helper.absolutePos(PLANT));
		helper.assertTrue(state.getBlock() instanceof FruitLeavesBlock && state.getValue(FruitLeavesBlock.AGE) == age, "expected stage " + age + ", got " + state);
	}

	private static void assertUsed(GameTestHelper helper, TagKey<Biome> tag) {
		long biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().filter((Holder<Biome> biome) -> biome.is(tag)).count();
		helper.assertTrue(biomes > 0, "no biome has " + tag.location());
	}

	private static void assertCompostable(GameTestHelper helper, Item item) {
		helper.assertTrue(new ItemStack(item).has(DataComponents.COMPOSTABLE), item + " cannot be composted");
	}

	/** Checks that the amount stays within the limits and that both of them happen. */
	private static void assertDrops(GameTestHelper helper, BlockState state, Item item, int least, int most) {
		Set<Integer> amounts = new HashSet<>();

		for (int i = 0; i < TRIES; i++) {
			amounts.add(count(helper, state, ItemStack.EMPTY, item));
		}

		int low = amounts.stream().min(Integer::compare).orElseThrow();
		int high = amounts.stream().max(Integer::compare).orElseThrow();
		helper.assertTrue(low == least && high == most, state + " dropped " + low + " to " + high + " " + item + " instead of " + least + " to " + most);
	}

	private static int count(GameTestHelper helper, BlockState state, ItemStack tool, Item item) {
		return Block.getDrops(state, helper.getLevel(), helper.absolutePos(PLANT), null, null, tool).stream()
				.filter(stack -> stack.is(item))
				.mapToInt(ItemStack::getCount)
				.sum();
	}
}
