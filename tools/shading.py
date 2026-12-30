"""Lights the item pictures the way vanilla's food is lit, used by textures.py.

A picture is drawn with a few flat colors per material. This adds what vanilla's
food has on top: every piece runs from a highlight at the top left to a shadow at
the bottom right, lights lean to yellow and shadows to red, and the outline gets
lighter towards the light.
"""
import math

# How much lighter or darker one step is. Vanilla's shades of one material are about this far apart.
STEP = 0.05
NEIGHBORS = ((1, 0), (-1, 0), (0, 1), (0, -1))


def to_lab(color):
    """To Oklab, in which equal steps look equally large."""
    r, g, b = (c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in (v / 255 for v in color[:3]))
    l, m, s = (max(v, 0) ** (1 / 3) for v in (0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b,
                                              0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b,
                                              0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b))
    return (0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s)


def from_lab(lab):
    light, a, b = lab
    l, m, s = (v ** 3 for v in (light + 0.3963377774 * a + 0.2158037573 * b, light - 0.1055613458 * a - 0.0638541728 * b,
                               light - 0.0894841775 * a - 1.2914855480 * b))
    linear = (4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s, -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
              -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s)
    return tuple(round(255 * min(1, max(0, 12.92 * c if c <= 0.0031308 else 1.055 * max(c, 0) ** (1 / 2.4) - 0.055))) for c in linear)


def shift(color, steps):
    """Makes a color lighter or darker, and turns it to yellow or to red, as light and shadow do."""
    light, a, b = to_lab(color)
    chroma, hue = math.hypot(a, b), math.atan2(b, a)
    goal = math.radians(95 if steps > 0 else 25 if math.cos(hue) > -0.3 else 165)
    turn = (goal - hue + math.pi) % (2 * math.pi) - math.pi
    hue += max(-0.05, min(0.05, turn)) * abs(steps)
    before, light = light, min(0.99, max(0.1, light + steps * STEP))
    # Dark colors get richer in the light, bright ones paler.
    chroma *= light / before if before < 0.6 or steps < 0 else 1 - 0.05 * steps
    return (*from_lab((light, chroma * math.cos(hue), chroma * math.sin(hue))), 255)


def pieces(grid, lines):
    """The connected parts between the outlines."""
    left = {(x, y) for y in range(16) for x in range(16) if grid[y][x] != "." and grid[y][x] not in lines}
    while left:
        piece, todo = set(), [left.pop()]
        while todo:
            x, y = todo.pop()
            piece.add((x, y))
            for dx, dy in NEIGHBORS:
                if (x + dx, y + dy) in left:
                    left.remove((x + dx, y + dy))
                    todo.append((x + dx, y + dy))
        yield piece


def outlines(grid, colors):
    """The characters that are dark and mostly at the edge of the picture."""
    edge, total = {}, {}
    for y, row in enumerate(grid):
        for x, char in enumerate(row):
            total[char] = total.get(char, 0) + 1
            if any(not (0 <= x + dx < 16 and 0 <= y + dy < 16) or grid[y + dy][x + dx] == "." for dx, dy in NEIGHBORS):
                edge[char] = edge.get(char, 0) + 1
    return {char for char in total if char != "." and edge.get(char, 0) > 0.55 * total[char] and to_lab(colors[char])[0] < 0.62}


def light(grid, colors, strength=1.0):
    """Returns the lit picture."""
    lines = outlines(grid, colors)
    pixels = [[colors[char] for char in row] for row in grid]
    solid = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and grid[y][x] != "."

    for piece in pieces(grid, lines):
        if len(piece) < 6:
            continue

        along = [x + y for x, y in piece]
        low, high = min(along), max(along)
        middle, half = (low + high) / 2, max(1.5, (high - low) / 2)
        value = {(x, y): to_lab(pixels[y][x])[0] for x, y in piece}
        # What is already darker towards the bottom right needs less.
        slope = sum((x + y - middle) / half * v for (x, y), v in value.items()) / max(1e-6, sum(((x + y - middle) / half) ** 2 for x, y in piece))
        needed = max(0.0, min(2.6, 2.6 + slope / STEP)) * strength

        for x, y in piece:
            tilt = (x + y - middle) / half
            steps = -needed * tilt
            if (x + 1, y) not in piece or (x, y + 1) not in piece:
                steps -= 0.5 * strength
            if (x + y) % 2 == 0:
                steps += 0.3
            pixels[y][x] = shift(pixels[y][x], max(-3, min(2, round(steps))))

    for y in range(16):
        for x in range(16):
            if grid[y][x] in lines:
                # Towards the light if the open side of the outline is at the top or left.
                open_to = sum(-dx - dy for dx, dy in NEIGHBORS if not solid(x + dx, y + dy))
                pixels[y][x] = shift(pixels[y][x], 1 if open_to > 0 else -1 if open_to < 0 and y > 8 else 0)
    return pixels
