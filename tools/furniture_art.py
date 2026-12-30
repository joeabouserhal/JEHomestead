"""The upper parts of the storage screens. Used by textures.py.

The counters are drawn as see-through shading. The game puts the wood of the
counter below it, so one picture works for every wood.
"""
HOLE = (0, 0, 0, 0)
OUTLINE = (0, 0, 0, 200)
IRON = {"o": (0x3b, 0x3b, 0x3b, 255), "l": (0xec, 0xec, 0xec, 255), "m": (0xc4, 0xc4, 0xc4, 255), "d": (0x86, 0x86, 0x86, 255)}


def dark(alpha):
    return 0, 0, 0, alpha


def light(alpha):
    return 255, 255, 255, alpha


class Canvas:
    def __init__(self):
        self.pixels = [[HOLE] * 256 for _ in range(256)]

    def fill(self, x0, y0, x1, y1, color):
        """Replaces what was there, so shades don't add up. The right and lower edges are not included."""
        for y in range(y0, y1):
            self.pixels[y][x0:x1] = [color] * (x1 - x0)

    def frame(self, x0, y0, x1, y1, top_left, bottom_right):
        """A line around the inside, for raised and sunken parts."""
        self.fill(x0, y0, x1, y0 + 1, top_left)
        self.fill(x0, y0, x0 + 1, y1, top_left)
        self.fill(x0, y1 - 1, x1, y1, bottom_right)
        self.fill(x1 - 1, y0, x1, y1, bottom_right)

    def slots(self, x, y, inside, top_left, bottom_right):
        """A row of nine. The position is where the first item is drawn."""
        for column in range(9):
            left, top = x - 1 + column * 18, y - 1
            self.fill(left, top, left + 18, top + 18, inside)
            self.frame(left, top, left + 18, top + 18, top_left, bottom_right)

    def handle(self, x0, y0, x1, y1):
        self.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, IRON["o"])
        self.fill(x0, y0, x1, y1, IRON["m"])
        self.frame(x0, y0, x1, y1, IRON["l"], IRON["d"])

    def countertop(self, x0, x1):
        """The board with the title on it, and its shadow on the cabinet."""
        self.frame(x0, 0, x1, 15, OUTLINE, OUTLINE)
        self.fill(x0 + 1, 1, x1 - 1, 2, light(80))
        self.fill(x0 + 1, 13, x1 - 1, 14, dark(60))


WOOD_SLOT = dict(inside=dark(110), top_left=dark(190), bottom_right=light(45))


def drawers():
    """Three drawers from above, each with its front below the slots."""
    c = Canvas()
    c.frame(0, 14, 176, 114, OUTLINE, OUTLINE)
    c.fill(1, 15, 175, 17, dark(120))
    for row in range(3):
        top = 17 + row * 32
        c.fill(3, top, 173, top + 32, OUTLINE)
        c.fill(4, top, 172, top + 20, dark(70))
        c.slots(8, top + 2, **WOOD_SLOT)
        front = top + 20
        c.fill(4, front, 172, top + 31, HOLE)
        c.frame(4, front, 172, top + 31, light(90), dark(90))
        c.handle(76, front + 4, 100, front + 7)
    c.countertop(0, 176)
    return c.pixels


def doors():
    """A cupboard with two shelves and an open door on each side."""
    c = Canvas()
    c.frame(23, 14, 201, 96, OUTLINE, OUTLINE)
    c.fill(24, 15, 200, 95, dark(120))
    c.fill(24, 15, 200, 18, dark(165))
    for row in range(3):
        top = 22 + row * 25
        c.slots(32, top, **WOOD_SLOT)
        shelf = top + 18
        c.fill(24, shelf, 200, shelf + 3, HOLE)
        c.fill(24, shelf, 200, shelf + 1, light(80))
        c.fill(24, shelf + 2, 200, shelf + 3, dark(90))
        if row < 2:
            c.fill(24, shelf + 3, 200, shelf + 5, dark(165))
    for x0, x1, handle in ((0, 23, 3), (201, 224, 218)):
        c.fill(x0, 15, x1, 96, HOLE)
        c.frame(x0, 15, x1, 96, OUTLINE, OUTLINE)
        c.frame(x0 + 1, 16, x1 - 1, 95, light(80), dark(90))
        c.fill(x0 + 6, 21, x1 - 6, 90, dark(50))
        c.frame(x0 + 6, 21, x1 - 6, 90, dark(130), light(60))
        c.handle(handle, 48, handle + 3, 62)
    c.countertop(20, 204)
    return c.pixels


MENUS = {"container/counter_with_drawers": drawers, "container/counter_with_doors": doors}
