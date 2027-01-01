package com.jehomestead.client.screen;

import java.util.List;
import java.util.stream.Collectors;

import com.jehomestead.block.BakersOvenBlockEntity;
import com.jehomestead.block.BakersOvenMenu;
import com.jehomestead.block.Payment;
import com.jehomestead.block.RecipeMenu;
import com.jehomestead.recipe.BatchRecipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.jspecify.annotations.Nullable;

/** What the screens of the baker's oven, the cooking station and the stove say about what is going on. */
final class KitchenHints {
	private static final String KEY = "jehomestead.kitchen.";
	static final Component NEEDS_FUEL = Component.translatable(KEY + "needs_fuel");
	static final Component FULL = Component.translatable(KEY + "full");

	private KitchenHints() {
	}

	/** In minutes and seconds, or nothing if it isn't getting on. */
	static @Nullable Component timeLeft(int ticks) {
		int seconds = Math.ceilDiv(ticks, 20);
		return ticks <= 0 ? null : Component.translatable(KEY + "time_left", "%d:%02d".formatted(seconds / 60, seconds % 60));
	}

	/** How long everything still takes, or what it waits for. */
	static @Nullable Component status(BakersOvenMenu menu) {
		return menu.isFull() ? FULL : menu.needsFuel() ? NEEDS_FUEL : timeLeft(menu.getTicksLeft());
	}

	/** Why the chosen recipe can't go into the oven now. */
	static Component problem(BakersOvenMenu menu, Player player) {
		if (menu.getRecipes().isEmpty() || !menu.canPay(menu.getChosen())) {
			return missing(menu, player);
		}

		return menu.isBusy() ? Component.translatable(KEY + "busy", menu.getBaking().getHoverName()) : Component.translatable(KEY + "line_full", BakersOvenBlockEntity.MAX_BATCHES);
	}

	/** Which ingredients of the chosen recipe the player doesn't have enough of. */
	static Component missing(RecipeMenu menu, Player player) {
		if (menu.getRecipes().isEmpty()) {
			return Component.empty();
		}

		BatchRecipe recipe = menu.getRecipes().get(menu.getChosen()).value();
		List<BatchRecipe.Portion> missing = Payment.missing(player.getInventory(), recipe);
		// Two ingredients can need the same item, and then each alone looks fine.
		return Component.translatable(KEY + "missing", (missing.isEmpty() ? recipe.ingredients() : missing).stream()
				.flatMap(portion -> portion.stacks().stream().limit(1)).map(stack -> stack.getHoverName().getString()).collect(Collectors.joining(", ")));
	}

	/** Changes a tooltip only when it says something else, so that the narrator doesn't start over. */
	static final class Hint {
		private @Nullable Button button;
		private @Nullable Component shown;

		void show(Button button, Component text) {
			if (this.button != button || !text.equals(shown)) {
				this.button = button;
				shown = text;
				button.setTooltip(Tooltip.create(text));
			}
		}
	}

	/** Lies over the food in the oven. A click takes back what hasn't started yet. */
	static final class FoodButton extends Button.Plain {
		private static final int OUTLINE = 0xFFFFFFFF;

		private final BakersOvenMenu menu;
		private final String key;
		private final Hint hint = new Hint();

		FoodButton(BakersOvenMenu menu, String key, int x, int y, int width, int height, OnPress giveBack) {
			super(x, y, width, height, Component.empty(), giveBack, DEFAULT_NARRATION);
			this.menu = menu;
			this.key = key;
			update();
		}

		void update() {
			ItemStack food = menu.getBaking();
			visible = !food.isEmpty();

			if (!visible) {
				return;
			}

			setMessage(food.getHoverName());
			MutableComponent text = Component.empty().append(food.getHoverName());
			Component status = status(menu);
			line(text, Component.translatable(key + "batches", menu.getBatches(), BakersOvenBlockEntity.MAX_BATCHES));

			if (status != null) {
				line(text, status);
			}

			if (menu.getBatches() > 1 || menu.getProgress() == 0) {
				line(text, Component.translatable(key + "give_back"));
			}

			hint.show(this, text);
		}

		private static void line(MutableComponent text, Component line) {
			text.append("\n").append(line.copy().withStyle(ChatFormatting.GRAY));
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics) {
			if (isHighlighted()) {
				graphics.fill(getX(), getY(), getRight(), getY() + 1, OUTLINE);
				graphics.fill(getX(), getBottom() - 1, getRight(), getBottom(), OUTLINE);
				graphics.fill(getX(), getY() + 1, getX() + 1, getBottom() - 1, OUTLINE);
				graphics.fill(getRight() - 1, getY() + 1, getRight(), getBottom() - 1, OUTLINE);
			}
		}
	}
}
