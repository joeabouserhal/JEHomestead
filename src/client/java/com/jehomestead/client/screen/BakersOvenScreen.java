package com.jehomestead.client.screen;

import java.util.List;
import java.util.function.BooleanSupplier;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.BakersOvenMenu;
import com.jehomestead.block.Payment;
import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/** The worktop with the recipes, and the front of the oven below it. */
public class BakersOvenScreen extends RecipeScreen<BakersOvenMenu> {
	private static final Identifier WINDOW_ON = JEHomestead.id("container/bakers_oven/window_on");
	private static final Identifier PROGRESS = JEHomestead.id("container/bakers_oven/progress");
	private static final Identifier FIRE = Identifier.withDefaultNamespace("container/furnace/lit_progress");
	private static final int WORKTOP_HEIGHT = 80;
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
	private static final int WHITE = 0xFFFFFFFF;
	private static final int ENOUGH = 0xFF404040;
	private static final int MISSING = 0xFFB02020;

	private Button bakeButton;
	private final KitchenHints.Hint hint = new KitchenHints.Hint();
	private KitchenHints.FoodButton window;
	public BakersOvenScreen(BakersOvenMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, BatchRecipe.Kind.BAKING, BakersOvenMenu.INVENTORY_TOP, RECIPES_X, RECIPES_Y, COLUMNS);
	}

	@Override
	protected void extractMaterial(GuiGraphicsExtractor graphics) {
		tile(graphics, "bricks", WORKTOP_HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		bakeButton = addRenderableWidget(Button.builder(Component.translatable(key + "cook"),
				button -> press(minecraft.hasShiftDown() ? BakersOvenMenu.BAKE_ALL : BakersOvenMenu.BAKE))
				.bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		window = addRenderableWidget(new KitchenHints.FoodButton(menu, key, leftPos + WINDOW_X, topPos + WINDOW_Y, WINDOW_WIDTH, WINDOW_HEIGHT,
				button -> press(BakersOvenMenu.GIVE_BACK)));
		updateButtons();
	}

	@Override
	protected void addTab(int index, Component name, ItemStack icon, Runnable open, BooleanSupplier isOpen) {
		addRenderableWidget(new TabButton(leftPos, topPos, index, name, icon, open, isOpen));
	}

	private void updateButtons() {
		bakeButton.active = menu.canBake();
		hint.show(bakeButton, bakeButton.active ? Component.translatable(key + "cook_all") : KitchenHints.problem(menu, minecraft.player));
		window.update();
	}

	/** How long it still takes, or what it waits for. */
	public @Nullable Component getStatus() {
		return KitchenHints.status(menu);
	}

	@Override
	protected void containerTick() {
		super.containerTick();

		updateButtons();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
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

		if (menu.needsFuel()) {
			warn(graphics, BakersOvenMenu.FUEL_X, BakersOvenMenu.FUEL_Y, ITEM, ITEM, KitchenHints.NEEDS_FUEL);
		}

		if (menu.isFull()) {
			warn(graphics, ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, KitchenHints.FULL);
		} else {
			explain(graphics, ARROW_X, ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, getStatus());
		}

		if (menu.getBatches() > 1) {
			Component batches = Component.literal("×" + menu.getBatches());
			graphics.text(font, batches, leftPos + WINDOW_X + WINDOW_WIDTH - 1 - font.width(batches), topPos + WINDOW_Y + 2, WHITE, true);
		}
	}

	/** A picture of what the recipe makes, and what it needs. */
	private void recipe(GuiGraphicsExtractor graphics, BatchRecipe recipe) {
		picture(graphics, recipe.result().create(), PICTURE_X, PICTURE_Y);

		if (isHovering(PICTURE_X, PICTURE_Y, PICTURE_SIZE, PICTURE_SIZE, graphics.mouseX(), graphics.mouseY())) {
			graphics.setTooltipForNextFrame(font, recipe.result().create(), graphics.mouseX(), graphics.mouseY());
		}

		int width = Math.min(COST_WIDTH, COSTS_WIDTH / recipe.ingredients().size());
		// Five in a row need every pixel.
		int saved = width < COST_WIDTH ? 1 : 0;

		for (int i = 0; i < recipe.ingredients().size(); i++) {
			BatchRecipe.Portion portion = recipe.ingredients().get(i);
			int x = COSTS_X - 4 * saved + i * width;
			int owned = minecraft.player.hasInfiniteMaterials() ? portion.count()
					: Math.min(portion.count(), Payment.owned(minecraft.player.getInventory(), portion));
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
