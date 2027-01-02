package com.jehomestead.client.picture;

import java.util.List;

import com.jehomestead.picture.FramePackets;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrameEntity;

import org.joml.Matrix3x2fStack;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Changes a picture frame. The screen is such a frame itself, with the sizes on the left and a picture of the result on the right. */
public class PictureFrameScreen extends Screen {
	private static final int BORDER = 8;
	private static final int MARGIN = 10;
	private static final int TITLE = 14;
	private static final int COLUMNS = 3;
	private static final int STEP = SizeButton.SIZE + 2;
	private static final int GAP = 12;
	/** How much room the picture of the frame has. */
	private static final int PICTURE = 96;
	public static final int SIZES_X = BORDER + MARGIN;
	public static final int SIZES_Y = BORDER + MARGIN + TITLE + (PICTURE - COLUMNS * STEP) / 2;
	public static final int WIDTH = SIZES_X + COLUMNS * STEP + GAP + PICTURE + MARGIN + BORDER;
	public static final int HEIGHT = BORDER + MARGIN + TITLE + PICTURE + MARGIN + BORDER;
	private static final int TEXT = 0xFF3A2E22;

	private final PictureFrameEntity frame;
	private final List<FrameSize> sizes;
	private int left;
	private int top;

	private PictureFrameScreen(PictureFrameEntity frame, List<FrameSize> sizes) {
		super(frame.getStyle().item().getDefaultInstance().getHoverName());
		this.frame = frame;
		this.sizes = sizes;
	}

	public static void open(Minecraft minecraft, FramePackets.Open packet) {
		if (minecraft.level != null && minecraft.level.getEntity(packet.frame()) instanceof PictureFrameEntity frame) {
			minecraft.gui.setScreen(new PictureFrameScreen(frame, packet.sizes()));
		}
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;

		for (FrameSize size : FrameSize.values()) {
			int index = size.ordinal();
			addRenderableWidget(new SizeButton(left + SIZES_X + index % COLUMNS * STEP, top + SIZES_Y + index / COLUMNS * STEP, frame.getStyle(), size, sizes.contains(size),
					() -> ClientPlayNetworking.send(new FramePackets.Resize(frame.getId(), size)), () -> frame.getSize() == size));
		}
	}

	@Override
	public void tick() {
		super.tick();

		if (frame.isRemoved() || !minecraft.player.isAlive()) {
			onClose();
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		FrameDrawing.outline(graphics, left, top, WIDTH, HEIGHT);
		FrameDrawing.frame(graphics, frame.getStyle(), left, top, WIDTH, HEIGHT, BORDER);
		graphics.text(font, title, left + (WIDTH - font.width(title)) / 2, top + BORDER + MARGIN - 3, TEXT, false);
		FrameSize size = frame.getSize();
		int block = PICTURE / Math.max(size.width(), size.height());
		int x = left + WIDTH - BORDER - MARGIN - (PICTURE + size.width() * block) / 2;
		int y = top + BORDER + MARGIN + TITLE + (PICTURE - size.height() * block) / 2;
		FrameDrawing.outline(graphics, x, y, size.width() * block, size.height() * block);
		// Drawn in pixels of a block, and then made as large as there is room for.
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(block / 16.0F);
		FrameDrawing.frame(graphics, frame.getStyle(), 0, 0, 16 * size.width(), 16 * size.height(), FrameSize.BORDER);
		pose.popMatrix();
	}

	/** The key for the inventory closes it, like other menus. */
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (minecraft.options.keyInventory.matches(event)) {
			onClose();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}
}
