"""Plates, trays and the cutting board. Used by textures.py.

Plates and boards are seen from above. The rows that they leave free are for their sides:
the models in tools/tableware use them.
"""
import shading

# The colors of vanilla's planks, from dark to light.
WOODS = {
    "oak": "67502c 7e6237 967441 9f844d af8f55 b8945f c29d62",
    "spruce": "553a1f 5a4424 614b2e 70522e 7a5a34 82613a 886539",
    "birch": "9e8b61 a59467 ae9f76 b8a875 c8b77a d7c185 d7cb8d",
    "jungle": "68462f 785437 976a44 9f714a aa7954 b88764 bf8e6b",
    "acacia": "884728 8f4c2a 99502b a05630 ad5d32 ba6337 c26d3f",
    "dark_oak": "291a0c 301e0e 3a2411 3e2912 492f17 4f3218 53381a",
    "mangrove": "5d1c1e 642423 6f2a2d 753136 773934 7f4234 8b4d3a",
    "cherry": "cd8580 dd9d97 e1a8a1 e6b3ad e7bab4 e7c2bb e7cac5",
    "pale_oak": "c0b2b2 c7b8b8 d2c6c7 ddcecd e7e3e1 faefee fffbf8",
    "poplar": "766665 7e6f6c 877974 91857b 9c9086 a79b8c aaa191",
    "bamboo": "907e3a 998741 b7ab49 c8b14d d3bb50 d9c25e e3cc6a",
    "crimson": "3f1e2d 442131 4b2737 5c3042 6a344b 7e3a56 863e5a",
    "warped": "113835 1e4340 1f5752 2e5f51 287067 398382 3a8e8c",
}
# The colors of vanilla's wool. White is the plain plate.
DYES = {"white": "e7e0d1", "orange": "f07613", "magenta": "bd44b3", "light_blue": "3aafd9", "yellow": "f8c627", "lime": "70b919", "pink": "ed8dac",
        "gray": "4b5154", "light_gray": "8e8e86", "cyan": "158991", "purple": "792aac", "blue": "35399d", "brown": "724728", "green": "546d1b",
        "red": "a12722", "black": "24262c"}
STONEWARE = {"terracotta": "985e43", "deepslate": "505054"}

ROUND = """
................
.....######.....
...##########...
..############..
..############..
.##############.
.##############.
.##############.
.##############.
.##############.
.##############.
..############..
..############..
...##########...
.....######.....
................
"""
SQUARE = "\n".join(["." * 16, "..############..", *[".##############."] * 12, "..############..", "." * 16])
# Goes on to the left and right, and looks the same from both sides. Below it are its front, its ends and its feet.
TRAY = """
7677776777677777
4444344444434444
5555444555554555
4433344444333444
5554455555445555
5544555544555555
4444334444433344
5544455555554455
4444434444444344
7777767777677767
2212222122221222
1211211211211211
6766766767676676
2222222222222222
2122221222122122
1011011101101101
"""
GRAIN = """
5555545555555455
4555554455555544
4444555555445555
5544444455555544
5555554444444555
4455555555554444
4444445555555555
5555444444455555
5555555544444444
4445555555555444
4444444555555555
5555544444455555
5555555555444444
4455555555555544
4444455554444455
5555555444455555
"""
# Rare darker (-) and lighter (+) dots in stoneware
SPECKS = """
................
..........-.....
....-......+....
.......+........
...+......-..-..
......-.........
..-......+...+..
.....+.....-....
...-....-.......
..........+..-..
.+....-.........
....+......-....
.......-.+......
.....-......+...
........-.......
................
"""
# With a groove for juice around it, and two cuts. The gap in the handle is a real hole.
BOARD = ("""
................
................
................
..899989998898..
..944444444452..
..946676656672..
..84566636657294
..946553763682.5
..946637637672.4
..94567637657242
..846665766672..
..957787778772..
..622322223221..
................
................
2323122321232122
""", dict(zip("0123456789", ("#6f5330", "#80623a", "#947244", "#a37f4c", "#b18a53", "#bd965c", "#c8a166", "#d2ad72", "#dab87e", "#e6c994"))))


def color(text):
    return (*bytes.fromhex(text), 255)


def rings(shape):
    """How far every pixel is from the edge, and which way the edge faces: 1 to the light, -1 away from it."""
    rows = shape.split()
    solid = {(x, y) for y in range(16) for x in range(16) if rows[y][x] == "#"}
    result, ring = {}, 0
    while solid:
        edge = {p for p in solid if any((p[0] + dx, p[1] + dy) not in solid for dx, dy in shading.NEIGHBORS)}
        for x, y in edge:
            side = 15 - x - y
            result[x, y] = ring, 0 if abs(side) <= 1 else 1 if side > 0 else -1
        solid -= edge
        ring += 1
    return result


def plate(shape, shades):
    """@param shades(x, y, steps, lip) the color of a pixel, some steps lighter or darker"""
    pixels = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    for (x, y), (ring, side) in rings(shape).items():
        # A bright lip, a flat rim, and the step down into the hollow, which is dark towards the light.
        steps = (1, 1.5, -1)[side] if ring == 0 else (0, 0.4, -0.5)[side] if ring == 1 else (-0.8, -1.6, 0.8)[side] if ring == 2 else 0.4 if ring == 3 and side < 0 else 0
        pixels[y][x] = shades(x, y, steps, ring == 0)
    for x in range(16):
        pixels[0][x] = shades(x, 0, -0.6 - x % 5 // 4 * 0.6, True)
        pixels[15][x] = shades(x, 15, -2.4, True)
    return pixels


def glazed(base, rim=None):
    return lambda x, y, steps, lip: shading.shift(color(rim if rim and lip else base), steps)


def speckled(base):
    dots = SPECKS.split()
    return lambda x, y, steps, lip: shading.shift(color(base), steps + {"-": -1, "+": 1, ".": 0}[dots[y][x]])


def wooden(palette, grain=GRAIN):
    levels, rows = [color(c) for c in palette.split()], grain.split()
    return lambda x, y, steps, lip=False: levels[max(0, min(6, round(int(rows[y][x]) - 0.6 + steps * 1.6)))]


def tray(shades):
    """Its edge catches the light, so it is lighter than any plank."""
    shades = [*shades, shading.shift(shades[-1], 1)]
    return [[shades[int(level)] for level in row] for row in TRAY.split()]


def textures():
    result = {f"{name}_rimmed_plate" if name != "white" else "plate": plate(ROUND, glazed(DYES["white"], dye if name != "white" else None)) for name, dye in DYES.items()}
    result |= {f"{name}_plate": plate(ROUND, glazed(dye)) for name, dye in DYES.items() if name != "white"}
    for name, stone in STONEWARE.items():
        result[f"{name}_plate"] = plate(ROUND, speckled(stone))
        result[f"square_{name}_plate"] = plate(SQUARE, speckled(stone))
    for name, palette in WOODS.items():
        result[f"{name}_plate"] = plate(ROUND, wooden(palette))
        result[f"{name}_tray"] = tray([color(shade) for shade in palette.split()])
    return result
