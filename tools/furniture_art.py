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


def solid(color):
    return *bytes.fromhex(color), 255


# From light to dark: enamel, then rubber, then the grille at the floor.
SHINE, WHITE, SOFT, SHADE, EDGE = (solid(color) for color in ("fbfcfb", "eceeed", "e0e4e4", "cdd4d6", "b3bdc1"))
RUBBER, RUBBER_DARK, GRILLE, SLIT = (solid(color) for color in ("a3adb1", "6a7377", "565d61", "33383b"))
GLASS, GLASS_EDGE = (0xbf, 0xe0, 0xe8, 90), (0xdd, 0xf3, 0xf6, 215)
COLD, COLD_SHADE = solid("dfe7ea"), solid("c6d1d6")


def flecks(canvas, color, *places):
    """Short lines, as in vanilla's block of iron."""
    for x, y, length in places:
        canvas.fill(x, y, x + length, y + 1, color)


def fridge_blocks():
    """Pictures that are two blocks high are cut in two."""
    front, side, inside, door = Canvas(), Canvas(), Canvas(), Canvas()
    front.fill(0, 0, 16, 32, RUBBER_DARK)
    for top, bottom in ((0, 10), (11, 30)):
        front.fill(0, top, 16, bottom, WHITE)
        front.frame(0, top, 16, bottom, SHINE, SHADE)
    flecks(front, SHINE, (3, 3, 4), (9, 6, 3), (4, 14, 3), (8, 20, 5), (3, 26, 4))
    flecks(front, SOFT, (8, 2, 4), (4, 7, 4), (3, 17, 5), (6, 23, 4), (9, 27, 4))
    front.fill(0, 30, 16, 32, GRILLE)
    for x in range(1, 16, 3):
        front.fill(x, 30, x + 2, 31, SLIT)

    side.fill(0, 0, 16, 30, WHITE)
    side.frame(0, 0, 16, 30, SOFT, SOFT)
    side.fill(0, 0, 16, 1, SHINE)
    flecks(side, SHINE, (3, 5, 4), (8, 11, 5), (2, 18, 4), (9, 25, 3))
    flecks(side, SOFT, (8, 4, 4), (3, 9, 4), (7, 15, 4), (3, 22, 5), (4, 27, 3))
    side.fill(0, 30, 16, 32, GRILLE)

    inside.fill(0, 0, 16, 16, COLD)
    for y in (3, 7, 11, 15):
        inside.fill(0, y, 16, y + 1, COLD_SHADE)

    door.fill(0, 0, 16, 32, RUBBER)
    for top, bottom in ((0, 10), (11, 30)):
        door.fill(1, top + 1, 15, bottom - 1, WHITE)
        door.frame(3, top + 3, 13, bottom - 3, SHADE, SHINE)

    top, shelf = Canvas(), Canvas()
    top.fill(0, 0, 16, 16, WHITE)
    top.frame(0, 0, 16, 16, SOFT, SHADE)
    flecks(top, SHINE, (3, 4, 5), (8, 9, 4), (2, 12, 3))
    flecks(top, SOFT, (9, 3, 4), (3, 8, 4), (7, 12, 5))
    shelf.fill(0, 0, 16, 16, GLASS)
    shelf.frame(0, 0, 16, 16, GLASS_EDGE, GLASS_EDGE)
    flecks(shelf, GLASS_EDGE, (4, 6, 2), (6, 5, 2), (9, 11, 2), (11, 10, 2))

    def cut(canvas, y=0):
        return [row[:16] for row in canvas.pixels[y:y + 16]]

    return {"fridge_front_top": cut(front), "fridge_front_bottom": cut(front, 16), "fridge_side_top": cut(side), "fridge_side_bottom": cut(side, 16),
            "fridge_top": cut(top), "fridge_inside": cut(inside), "fridge_door_inside_top": cut(door), "fridge_door_inside_bottom": cut(door, 16), "fridge_shelf": cut(shelf)}


def fridge():
    """A look into the fridge: three glass shelves in a white shell, with the rubber seal of the door around them."""
    c = Canvas()

    def rounded(x0, y0, x1, y1, radius, color):
        for y in range(y0, y1):
            inset = max(0, radius - 1 - min(y - y0, y1 - 1 - y))
            c.fill(x0 + inset, y, x1 - inset, y + 1, color)

    rounded(0, 0, 190, 137, 4, SLIT)
    rounded(1, 1, 189, 136, 3, SHADE)
    rounded(1, 1, 188, 135, 3, SHINE)
    rounded(2, 2, 188, 135, 3, WHITE)
    rounded(5, 13, 185, 134, 4, RUBBER_DARK)
    rounded(6, 14, 184, 133, 3, RUBBER)
    rounded(7, 15, 183, 132, 2, COLD)
    c.fill(9, 15, 181, 16, COLD_SHADE)
    for row in range(6):
        c.slots(15, 17 + row * 18 + row // 2 * 3, solid("bccad1"), solid("8fa1aa"), SHINE)
    for shelf in (52, 91):
        c.fill(7, shelf, 183, shelf + 1, SHINE)
        c.fill(7, shelf + 1, 183, shelf + 2, solid("a9d3de"))
        c.fill(7, shelf + 2, 183, shelf + 3, solid("9fb0b8"))
    return c.pixels


MENUS = {"container/counter_with_drawers": drawers, "container/counter_with_doors": doors, "container/fridge": fridge}
