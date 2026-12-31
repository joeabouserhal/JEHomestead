package com.jehomestead.client.screen;

import java.util.List;
import java.util.stream.IntStream;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BakersOvenBlockEntity;
import com.jehomestead.block.BakersOvenMenu;
import com.jehomestead.block.Payment;
import com.jehomestead.recipe.BakingRecipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The worktop with the recipes, the front of the oven below it, and vanilla's own panel for the player's inventory. */
public class BakersOvenScreen extends AbstractContainerScreen<BakersOvenMenu> {
	private static final String KEY = "jehomestead.bakers_oven.";
	private static final Identifier BACKGROUND = JEHomestead.id("textures/gui/container/bakers_oven.png");
	private static final Identifier WINDOW_ON = JEHomestead.id("container/bakers_oven/window_on");
	private static final Identifier PROGRESS = JEHomestead.id("container/bakers_oven/bake_progress");
	private static final Identifier BRICKS = Identifier.withDefaultNamespace("textures/block/bricks.png");
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final Identifier FIRE = Identifier.withDefaultNamespace("container/furnace/lit_progress");
	private static final int WIDTH = 176;
	/** Of the worktop, and with the oven below it. */
	private static final int WORKTOP_HEIGHT = 80;
	private static final int OVEN_HEIGHT = 134;
	/** The upper edge of a chest's screen, and where the inventory starts in it. */
	private static final int CHEST_EDGE = 4;
	private static final int CHEST_INVENTORY = 126;
	private static final int INVENTORY_HEIGHT = 96;
	private static final int TILE = 16;
	private static final int RECIPES_X = 8;
	private static final int RECIPES_Y = 17;
	private static final int COLUMNS = 8;
	private static final int PICTURE_X = 140;
	private static final int PICTURE_Y = 18;
	private static final int PICTURE_SIZE = 32;
	private static final int COSTS_X = 6;
	private static final int COSTS_Y = 58;
	private static final int COSTS_WIDTH = 170;
	private static final int COST_WIDTH = 40;
	private static final int ITEM = 16;
	private static final int WINDOW_X = 37;
	private static final int WINDOW_Y = 86;
	private static final int WINDOW_WIDTH = 44;
	private static final int WINDOW_HEIGHT = 38;
	/** Puts the food on the grate. */
	private static final int BAKING_X = WINDOW_X + 6;
	private static final int BAKING_Y = WINDOW_Y;
	private static final int BUTTON_X = 89;
	private static final int BUTTON_Y = 90;
	private static final int BUTTON_WIDTH = 41;
	private static final int BUTTON_HEIGHT = 16;
	private static final int FIRE_X = BakersOvenMenu.FUEL_X + 1;
	private static final int FIRE_Y = 95;
	private static final int FIRE_SIZE = 14;
	/** The arrow. JEI shows all recipes when it is clicked. */
	public static final int ARROW_X = 98;
	public static final int ARROW_Y = 111;
	public static final int ARROW_WIDTH = 23;
	public static final int ARROW_HEIGHT = 15;
	private static final int ENOUGH = 0xFF404040;
	private static final int MISSING = 0xFFB02020;
	private static final int WHITE = 0xFFFFFFFF;

	private Button bakeButton;
	/** What the buttons show. */
	private int shownRecipe;

	public BakersOvenScreen(BakersOvenMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, BakersOvenMenu.INVENTORY_TOP + CHEST_EDGE + INVENTORY_HEIGHT);
		titleLabelY = 4;
		inventoryLabelY = BakersOvenMenu.INVENTORY_TOP + 6;
	}

	@Override
	protected void init() {
		super.init();
		shownRecipe = menu.getChosen();
		int tab = 0;

		for (BakingRecipe.Tab group : BakingRecipe.Tab.values()) {
			int[] recipes = IntStream.range(0, menu.getRecipes().size()).filter(index -> recipe(index).tab() == group).toArray();

			if (recipes.length == 0) {
				continue;
			}

			boolean open = recipe(shownRecipe).tab() == group;
			addRenderableWidget(new TabButton(leftPos, topPos, tab++, Component.translatable(KEY + group.getSerializedName()),
					recipe(recipes[0]).result().create().copyWithCount(1), () -> choose(open ? menu.getChosen() : recipes[0]), () -> open));

			for (int i = 0; i < recipes.length && open; i++) {
				int recipe = recipes[i];
				addRenderableWidget(RecipeButton.create(recipe(recipe).result().create(), leftPos + RECIPES_X, topPos + RECIPES_Y, i, COLUMNS,
						() -> choose(recipe), () -> menu.getChosen() == recipe));
			}
		}

		bakeButton = addRenderableWidget(Button.builder(Component.translatable(KEY + "bake"),
				button -> press(minecraft.hasShiftDown() ? BakersOvenMenu.BAKE_ALL : BakersOvenMenu.BAKE))
				.bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)
				.tooltip(Tooltip.create(Component.translatable(KEY + "bake_all"))).build());
		bakeButton.active = menu.canBake();
	}

	private BakingRecipe recipe(int index) {
		return menu.getRecipes().get(index).value();
	}

	private void choose(int recipe) {
		if (menu.clickMenuButton(minecraft.player, recipe)) {
			press(recipe);
		}
	}

	private void press(int button) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
	}

	@Override
	protected void containerTick() {
		super.containerTick();

		if (menu.getChosen() != shownRecipe) {
			rebuildWidgets();
		}

		bakeButton.active = menu.canBake();
	}

	/** A click on the food in the oven takes back what hasn't started yet. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (isOverWindow(event.x(), event.y()) && !menu.getBaking().isEmpty()) {
			press(BakersOvenMenu.GIVE_BACK);
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	private boolean isOverWindow(double x, double y) {
		return isHovering(WINDOW_X, WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT, x, y);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);

		// The bricks are the block's own, so that resource packs change them too.
		for (int y = WORKTOP_HEIGHT; y < OVEN_HEIGHT; y += TILE) {
			for (int x = 0; x < WIDTH; x += TILE) {
				graphics.blit(GuiPipeline.TEXTURED, BRICKS, leftPos + x, topPos + y, 0, 0, TILE, Math.min(TILE, OVEN_HEIGHT - y), TILE, TILE);
			}
		}

		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, WIDTH, OVEN_HEIGHT, 256, 256);
		int inventoryTop = topPos + BakersOvenMenu.INVENTORY_TOP;
		graphics.blit(GuiPipeline.TEXTURED, CHEST, leftPos, inventoryTop, 0, 0, WIDTH, CHEST_EDGE, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, leftPos, inventoryTop + CHEST_EDGE, 0, CHEST_INVENTORY, WIDTH, INVENTORY_HEIGHT, 256, 256);
		oven(graphics);

		if (!menu.getRecipes().isEmpty()) {
			recipe(graphics, recipe(menu.getChosen()));
		}
	}

	/** The fire, what is baking, and how far it is. */
	private void oven(GuiGraphicsExtractor graphics) {
		float fire = menu.getFire();

		if (fire > 0) {
			int height = Mth.ceil(fire * (FIRE_SIZE - 1)) + 1;
			int hidden = FIRE_SIZE - height;
			graphics.blitSprite(GuiPipeline.TEXTURED, FIRE, FIRE_SIZE, FIRE_SIZE, 0, hidden, leftPos + FIRE_X, topPos + FIRE_Y + hidden, FIRE_SIZE, height);
			graphics.blitSprite(GuiPipeline.TEXTURED, WINDOW_ON, leftPos + WINDOW_X, topPos + WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT);
		}

		int filled = Mth.ceil(menu.getProgress() * ARROW_WIDTH);
		ItemStack baking = menu.getBaking();

		if (filled > 0) {
			graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, leftPos + ARROW_X, topPos + ARROW_Y, filled, ARROW_HEIGHT);
		}

		if (baking.isEmpty()) {
			return;
		}

		picture(graphics, baking, BAKING_X, BAKING_Y);

		if (menu.getBatches() > 1) {
			Component batches = Component.literal("×" + menu.getBatches());
			graphics.text(font, batches, leftPos + WINDOW_X + WINDOW_WIDTH - 1 - font.width(batches), topPos + WINDOW_Y + 2, WHITE, true);
		}

		if (isOverWindow(graphics.mouseX(), graphics.mouseY())) {
			graphics.setComponentTooltipForNextFrame(font, List.of(baking.getHoverName(),
					Component.translatable(KEY + "batches", menu.getBatches(), BakersOvenBlockEntity.MAX_BATCHES).withStyle(ChatFormatting.GRAY),
					Component.translatable(KEY + "give_back").withStyle(ChatFormatting.GRAY)), graphics.mouseX(), graphics.mouseY());
		}
	}

	/** A picture of what the recipe makes, and what it needs. */
	private void recipe(GuiGraphicsExtractor graphics, BakingRecipe recipe) {
		picture(graphics, recipe.result().create(), PICTURE_X, PICTURE_Y);

		if (isHovering(PICTURE_X, PICTURE_Y, PICTURE_SIZE, PICTURE_SIZE, graphics.mouseX(), graphics.mouseY())) {
			graphics.setTooltipForNextFrame(font, recipe.result().create(), graphics.mouseX(), graphics.mouseY());
		}

		int width = Math.min(COST_WIDTH, COSTS_WIDTH / recipe.ingredients().size());
		// Five in a row need every pixel.
		int saved = width < COST_WIDTH ? 1 : 0;

		for (int i = 0; i < recipe.ingredients().size(); i++) {
			BakingRecipe.Portion portion = recipe.ingredients().get(i);
			int x = COSTS_X - 4 * saved + i * width;
			int owned = minecraft.player.hasInfiniteMaterials() ? portion.count()
					: Math.min(portion.count(), Payment.owned(minecraft.player.getInventory(), portion.ingredient()));
			// When any of several items will do, they take turns.
			List<ItemStack> stacks = portion.stacks();
			// A data pack can leave none.
			ItemStack shown = stacks.isEmpty() ? ItemStack.EMPTY : stacks.get((int) (Util.getMillis() / 1000 % stacks.size())).copyWithCount(1);
			graphics.item(shown, leftPos + x, topPos + COSTS_Y);
			graphics.text(font, Component.literal(owned + "/" + portion.count()), leftPos + x + ITEM + 1 - saved, topPos + COSTS_Y + 5,
					owned < portion.count() ? MISSING : ENOUGH, false);

			if (!shown.isEmpty() && isHovering(x, COSTS_Y, ITEM, ITEM, graphics.mouseX(), graphics.mouseY())) {
				graphics.setTooltipForNextFrame(font, shown, graphics.mouseX(), graphics.mouseY());
			}
		}
	}

	/** Twice as large as in a slot. */
	private void picture(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(leftPos + x, topPos + y);
		graphics.pose().scale(2);
		graphics.item(stack, 0, 0);
		graphics.pose().popMatrix();
	}
}
