"""Gives the icons with a gold ground the same gold, and those with a silver one the same silver, used by icon_art.py.

The ground is found by spreading out from a few points for as long as the color changes little. It gets one gold
or silver for all icons. The figures, letters and rings keep their colors.
"""
import collections
import math

GOLD, SILVER = (230, 190, 104), (196, 199, 205)
SILVERED = ("glykophilousa", "christ_the_teacher")

# How much the color may change, where the ground is, and walls around what has nearly the same color. In parts of the picture.
GROUNDS = {
    "mother_of_god": (26, [(.05, .3), (.95, .3), (.35, .1), (.75, .3), (.28, .33), (.26, .30), (.25, .40), (.24, .42)], []),
    "archangel_michael": (26, [(.05, .1), (.95, .1), (.5, .03), (.3, .2), (.7, .2), (.33, .41), (.31, .39)], []),
    "holy_face": (40, [(.05, .1), (.95, .1), (.05, .9), (.95, .9), (.25, .2), (.75, .2), (.2, .65), (.8, .65), (.5, .95), (.05, .94)], [
        # the arms of the cross behind him
        [(.05, .358), (.09, .4), (.27, .4), (.24, .553), (.1, .553), (.035, .588), (.033, .47)],
        [(.985, .365), (.93, .4), (.77, .4), (.79, .553), (.93, .553), (.99, .58), (.995, .47)],
        [(.36, .06), (.4, .1), (.405, .14), (.605, .125), (.605, .1), (.64, .05), (.58, .043), (.45, .043)]]),
    "christ_pantocrator": (21, [(.1, .3), (.9, .3), (.5, .02), (.3, .15), (.7, .15), (.3, .25), (.7, .25)], [
        # his head
        [(.52, .093), (.6, .102), (.67, .135), (.705, .18), (.715, .23), (.705, .27), (.68, .32), (.68, .36), (.67, .41), (.69, .45),
         (.3, .45), (.36, .4), (.395, .385), (.37, .34), (.345, .29), (.33, .23), (.34, .18), (.375, .135), (.44, .102)]]),
    "john_the_baptist": (26, [(.03, .4), (.95, .1), (.5, .01), (.32, .15), (.7, .15), (.3, .3), (.73, .42), (.80, .29)], []),
    "saint_spyridon": (24, [(.03, .3), (.97, .3), (.5, .02), (.3, .2), (.75, .25)], []),
    "saint_barbara": (24, [(.03, .3), (.97, .3), (.5, .01), (.3, .1), (.72, .1), (.26, .25)], []),
    "saint_charbel": (28, [(.03, .3), (.97, .4), (.5, .005), (.28, .1), (.7, .1), (.27, .25), (.71, .25), (.5, .045)], []),
    "patriarch_elias_hoayek": (26, [(.05, .3), (.3, .03), (.7, .03), (.95, .2), (.3, .3), (.72, .1), (.3, .12), (.5, .012), (.05, .5), (.7, .2), (.42, .1), (.6, .1), (.41, .17), (.62, .17), (.97, .27), (.1, .635)], []),
    "glykophilousa": (40, [(.5, .03), (.05, .2), (.95, .2), (.95, .4), (.04, .38), (.04, .5), (.8, .2), (.015, .78), (.01, .85), (.01, .72)], []),
    "christ_the_teacher": (40, [(.5, .03), (.05, .2), (.95, .2), (.95, .5), (.04, .5), (.85, .4), (.2, .48)], [
        # his halo, which shines like silver
        [(.474 + .343 * math.cos(turn / 20 * math.pi), .314 + .343 * 2 / 3 * math.sin(turn / 20 * math.pi)) for turn in range(40)]]),
    "saint_george": (36, [(.03, .3), (.97, .3), (.5, .02), (.4, .1), (.6, .5), (.06, .75), (.35, .67), (.71, .59), (.96, .5)], [
        # the ground that he rides on, his armor, and his head
        [(0, .87), (.025, .845), (.13, .8), (.31, .76), (.455, .734), (.49, .76), (.62, .717), (.717, .7), (.79, .672), (.92, .605), (1, .598), (1, 1), (0, 1)],
        [(.21, .165), (.347, .165), (.526, .243), (.557, .28), (.515, .318), (.62, .5), (.604, .581), (.64, .68), (.55, .688), (.478, .614), (.395, .598), (.222, .491), (.27, .433), (.294, .4), (.312, .334)],
        [(.375, .09), (.41, .068), (.46, .066), (.5, .085), (.515, .115), (.5, .145), (.46, .17), (.4, .165), (.37, .13)]]),
}

# Worn or faint grounds lose their small marks. The halo is drawn again: its middle, its radius in widths, and its color.
# Then the lines in it, and the parts that stay, such as letters, as left, top, right and bottom.
WORN = {
    "holy_face": ((.521, .494, .473), (158, 112, 46), [], []),
    "archangel_michael": ((.507, .25, .236), (184, 132, 62), [], [(.08, .06, .24, .2), (.79, .06, .94, .2)]),
    "christ_pantocrator": ((.517, .25, .295), (196, 88, 58), [(.2, .197, .9, .197), (.2, .295, .9, .295), (.45, 0, .45, .2), (.555, 0, .555, .2)],
                           [(.07, .23, .17, .315), (.885, .23, .985, .315)]),
}


# Burnt edges, which become gold as well.
BURNT = {"christ_pantocrator": [(0, 0, 1, .022), (0, 0, .02, .95), (.94, .93, 1, 1), (0, .94, .06, 1)]}


def leaf(name, x, y):
    """Gold or silver with small differences, the same for all icons."""
    def noise(a, b):
        return ((a * 374761393 + b * 668265263 ^ 0x5bd1e995) * 1274126177 >> 13 & 255) / 255
    light = 1 + 0.03 * (noise(x // 5, y // 3) - 0.5) + 0.03 * (noise(x, y) - 0.5)
    return tuple(min(255, round(channel * light)) for channel in (SILVER if name in SILVERED else GOLD))


def inside(x, y, polygon):
    result = False
    for (x0, y0), (x1, y1) in zip(polygon, polygon[1:] + polygon[:1]):
        if (y0 > y) != (y1 > y) and x < (x1 - x0) * (y - y0) / (y1 - y0) + x0:
            result = not result
    return result


def neighbors(i, width, size):
    x = i % width
    return [j for j, there in ((i - 1, x > 0), (i + 1, x < width - 1), (i - width, i >= width), (i + width, i + width < size)) if there]


def median(pixels, width, radius):
    """Without the gaps between the stones of a mosaic."""
    def at(i):
        x = i % width
        near = [pixels[i + dy * width + dx] for dy in range(-radius, radius + 1) for dx in range(-radius, radius + 1)
                if 0 <= x + dx < width and 0 <= i + dy * width + dx < len(pixels)]
        return tuple(sorted(channel)[len(near) // 2] for channel in zip(*near))
    return [at(i) for i in range(len(pixels))]


def difference(a, b):
    """Counts the color more than the light."""
    r, g, b = a[0] - b[0], a[1] - b[1], a[2] - b[2]
    light = (r + g + b) / 3
    return (0.5 * light * light + 1.2 * ((r - light) ** 2 + (g - light) ** 2 + (b - light) ** 2)) ** 0.5


def spread(pixels, width, height, tolerance, starts, walls):
    ground = bytearray(width * height)
    closed = [any(inside((i % width + 0.5) / width, (i // width + 0.5) / height, wall) for wall in walls) for i in range(width * height)] if walls else ground
    for x, y in starts:
        start = int(y * height) * width + int(x * width)
        todo = collections.deque([(start, pixels[start])])
        while todo:
            i, color = todo.popleft()
            for j in neighbors(i, width, len(pixels)):
                if not ground[j] and not closed[j] and difference(pixels[j], color) < tolerance * 0.75:
                    ground[j] = 1
                    todo.append((j, tuple(c + (p - c) * 0.04 for c, p in zip(color, pixels[j]))))
    return ground


def figures(ground, width):
    """The large parts that are not ground. Small ones are letters and stains."""
    found, seen = bytearray(len(ground)), bytearray(ground)
    for start in range(len(ground)):
        if not seen[start]:
            seen[start] = 1
            part = [start]
            for i in part:
                for j in neighbors(i, width, len(ground)):
                    if not seen[j]:
                        seen[j] = 1
                        part.append(j)
            if len(part) > 1200:
                for i in part:
                    found[i] = 1
    return found


def surroundings(pixels, ground, width, height, radius=14):
    """The color of the old ground around each pixel."""
    sums = [[0.0] * 4 for _ in range((width + 1) * (height + 1))]
    for y in range(height):
        line = [0.0] * 4
        for x in range(width):
            i = y * width + x
            if ground[i]:
                line = [line[0] + pixels[i][0], line[1] + pixels[i][1], line[2] + pixels[i][2], line[3] + 1]
            above = sums[y * (width + 1) + x + 1]
            sums[(y + 1) * (width + 1) + x + 1] = [a + b for a, b in zip(line, above)]

    def at(i):
        x, y = i % width, i // width
        x0, x1, y0, y1 = max(0, x - radius), min(width, x + radius + 1), max(0, y - radius), min(height, y + radius + 1)
        r, g, b, count = (d - c - e + a for a, c, d, e in zip(sums[y0 * (width + 1) + x0], sums[y0 * (width + 1) + x1], sums[y1 * (width + 1) + x1], sums[y1 * (width + 1) + x0]))
        return (r / count, g / count, b / count) if count > 0.5 else None
    return at


def mark(name, x, y, width, height):
    """How much of a drawn halo is at this place."""
    (cx, cy, radius), _, lines, _ = WORN[name]
    dx, dy = x - cx * width, y - cy * height
    far = (dx * dx + dy * dy) ** 0.5 - radius * width
    away = abs(far)
    if far < 0:
        for x0, y0, x1, y1 in lines:
            if x0 * width <= x <= x1 * width and y0 * height <= y <= y1 * height or x0 == x1 and y <= y1 * height or y0 == y1:
                away = min(away, abs(x - x0 * width) if x0 == x1 else abs(y - y0 * height))
    return 0.75 * min(1, max(0, 3 - away))


def without_glare(pixels, width, height):
    """Takes what shines on the halo of the Glykophilousa from further along the halo, and thins the raised silver lines on the robes."""
    cx, cy, turn = .384 * width, .291 * height, math.radians(-32)
    clean = median(pixels, width, 2)
    for i, color in enumerate(pixels):
        dx, dy = i % width - cx, i // width - cy
        if .2 * width < math.hypot(dx, dy) < .312 * width and dy < 0 and -.4 < math.atan2(dx, -dy) < .32:
            old = clean[i]
            if old[0] > 150 and old[1] > 130:
                clean[i] = clean[round(cy + dx * math.sin(turn) + dy * math.cos(turn)) * width + round(cx + dx * math.cos(turn) - dy * math.sin(turn))]
    return clean


def regild(name, pixels, width, height, scale):
    """Changes the pixels, which are as large as the final ones divided by the scale. Returns how much of each is gold now."""
    tolerance, starts, walls = GROUNDS[name]
    if name == "glykophilousa":
        pixels = without_glare(pixels, width, height)
    smooth = median(pixels, width, 3 if name in SILVERED else 2 if name == "saint_george" else 1) if walls or name in SILVERED else pixels
    ground = spread(smooth, width, height, tolerance, starts, walls)
    figure = figures(ground, width)
    for x0, y0, x1, y1 in BURNT.get(name, []):
        for y in range(round(y0 * height), round(y1 * height)):
            figure[y * width + round(x0 * width):y * width + round(x1 * width)] = bytes(round(x1 * width) - round(x0 * width))
    near = bytearray(ground)
    for _ in range(2):
        near = bytearray(near[i] or any(near[j] for j in neighbors(i, width, len(near))) for i in range(len(near)))
    around = surroundings(smooth, ground, width, height)
    # A mosaic and silver in relief are less even than paint.
    low, high = (26, 60) if name == "saint_george" or name in SILVERED else (16, 42)
    edge = bytearray(figure)
    for _ in range(3):
        edge = bytearray(edge[i] or any(edge[j] for j in neighbors(i, width, len(edge))) for i in range(len(edge)))
    result, amounts = [], []
    for i, color in enumerate(pixels):
        old = around(i) if near[i] or not figure[i] else None
        amount = 0
        if old:
            away = difference(smooth[i] if ground[i] else color, old)
            amount = min(1, max(0, (high - away) / (high - low)))
            amount *= amount * (3 - 2 * amount)
        x, y = i % width, i // width
        new, drawn = leaf(name, x // scale, y // scale), 0
        if name in WORN and not figure[i]:
            stays = any(x0 * width <= x <= x1 * width and y0 * height <= y <= y1 * height for x0, y0, x1, y1 in WORN[name][3])
            if stays and old:
                amount = min(1, max(0, (18 - difference(color, old)) / 12))
            elif not edge[i]:
                old, amount = old or color, 1
            drawn = mark(name, x, y, width, height)
            new = tuple(n + (ink - n) * drawn for n, ink in zip(new, WORN[name][1]))
        full = amount ** 4
        result.append(tuple(min(255, max(0, round(full * n + (1 - full) * (c + amount * (n - o))))) for c, n, o in zip(color, new, old)) if amount else color)
        amounts.append(amount * (1 - drawn))
    return result, amounts
