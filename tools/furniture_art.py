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

    def rounded(self, x0, y0, x1, y1, radius, color):
        for y in range(y0, y1):
            inset = max(0, radius - 1 - min(y - y0, y1 - 1 - y))
            self.fill(x0 + inset, y, x1 - inset, y + 1, color)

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


def sunken(canvas, x, y, width, height, inside, shade, shine):
    canvas.fill(x - 1, y - 1, x + width + 1, y + height + 1, inside)
    canvas.frame(x - 1, y - 1, x + width + 1, y + height + 1, shade, shine)


def arrow(canvas, x, y, color):
    canvas.fill(x, y + 6, x + 15, y + 9, color)
    for column in range(8):
        canvas.fill(x + 15 + column, y + column, x + 16 + column, y + 15 - column, color)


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


def pantry():
    """Six shelves of a tall cupboard, with an open door on each side."""
    c = Canvas()
    end = 137
    c.frame(23, 14, 201, end, OUTLINE, OUTLINE)
    c.fill(24, 15, 200, end - 1, dark(120))
    c.fill(24, 15, 200, 16, dark(165))
    for row in range(6):
        c.slots(32, 17 + row * 18 + row // 2 * 3, **WOOD_SLOT)
    for shelf in (52, 91, 130):
        board(c, shelf, end - 1 if shelf == 130 else shelf + 3)
    for x0, x1, handle in ((0, 23, 3), (201, 224, 218)):
        tall_door(c, x0, x1, end)
        c.handle(handle, 68, handle + 3, 84)
    c.countertop(20, 204)
    return c.pixels


def board(canvas, y0, y1):
    canvas.fill(24, y0, 200, y1, HOLE)
    canvas.fill(24, y0, 200, y0 + 1, light(80))
    canvas.fill(24, y1 - 1, 200, y1, dark(90))


def tall_door(canvas, x0, x1, end):
    """Its rails are outside of what the game repeats for more shelves. It starts beside the board with the title."""
    canvas.fill(x0, 11, x1, end, HOLE)
    canvas.frame(x0, 11, x1, end, OUTLINE, OUTLINE)
    canvas.frame(x0 + 1, 12, x1 - 1, end - 1, light(80), dark(90))
    canvas.fill(x0 + 6, 14, x1 - 6, end - 3, dark(50))
    canvas.frame(x0 + 6, 14, x1 - 6, end - 3, dark(130), light(60))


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


def cut(canvas, x=0, y=0):
    """One block's picture out of a larger one."""
    return [row[x:x + 16] for row in canvas.pixels[y:y + 16]]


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

    return {"fridge_front_top": cut(front), "fridge_front_bottom": cut(front, y=16), "fridge_side_top": cut(side), "fridge_side_bottom": cut(side, y=16),
            "fridge_top": cut(top), "fridge_inside": cut(inside), "fridge_door_inside_top": cut(door), "fridge_door_inside_bottom": cut(door, y=16), "fridge_shelf": cut(shelf)}


def sink():
    """The rim and floor of the basin, one of its walls, and the parts of the tap. In the colors of vanilla's block of iron, like all handles."""
    shine, light_, base, soft, shade, deep, slit = (solid(color) for color in ("f2f2f2", "e6e6e6", "d6d6d6", "c1c1c1", "a9a8a8", "7c7c7c", "404040"))
    c = Canvas()
    # The rim, seen from above, with light from the upper left as on plates.
    c.fill(0, 0, 10, 10, light_)
    c.frame(0, 0, 10, 10, shine, base)
    # The floor. The walls shade its upper left, and water runs to the drain.
    c.fill(1, 1, 9, 9, base)
    c.frame(1, 1, 9, 9, shade, light_)
    c.fill(2, 2, 8, 3, soft)
    c.fill(2, 3, 3, 8, soft)
    c.fill(3, 3, 7, 7, soft)
    c.fill(4, 4, 6, 6, slit)
    c.fill(4, 4, 5, 5, deep)
    flecks(c, light_, (5, 7, 3), (7, 5, 1))
    # A wall, darker towards the floor.
    for y, color in enumerate((light_, base, base, soft, soft, shade)):
        c.fill(0, 10 + y, 8, 11 + y, color)
    flecks(c, base, (4, 13, 3))
    flecks(c, soft, (1, 12, 3), (6, 11, 2))
    flecks(c, shade, (3, 14, 2))
    # The tap: its upper side, post, front, nozzle, handles, lower side and long sides.
    c.fill(10, 0, 12, 7, light_)
    c.fill(10, 0, 11, 7, shine)
    c.fill(12, 0, 14, 3, base)
    c.fill(13, 0, 14, 3, shade)
    c.fill(12, 3, 14, 5, light_)
    c.fill(12, 4, 14, 5, soft)
    c.fill(12, 5, 14, 6, shade)
    c.fill(14, 0, 16, 2, slit)
    c.fill(14, 2, 16, 4, base)
    c.frame(14, 2, 16, 4, shine, soft)
    c.fill(14, 4, 16, 5, shade)
    c.fill(14, 5, 16, 10, shade)
    c.fill(8, 10, 15, 11, light_)
    c.fill(8, 11, 15, 12, soft)
    return cut(c)


def fridge():
    """A look into the fridge: three glass shelves in a white shell, with the rubber seal of the door around them."""
    c = Canvas()

    c.rounded(0, 0, 190, 137, 4, SLIT)
    c.rounded(1, 1, 189, 136, 3, SHADE)
    c.rounded(1, 1, 188, 135, 3, SHINE)
    c.rounded(2, 2, 188, 135, 3, WHITE)
    c.rounded(5, 13, 185, 134, 4, RUBBER_DARK)
    c.rounded(6, 14, 184, 133, 3, RUBBER)
    c.rounded(7, 15, 183, 132, 2, COLD)
    c.fill(9, 15, 181, 16, COLD_SHADE)
    for row in range(6):
        c.slots(15, 17 + row * 18 + row // 2 * 3, solid("bccad1"), solid("8fa1aa"), SHINE)
    for shelf in (52, 91):
        c.fill(7, shelf, 183, shelf + 1, SHINE)
        c.fill(7, shelf + 1, 183, shelf + 2, solid("a9d3de"))
        c.fill(7, shelf + 2, 183, shelf + 3, solid("9fb0b8"))
    return c.pixels


FROST = solid("ffffff"), solid("e6f4f9")
ICE, ICE_SHADE = solid("c3e1ec"), solid("a9cfdf")


def church_candles():
    """The four sides of a candle next to each other, its wick, its top, and the drop of wax below it. Lit ones glow through from the top."""
    wax = ("f6d27c", "eec062", "e6b354", "dfa94a", "daa245", "d59c40", "d0963c", "cb9038", "c68a34", "c18430", "b97b2b")
    glow = ("fff0b4", "ffe594", "ffd978", "fbcb66", "f2bd5a", "e6ae4e")
    pictures = {}
    for name, rows in {"": wax, "_lit": (*glow, *wax[5:])}.items():
        c = Canvas()
        for y, color in enumerate(map(solid, rows)):
            c.fill(0, y + 1, 4, y + 2, color)
            c.fill(y * 3 % 4, y + 1, y * 3 % 4 + 1, y + 2, solid(rows[max(y - 2, 0)]))
        c.fill(5, 0, 6, 1, solid("2a2430"))
        c.fill(6, 0, 7, 1, solid(rows[0]))
        c.fill(8, 0, 10, 2, solid("dfa94a"))
        c.fill(8, 0, 9, 1, solid("eec062"))
        c.fill(8, 2, 10, 3, solid("c18430"))
        pictures[f"church_candle{name}"] = cut(c)
    return pictures


def pendant_lamps(frames):
    """The shade in every trim, and what glows in it. The sides of the shade are in the lower rows, its top is above them."""
    pictures = {}
    for trim, colors in frames.items():
        light_edge, middle, shaded, grain = ((*color, 255) for color in colors)
        c = Canvas()
        c.fill(0, 0, 16, 16, middle)
        for x, y in ((1, 2), (6, 1), (3, 5), (8, 4), (5, 8), (1, 8), (9, 7), (12, 6), (4, 13), (9, 14), (12, 13), (6, 11)):
            c.fill(x, y, x + 2, y + 1, grain)
        for y, color in ((9, light_edge), (10, light_edge), (12, light_edge), (15, shaded)):
            c.fill(0 if y > 9 else 11, y, 16, y + 1, color)
        pictures[f"pendant_lamp_{trim}"] = cut(c)
    glow = {"": ("8f8a7e", "a39e92", "b5b0a4", "d9d5c9", "efece2", "c4bfb2"), "_on": ("f2a93b", "ffc65a", "ffdc8a", "fff0b8", "fffdf0", "ffe08a")}
    for name, colors in glow.items():
        edge, outer, inner, shine, bulb, bulb_edge = map(solid, colors)
        c = Canvas()
        c.fill(0, 0, 16, 16, edge)
        c.fill(1, 1, 9, 9, outer)
        c.fill(2, 2, 8, 8, inner)
        c.fill(0, 10, 12, 11, inner)
        c.fill(0, 11, 12, 13, outer)
        c.fill(12, 0, 16, 9, bulb_edge)
        c.fill(13, 0, 15, 4, shine)
        c.fill(13, 1, 15, 3, bulb)
        c.fill(13, 6, 15, 8, bulb)
        pictures[f"pendant_lamp_light{name}"] = cut(c)
    return pictures


def range_hood():
    """Enamel like on the stove with edges of steel, the steel of the chimney, the filter below, and its light."""
    steel, steel_light, steel_dark, steel_grain = (solid(color) for color in ("c4c8ca", "dfe2e3", "9a9fa2", "b4b9bb"))
    hood = Canvas()
    hood.fill(0, 0, 16, 16, WHITE)
    # The front with its switches, then the sides, then the two steps above.
    for top in (0, 3):
        hood.fill(0, top, 16, top + 1, SHINE)
        hood.fill(0, top + 2, 16, top + 3, steel)
    hood.fill(0, 2, 16, 3, steel_light)
    for x in (6, 8, 10):
        hood.fill(x, 1, x + 1, 2, SLIT)
    for top in (6, 8):
        hood.fill(0, top, 16, top + 1, SHINE)
        hood.fill(0, top + 1, 16, top + 2, SOFT)
    flecks(hood, SOFT, (1, 11, 4), (10, 12, 4), (4, 14, 3))

    metal = Canvas()
    metal.fill(0, 0, 16, 16, steel)
    flecks(metal, steel_light, (5, 2, 4), (1, 4, 3), (12, 6, 3), (7, 7, 3), (2, 11, 4), (9, 13, 4))
    flecks(metal, steel_grain, (7, 4, 3), (10, 1, 4), (5, 6, 2), (1, 7, 3), (6, 11, 5), (3, 14, 4))
    metal.fill(0, 0, 16, 1, steel_dark)
    metal.fill(0, 8, 16, 9, steel_dark)

    under = Canvas()
    under.fill(0, 0, 16, 16, steel)
    under.frame(0, 0, 16, 12, steel_light, steel_dark)
    under.fill(2, 1, 14, 8, GRILLE)
    for x in range(3, 14, 2):
        under.fill(x, 1, x + 1, 8, SLIT)
    under.fill(7, 1, 9, 8, steel_dark)

    pictures = {"range_hood": cut(hood), "range_hood_steel": cut(metal), "range_hood_under": cut(under)}
    for name, edge, middle in (("", "b5b0a4", "d9d5c9"), ("_on", "ffdc8a", "fff6d8")):
        lamp = Canvas()
        lamp.fill(0, 0, 16, 16, solid(edge))
        lamp.fill(1, 0, 2, 2, solid(middle))
        pictures[f"range_hood_light{name}"] = cut(lamp)
    return pictures


def freezer_blocks():
    """The front, the lid from above and from below: for one freezer, and for two joined ones, which are cut in two."""
    pictures = {}

    for width in (16, 32):
        front, lid, inside = Canvas(), Canvas(), Canvas()
        front.fill(0, 0, width, 16, RUBBER)
        front.fill(0, 2, width, 5, WHITE)
        front.frame(0, 2, width, 5, SHINE, SHADE)
        front.fill(0, 5, width, 14, WHITE)
        front.frame(0, 5, width, 14, SHINE, SHADE)
        front.fill(0, 14, width, 16, GRILLE)
        front.fill(width - 6, 10, width - 2, 11, EDGE)
        front.fill(width - 6, 12, width - 2, 13, EDGE)
        lid.fill(0, 0, width, 16, WHITE)
        lid.frame(0, 0, width, 16, SOFT, SHADE)
        inside.fill(0, 0, width, 16, RUBBER)
        inside.fill(1, 1, width - 1, 15, WHITE)
        inside.frame(3, 3, width - 3, 13, SHADE, SHINE)

        for x in range(0, width, 16):
            flecks(front, SHINE, (x + 3, 7, 4), (x + 2, 11, 3))
            flecks(front, SOFT, (x + 8, 6, 4), (x + 5, 9, 4), (x + 3, 13, 4))
            flecks(lid, SHINE, (x + 3, 4, 5), (x + 8, 9, 4), (x + 2, 12, 3))
            flecks(lid, SOFT, (x + 9, 3, 4), (x + 3, 8, 4), (x + 7, 12, 5))

        if width == 16:
            pictures |= {"front": cut(front), "lid": cut(lid), "lid_inside": cut(inside)}
        else:
            # Vanilla names the halves as the chest sees them, so its left half is on the right from the front.
            pictures |= {"front_left": cut(front, 16), "front_right": cut(front), "lid_left": cut(lid), "lid_right": cut(lid, 16),
                         "lid_inside_left": cut(inside), "lid_inside_right": cut(inside, 16)}

    # Frost hangs down from the edge, and lies in the corners below.
    ice = Canvas()
    ice.fill(0, 0, 16, 16, ICE)
    flecks(ice, ICE_SHADE, (2, 9, 4), (9, 8, 4), (5, 11, 5), (12, 11, 3))
    for x, depth in enumerate((3, 2, 2, 3, 4, 3, 2, 1, 2, 3, 3, 2, 1, 2, 4, 3)):
        ice.fill(x, 5, x + 1, 5 + depth, FROST[0])
        ice.fill(x, 5 + depth, x + 1, 6 + depth, FROST[1])
    pictures["inside"] = cut(ice)
    return {f"chest_freezer_{name}": pixels for name, pixels in pictures.items()}


def freezer(baskets, first_row, tub, bottom, rim=None):
    """A look into the freezer from above: the open lid at the top, frost along the edge, and wire baskets.

    With a rim of metal, the slots are left out, because the game places them.
    """
    c = Canvas()
    c.rounded(3, 0, 187, tub + 8, 4, SLIT)
    c.rounded(4, 1, 186, tub + 7, 3, SHINE)
    c.rounded(5, 2, 186, tub + 7, 3, WHITE)
    if tub > 13:
        c.fill(5, tub - 3, 185, tub - 2, RUBBER)
    c.rounded(0, tub - 1, 190, bottom, 4, SLIT)
    c.rounded(1, tub, 189, bottom - 1, 3, SHADE)
    c.rounded(1, tub, 188, bottom - 2, 3, WHITE)
    left, top, right, low = 5, tub + 1, 185, bottom - 4
    c.rounded(left, top, right, low, 3, EDGE)
    c.rounded(left + 1, top + 1, right - 1, low - 1, 2, ICE)

    # Uneven, but the same every time.
    bumps = (2, 3, 3, 2, 1, 1, 2, 2, 3, 4, 3, 2, 2, 1, 2, 3, 2)
    for y in range(top + 2, low - 2):
        depth = bumps[y * 5 % 17]
        c.fill(left + 1, y, left + 1 + depth, y + 1, FROST[0])
        c.fill(right - 1 - bumps[(y * 3 + 4) % 17], y, right - 1, y + 1, FROST[0])
    for x in range(left + 2, right - 2):
        c.fill(x, top + 1, x + 1, top + 1 + (bumps[x // 2 % 17] + 1) // 2, FROST[0])
        c.fill(x, low - 1 - (bumps[(x // 2 + 6) % 17] + 1) // 2, x + 1, low - 1, FROST[0])

    wire_dark, wire_light, wire = rim or (solid("5f6b72"), solid("e4ebee"), solid("8d9aa1"))
    for basket in range(baskets):
        y = first_row + basket * 58
        c.fill(11, y - 3, 179, y + 55, wire_dark)
        c.fill(12, y - 2, 178, y + 54, solid("a5c6d4"))
        c.frame(12, y - 2, 178, y + 54, wire_light, wire)
        for row in range(0 if rim else 3):
            c.slots(15, y + row * 18, solid("a9cbd9"), solid("7894a1"), solid("eef8fb"))

    return c.pixels


def stove_blocks():
    """The front with the oven, cold and burning, the side, the top with its burners, and a pan."""
    iron, iron_light, iron_dark, black = (solid(color) for color in ("4a4e52", "5f6468", "36393c", "242628"))
    steel, steel_light, steel_dark = (solid(color) for color in ("c4c8ca", "dfe2e3", "9a9fa2"))
    pictures = {}

    for lit in (False, True):
        c = Canvas()
        # The edge of the top is on the slab above, so the first two rows are only seen on the slab.
        c.fill(0, 0, 16, 2, steel)
        c.fill(0, 0, 16, 1, steel_light)
        c.fill(0, 1, 16, 2, steel_dark)
        c.fill(0, 2, 16, 5, WHITE)
        c.fill(0, 2, 16, 3, SOFT)
        c.fill(0, 5, 16, 6, EDGE)
        c.fill(0, 6, 16, 14, WHITE)
        c.frame(0, 6, 16, 14, SHINE, SHADE)
        flecks(c, SOFT, (1, 4, 1), (7, 4, 2), (12, 4, 1))
        # The window: dark glass with a rack in it, or the fire behind it.
        c.fill(3, 8, 13, 13, black)
        c.frame(3, 8, 13, 13, EDGE, SOFT)
        if lit:
            red, orange, yellow, pale = (solid(color) for color in ("8f3310", "d8641a", "f3a52f", "ffdf7a"))
            c.fill(4, 9, 12, 12, red)
            for x, height in enumerate((1, 2, 1, 3, 2, 1, 2, 1)):
                c.fill(4 + x, 12 - height, 5 + x, 12, orange)
            for x, height in ((1, 1), (3, 2), (4, 1), (6, 1)):
                c.fill(4 + x, 12 - height, 5 + x, 12, yellow)
            c.fill(7, 11, 8, 12, pale)
        else:
            c.fill(4, 10, 12, 11, iron_dark)
            c.fill(4, 9, 6, 10, iron)
        c.fill(0, 14, 16, 16, GRILLE)
        for x in range(1, 16, 3):
            c.fill(x, 14, x + 2, 15, SLIT)
        pictures["front_on" if lit else "front"] = cut(c)

        top = Canvas()
        top.fill(0, 0, 16, 16, iron)
        top.frame(0, 0, 16, 16, steel, steel_dark)
        top.fill(0, 0, 16, 1, steel_light)
        flecks(top, iron_light, (7, 2, 2), (2, 7, 3), (10, 8, 3), (7, 12, 2))
        flecks(top, iron_dark, (7, 5, 2), (5, 8, 3), (11, 7, 3), (7, 10, 1))
        ring, middle = (solid("c4501a"), solid("f0912c")) if lit else (black, iron_light)
        for x in (2, 9):
            for y in (2, 9):
                top.fill(x + 1, y, x + 4, y + 5, ring)
                top.fill(x, y + 1, x + 5, y + 4, ring)
                top.fill(x + 1, y + 1, x + 4, y + 4, iron_dark)
                top.fill(x + 2, y + 2, x + 3, y + 3, middle)
        pictures["top_on" if lit else "top"] = cut(top)

    side = Canvas()
    side.fill(0, 0, 16, 2, steel)
    side.fill(0, 0, 16, 1, steel_light)
    side.fill(0, 1, 16, 2, steel_dark)
    side.fill(0, 2, 16, 14, WHITE)
    side.frame(0, 2, 16, 14, SOFT, SOFT)
    flecks(side, SHINE, (3, 5, 4), (9, 9, 4), (2, 12, 3))
    flecks(side, SOFT, (8, 4, 4), (3, 8, 4), (7, 11, 4))
    side.fill(0, 14, 16, 16, GRILLE)
    pictures["side"] = cut(side)

    # The pan: its floor, below that its wall, and on the right its handle and knobs of the stove.
    pan = Canvas()
    pan.fill(0, 0, 6, 6, iron)
    pan.frame(0, 0, 6, 6, iron_light, iron_light)
    pan.fill(1, 1, 5, 2, iron_dark)
    pan.fill(1, 1, 2, 5, iron_dark)
    pan.fill(0, 6, 6, 7, iron_light)
    pan.fill(0, 7, 6, 8, iron_dark)
    pan.fill(8, 0, 12, 2, iron_dark)
    pan.fill(8, 0, 12, 1, iron)
    pan.fill(0, 8, 6, 14, black)
    pictures["pan"] = cut(pan)
    return {f"stove_{name}": pixels for name, pixels in pictures.items()}


# The menu of the stove, which StoveMenu describes: the first burner, the way to the next one, and the finished food.
STOVE_BURNERS, STOVE_RESULTS_Y, STOVE_HEIGHT = [(54 + 30 * i, 22) for i in range(4)], 60, 84
COOK_ARROW = ("...#####...", "...#####...", "...#####...", "###########", ".#########.", "..#######..", "...#####...", "....###....", ".....#.....")


def burner_ring(canvas, x, y, ring, inner):
    """A round burner with a middle of 18 pixels, around a slot."""
    for row in range(28):
        for column in range(28):
            distance = ((row - 13.5) ** 2 + (column - 13.5) ** 2) ** 0.5
            if distance < 14:
                canvas.pixels[y + row][x + column] = ring if distance >= 12 else inner
    canvas.fill(x + 5, y + 5, x + 23, y + 23, HOLE)


def stove():
    """The cooktop from above, the finished food in front of it, and the oven with the fire at the left."""
    iron, iron_light, iron_dark, black = (solid(color) for color in ("4a4e52", "5f6468", "36393c", "242628"))
    c = Canvas()
    c.rounded(0, 0, 176, STOVE_HEIGHT, 4, SLIT)
    c.rounded(1, 1, 175, STOVE_HEIGHT - 1, 3, SHADE)
    c.rounded(1, 1, 174, STOVE_HEIGHT - 2, 3, SHINE)
    c.rounded(2, 2, 174, STOVE_HEIGHT - 2, 3, WHITE)

    # The oven's window with a rack behind the glass.
    c.rounded(9, 14, 39, 47, 3, RUBBER_DARK)
    c.rounded(10, 15, 38, 46, 2, black)
    c.fill(10, 29, 38, 30, iron_dark)
    c.fill(13, 17, 16, 18, iron)
    c.fill(12, 18, 14, 20, iron)

    c.rounded(45, 14, 171, 47, 3, SLIT)
    c.rounded(46, 15, 170, 46, 2, iron)
    c.fill(48, 15, 168, 16, iron_light)
    for x, y in STOVE_BURNERS:
        burner_ring(c, x - 6, y - 6, black, iron_dark)
        c.fill(x - 1, y - 1, x + 17, y + 17, iron_light)
        c.frame(x - 1, y - 1, x + 17, y + 17, black, solid("8a9094"))
    for x, _ in STOVE_BURNERS:
        for row, line in enumerate(COOK_ARROW):
            for column, char in enumerate(line):
                if char == "#":
                    c.fill(x + 3 + column, 49 + row, x + 4 + column, 50 + row, EDGE)
    for x in [16] + [x for x, _ in STOVE_BURNERS]:
        c.fill(x - 1, STOVE_RESULTS_Y - 1, x + 17, STOVE_RESULTS_Y + 17, solid("bccad1"))
        c.frame(x - 1, STOVE_RESULTS_Y - 1, x + 17, STOVE_RESULTS_Y + 17, solid("8fa1aa"), SHINE)
    return c.pixels


def stove_sprites():
    """What moves in the menu: the arrow that fills up, and a burner that glows."""
    arrow, ring = Canvas(), Canvas()
    for row, line in enumerate(COOK_ARROW):
        for column, char in enumerate(line):
            if char == "#":
                arrow.fill(column, row, column + 1, row + 1, solid("e07a1f" if column < 7 else "b85a14"))
    burner_ring(ring, 0, 0, solid("d9601c"), solid("6b2f16"))
    return {"cook_progress": [row[:11] for row in arrow.pixels[:9]], "burner_on": [row[:28] for row in ring.pixels[:28]]}

MENUS = {"container/counter_with_drawers": drawers, "container/counter_with_doors": doors, "container/fridge": fridge, "container/pantry": pantry,
         "container/stove": stove, "container/chest_freezer": lambda: freezer(1, 24, 16, 89), "container/large_chest_freezer": lambda: freezer(2, 18, 13, 137),
         "container/furniture_workbench": lambda: workbench()}


def table(height):
    """The edges of a wooden table from above, as see-through shading. The game puts vanilla's planks below it."""
    c = Canvas()
    front = height - 5
    c.frame(1, 1, 175, front, light(70), dark(50))
    c.fill(1, front, 175, height - 1, dark(90))
    c.fill(1, front, 175, front + 1, light(45))
    c.frame(0, 0, 176, height, OUTLINE, OUTLINE)
    return c


# The menu of the furniture workbench, which FurnitureWorkbenchScreen describes: the picture, the list of what it needs, and the result.
WORKBENCH_HEIGHT, WORKBENCH_PICTURE, WORKBENCH_COSTS_Y, WORKBENCH_RESULT = 134, (134, 14, 32, 32), 112, (145, 84)
PAPER_LIGHT, PAPER, PAPER_LINE, PAPER_EDGE = (solid(color) for color in ("fbf5e4", "f1e8d0", "dfd3b4", "b7a47c"))


def paper(canvas, x0, y0, x1, y1):
    """A sheet with a shadow and one corner folded over."""
    canvas.fill(x0 + 1, y0 + 1, x1 + 1, y1 + 1, dark(90))
    canvas.fill(x0, y0, x1, y1, PAPER)
    canvas.frame(x0, y0, x1, y1, PAPER_LIGHT, PAPER_EDGE)
    for step in range(5):
        canvas.fill(x1 - 5 + step, y0 + step, x1, y0 + step + 1, HOLE if step < 1 else PAPER_LINE)
        canvas.fill(x1 - 5 + step, y0 + step, x1 - 4 + step, y0 + step + 1, PAPER_EDGE)
        canvas.fill(x1 - 4 + step, y0 + step, x1, y0 + step + 1, HOLE)
        canvas.fill(x1 - 5, y0 + step, x1 - 5 + step, y0 + step + 1, PAPER_LINE)


def workbench():
    """A plan of the piece and the list of what it needs, on sheets of paper. The buttons lie on the wood."""
    c = table(WORKBENCH_HEIGHT)
    x, y, width, height = WORKBENCH_PICTURE
    paper(c, x - 4, y - 5, x + width + 4, y + height + 4)
    for line in range(4, 40, 8):
        c.fill(x - 3, y - 4 + line, x + width + 3 - (5 if line < 5 else 0), y - 3 + line, PAPER_LINE)
        c.fill(x - 4 + line, y - 4, x - 3 + line, y + height + 3, PAPER_LINE)
    paper(c, 5, WORKBENCH_COSTS_Y, 170, WORKBENCH_COSTS_Y + 17)
    x, y = WORKBENCH_RESULT
    sunken(c, x - 4, y - 4, 24, 24, **{"inside": dark(110), "shade": dark(190), "shine": light(60)})
    return c.pixels


# The top of the furniture workbench: a saw, a ruler and nails on vanilla's oak planks.
WORKBENCH_TOP = ("""
5456666656666652
55442hhh55445533
4555hHHhhiiiiii2
2112hh0hiIIIIIIi
5636hhhhiIIIIIn5
45543hh2nnnnn554
3345444255544333
0011210000111210
5665446666666653
54yyYyyYyyYyyYy2
65uuuuuuuuuuuuu3
0012210001211000
635665536s636i66
445i3343sS545n44
433n54325s433333
0110012221010000
""", {"0": "#67502c", "1": "#7e6237", "2": "#967441", "3": "#9f844d", "4": "#af8f55", "5": "#b8945f", "6": "#c29d62", "h": "#5a3a1c", "H": "#7a5228", "i": "#a8a8a8", "I": "#d8d8d8", "n": "#6e6e6e", "y": "#e0c060", "Y": "#8a6a24", "u": "#b0913f", "s": "#e2c691", "S": "#d2b27a"})
