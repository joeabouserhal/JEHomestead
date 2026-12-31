"""The baker's oven and its menu. Used by textures.py.

The bricks are vanilla's own texture, in the world and in the menu, so resource packs change them too.
"""
import random

from furniture_art import Canvas, cut, dark, flecks, solid

# The stone of the worktop, from light to dark, and the flour on it.
STONE_LIGHT, STONE, STONE_SHADE, STONE_EDGE, STONE_DARK = (solid(color) for color in ("dcd6ca", "cfc8bb", "c2baac", "a89f90", "7d7568"))
FLOUR, FLOUR_THIN = solid("f8f5ee"), solid("e6e1d6")
IRON, IRON_LIGHT, IRON_DARK, BLACK = (solid(color) for color in ("4a4e52", "6a7074", "36393c", "1f2022"))
SOOT, SOOT_LIGHT, SOOT_DARK = (solid(color) for color in ("40302a", "4d3a32", "2e221d"))
GLOW, GLOW_LIGHT, GLOW_DARK = (solid(color) for color in ("8a4423", "a8582b", "672f18"))
RED, ORANGE, YELLOW, PALE = (solid(color) for color in ("a83c12", "e0701c", "f6aa34", "ffe384"))
WOOD_LIGHT, WOOD, WOOD_SHADE, WOOD_DARK = (solid(color) for color in ("c9a468", "b8935a", "a07c48", "6b4f2a"))


def bricks(canvas, brick, bright, joint):
    """The inside of the oven, laid like vanilla's bricks."""
    canvas.fill(0, 0, 16, 16, brick)
    for y in range(0, 16, 4):
        canvas.fill(0, y + 3, 16, y + 4, joint)
        for x in range(4 if y % 8 else 0, 16, 8):
            canvas.fill(x, y, x + 1, y + 3, joint)
            canvas.fill(x + 2, y, x + 5, y + 1, bright)


def flames(canvas, left, floor, heights):
    """One column of fire for each height, bright at the bottom."""
    for x, height in enumerate(heights):
        for y in range(height):
            share = y / height
            canvas.fill(left + x, floor - 1 - y, left + x + 1, floor - y, PALE if share < 0.2 else YELLOW if share < 0.5 else ORANGE if share < 0.85 else RED)


def blocks():
    top, parts, inside, glow, fire, glass = (Canvas() for _ in range(6))

    top.fill(0, 0, 16, 16, STONE)
    flecks(top, STONE_LIGHT, (1, 2, 3), (10, 1, 3), (5, 7, 2), (12, 9, 3), (2, 13, 3), (9, 14, 2))
    flecks(top, STONE_SHADE, (6, 3, 3), (1, 6, 2), (12, 5, 2), (8, 11, 3), (3, 10, 2), (13, 13, 2))
    # A thin dusting with a few thicker spots.
    for x, y, length in ((5, 8, 6), (4, 9, 8), (5, 10, 5), (10, 7, 3), (3, 4, 2), (13, 11, 1), (6, 12, 2)):
        top.fill(x, y, x + length, y + 1, FLOUR_THIN)
    for x, y, length in ((6, 9, 4), (7, 8, 2), (11, 8, 1), (4, 4, 1)):
        top.fill(x, y, x + length, y + 1, FLOUR)

    # The edge of the worktop, the iron of the door and the baking tray, and the rolling pin.
    parts.fill(0, 0, 16, 1, STONE_LIGHT)
    parts.fill(0, 1, 16, 2, STONE_EDGE)
    parts.fill(0, 2, 16, 6, IRON)
    parts.fill(0, 2, 16, 3, IRON_LIGHT)
    parts.fill(0, 5, 16, 6, IRON_DARK)
    parts.fill(0, 6, 16, 10, solid("c8ccce"))
    parts.fill(0, 6, 16, 7, solid("e8eaeb"))
    parts.fill(0, 9, 16, 10, solid("969b9e"))
    parts.fill(0, 10, 16, 13, WOOD)
    parts.fill(0, 10, 16, 11, WOOD_LIGHT)
    parts.fill(0, 12, 16, 13, WOOD_SHADE)
    flecks(parts, WOOD_SHADE, (3, 11, 3), (10, 11, 4))
    parts.fill(0, 13, 16, 16, WOOD_DARK)

    bricks(inside, SOOT, SOOT_LIGHT, SOOT_DARK)
    bricks(glow, GLOW, GLOW_LIGHT, GLOW_DARK)
    bricks(fire, GLOW, GLOW_LIGHT, GLOW_DARK)
    flames(fire, 4, 13, (2, 4, 3, 5, 4, 2, 4, 3))

    # Nearly clear, with a shine in one corner as on vanilla's glass.
    shine = (0xe4, 0xf2, 0xf5, 255)
    for x, y in ((5, 8), (4, 9), (11, 11)):
        glass.fill(x, y, x + 1, y + 1, shine)
    pictures = {"top": top, "parts": parts, "inside": inside, "inside_on": glow, "fire": fire, "glass": glass}
    return {f"bakers_oven_{name}": cut(canvas) for name, canvas in pictures.items()}


# The menu, which BakersOvenMenu and BakersOvenScreen describe.
WIDTH, HEIGHT, COUNTER_HEIGHT = 176, 134, 80
RECIPES, PICTURE = (8, 17, 128, 36), (140, 18, 32, 32)
WINDOW = (37, 86, 44, 38)
ARROW = (98, 111)
FUEL, RESULTS = (12, 112), [(134 + 18 * (i % 2), 93 + 18 * (i // 2)) for i in range(4)]


def sunken(canvas, x, y, width, height, inside, shade, shine):
    canvas.fill(x - 1, y - 1, x + width + 1, y + height + 1, inside)
    canvas.frame(x - 1, y - 1, x + width + 1, y + height + 1, shade, shine)


def arrow(canvas, x, y, color):
    canvas.fill(x, y + 6, x + 15, y + 9, color)
    for column in range(8):
        canvas.fill(x + 15 + column, y + column, x + 16 + column, y + 15 - column, color)


def menu():
    """The worktop seen from above, and below it the front of the oven. Where this is see-through, the game shows the bricks."""
    c = Canvas()
    chance = random.Random(7)
    # The bricks get a dark outline and a shadow under the worktop.
    c.frame(0, COUNTER_HEIGHT - 6, WIDTH, HEIGHT, dark(255), dark(255))
    c.fill(1, COUNTER_HEIGHT, WIDTH - 1, COUNTER_HEIGHT + 2, dark(110))
    c.fill(1, HEIGHT - 3, WIDTH - 1, HEIGHT - 1, dark(80))

    c.rounded(0, 0, WIDTH, COUNTER_HEIGHT, 4, solid("2f2b26"))
    c.rounded(1, 1, WIDTH - 1, COUNTER_HEIGHT - 1, 3, STONE_LIGHT)
    c.rounded(2, 2, WIDTH - 1, COUNTER_HEIGHT - 1, 3, STONE)
    for _ in range(70):
        x, y, length = chance.randrange(4, WIDTH - 10), chance.randrange(3, COUNTER_HEIGHT - 8), chance.randrange(2, 6)
        c.fill(x, y, x + length, y + 1, chance.choice((STONE_LIGHT, STONE_SHADE)))
    c.fill(1, COUNTER_HEIGHT - 5, WIDTH - 1, COUNTER_HEIGHT - 4, STONE_LIGHT)
    c.fill(1, COUNTER_HEIGHT - 4, WIDTH - 1, COUNTER_HEIGHT - 1, STONE_EDGE)

    # The recipes lie on a wooden board, and the chosen one in some flour.
    x, y, width, height = RECIPES
    c.rounded(x - 3, y - 3, x + width + 3, y + height + 3, 3, WOOD_DARK)
    c.rounded(x - 2, y - 2, x + width + 2, y + height + 2, 2, WOOD_LIGHT)
    c.fill(x - 1, y - 1, x + width + 2, y + height + 2, WOOD)
    for line in range(y + 3, y + height, 7):
        for start in range(x + line * 5 % 11, x + width - 12, 31):
            c.fill(start, line, start + 13, line + 1, WOOD_SHADE)
    x, y, width, height = PICTURE
    middle_x, middle_y = x + width / 2, y + height / 2
    for row in range(y - 2, y + height + 2):
        for column in range(x - 2, x + width + 2):
            distance = (((column + 0.5 - middle_x) / 17.5) ** 2 + ((row + 0.5 - middle_y) / 17.5) ** 2) ** 0.5 + chance.random() * 0.16
            if distance < 1:
                c.pixels[row][column] = FLOUR if distance < 0.86 else FLOUR_THIN

    # The door with its handle and window.
    x, y, width, height = WINDOW
    c.rounded(x - 5, y - 5, x + width + 5, y + height + 5, 3, BLACK)
    c.rounded(x - 4, y - 4, x + width + 4, y + height + 4, 2, IRON)
    c.frame(x - 4, y - 3, x + width + 4, y + height + 3, IRON_LIGHT, IRON_DARK)
    c.fill(x - 1, y - 1, x + width + 1, y + height + 1, BLACK)
    c.fill(x, y, x + width, y + height, SOOT_DARK)
    c.fill(x, y + height - 9, x + width, y + height - 7, IRON_LIGHT)
    c.fill(x, y + height - 8, x + width, y + height - 7, IRON)

    arrow(c, *ARROW, solid("4a342b"))
    for place in [FUEL, *RESULTS]:
        sunken(c, *place, 16, 16, solid("8b8b8b"), solid("373737"), solid("ffffff"))
    left, top = min(RESULTS)
    c.frame(left - 2, top - 2, left + 36, top + 36, dark(255), dark(255))
    c.frame(FUEL[0] - 2, FUEL[1] - 2, FUEL[0] + 18, FUEL[1] + 18, dark(255), dark(255))
    return c.pixels


def sprites():
    """The oven's inside while it burns, and the progress of the arrow."""
    progress = Canvas()
    arrow(progress, 0, 0, solid("ffffff"))
    window = Canvas()
    width, height = WINDOW[2:]
    window.fill(0, 0, width, height, GLOW_DARK)
    for y in range(0, height, 8):
        window.fill(0, y, width, y + 7, GLOW)
        for x in range(12 if y % 16 else 4, width, 16):
            window.fill(x, y, x + 1, y + 7, GLOW_DARK)
    flames(window, 0, height, [2 + (x * 7 % 5 + x * 3 % 4) for x in range(width)])
    window.fill(0, height - 9, width, height - 8, IRON_LIGHT)
    window.fill(0, height - 8, width, height - 7, IRON)
    return {"window_on": [row[:width] for row in window.pixels[:height]], "bake_progress": [row[:23] for row in progress.pixels[:15]]}
