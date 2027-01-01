package com.jehomestead.client.screen;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.StoveBlockEntity;
import com.jehomestead.block.StoveMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import org.jspecify.annotations.Nullable;

/** The stove from above. */
public class StoveScreen extends StationScreen<StoveMenu> {
	private static final Identifier FIRE = Identifier.withDefaultNamespace("container/smoker/lit_progress");
	private static final Identifier PROGRESS = JEHomestead.id("container/stove/cook_progress");
	private static final Identifier BURNER = JEHomestead.id("container/stove/burner_on");
	private static final int FIRE_X = StoveMenu.FUEL_X + 1;
	private static final int FIRE_Y = 31;
	private static final int FIRE_SIZE = 14;
	private static final int BURNER_SIZE = 28;
	private static final int ITEM = 16;
	/** The arrows. JEI shows all recipes when they are clicked. */
	public static final int ARROWS_X = StoveMenu.BURNERS_X + 3;
	public static final int ARROWS_Y = 49;
	public static final int ARROW_WIDTH = 11;
	public static final int ARROW_HEIGHT = 9;

	public StoveScreen(StoveMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "stove", StoveMenu.INVENTORY_TOP);
	}

	/** How long the food on a burner still takes, or that there is no room for it. */
	public @Nullable Component getStatus(int burner) {
		return menu.isFull(burner) ? KitchenHints.FULL : KitchenHints.timeLeft(menu.getTicksLeft(burner));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		float fire = menu.getFire();

		if (fire > 0) {
			int height = Mth.ceil(fire * (FIRE_SIZE - 1)) + 1;
			int hidden = FIRE_SIZE - height;
			graphics.blitSprite(GuiPipeline.TEXTURED, FIRE, FIRE_SIZE, FIRE_SIZE, 0, hidden, leftPos + FIRE_X, topPos + FIRE_Y + hidden, FIRE_SIZE, height);
		}

		if (menu.needsFuel()) {
			warn(graphics, StoveMenu.FUEL_X, StoveMenu.RESULTS_Y, ITEM, ITEM, KitchenHints.NEEDS_FUEL);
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

			int arrow = ARROWS_X + burner * StoveMenu.BURNER_DISTANCE;

			if (menu.isFull(burner)) {
				warn(graphics, arrow, ARROWS_Y, ARROW_WIDTH, ARROW_HEIGHT, KitchenHints.FULL);
			} else {
				explain(graphics, arrow, ARROWS_Y, ARROW_WIDTH, ARROW_HEIGHT, getStatus(burner));
			}
		}
	}
}
