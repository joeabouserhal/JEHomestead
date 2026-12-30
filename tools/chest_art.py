"""The upgraded chests: the metal on them, the upgrades, and their screens. Used by textures.py.

The wood is always vanilla's own. The game draws it below these pictures, which
only have the metal and see-through shading.
"""
from furniture_art import HOLE, OUTLINE, Canvas, dark, light


def color(value):
    return (*bytes.fromhex(value), 255)


# From light to dark: a glint, the lit edge, the metal, its shaded edge, and the darkest line. Taken from vanilla's ingots.
METALS = {name: tuple(map(color, colors.split())) for name, colors in {
    "iron": "f2f2f2 d8d8d8 c1c1c1 8e8e8e 5e5e5e",
    "gold": "fffde0 fdf55f fad64a dc9613 b26411",
    "diamond": "d5fff6 a1fbe8 4aedd9 20c5b5 11727a",
    "netherite": "8b888b 737173 5a575a 3b393b 271c1d",
}.items()}


class Box:
    """A part of vanilla's chest model. Its sides are painted as seen from outside, from their upper left corner."""

    def __init__(self, pixels, u, v, width, height, depth, joined=None):
        self.pixels, self.u, self.v, self.joined = pixels, u, v, joined
        self.width, self.height, self.depth = width, height, depth

    def size(self, side):
        return {"up": (self.width, self.depth), "down": (self.width, self.depth), "front": (self.width, self.height),
                "back": (self.width, self.height), "west": (self.depth, self.height), "east": (self.depth, self.height)}[side]

    def set(self, side, x, y, color):
        """Vanilla's textures for chests are upside down."""
        w, h, d = self.width, self.height, self.depth
        low = h - 1 - y
        u, v = {"front": (d + w + d + w - 1 - x, d + low), "back": (d + w - 1 - x, d + low),
                "west": (d - 1 - x, d + low), "east": (d + w + d - 1 - x, d + low),
                # From above, with the front at the bottom.
                "up": (d + w + x, d - 1 - y), "down": (d + x, d - 1 - y)}[side]
        self.pixels[self.v + v][self.u + u] = color

    def ends(self, side):
        """Whether there is an edge on the left and on the right, instead of the other half of a double chest."""
        left = {"front": "west", "back": "east", "up": "west", "down": "west"}.get(side)
        right = {"front": "east", "back": "west", "up": "east", "down": "east"}.get(side)
        return self.joined is None or self.joined != left, self.joined is None or self.joined != right


def trim(metal, joined=None):
    """Edges and corners on the wood, and the lock."""
    glint, lit, base, shade, line = METALS[metal]
    pixels = [[HOLE] * 64 for _ in range(64)]
    width = 15 if joined else 14
    lid = Box(pixels, 0, 0, width, 5, 14, joined)
    body = Box(pixels, 0, 19, width, 10, 14, joined)

    for box, side in ((lid, "up"), (body, "down")):
        w, h = box.size(side)
        left, right = box.ends(side)
        for x in range(w):
            box.set(side, x, 0, lit)
            box.set(side, x, h - 1, base)
        for y in range(h):
            if left:
                box.set(side, 0, y, lit)
            if right:
                box.set(side, w - 1, y, base)
        for there, x, step in ((left, 0, 1), (right, w - 1, -1)):
            if there:
                for y, down in ((0, 1), (h - 1, -1)):
                    for i, j in ((1, 1), (2, 1), (1, 2)):
                        box.set(side, x + i * step, y + j * down, base)
                    box.set(side, x + 3 * step, y + down, shade)
                    box.set(side, x + step, y + 3 * down, shade)
                    box.set(side, x + 2 * step, y + 2 * down, shade)
                    box.set(side, x + step, y + down, glint)

    for side in ("front", "back", "west", "east"):
        if side == joined:
            continue
        left, right = box.ends(side)
        for box, edge, inwards in ((lid, 0, 1), (body, 9, -1)):
            w, h = box.size(side)
            for x in range(w):
                box.set(side, x, edge, lit if box is lid else shade)
            for there, x, step in ((left, 0, 1), (right, w - 1, -1)):
                if there:
                    # Not on the dark line between the lid and the rest.
                    for y in range(h - 1) if box is lid else range(1, h):
                        box.set(side, x, y, lit if step == 1 else base)
                    for i, j in ((1, 1), (2, 1), (1, 2)):
                        box.set(side, x + i * step, edge + j * inwards, base)
                    box.set(side, x + 3 * step, edge + inwards, shade)
                    box.set(side, x + 2 * step, edge + 2 * inwards, shade)
                    box.set(side, x, edge, glint if box is lid else shade)

    lock = Box(pixels, 0, 0, 1 if joined else 2, 4, 1, joined)
    for side in ("up", "down", "front", "back", "west", "east"):
        w, h = lock.size(side)
        if side != joined:
            for y in range(h):
                for x in range(w):
                    lock.set(side, x, y, (glint, lit, base, shade)[y] if h > 1 else lit if side == "up" else shade)
    # The keyhole
    for x in range(lock.width):
        lock.set("front", x, 2, line)
    return pixels


def upgrade(metal):
    """Four metal corners on a board, and an arrow."""
    glint, lit, base, shade, line = METALS[metal]
    wood, wood_light, wood_dark, edge = map(color, ("a2824e", "b8945f", "7e6237", "4c3a22"))
    pixels = [[HOLE] * 16 for _ in range(16)]

    def fill(x0, y0, x1, y1, value):
        for y in range(y0, y1):
            pixels[y][x0:x1] = [value] * (x1 - x0)

    fill(1, 1, 15, 15, edge)
    fill(2, 2, 14, 14, wood)
    for y in (2, 6, 10):
        fill(2, y, 14, y + 1, wood_light)
        fill(2, y + 3, 14, y + 4, wood_dark)
    for x, y, value in ((5, 4, wood_dark), (9, 3, wood_light), (4, 7, wood_dark), (10, 8, wood_light), (11, 12, wood_dark), (3, 8, wood_light)):
        pixels[y][x] = value
    # Corners, lit from the upper left.
    for left in (True, False):
        for top in (True, False):
            for i, j in ((0, 0), (1, 0), (2, 0), (3, 0), (0, 1), (1, 1), (2, 1), (0, 2), (1, 2), (0, 3)):
                x, y = 1 + i if left else 14 - i, 1 + j if top else 14 - j
                outer = i == 0 or j == 0
                value = (lit if top and j == 0 or left and i == 0 else shade) if outer else base
                if (i, j) in ((3, 0), (0, 3)):
                    value = shade if top or left else line
                pixels[y][x] = value
            pixels[2 if top else 13][2 if left else 13] = glint
    # The arrow, with an outline.
    arrow = ["...##...", "..####..", ".######.", "########", "...##...", "...##...", "...##..."]
    spots = {(4 + x, 5 + y - 1) for y, row in enumerate(arrow) for x, char in enumerate(row) if char == "#"}
    for x, y in spots:
        for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + i, y + j) not in spots:
                pixels[y + j][x + i] = line
    for x, y in spots:
        pixels[y][x] = lit if (x, y - 1) not in spots or (x - 1, y) not in spots else shade if (x + 1, y) not in spots or (x, y + 1) not in spots else base
    return pixels


# Where the parts are in the picture of a screen. The same numbers are in StorageScreen.
HEADER, ROW, FOOTER = 16, 18, 8
WIDE = 64
EXTRAS = 128


def screen(metal):
    """A look into the open chest from above: its lid at the top, then one row of slots, then the front with the lock."""
    glint, lit, base, shade, line = METALS[metal]
    c = Canvas()
    for top, width in ((0, 190), (WIDE, 244)):
        row, front, end = top + HEADER, top + HEADER + ROW, top + HEADER + ROW + FOOTER
        c.frame(0, top, width, end, OUTLINE, OUTLINE)
        # The inside
        c.fill(11, top + 14, width - 11, front, dark(150))
        c.fill(11, top + 14, width - 11, top + 15, dark(190))
        c.fill(10, top + 14, 11, front, OUTLINE)
        c.fill(width - 11, top + 14, width - 10, front, OUTLINE)
        c.fill(11, front, width - 11, front + 1, OUTLINE)
        # The walls
        c.fill(3, top + 14, 4, front + 1, light(60))
        c.fill(9, top + 14, 10, front + 1, dark(70))
        c.fill(width - 10, top + 14, width - 9, front + 1, light(60))
        c.fill(width - 4, top + 14, width - 3, front + 1, dark(70))
        c.fill(11, front + 1, width - 11, front + 2, light(60))
        # The lid, with room for the title
        c.fill(3, top + 3, width - 3, top + 4, light(70))
        c.fill(3, top + 12, width - 3, top + 13, dark(70))
        c.fill(3, top + 13, width - 3, top + 14, OUTLINE)
        # Metal all around
        c.fill(1, top + 1, width - 1, top + 2, lit)
        c.fill(1, top + 2, width - 1, top + 3, shade)
        for x, left, right in ((1, lit, shade), (width - 3, base, shade)):
            c.fill(x, top + 1, x + 1, end - 1, left)
            c.fill(x + 1, top + 2, x + 2, end - 1, right)
        c.fill(1, end - 3, width - 1, end - 2, base)
        c.fill(1, end - 2, width - 1, end - 1, shade)
        c.fill(1, top + 1, 3, top + 2, glint)
        for x in (1, width - 7):
            for y in (top + 1, end - 7):
                corner(c, x, y, metal, right=x > 1, bottom=y > top + 1)
        # The lock
        middle = width // 2
        c.fill(middle - 5, front, middle + 5, end, line)
        c.fill(middle - 4, front + 1, middle + 4, end - 1, base)
        c.frame(middle - 4, front + 1, middle + 4, end - 1, lit, shade)
        c.fill(middle - 1, front + 3, middle + 1, end - 2, line)
    # One slot, and what is dragged on the scroll bar.
    c.fill(0, EXTRAS, 18, EXTRAS + 18, light(28))
    c.frame(0, EXTRAS, 18, EXTRAS + 18, dark(130), light(70))
    c.fill(20, EXTRAS, 30, EXTRAS + 15, line)
    c.fill(21, EXTRAS + 1, 29, EXTRAS + 14, base)
    c.frame(21, EXTRAS + 1, 29, EXTRAS + 14, lit, shade)
    for y in (5, 7, 9):
        c.fill(23, EXTRAS + y, 27, EXTRAS + y + 1, shade)
    return c.pixels


def corner(c, x, y, metal, right, bottom):
    """A plate of six pixels with a rivet, cut off towards the inside."""
    glint, lit, base, shade, line = METALS[metal]
    for j in range(6):
        for i in range(6):
            outside_x, outside_y = 5 - i if right else i, 5 - j if bottom else j
            if outside_x + outside_y > 6:
                continue
            value = shade if outside_x + outside_y == 6 or right and outside_x == 0 or bottom and outside_y == 0 else lit if outside_x == 0 or outside_y == 0 else base
            c.fill(x + i, y + j, x + i + 1, y + j + 1, value)
    rivet_x, rivet_y = x + (3 if right else 2), y + (3 if bottom else 2)
    c.fill(rivet_x, rivet_y, rivet_x + 1, rivet_y + 1, line)


def textures():
    pictures = {}
    for metal in METALS:
        pictures[f"entity/chest/{metal}"] = trim(metal)
        # From inside the chest, as vanilla names them: its left half goes on to the west.
        pictures[f"entity/chest/{metal}_left"] = trim(metal, "west")
        pictures[f"entity/chest/{metal}_right"] = trim(metal, "east")
        pictures[f"item/{metal}_storage_upgrade"] = upgrade(metal)
        pictures[f"gui/container/{metal}_storage"] = screen(metal)
    return pictures
