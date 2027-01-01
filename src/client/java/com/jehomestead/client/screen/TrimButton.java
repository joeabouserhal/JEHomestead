package com.jehomestead.client.screen;

import java.util.function.BooleanSupplier;

import com.jehomestead.JEHomestead;
import com.jehomestead.block.Trim;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** Looks like vanilla's buttons in the stonecutter, with a piece of the trim on it. */
final class TrimButton extends Button {
	private static final int OUTLINE = 0xFF2E2112;
	private static final int PIECE = 10;
	private static final int TEXTURE = 16;

	private final Identifier texture;
	private final BooleanSupplier chosen;

	TrimButton(int x, int y, Trim trim, Runnable choose, BooleanSupplier chosen) {
		super(x, y, RecipeButton.WIDTH, RecipeButton.HEIGHT, trim.title(), pressed -> choose.run(), DEFAULT_NARRATION);
		this.chosen = chosen;
		texture = JEHomestead.id("textures/block/window_frame_" + trim.id() + ".png");
		MutableComponent tooltip = trim.title().copy();

		if (trim.nugget() != null) {
			tooltip.append("\n").append(Component.translatable(GlassCutterScreen.NEEDS_KEY, trim.nugget().getDefaultInstance().getHoverName()).withStyle(ChatFormatting.GRAY));
		}

		setTooltip(Tooltip.create(tooltip));
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		graphics.blitSprite(GuiPipeline.TEXTURED, RecipeButton.SPRITES.get(chosen.getAsBoolean(), isHighlighted()), getX(), getY(), width, height);
		int x = getX() + (width - PIECE) / 2;
		int y = getY() + (height - PIECE) / 2;
		graphics.fill(x - 1, y - 1, x + PIECE + 1, y + PIECE + 1, OUTLINE);
		graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, PIECE, PIECE, TEXTURE, TEXTURE, TEXTURE, TEXTURE);
	}
}
