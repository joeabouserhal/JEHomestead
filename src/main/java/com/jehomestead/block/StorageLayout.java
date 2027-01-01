package com.jehomestead.block;

/**
 * Where the slots are in the screen of each kind of storage. The upper part is drawn like
 * the furniture, so its rows are further apart than in a chest. Below it is the player's inventory.
 */
public enum StorageLayout {
	DRAWERS(3, 176, 19, 32, 1, 0, 1),
	DOORS(3, 224, 22, 25, 1, 0, 1),
	/** Two rows on each shelf, or three when it is upgraded. */
	FRIDGE(6, 190, 17, 18, 2, 3, 5),
	/** As many shelves as a fridge, between two open doors. */
	PANTRY(6, 224, 17, 18, 2, 3, 5),
	FREEZER(3, 190, 24, 18, 3, 0, 13),
	/** Two joined freezers, with a basket each. */
	LARGE_FREEZER(6, 190, 18, 18, 3, 4, 5),
	CHEST(3, 190, 17, 18, 1, 0, 9),
	/** Upgraded, with two or three rows in each drawer. */
	DEEP_DRAWERS(3, 176, 18, 18, 2, 12, 2),
	/** Upgraded, with two or three rows on each shelf. */
	HIGH_SHELVES(3, 224, 22, 18, 2, 7, 6);

	/** Without any upgrades. */
	static final int COLUMNS = 9;
	/** The size of the panel with the player's inventory. */
	public static final int INVENTORY_WIDTH = 176;
	public static final int INVENTORY_HEIGHT = 100;

	private final int rows;
	private final int width;
	private final int firstRow;
	private final int rowDistance;
	private final int groupSize;
	private final int groupGap;
	private final int bottom;

	/**
	 * @param rows without any upgrades
	 * @param width with nine columns
	 * @param bottom from below the last row to the player's inventory
	 */
	StorageLayout(int rows, int width, int firstRow, int rowDistance, int groupSize, int groupGap, int bottom) {
		this.rows = rows;
		this.width = width;
		this.firstRow = firstRow;
		this.rowDistance = rowDistance;
		this.groupSize = groupSize;
		this.groupGap = groupGap;
		this.bottom = bottom;
	}

	/** Without any upgrades. */
	public int slots() {
		return rows * COLUMNS;
	}

	/** The one for more slots. Fridges, pantries, freezers and chests only get more of the same. */
	public StorageLayout upgraded(StorageTier tier) {
		return tier == StorageTier.NONE ? this : switch (this) {
			case DRAWERS -> DEEP_DRAWERS;
			case DOORS -> HIGH_SHELVES;
			case FREEZER -> LARGE_FREEZER;
			default -> this;
		};
	}

	/** Whether it is two blocks high, and so holds more. */
	public boolean isTall() {
		return this == FRIDGE || this == PANTRY;
	}

	/** How many rows belong together in the picture: those of a drawer, a shelf or a basket. */
	public int groupSize() {
		return groupSize;
	}

	/** Upgraded furniture always has three drawers or shelves in a window with enough room. */
	int groupSize(int allRows, StorageTier tier) {
		return tier != StorageTier.NONE && groupSize == 2 && allRows != 6 ? 3 : groupSize;
	}

	int width() {
		return width;
	}

	int firstRow() {
		return firstRow;
	}

	int rowDistance() {
		return rowDistance;
	}

	public int groupGap() {
		return groupGap;
	}

	int bottom() {
		return bottom;
	}
}
