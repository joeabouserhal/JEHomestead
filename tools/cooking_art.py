"""The cooking station and its menu: dark iron with copper edges and a wooden board. Used by textures.py.

In the world, the copper is vanilla's own texture, so resource packs change it too.
"""
from bakery_art import WIDTH, board
from furniture_art import Canvas, cut, flecks, solid

IRON_LIGHT, IRON, IRON_SHADE, IRON_DARK, BLACK = (solid(color) for color in ("5f6468", "4a4e52", "41454a", "33373a", "1f2123"))
COPPER_LIGHT, COPPER, COPPER_SHADE, COPPER_DARK = (solid(color) for color in ("e3826c", "c87456", "a75a40", "6e3626"))
WOOD_LIGHT, WOOD, WOOD_SHADE, WOOD_DARK = (solid(color) for color in ("c9a468", "b8935a", "a07c48", "6b4f2a"))
BROTH_LIGHT, BROTH, BROTH_SHADE = (solid(color) for color in ("eeb45c", "d8923a", "b8742a"))


def blocks():
    pictures = {}

    c = Canvas()
    # The upper edge is on the worktop, so the first two rows are never seen.
    c.fill(0, 0, 16, 14, IRON)
    c.fill(0, 2, 16, 3, IRON_DARK)
    flecks(c, IRON_LIGHT, (1, 4, 2), (8, 4, 3), (4, 5, 2))
    flecks(c, IRON_SHADE, (4, 3, 3), (12, 3, 2), (11, 5, 3))
    # The oven at the left, with a window, and the fire at the right, behind bars.
    c.frame(1, 6, 10, 14, IRON_LIGHT, IRON_DARK)
    c.fill(3, 9, 8, 12, BLACK)
    c.frame(11, 6, 15, 14, IRON_LIGHT, IRON_DARK)
    c.fill(12, 7, 14, 13, BLACK)
    c.fill(3, 11, 8, 12, IRON_DARK)
    c.fill(3, 9, 5, 10, IRON_SHADE)
    for y in (8, 10, 12):
        c.fill(12, y, 14, y + 1, IRON_SHADE)
    c.fill(0, 14, 16, 16, BLACK)
    c.fill(0, 14, 16, 15, IRON_DARK)
    pictures["front"] = cut(c)

    top = Canvas()
    top.fill(0, 0, 16, 16, IRON)
    top.frame(0, 0, 16, 16, COPPER, COPPER_SHADE)
    top.fill(0, 0, 16, 1, COPPER_LIGHT)
    flecks(top, IRON_LIGHT, (2, 7, 4), (9, 7, 3), (3, 14, 3), (10, 14, 4))
    flecks(top, IRON_SHADE, (6, 7, 2), (12, 7, 2), (7, 10, 2), (7, 14, 2))
    # Under the pan and the pot.
    top.fill(2, 8, 7, 15, BLACK)
    top.fill(1, 9, 7, 14, BLACK)
    top.fill(9, 8, 14, 15, BLACK)
    top.fill(9, 9, 15, 14, BLACK)
    pictures["top"] = cut(top)

    side = Canvas()
    side.fill(0, 0, 16, 14, IRON)
    side.fill(0, 2, 16, 3, IRON_DARK)
    side.frame(0, 3, 16, 14, IRON_LIGHT, IRON_SHADE)
    flecks(side, IRON_LIGHT, (3, 5, 4), (9, 8, 4), (2, 11, 3))
    flecks(side, IRON_SHADE, (8, 5, 4), (3, 8, 4), (8, 11, 4))
    side.fill(0, 14, 16, 16, BLACK)
    side.fill(0, 14, 16, 15, IRON_DARK)
    pictures["side"] = cut(side)

    # The board (14 x 6) and its edge, the soup in the pot, and the pan: its floor, its wall and its handle.
    parts = Canvas()
    parts.fill(0, 0, 14, 6, WOOD)
    parts.frame(0, 0, 14, 6, WOOD_LIGHT, WOOD_SHADE)
    flecks(parts, WOOD_SHADE, (2, 2, 4), (8, 3, 4), (4, 4, 3))
    flecks(parts, WOOD_LIGHT, (7, 1, 3), (2, 3, 3), (9, 4, 2))
    parts.fill(0, 6, 14, 7, WOOD_SHADE)
    parts.fill(0, 7, 14, 8, WOOD_DARK)
    parts.fill(0, 8, 5, 13, BROTH)
    flecks(parts, BROTH_LIGHT, (1, 9, 2), (3, 11, 1), (0, 12, 1))
    flecks(parts, BROTH_SHADE, (3, 8, 2), (0, 10, 1), (2, 12, 2))
    parts.fill(2, 10, 3, 11, solid("e8762c"))
    parts.fill(4, 9, 5, 10, solid("6b9a35"))
    parts.fill(1, 11, 2, 12, solid("8cc04a"))
    parts.fill(6, 8, 11, 13, IRON_DARK)
    parts.frame(6, 8, 11, 13, BLACK, IRON_SHADE)
    parts.fill(6, 13, 12, 14, IRON_LIGHT)
    parts.fill(6, 14, 12, 15, IRON_SHADE)
    parts.fill(12, 8, 16, 10, IRON_DARK)
    parts.fill(12, 8, 16, 9, IRON)
    pictures["parts"] = cut(parts)
    return {f"cooking_station_{name}": pixels for name, pixels in pictures.items()}


# Where things are on the menu: x, y, width and height. CookingStationScreen has the same numbers.
LIST = (8, 40, 160, 36)
HEIGHT = 116
TAB_WIDTH, TAB_HEIGHT = 22, 21


def slot(canvas, x, y):
    """Around an item at this place."""
    canvas.fill(x - 1, y - 1, x + 17, y + 17, IRON_DARK)
    canvas.frame(x - 1, y - 1, x + 17, y + 17, BLACK, IRON_LIGHT)


def menu():
    """Dark iron with one copper edge. The dishes lie on a board, and what the chosen one needs is below it."""
    c = Canvas()
    c.rounded(0, 0, WIDTH, HEIGHT, 4, BLACK)
    c.rounded(1, 1, WIDTH - 1, HEIGHT - 1, 3, COPPER)
    c.fill(3, 1, WIDTH - 3, 2, COPPER_LIGHT)
    c.fill(1, 3, 2, HEIGHT - 3, COPPER_LIGHT)
    c.fill(3, HEIGHT - 2, WIDTH - 3, HEIGHT - 1, COPPER_SHADE)
    c.fill(WIDTH - 2, 3, WIDTH - 1, HEIGHT - 3, COPPER_SHADE)
    c.fill(2, 2, WIDTH - 2, HEIGHT - 2, IRON)
    board(c, *LIST)
    return c.pixels


def sprites():
    """A slot, the tabs at the upper edge of the board, which the open one is a part of, and the mark on a missing ingredient."""
    one_slot, tab, open_tab = (Canvas() for _ in range(3))
    slot(one_slot, 1, 1)
    for canvas, top, wood, light in ((tab, 1, WOOD_SHADE, WOOD), (open_tab, 0, WOOD, WOOD_LIGHT)):
        canvas.fill(1, top, TAB_WIDTH - 1, top + 1, WOOD_DARK)
        canvas.fill(0, top + 1, TAB_WIDTH, TAB_HEIGHT, WOOD_DARK)
        canvas.fill(1, top + 1, TAB_WIDTH - 1, TAB_HEIGHT, wood)
        canvas.fill(1, top + 1, TAB_WIDTH - 1, top + 2, light)
    tab.fill(0, TAB_HEIGHT - 1, TAB_WIDTH, TAB_HEIGHT, WOOD_DARK)
    # Like vanilla's notification mark, which would hide a third of the ingredient.
    mark = Canvas()
    mark.fill(0, 0, 5, 7, solid("740a0a"))
    mark.fill(1, 1, 4, 6, solid("d22323"))
    mark.fill(2, 1, 3, 4, solid("ffff55"))
    mark.fill(2, 5, 3, 6, solid("ffff55"))
    sizes = {"missing": (mark, 5, 7), "slot": (one_slot, 18, 18), "tab": (tab, TAB_WIDTH, TAB_HEIGHT), "tab_open": (open_tab, TAB_WIDTH, TAB_HEIGHT)}
    return {name: [row[:width] for row in canvas.pixels[:height]] for name, (canvas, width, height) in sizes.items()}
