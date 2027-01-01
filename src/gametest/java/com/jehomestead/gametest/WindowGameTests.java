package com.jehomestead.gametest;

import java.util.List;

import com.jehomestead.block.GlassCutterMenu;
import com.jehomestead.block.ModBlocks;
import com.jehomestead.block.PatternedGlass;
import com.jehomestead.block.Trim;
import com.jehomestead.block.WindowDesign;
import com.jehomestead.block.Windows;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class WindowGameTests {
	private static final BlockPos CORNER = new BlockPos(1, 1, 1);

	@GameTest
	public void everyWindowIsComplete(GameTestHelper helper) {
		helper.assertValueEqual(Windows.ALL.size(), 6 * 17 * 2, "number of windows and glass blocks");

		for (Windows.Window window : Windows.ALL) {
			helper.assertTrue(!window.block().getName().getString().startsWith("block."), window.block() + " has no name");
			BlockState state = window.block().defaultBlockState();
			helper.assertTrue(state.getValue(Trim.PROPERTY) == Trim.BLACK, window.block() + " starts with " + state);

			for (Trim trim : Trim.values()) {
				ItemStack cut = Windows.cut(new ItemStack(window.plain()), window.design(), trim);
				helper.assertTrue(cut.is(window.block().asItem()) && Trim.of(cut) == trim, window.block() + " can't be made with " + trim);
				List<ItemStack> drops = Block.getDrops(state.setValue(Trim.PROPERTY, trim), helper.getLevel(), helper.absolutePos(CORNER), null, null, ItemStack.EMPTY);
				helper.assertTrue(drops.size() == 1 && ItemStack.isSameItemSameComponents(drops.getFirst(), cut), window.block() + " with " + trim + " drops " + drops);
			}

			if (window.color() != null) {
				helper.assertValueEqual(((BeaconBeamBlock) window.block()).getColor(), ((BeaconBeamBlock) window.plain()).getColor(), "beam through " + window.block());
			}
		}

		helper.succeed();
	}

	/** From before there were more trims than black and white. */
	@GameTest
	public void oldWindowsKeepTheirFrame(GameTestHelper helper) {
		for (Trim trim : List.of(Trim.BLACK, Trim.WHITE)) {
			CompoundTag saved = new CompoundTag();
			saved.putString("id", "jehomestead:red_rose_window");
			CompoundTag properties = new CompoundTag();
			properties.putString("white_frame", trim == Trim.WHITE ? "true" : "false");
			properties.putString("east", "true");
			saved.put("properties", properties);
			BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, saved);
			helper.assertTrue(state.is(window(Windows.Shape.PANE, WindowDesign.ROSE, DyeColor.RED).block()) && state.getValue(Trim.PROPERTY) == trim
					&& state.getValue(IronBarsBlock.EAST), "read " + state);
		}

		helper.succeed();
	}

	/** Chooses a design once, and cuts panes of two colors with it. */
	@GameTest
	public void cutsPanes(GameTestHelper helper) {
		RecipeGameTests.craft(helper, ModBlocks.GLASS_CUTTER_ITEM, 1, List.of(),
				Items.IRON_INGOT, Items.GLASS, Items.AIR, Items.OAK_PLANKS, Items.CHERRY_PLANKS, Items.AIR, Items.OAK_PLANKS, Items.OAK_PLANKS);
		ServerPlayer player = player(helper);
		Inventory inventory = player.getInventory();
		inventory.setItem(0, new ItemStack(Items.GLASS_PANE, 40));
		inventory.setItem(1, new ItemStack(Items.STAINED_GLASS_PANE.pick(DyeColor.RED), 3));
		inventory.setItem(2, new ItemStack(Items.DIRT, 5));
		GlassCutterMenu menu = open(helper, player);
		helper.assertTrue(menu.stillValid(player), "the menu should stay open");
		int hotbar = 2 + 27;

		click(menu, player, hotbar + 2);
		helper.assertTrue(menu.getGlass().isEmpty(), "only glass fits");
		click(menu, player, hotbar);
		helper.assertValueEqual(menu.getGlass().getCount(), 40, "panes in the cutter");
		helper.assertTrue(result(menu).isEmpty(), "no design is chosen yet");
		helper.assertTrue(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 6), "there are only six designs");
		helper.assertTrue(menu.clickMenuButton(player, WindowDesign.GOTHIC.ordinal()), "Gothic can be chosen");
		helper.assertTrue(result(menu).is(item(WindowDesign.GOTHIC, null)), "a Gothic window, not " + result(menu));

		// One by hand, which leaves the next one in the slot.
		menu.clicked(GlassCutterMenu.RESULT, 0, ContainerInput.PICKUP, player);
		helper.assertTrue(menu.getCarried().is(item(WindowDesign.GOTHIC, null)) && menu.getCarried().getCount() == 1, "holds " + menu.getCarried());
		helper.assertTrue(menu.getGlass().getCount() == 39 && result(menu).getCount() == 1, "one pane is used up");
		menu.setCarried(ItemStack.EMPTY);

		click(menu, player, GlassCutterMenu.RESULT);
		helper.assertValueEqual(inventory.countItem(item(WindowDesign.GOTHIC, null)), 39, "windows from one shift-click");
		helper.assertTrue(menu.getGlass().isEmpty() && result(menu).isEmpty(), "all panes are used up");

		click(menu, player, hotbar + 1);
		helper.assertTrue(result(menu).is(item(WindowDesign.GOTHIC, DyeColor.RED)), "the design stays chosen for red glass, not " + result(menu));
		menu.clickMenuButton(player, WindowDesign.ROSE.ordinal());
		helper.assertTrue(result(menu).is(item(WindowDesign.ROSE, DyeColor.RED)), "a red Rose window, not " + result(menu));

		// With a full inventory, nothing may get lost.
		for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
			inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
		}

		click(menu, player, GlassCutterMenu.RESULT);
		helper.assertTrue(menu.getGlass().getCount() == 3 && result(menu).getCount() == 1, "nothing is cut without room");
		inventory.setItem(4, ItemStack.EMPTY);
		menu.removed(player);
		helper.assertValueEqual(inventory.countItem(Items.STAINED_GLASS_PANE.pick(DyeColor.RED)), 3, "panes given back");
		helper.assertValueEqual(inventory.countItem(item(WindowDesign.ROSE, DyeColor.RED)), 0, "windows given for free");
		helper.setBlock(CORNER, Blocks.AIR);
		helper.assertTrue(!menu.stillValid(player), "the menu should close with the block gone");
		player.discard();
		helper.succeed();
	}

	private static void click(GlassCutterMenu menu, Player player, int slot) {
		menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
	}

	private static ItemStack result(GlassCutterMenu menu) {
		return menu.slots.get(GlassCutterMenu.RESULT).getItem();
	}

	/** Only real players get their glass back. */
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atCenterOf(helper.absolutePos(CORNER)));
		return player;
	}

	private static GlassCutterMenu open(GameTestHelper helper, ServerPlayer player) {
		helper.setBlock(CORNER, ModBlocks.GLASS_CUTTER);
		return (GlassCutterMenu) helper.getBlockState(CORNER).getMenuProvider(helper.getLevel(), helper.absolutePos(CORNER)).createMenu(1, player.getInventory(), player);
	}

	private static void chooseTrim(GlassCutterMenu menu, Player player, Trim trim) {
		if (!menu.clickMenuButton(player, GlassCutterMenu.TRIM_BUTTONS + trim.ordinal())) {
			throw new AssertionError(trim + " can't be chosen");
		}
	}

	private static Windows.Window window(Windows.Shape shape, WindowDesign design, DyeColor color) {
		return Windows.of(shape, design).stream().filter(window -> window.color() == color).findFirst().orElseThrow();
	}

	private static Item item(WindowDesign design, DyeColor color) {
		return window(Windows.Shape.PANE, design, color).block().asItem();
	}

	/** Metal trims take a nugget each, but not from glass that has the trim already, and not in creative mode. */
	@GameTest
	public void trimsCostNuggets(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		Inventory inventory = player.getInventory();
		GlassCutterMenu menu = open(helper, player);
		int hotbar = 2 + 27;
		Windows.Window rose = window(Windows.Shape.BLOCK, WindowDesign.ROSE, DyeColor.RED);
		Windows.Window star = window(Windows.Shape.BLOCK, WindowDesign.STAR, DyeColor.RED);
		inventory.setItem(0, new ItemStack(Items.STAINED_GLASS.pick(DyeColor.RED), 10));
		click(menu, player, hotbar);
		menu.clickMenuButton(player, WindowDesign.ROSE.ordinal());
		chooseTrim(menu, player, Trim.WHITE);
		helper.assertTrue(same(result(menu), rose.with(Trim.WHITE)), "white is free, but got " + result(menu));
		chooseTrim(menu, player, Trim.GOLD);
		helper.assertTrue(result(menu).isEmpty() && menu.isNuggetMissing(), "gold needs a nugget");
		inventory.setItem(20, new ItemStack(Items.COPPER_NUGGET, 1));
		inventory.setItem(21, new ItemStack(Items.GOLD_NUGGET, 4));
		menu.broadcastChanges();
		helper.assertTrue(same(result(menu), rose.with(Trim.GOLD)), "a golden glass block, not " + result(menu));
		click(menu, player, GlassCutterMenu.RESULT);
		helper.assertTrue(count(inventory, rose.with(Trim.GOLD)) == 4 && inventory.countItem(Items.GOLD_NUGGET) == 0 && menu.getGlass().getCount() == 6,
				"four nuggets make four, but there are " + count(inventory, rose.with(Trim.GOLD)));
		chooseTrim(menu, player, Trim.OXIDIZED_COPPER);
		click(menu, player, GlassCutterMenu.RESULT);
		helper.assertTrue(count(inventory, rose.with(Trim.OXIDIZED_COPPER)) == 1 && inventory.countItem(Items.COPPER_NUGGET) == 0, "one in oxidized copper");

		// Back into the cutter: another design in the same trim is free, and the same one is nothing.
		click(menu, player, GlassCutterMenu.GLASS);
		menu.slots.get(GlassCutterMenu.GLASS).set(rose.with(Trim.GOLD));
		chooseTrim(menu, player, Trim.GOLD);
		helper.assertTrue(result(menu).isEmpty() && !menu.isNuggetMissing(), "nothing to change, but got " + result(menu));
		menu.clickMenuButton(player, WindowDesign.STAR.ordinal());
		helper.assertTrue(same(result(menu), star.with(Trim.GOLD)), "the trim is kept for free, but got " + result(menu));
		chooseTrim(menu, player, Trim.BLACK);
		helper.assertTrue(same(result(menu), new ItemStack(star.block())), "a black one without any extra data, not " + result(menu));
		chooseTrim(menu, player, Trim.COPPER);
		helper.assertTrue(result(menu).isEmpty(), "copper needs a nugget");
		player.setGameMode(GameType.CREATIVE);
		menu.broadcastChanges();
		helper.assertTrue(same(result(menu), star.with(Trim.COPPER)), "free in creative mode, but got " + result(menu));
		helper.assertTrue(!menu.clickMenuButton(player, GlassCutterMenu.TRIM_BUTTONS + 5), "there are only five trims");
		menu.removed(player);
		player.discard();
		helper.succeed();
	}

	private static boolean same(ItemStack stack, ItemStack expected) {
		return ItemStack.isSameItemSameComponents(stack, expected);
	}

	private static int count(Inventory inventory, ItemStack stack) {
		return inventory.getNonEquipmentItems().stream().filter(other -> same(other, stack)).mapToInt(ItemStack::getCount).sum();
	}

	/** Glass blocks of the same design and trim are one piece in all directions, whatever their color. Windows and other trims are not. */
	@GameTest
	public void glassBlocksJoin(GameTestHelper helper) {
		BlockState glass = window(Windows.Shape.BLOCK, WindowDesign.GRID, null).block().defaultBlockState();
		BlockState red = window(Windows.Shape.BLOCK, WindowDesign.GRID, DyeColor.RED).block().defaultBlockState();
		helper.assertTrue(PatternedGlass.joins(glass, red), "colors join");
		helper.assertTrue(!PatternedGlass.joins(glass, glass.setValue(Trim.PROPERTY, Trim.GOLD)), "trims don't join");
		helper.assertTrue(!PatternedGlass.joins(glass, window(Windows.Shape.PANE, WindowDesign.GRID, null).block().defaultBlockState()), "windows are thinner");
		helper.assertTrue(!PatternedGlass.joins(glass, window(Windows.Shape.BLOCK, WindowDesign.STAR, null).block().defaultBlockState()), "designs don't join");
		List<BlockPos> cube = BlockPos.betweenClosedStream(CORNER, CORNER.offset(2, 2, 2)).map(BlockPos::immutable).toList();
		cube.forEach(pos -> helper.setBlock(pos, (pos.getX() + pos.getY() + pos.getZ()) % 2 == 0 ? glass : red));
		BlockPos other = CORNER.offset(3, 0, 0);
		helper.setBlock(other, glass.setValue(Trim.PROPERTY, Trim.OXIDIZED_COPPER));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack gold = new ItemStack(Items.GOLD_NUGGET, 2);
		use(helper, player, gold, CORNER.offset(1, 2, 1));
		helper.assertValueEqual(gold.getCount(), 1, "gold nuggets left");
		helper.assertTrue(cube.stream().allMatch(pos -> helper.getBlockState(pos).getValue(Trim.PROPERTY) == Trim.GOLD), "the whole cube should be golden");
		helper.assertTrue(helper.getBlockState(other).getValue(Trim.PROPERTY) == Trim.OXIDIZED_COPPER, "the other trim should stay");

		// A new one keeps its own trim.
		ItemStack part = glass.setValue(Trim.PROPERTY, Trim.COPPER).getBlock().asItem().getDefaultInstance();
		Trim.COPPER.on(part);
		player.setItemInHand(InteractionHand.MAIN_HAND, part);
		part.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, CORNER.offset(0, 2, 0))));
		helper.assertTrue(helper.getBlockState(CORNER.offset(0, 3, 0)).getValue(Trim.PROPERTY) == Trim.COPPER, "placed " + helper.getBlockState(CORNER.offset(0, 3, 0)));
		helper.succeed();
	}

	/** Dyes a window of mixed colors with a bend in it, which must not reach the other window next to it. */
	@GameTest
	public void dyesTheWholeFrame(GameTestHelper helper) {
		List<Windows.Window> grids = Windows.of(Windows.Shape.PANE, WindowDesign.GRID);

		for (int y = 0; y < 3; y++) {
			for (int i = 0; i < 4; i++) {
				helper.setBlock(CORNER.offset(i, y, 0), grids.get(y * 4 + i).block());
				helper.setBlock(CORNER.offset(0, y, i), grids.get(y).block());
			}

			helper.setBlock(CORNER.offset(4, y, 0), Windows.of(WindowDesign.STAR).getFirst().block());
		}

		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack white = new ItemStack(Items.DYE.white(), 5);
		use(helper, player, white, CORNER.offset(3, 2, 0));
		helper.assertValueEqual(white.getCount(), 4, "white dye left");
		checkFrames(helper, true);
		use(helper, player, white, CORNER.offset(0, 0, 3));
		helper.assertValueEqual(white.getCount(), 4, "white dye left when it is white already");

		// A new part keeps its own trim.
		helper.setBlock(CORNER.offset(1, 2, 0), Blocks.AIR);
		ItemStack part = grids.getLast().with(Trim.WHITE);
		player.setItemInHand(InteractionHand.MAIN_HAND, part);
		part.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, CORNER.offset(1, 1, 0))));
		BlockState added = helper.getBlockState(CORNER.offset(1, 2, 0));
		helper.assertTrue(added.is(grids.getLast().block()) && added.getValue(IronBarsBlock.EAST) && added.getValue(IronBarsBlock.WEST), "placed " + added);
		checkFrames(helper, true);

		ItemStack black = new ItemStack(Items.DYE.black(), 1);
		use(helper, player, black, CORNER);
		helper.assertTrue(black.isEmpty(), "the black dye should be used up");
		checkFrames(helper, false);
		helper.succeed();
	}

	private static void checkFrames(GameTestHelper helper, boolean white) {
		for (int y = 0; y < 3; y++) {
			for (int i = 0; i < 4; i++) {
				for (BlockPos pos : List.of(CORNER.offset(i, y, 0), CORNER.offset(0, y, i))) {
					helper.assertTrue(helper.getBlockState(pos).getValue(Trim.PROPERTY) == (white ? Trim.WHITE : Trim.BLACK), pos + " should " + (white ? "" : "not ") + "be white");
				}
			}

			helper.assertTrue(helper.getBlockState(CORNER.offset(4, y, 0)).getValue(Trim.PROPERTY) == Trim.BLACK, "the other window should stay dark");
		}
	}

	private static void use(GameTestHelper helper, Player player, ItemStack stack, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		helper.getBlockState(pos).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper, pos));
	}

	private static BlockHitResult hit(GameTestHelper helper, BlockPos pos) {
		BlockPos absolute = helper.absolutePos(pos);
		return new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false);
	}
}
