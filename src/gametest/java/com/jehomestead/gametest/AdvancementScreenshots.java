package com.jehomestead.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Chests;
import com.jehomestead.block.Dining;
import com.jehomestead.block.FoodBlockEntity;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.StorageTier;
import com.jehomestead.block.Windows;
import com.jehomestead.item.ModItems;
import com.jehomestead.plant.ModPlants;
import com.jehomestead.plant.Vegetable;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Reaches every goal with a real player, checks what does not count, and takes pictures of the tab. */
final class AdvancementScreenshots {
	private static final BlockPos POS = new BlockPos(0, -59, 0);
	private static final List<String> GOALS = List.of("root", "cut_food", "serve_food", "full_breakfast", "plant_rice", "sushi", "blend_drink", "all_fruits", "bake", "all_cakes",
			"sit_down", "cut_window", "upgrade_storage");

	private AdvancementScreenshots() {
	}

	static void take(ClientGameTestContext context, TestSingleplayerContext world) {
		context.setScreen(() -> null);
		world.getServer().runCommand("gamemode survival @p");
		world.getServer().runCommand("tp @p 0.5 -59 1.7 180 55");
		// A blender or a board that still stands there would drop what is in it.
		world.getServer().runCommand("fill -4 -59 -4 4 -59 3 minecraft:air");
		world.getServer().runCommand("kill @e[type=item]");
		world.getServer().runCommand("clear @p");
		world.getServer().runCommand("advancement revoke @p everything");
		context.waitTicks(5);

		step(context, world, "root", player -> give(player, Items.WHEAT_SEEDS), player -> give(player, ModPlants.VEGETABLES.getFirst().seeds()));
		open(context, "advancements_start");

		// The knife in either hand counts, but only when something is cut.
		step(context, world, "cut_food", player -> {
			board(player, ItemStack.EMPTY);
			use(player, new ItemStack(ModItems.KNIFE), ItemStack.EMPTY);
			use(player, new ItemStack(Items.PORKCHOP), ItemStack.EMPTY);
		}, player -> use(player, new ItemStack(ModItems.KNIFE), ItemStack.EMPTY));
		run(context, world, player -> player.getAdvancements().revoke(holder(player, "cut_food"), "cut"));
		step(context, world, "cut_food", player -> board(player, new ItemStack(Items.PORKCHOP)),
				player -> use(player, new ItemStack(Items.PORKCHOP), new ItemStack(ModItems.KNIFE)));

		step(context, world, "serve_food", player -> {
			player.level().setBlockAndUpdate(POS, ModBlocks.PLATE.defaultBlockState());
			use(player, new ItemStack(Items.STICK), ItemStack.EMPTY);
			use(player, new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY);
		}, player -> use(player, new ItemStack(Items.BREAD), ItemStack.EMPTY));

		step(context, world, "full_breakfast", player -> give(player, ModItems.FULL_BREAKFAST), player -> craft(player, "full_breakfast"));
		step(context, world, "sushi", player -> give(player, ModItems.SALMON_ROLL), player -> craft(player, "garden_roll"));

		Vegetable rice = ModPlants.VEGETABLES.stream().filter(Vegetable::growsInWater).findFirst().orElseThrow();
		step(context, world, "plant_rice", player -> {
			player.level().setBlockAndUpdate(POS.above(), Blocks.AIR.defaultBlockState());
			player.level().setBlockAndUpdate(POS, Blocks.DIRT.defaultBlockState());
			use(player, new ItemStack(rice.seeds()), ItemStack.EMPTY);
		}, player -> {
			player.level().setBlock(POS.above(), Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
			use(player, new ItemStack(rice.seeds()), ItemStack.EMPTY);
			player.level().setBlockAndUpdate(POS.above(), Blocks.AIR.defaultBlockState());
			player.level().setBlockAndUpdate(POS, Blocks.AIR.defaultBlockState());
		});

		step(context, world, "blend_drink", player -> give(player, ModItems.SWEET_BERRY_JAM), player -> give(player, ModItems.MELON_JUICE));
		step(context, world, "all_fruits", player -> ModPlants.FRUITS.stream().skip(1).forEach(fruit -> eat(player, fruit.food())),
				player -> eat(player, ModPlants.FRUITS.getFirst().food()));

		// Vanilla's bread from the crafting grid isn't baked.
		step(context, world, "bake", player -> {
			give(player, ModItems.CROISSANT);
			player.triggerRecipeCrafted(player.level().getServer().getRecipeManager()
					.byKey(ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace("bread"))).orElseThrow(), List.of());
		}, player -> craft(player, "pretzel_from_baking"));
		step(context, world, "all_cakes", player -> List.of("cake", "chocolate_cake", "carrot_cake", "orange_cake").forEach(cake -> craft(player, cake + "_from_baking")),
				player -> craft(player, "berry_cheesecake_from_baking"));

		step(context, world, "sit_down", player -> {
			Pig pig = new Pig(EntityTypes.PIG, player.level());
			player.startRiding(pig);
			player.stopRiding();
			player.level().setBlockAndUpdate(POS, Dining.ALL.getFirst().chair().defaultBlockState());
		}, player -> use(player, ItemStack.EMPTY, ItemStack.EMPTY));
		run(context, world, player -> {
			player.stopRiding();
			player.level().setBlockAndUpdate(POS, Blocks.CHEST.defaultBlockState());
		});
		step(context, world, "cut_window", player -> give(player, Items.GLASS_PANE), player -> give(player, Windows.ALL.getLast().block().asItem()));
		// Gold is refused, because iron comes first.
		step(context, world, "upgrade_storage", player -> sneakUse(player, StorageTier.GOLD), player -> sneakUse(player, StorageTier.IRON));
		run(context, world, player -> player.level().setBlockAndUpdate(POS, Blocks.AIR.defaultBlockState()));

		open(context, "advancements_done");
		world.getServer().runCommand("clear @p");
		world.getServer().runCommand("kill @e[type=item]");
	}

	/** The first action must not reach the goal, the second one must. */
	private static void step(ClientGameTestContext context, TestSingleplayerContext world, String goal, Consumer<ServerPlayer> tooLittle, Consumer<ServerPlayer> enough) {
		check(GOALS.contains(goal), "unknown goal " + goal);
		run(context, world, tooLittle);
		run(context, world, player -> check(!isDone(player, goal), goal + " was reached too early"));
		run(context, world, enough);
		run(context, world, player -> check(isDone(player, goal), goal + " was not reached"));
	}

	private static void run(ClientGameTestContext context, TestSingleplayerContext world, Consumer<ServerPlayer> action) {
		world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst()));
		// Changes of the inventory are only noticed in the next tick.
		context.waitTicks(3);
	}

	private static void open(ClientGameTestContext context, String picture) {
		context.runOnClient(minecraft -> {
			var advancements = minecraft.player.connection.getAdvancements();
			advancements.setSelectedTab(advancements.get(JEHomestead.id("root")), true);
		});
		context.setScreen(() -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
		context.waitTicks(5);
		context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot(picture);
		// The rows below don't fit in the window.
		context.getInput().scroll(-6);
		context.waitTicks(2);
		context.takeScreenshot(picture + "_below");
		context.setScreen(() -> null);
	}

	private static AdvancementHolder holder(ServerPlayer player, String goal) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(JEHomestead.id(goal));
		check(holder != null, goal + " does not exist");
		return holder;
	}

	private static boolean isDone(ServerPlayer player, String goal) {
		return player.getAdvancements().getOrStartProgress(holder(player, goal)).isDone();
	}

	private static void give(ServerPlayer player, Item item) {
		player.getInventory().add(new ItemStack(item));
	}

	private static void board(ServerPlayer player, ItemStack food) {
		player.level().setBlockAndUpdate(POS, ModBlocks.CUTTING_BOARD.defaultBlockState());
		((FoodBlockEntity) player.level().getBlockEntity(POS)).setFood(food);
	}

	private static void use(ServerPlayer player, ItemStack mainHand, ItemStack offHand) {
		player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
		player.setItemInHand(InteractionHand.OFF_HAND, offHand);
		player.gameMode.useItemOn(player, player.level(), mainHand, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(POS), Direction.UP, POS, false));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
	}

	private static void sneakUse(ServerPlayer player, StorageTier tier) {
		player.setShiftKeyDown(true);
		use(player, new ItemStack(Chests.of(tier).upgrade()), ItemStack.EMPTY);
		player.setShiftKeyDown(false);
	}

	private static void craft(ServerPlayer player, String recipe) {
		player.triggerRecipeCrafted(player.level().getServer().getRecipeManager()
				.byKey(ResourceKey.create(Registries.RECIPE, JEHomestead.id(recipe))).orElseThrow(), List.of());
	}

	private static void eat(ServerPlayer player, Item item) {
		new ItemStack(item).finishUsingItem(player.level(), player);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
