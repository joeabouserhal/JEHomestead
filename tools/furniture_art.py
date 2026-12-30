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
    """The rim and floor of the basin, one of its walls, and the parts of the tap."""
    shine, light_, base, soft, shade, deep, slit = (solid(color) for color in ("dcdcdc", "cecece", "bebebe", "acacac", "929292", "747474", "404040"))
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


MENUS = {"container/counter_with_drawers": drawers, "container/counter_with_doors": doors, "container/fridge": fridge,
         "container/chest_freezer": lambda: freezer(1, 24, 16, 89), "container/large_chest_freezer": lambda: freezer(2, 18, 13, 137)}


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
