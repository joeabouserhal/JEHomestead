package com.jehomestead.client.picture;

import java.nio.file.Path;
import java.util.List;

import com.jehomestead.picture.FramePackets;
import com.jehomestead.picture.FrameSize;
import com.jehomestead.picture.PictureFrameEntity;
import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Changes a picture frame: its size on the left, and the photo on the right. The screen is such a frame itself. Nothing happens before the player is done. */
public class PictureFrameScreen extends Screen implements PhotoView.Content {
	private static final String ENDINGS = "png;jpg;jpeg;bmp;gif";
	private static final int BORDER = 8;
	private static final int MARGIN = 8;
	private static final int TITLE = 12;
	private static final int COLUMNS = 3;
	private static final int STEP = SizeButton.SIZE + 2;
	private static final int GAP = 10;
	private static final int ROW = Button.DEFAULT_HEIGHT + 4;
	/** How much room the picture of the frame has. */
	private static final int PICTURE = 112;
	private static final int LINE = 10;
	private static final int TEXT = 0xFF3A2E22;
	private static final int QUIET_TEXT = 0xFF7A6A56;
	private static final int ERROR_TEXT = 0xFFA02818;
	public static final int LEFT = BORDER + MARGIN;
	public static final int TOP = BORDER + MARGIN + TITLE;
	private static final int SIZES_WIDTH = COLUMNS * STEP - 2;
	public static final int PICTURE_X = LEFT + SIZES_WIDTH + GAP;
	private static final int CONTENT = SIZES_WIDTH + GAP + PICTURE;
	public static final int WIDTH = CONTENT + 2 * LEFT;
	private static final int TEXT_Y = TOP + PICTURE + 4;
	public static final int SLIDER_Y = TEXT_Y + 2 * LINE + 2;
	public static final int DONE_Y = SLIDER_Y + ROW;
	public static final int HEIGHT = DONE_Y + Button.DEFAULT_HEIGHT + MARGIN + BORDER;

	private final PictureFrameEntity frame;
	private final List<FrameSize> sizes;
	private final boolean uploads;
	private final PhotoEditor editor;
	private FrameSize size;
	/** The one that is in the frame already. */
	private String photo;
	private int left;
	private int top;
	private @Nullable PixelSlider slider;
	private @Nullable Button remove;
	private @Nullable Button done;

	private PictureFrameScreen(Minecraft minecraft, PictureFrameEntity frame, FramePackets.Open packet) {
		super(frame.getStyle().item().getDefaultInstance().getHoverName());
		this.frame = frame;
		sizes = packet.sizes();
		uploads = packet.uploads();
		size = frame.getSize();
		photo = frame.getPhoto();
		editor = new PhotoEditor(minecraft, size, uploads ? photo : "");
	}

	public static void open(Minecraft minecraft, FramePackets.Open packet) {
		if (minecraft.level != null && minecraft.level.getEntity(packet.frame()) instanceof PictureFrameEntity frame) {
			minecraft.gui.setScreen(new PictureFrameScreen(minecraft, frame, packet));
		}
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;

		for (FrameSize choice : FrameSize.values()) {
			int index = choice.ordinal();
			addRenderableWidget(new SizeButton(left + LEFT + index % COLUMNS * STEP, top + TOP + index / COLUMNS * STEP, frame.getStyle(), choice, sizes.contains(choice),
					() -> resize(choice), () -> size == choice));
		}

		addRenderableWidget(Button.builder(Component.translatable("jehomestead.picture_frame.choose"), button -> choose())
				.bounds(left + LEFT, top + TOP + PICTURE - Button.DEFAULT_HEIGHT, SIZES_WIDTH, Button.DEFAULT_HEIGHT).build()).active = uploads;
		addRenderableWidget(new PhotoView(left + PICTURE_X, top + TOP, PICTURE, frame.getStyle(), this));
		slider = addRenderableWidget(new PixelSlider(left + LEFT, top + SLIDER_Y, CONTENT, editor.crop().pixels(), editor::setPixels));
		int half = (CONTENT - 4) / 2;
		remove = addRenderableWidget(Button.builder(Component.translatable("jehomestead.picture_frame.remove"), button -> remove())
				.bounds(left + LEFT, top + DONE_Y, half, Button.DEFAULT_HEIGHT).build());
		done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> finish())
				.bounds(left + LEFT + CONTENT - half, top + DONE_Y, half, Button.DEFAULT_HEIGHT).build());
		updateButtons();
	}

	private void updateButtons() {
		slider.active = editor.hasPicture();
		remove.active = editor.hasPicture() || !photo.isEmpty();
		done.active = !editor.isBusy();

		if (!slider.isFocused()) {
			slider.show(editor.crop().pixels());
		}
	}

	private void resize(FrameSize size) {
		this.size = size;
		editor.setSize(size);
	}

	private void choose() {
		FilePicker.choose(minecraft, Component.translatable("jehomestead.picture_frame.files"), ENDINGS, editor::read, editor::noWindow);
	}

	/** Dropping a file onto the game is the same as choosing it. */
	@Override
	public void onFilesDrop(List<Path> files) {
		if (uploads && !files.isEmpty()) {
			editor.read(files.getFirst());
		}
	}

	private void remove() {
		editor.clear();
		photo = "";
	}

	private void finish() {
		boolean made = editor.isEdited() && editor.made() != null && !editor.madeName().equals(frame.getPhoto());
		boolean removed = !editor.hasPicture() && photo.isEmpty() && !frame.getPhoto().isEmpty();

		if (made || removed || size != frame.getSize()) {
			ClientPlayNetworking.send(new FramePackets.Change(frame.getId(), size, !made && !removed, made ? editor.made() : new byte[0]));
		}

		if (made) {
			editor.remember();
		}

		onClose();
	}

	@Override
	public FrameSize size() {
		return size;
	}

	@Override
	public @Nullable PhotoTexture photo() {
		return editor.hasPicture() && editor.preview() != null ? editor.preview() : Photos.isHidden(frame) ? null : Photos.get(photo);
	}

	@Override
	public boolean canMove() {
		return editor.hasPicture();
	}

	@Override
	public void move(double right, double down) {
		editor.move(right, down);
	}

	@Override
	public void zoom(double factor) {
		editor.zoom(factor);
	}

	@Override
	public void tick() {
		super.tick();

		if (frame.isRemoved() || !minecraft.player.isAlive()) {
			onClose();
		}
	}

	@Override
	public void removed() {
		editor.close();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		updateButtons();
		FrameDrawing.outline(graphics, left, top, WIDTH, HEIGHT);
		FrameDrawing.frame(graphics, frame.getStyle(), left, top, WIDTH, HEIGHT, BORDER);
		centered(graphics, title, BORDER + MARGIN - 3, TEXT);
		boolean wrong = editor.status() == PhotoEditor.Status.UNREADABLE || editor.status() == PhotoEditor.Status.NO_WINDOW;
		centered(graphics, hint(), TEXT_Y, wrong ? ERROR_TEXT : TEXT);

		if (editor.hasPicture() && othersCanSee()) {
			centered(graphics, Component.translatable("jehomestead.picture_frame.others"), TEXT_Y + LINE, QUIET_TEXT);
		}
	}

	private void centered(GuiGraphicsExtractor graphics, Component text, int y, int color) {
		graphics.text(font, text, left + (WIDTH - font.width(text)) / 2, top + y, color, false);
	}

	private Component hint() {
		return switch (editor.status()) {
			case READING -> Component.translatable("jehomestead.picture_frame.reading");
			case UNREADABLE -> Component.translatable("jehomestead.picture_frame.unreadable");
			case NO_WINDOW -> Component.translatable("jehomestead.picture_frame.no_window");
			case EMPTY -> Component.translatable(!uploads ? "jehomestead.picture_frame.turned_off" : photo.isEmpty() ? "jehomestead.picture_frame.drop" : "jehomestead.picture_frame.choose_again");
			case READY -> editor.made() == null ? Component.translatable("jehomestead.picture_frame.reading")
					: Component.translatable("jehomestead.picture_frame.move", (editor.made().length + 1023) / 1024);
		};
	}

	private boolean othersCanSee() {
		return minecraft.getSingleplayerServer() == null || minecraft.getSingleplayerServer().isPublished();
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
