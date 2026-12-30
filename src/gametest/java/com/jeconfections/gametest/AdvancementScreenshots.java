package com.jeconfections.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.jeconfections.JEConfections;
import com.jeconfections.block.FoodBlockEntity;
import com.jeconfections.block.ModBlocks;
import com.jeconfections.item.ModItems;
import com.jeconfections.plant.ModPlants;
import com.jeconfections.plant.Vegetable;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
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
	private static final List<String> GOALS = List.of("root", "cut_food", "serve_food", "full_breakfast", "plant_rice", "sushi", "blend_drink", "all_fruits");

	private AdvancementScreenshots() {
	}

	static void take(ClientGameTestContext context, TestSingleplayerContext world) {
		context.setScreen(() -> null);
		world.getServer().runCommand("gamemode survival @p");
		world.getServer().runCommand("tp @p 0.5 -59 1.7 180 55");
		world.getServer().runCommand("clear @p");
		world.getServer().runCommand("advancement revoke @p everything");
		context.waitTicks(5);

		step(context, world, "root", player -> give(player, Items.WHEAT_SEEDS), player -> give(player, ModPlants.VEGETABLES.getFirst().seeds()));
		run(context, world, player -> check(player.getInventory().countItem(ModItems.GUIDEBOOK) == 1, "the first goal should give one guidebook"));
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
			advancements.setSelectedTab(advancements.get(JEConfections.id("root")), true);
		});
		context.setScreen(() -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
		context.waitTicks(5);
		context.runOnClient(minecraft -> minecraft.gui.toastManager().clear());
		context.waitTicks(1);
		context.takeScreenshot(picture);
		context.setScreen(() -> null);
	}

	private static AdvancementHolder holder(ServerPlayer player, String goal) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(JEConfections.id(goal));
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

	private static void craft(ServerPlayer player, String recipe) {
		player.triggerRecipeCrafted(player.level().getServer().getRecipeManager()
				.byKey(ResourceKey.create(Registries.RECIPE, JEConfections.id(recipe))).orElseThrow(), List.of());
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
