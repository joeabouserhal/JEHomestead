package com.jehomestead.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.CookingStationMenu;
import com.jehomestead.block.Payment;
import com.jehomestead.item.ModItems;
import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A range with a wooden board. The player chooses a dish there, sees what it takes, and gets it at once. */
public class CookingStationScreen extends RecipeScreen<CookingStationMenu> {
	private static final String KEY = "jehomestead.cooking_station.";
	private static final Identifier SLOT = sprite("slot");
	private static final Identifier MARK = sprite("missing");
	private static final Identifier TAB = sprite("tab");
	private static final Identifier TAB_OPEN = sprite("tab_open");
	private static final int ITEM = 16;
	private static final int SLOT_SIZE = 18;
	/** On the board, tools/cooking_art.py draws what belongs to these places. */
	public static final int TAB_X = 7;
	public static final int TAB_Y = 17;
	public static final int TAB_DISTANCE = 18;
	private static final int TAB_WIDTH = 18;
	private static final int TAB_HEIGHT = 21;
	private static final int LIST_X = 8;
	private static final int LIST_Y = 40;
	private static final int COLUMNS = 10;
	private static final int NAME_Y = 83;
	public static final int INGREDIENTS_X = 8;
	public static final int INGREDIENTS_Y = 94;
	public static final int BUTTON_X = 119;
	public static final int BUTTON_Y = 93;
	private static final int BUTTON_WIDTH = 50;
	private static final int BUTTON_HEIGHT = 18;
	/** Behind and over a missing ingredient. */
	private static final int MISSING = 0xB0A82C22;
	private static final int MISSING_ITEM = 0x50A82C22;
	private static final int MARK_WIDTH = 5;
	private static final int MARK_HEIGHT = 7;
	/** Over a tab that the mouse or the keyboard is on. */
	private static final int HIGHLIGHT = 0x50FFFFFF;

	private final KitchenHints.Hint hint = new KitchenHints.Hint();
	private Button button;

	public CookingStationScreen(CookingStationMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, BatchRecipe.Kind.COOKING, CookingStationMenu.INVENTORY_TOP, LIST_X, LIST_Y, COLUMNS);
		titleColor = LIGHT_TEXT;
		titleLabelY = 6;
	}

	private static Identifier sprite(String name) {
		return JEHomestead.id("container/cooking_station/" + name);
	}

	@Override
	protected void init() {
		super.init();
		button = addRenderableWidget(Button.builder(Component.translatable(KEY + "make"),
				pressed -> press(minecraft.hasShiftDown() ? CookingStationMenu.MAKE_ALL : CookingStationMenu.MAKE))
				.bounds(leftPos + BUTTON_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
		updateButton();
	}

	@Override
	protected ItemStack icon(BatchRecipe.Tab tab, BatchRecipe first) {
		return switch (tab) {
			case BOWLS -> new ItemStack(ModItems.CAESAR_SALAD);
			case SIDES -> new ItemStack(ModItems.FRIES);
			case MEATS -> new ItemStack(Items.COOKED_BEEF);
			case CREPES -> new ItemStack(ModItems.ICE_CREAMS.getFirst().crepe());
			case ICE_CREAM -> new ItemStack(ModItems.ICE_CREAMS.getFirst().scoop());
			default -> super.icon(tab, first);
		};
	}

	@Override
	protected void addTab(int index, Component name, ItemStack icon, Runnable open, BooleanSupplier isOpen) {
		addRenderableWidget(new Tab(leftPos + TAB_X + index * TAB_DISTANCE, topPos + TAB_Y, name, icon, open, isOpen));
	}

	private void updateButton() {
		button.active = menu.canMake();
		hint.show(button, button.active ? Component.translatable(KEY + "make_all") : KitchenHints.missing(menu, minecraft.player));
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		updateButton();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);

		if (!menu.getRecipes().isEmpty()) {
			dish(graphics, recipe(menu.getChosen()));
		}
	}

	/** Its name, and what it will be made from. Missing ingredients are red, as in vanilla's recipe book, and have a mark for those who can't tell the color. */
	private void dish(GuiGraphicsExtractor graphics, BatchRecipe recipe) {
		graphics.text(font, recipe.result().create().getHoverName(), leftPos + INGREDIENTS_X, topPos + NAME_Y, LIGHT_TEXT, false);

		for (int i = 0; i < recipe.ingredients().size(); i++) {
			BatchRecipe.Portion portion = recipe.ingredients().get(i);
			int left = INGREDIENTS_X + i * SLOT_SIZE;
			int x = leftPos + left;
			int y = topPos + INGREDIENTS_Y;
			// When any of several items will do, they take turns. A data pack can leave none.
			List<ItemStack> stacks = portion.stacks();
			ItemStack needed = stacks.isEmpty() ? ItemStack.EMPTY : stacks.get((int) (Util.getMillis() / 1000 % stacks.size()));
			Optional<ItemStack> choice = minecraft.player.hasInfiniteMaterials() ? Optional.of(needed) : Payment.choice(minecraft.player.getInventory(), portion);
			ItemStack shown = choice.orElse(needed);
			graphics.blitSprite(GuiPipeline.TEXTURED, SLOT, x - 1, y - 1, SLOT_SIZE, SLOT_SIZE);

			if (choice.isEmpty()) {
				graphics.fill(x, y, x + ITEM, y + ITEM, MISSING);
			}

			graphics.item(shown, x, y);

			if (choice.isEmpty()) {
				graphics.fill(x, y, x + ITEM, y + ITEM, MISSING_ITEM);
			}

			graphics.itemDecorations(font, shown, x, y);

			if (choice.isEmpty()) {
				// In the upper right corner, away from the count.
				graphics.blitSprite(GuiPipeline.TEXTURED, MARK, x + ITEM - MARK_WIDTH + 1, y - 1, MARK_WIDTH, MARK_HEIGHT);
			}

			if (!shown.isEmpty() && isHovering(left, INGREDIENTS_Y, ITEM, ITEM, graphics.mouseX(), graphics.mouseY())) {
				graphics.setComponentTooltipForNextFrame(font, tooltip(portion, needed, shown, choice.isEmpty()), graphics.mouseX(), graphics.mouseY());
			}
		}
	}

	/** What is used, how much is there if that isn't enough, and what else will do. */
	private List<Component> tooltip(BatchRecipe.Portion portion, ItemStack needed, ItemStack shown, boolean missing) {
		List<Component> lines = new ArrayList<>(List.of(shown.getHoverName()));

		if (missing) {
			lines.add(Component.translatable(KEY + "missing", Payment.owned(minecraft.player.getInventory(), portion), portion.count()).withStyle(ChatFormatting.RED));
		}

		if (!portion.ingredient().test(shown)) {
			lines.add(other(needed));
		}

		portion.substitutes().forEach(substitute -> substitute.stacks(portion.count()).stream().filter(stack -> !stack.is(shown.getItem()))
				.forEach(stack -> lines.add(other(stack))));
		return lines;
	}

	private static Component other(ItemStack stack) {
		return Component.translatable(KEY + "or", stack.getCount(), stack.getHoverName()).withStyle(ChatFormatting.GRAY);
	}

	/** At the upper edge of the board. */
	private static class Tab extends Button.Plain {
		private final ItemStack icon;
		private final BooleanSupplier isOpen;

		Tab(int x, int y, Component name, ItemStack icon, Runnable open, BooleanSupplier isOpen) {
			super(x, y, TAB_WIDTH, TAB_HEIGHT, name, pressed -> open.run(), DEFAULT_NARRATION);
			this.icon = icon;
			this.isOpen = isOpen;
			setTooltip(Tooltip.create(name));
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			boolean opened = isOpen.getAsBoolean();
			graphics.blitSprite(GuiPipeline.TEXTURED, opened ? TAB_OPEN : TAB, getX(), getY(), TAB_WIDTH, TAB_HEIGHT);

			if (isHighlighted()) {
				graphics.fill(getX() + 1, getY() + 2, getRight() - 1, getBottom() - 1, HIGHLIGHT);
			}

			graphics.item(icon, getX() + 1, getY() + (opened ? 3 : 4));
		}
	}
}
