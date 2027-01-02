package com.jehomestead.client.picture;

import java.util.function.IntConsumer;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** From the picture as it is to a few large pixels. */
final class PixelSlider extends AbstractSliderButton {
	private static final int[] STEPS = {PhotoCrop.ORIGINAL, 64, 48, 32, 24, 16, 12, 8};
	/** How many pixels vanilla's blocks have. */
	private static final int VANILLA = 16;

	private final IntConsumer changed;

	PixelSlider(int x, int y, int width, int pixels, IntConsumer changed) {
		super(x, y, width, DEFAULT_HEIGHT, Component.empty(), 0);
		this.changed = changed;
		show(pixels);
	}

	/** Without telling anybody. */
	void show(int pixels) {
		for (int i = 0; i < STEPS.length; i++) {
			if (STEPS[i] == pixels) {
				value = (double) i / (STEPS.length - 1);
			}
		}

		updateMessage();
	}

	private int step() {
		return (int) Math.round(value * (STEPS.length - 1));
	}

	@Override
	protected void setValue(double newValue) {
		int before = step();
		value = Math.round(Math.clamp(newValue, 0, 1) * (STEPS.length - 1)) / (double) (STEPS.length - 1);

		if (step() != before) {
			applyValue();
		}

		updateMessage();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (canChangeValue && (event.isLeft() || event.isRight())) {
			setValue(value + (event.isLeft() ? -1.0 : 1.0) / (STEPS.length - 1));
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	protected void updateMessage() {
		int pixels = STEPS[step()];
		setMessage(pixels == PhotoCrop.ORIGINAL ? Component.translatable("jehomestead.picture_frame.pixels.original")
				: Component.translatable(pixels == VANILLA ? "jehomestead.picture_frame.pixels.vanilla" : "jehomestead.picture_frame.pixels", pixels));
	}

	@Override
	protected void applyValue() {
		changed.accept(STEPS[step()]);
	}
}
