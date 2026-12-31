package com.jehomestead.client.screen;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.StoveBlockEntity;
import com.jehomestead.block.StoveMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/** The stove from above, with vanilla's own panel for the player's inventory below it. */
public class StoveScreen extends AbstractContainerScreen<StoveMenu> {
	private static final Identifier BACKGROUND = JEHomestead.id("textures/gui/container/stove.png");
	private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
	private static final Identifier FIRE = Identifier.withDefaultNamespace("container/smoker/lit_progress");
	private static final Identifier PROGRESS = JEHomestead.id("container/stove/cook_progress");
	private static final Identifier BURNER = JEHomestead.id("container/stove/burner_on");
	private static final int WIDTH = 176;
	private static final int STOVE_HEIGHT = 84;
	/** The upper edge of a chest's screen, and where the inventory starts in it. */
	private static final int CHEST_EDGE = 4;
	private static final int CHEST_INVENTORY = 126;
	private static final int INVENTORY_HEIGHT = 96;
	private static final int FIRE_X = StoveMenu.FUEL_X + 1;
	private static final int FIRE_Y = 31;
	private static final int FIRE_SIZE = 14;
	private static final int BURNER_SIZE = 28;
	/** The arrows. JEI shows all recipes when they are clicked. */
	public static final int ARROWS_X = StoveMenu.BURNERS_X + 3;
	public static final int ARROWS_Y = 49;
	public static final int ARROW_WIDTH = 11;
	public static final int ARROW_HEIGHT = 9;

	public StoveScreen(StoveMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, WIDTH, StoveMenu.INVENTORY_TOP + CHEST_EDGE + INVENTORY_HEIGHT);
		titleLabelY = 4;
		inventoryLabelY = StoveMenu.INVENTORY_TOP + 6;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		int inventoryTop = topPos + StoveMenu.INVENTORY_TOP;
		graphics.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, WIDTH, STOVE_HEIGHT, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, leftPos, inventoryTop, 0, 0, WIDTH, CHEST_EDGE, 256, 256);
		graphics.blit(GuiPipeline.TEXTURED, CHEST, leftPos, inventoryTop + CHEST_EDGE, 0, CHEST_INVENTORY, WIDTH, INVENTORY_HEIGHT, 256, 256);
		float fire = menu.getFire();

		if (fire > 0) {
			int height = Mth.ceil(fire * (FIRE_SIZE - 1)) + 1;
			int hidden = FIRE_SIZE - height;
			graphics.blitSprite(GuiPipeline.TEXTURED, FIRE, FIRE_SIZE, FIRE_SIZE, 0, hidden, leftPos + FIRE_X, topPos + FIRE_Y + hidden, FIRE_SIZE, height);
		}

		for (int burner = 0; burner < StoveBlockEntity.BURNERS; burner++) {
			int x = leftPos + StoveMenu.BURNERS_X + burner * StoveMenu.BURNER_DISTANCE;
			int height = Mth.ceil(menu.getProgress(burner) * ARROW_HEIGHT);

			if (height > 0) {
				graphics.blitSprite(GuiPipeline.TEXTURED, PROGRESS, ARROW_WIDTH, ARROW_HEIGHT, 0, 0, x + 3, topPos + ARROWS_Y, ARROW_WIDTH, height);

				if (fire > 0) {
					graphics.blitSprite(GuiPipeline.TEXTURED, BURNER, x - 6, topPos + StoveMenu.BURNERS_Y - 6, BURNER_SIZE, BURNER_SIZE);
				}
			}
		}
	}
}
