package com.jehomestead.block;

import java.util.Comparator;
import java.util.stream.IntStream;

/**
 * How the slots of one storage are spread over columns and rows. Every row is full, and larger storage gets wider, not taller.
 *
 * @param groupSize rows that belong together: a drawer, a shelf or a basket
 */
public record StorageGrid(StorageLayout layout, int columns, int rows, int groupSize) {
	private static final int SLOT = 18;
	private static final int MOST_COLUMNS = 42;
	private static final int LEAST_ROWS = 6;
	private static final int USUAL_ROWS = 9;
	/** A fridge is tall, so it gets four shelves with three rows each. */
	private static final int FRIDGE_ROWS = 12;
	/** On both sides, for the scroll bar and the sort button. */
	private static final int MARGIN = 15;

	/** For a window with room for everything. */
	public static StorageGrid of(StorageLayout layout, StorageTier tier, int slots) {
		return of(layout, tier, slots, Integer.MAX_VALUE, Integer.MAX_VALUE);
	}

	/** The one that shows the most slots at once in a window. With enough room it has nine rows, six for little storage, or twelve for the largest and in a fridge. */
	public static StorageGrid of(StorageLayout layout, StorageTier tier, int slots, int windowWidth, int windowHeight) {
		StorageGrid narrow = new StorageGrid(layout, StorageLayout.COLUMNS, slots / StorageLayout.COLUMNS, layout.groupSize(slots / StorageLayout.COLUMNS, tier));

		if (tier == StorageTier.NONE) {
			return narrow;
		}

		return IntStream.rangeClosed(StorageLayout.COLUMNS, MOST_COLUMNS)
				.filter(columns -> slots % columns == 0 && slots / columns >= LEAST_ROWS)
				.mapToObj(columns -> new StorageGrid(layout, columns, slots / columns, layout.groupSize(slots / columns, tier)))
				.filter(grid -> grid.rows % grid.groupSize == 0 && grid.width() <= windowWidth - 2 * MARGIN)
				.min(better(windowHeight, layout == StorageLayout.FRIDGE ? FRIDGE_ROWS : USUAL_ROWS)).orElse(narrow);
	}

	private static Comparator<StorageGrid> better(int windowHeight, int usualRows) {
		return Comparator.<StorageGrid>comparingInt(grid -> -grid.visibleRows(windowHeight) * grid.columns)
				.thenComparingInt(grid -> Math.max(grid.rows, usualRows))
				.thenComparing(grid -> grid.rows != usualRows)
				.thenComparingInt(grid -> -grid.columns);
	}

	/** How many rows fit in a window. Always whole drawers, shelves or baskets, and at least one. */
	public int visibleRows(int windowHeight) {
		int visible = rows;

		while (visible > groupSize && height(visible) > windowHeight) {
			visible -= groupSize;
		}

		return visible;
	}

	public int groupHeight() {
		return groupSize * layout.rowDistance() + layout.groupGap();
	}

	public int width() {
		return layout.width() + (columns - StorageLayout.COLUMNS) * SLOT;
	}

	/** Where items are drawn in the first column. */
	public int firstColumn() {
		return (layout.width() - StorageLayout.COLUMNS * SLOT) / 2 + 1;
	}

	public int columnLeft(int index) {
		return firstColumn() + index % columns * SLOT;
	}

	public int rowTop(int row) {
		return layout.firstRow() + row * layout.rowDistance() + row / groupSize * layout.groupGap();
	}

	/** The left edge of the player's inventory, which is in the middle. */
	public int inventoryLeft() {
		return (width() - StorageLayout.INVENTORY_WIDTH) / 2;
	}

	/** @param shownRows only whole groups */
	public int inventoryTop(int shownRows) {
		return rowTop(shownRows) + layout.bottom();
	}

	public int height(int shownRows) {
		return inventoryTop(shownRows) + StorageLayout.INVENTORY_HEIGHT;
	}
}
