"""Builds the 3D models of foods on plates, and of placed bowls and jars.

    python tools/plated_foods.py              rebuild every model
    python tools/plated_foods.py toast bread  rebuild only these

Big baked goods are drawn whole. Their models with fewer slices are cut from that, for plates and larger for tables.

Each function below builds one food, measured in model units (16 to a block)
from the middle of the plate's hollow. x goes right, z goes towards the player
who placed it, and y goes up from the surface it stands on. The hollow is 10
wide. Surfaces are named in tools/food_painting.py, which also paints each food's
texture.

Keep the shapes simple: a few rounded parts each, with details nearly flush.

The models can also be opened and edited in Blockbench as Java block models.
Rebuilding a food replaces such edits.
"""
import contextlib
import functools
import json
import math
import multiprocessing
import pathlib
import sys

import drink_art
import food_painting as painting
import ice_cream_art
import overlaps
from textures import png

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/jehomestead"
CENTERS = {"plated": (8, 1, 8), "placed": (8, 0, 8)}
FOODS = {}
AXES = painting.FACES


def food(namespace, *names, folder="plated"):
    """Foods in the folder "placed" stand on the ground without a plate."""
    def add(build):
        for name in names:
            FOODS.setdefault(name, []).append((namespace, name, build, folder))
        return build
    return add


# What is left when that many slices of a good are left: areas from low x to high x and from low z to high z.
# These have to fit the shapes in PlacedGoodBlock.
FAR = 99


def quarters(left, slices):
    back, front_left = (-FAR, FAR if left > 1 else 0, -FAR, 0), (-FAR, 0, 0, FAR)
    return [back] if left <= 2 else [back, front_left]


def from_the_right(left, slices, width=8):
    return [(-FAR, width * (left / slices - 0.5), -FAR, FAR)]


def whole(namespace, name, cut=quarters, slices=4, placed=None):
    """A good that is eaten in slices. placed is how much bigger it is on a table than on a plate."""
    def add(build):
        for folder, scale in (("plated", 1), ("placed", placed)):
            for left in range(1, slices + 1) if scale else ():
                def sliced(m, left=left, scale=scale):
                    with m.at(scale=scale), m.cut(cut(left, slices) if left < slices else None):
                        build(m)
                FOODS.setdefault(name, []).append((namespace, name if left == slices else f"{name}_{left}", sliced, folder))
        return build
    return add


def multiply(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]


def rotation(pitch, yaw, roll):
    """Rolls around z, then pitches around x, then turns around y."""
    (cx, sx), (cy, sy), (cz, sz) = ((math.cos(math.radians(a)), math.sin(math.radians(a))) for a in (pitch, yaw, roll))
    rx = [[1, 0, 0], [0, cx, -sx], [0, sx, cx]]
    ry = [[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]
    rz = [[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]
    return multiply(ry, multiply(rx, rz))


def angles(m):
    """The x, y and z angles the game needs for this rotation. It applies x first, then y, then z."""
    y = math.asin(max(-1, min(1, -m[2][0])))
    x, z = math.atan2(m[2][1], m[2][2]), math.atan2(m[1][0], m[0][0])
    return [round(math.degrees(a), 3) + 0.0 for a in (x, y, z)]


class Model:
    def __init__(self, center):
        self.groups = [(rotation(0, 0, 0), center, [])]
        self.group = self.groups[0]
        self.clear = []
        self.ground = center[1]
        self.scale = 1
        self.kept = None

    @contextlib.contextmanager
    def cut(self, areas):
        """Leaves out what is not in these areas. Things that are turned inside of it are never cut through."""
        self.kept = areas and (self.group, [[n * self.scale for n in area] for area in areas])
        yield
        self.kept = None

    @contextlib.contextmanager
    def at(self, x=0, y=0, z=0, pitch=0, yaw=0, roll=0, scale=1):
        """Moves, then rotates and resizes everything added inside the with block."""
        outer, outer_scale = self.group, self.scale
        x, y, z = x * outer_scale, y * outer_scale, z * outer_scale
        matrix, origin, _ = outer
        self.group = (multiply(matrix, rotation(pitch, yaw, roll)),
                      [origin[i] + sum(matrix[i][j] * (x, y, z)[j] for j in range(3)) for i in range(3)], [])
        self.groups.append(self.group)
        self.scale = outer_scale * scale
        yield
        self.group, self.scale = outer, outer_scale

    def box(self, surface, width, height, depth, x=0, y=0, z=0, pitch=0, yaw=0, roll=0, glow=0):
        """A box whose bottom center is at x, y, z. Its own rotation is around its middle."""
        if pitch or yaw or roll:
            with self.at(x, y + height / 2, z, pitch, yaw, roll):
                self.box(surface, width, height, depth, y=-height / 2, glow=glow)
            return
        x, y, z, width, height, depth = (n * self.scale for n in (x, y, z, width, height, depth))
        for left, right, back, front in self.pieces(x - width / 2, x + width / 2, z - depth / 2, z + depth / 2):
            self.group[2].append((surface, (left, y, back), (right, y + height, front), glow))

    def pane(self, name, low, high, faces):
        """A see-through part of a glass. faces are sides with their place on drink_glass.png."""
        self.clear.append((name, self.group, low, high, faces))

    def pieces(self, left, right, back, front):
        """The parts of a box that are not cut away."""
        if not self.kept:
            return [(left, right, back, front)]
        (matrix, origin, _), areas = self.kept
        away = [a - b for a, b in zip(self.group[1], origin)]
        x, z = (sum(matrix[i][n] * away[i] for i in range(3)) for n in (0, 2))
        if any(abs(a - b) > 0.001 for ours, theirs in zip(self.group[0], matrix) for a, b in zip(ours, theirs)):
            return [(left, right, back, front)] if any(a < x < b and c < z < d for a, b, c, d in areas) else []
        cut = [(max(left, a - x), min(right, b - x), max(back, c - z), min(front, d - z)) for a, b, c, d in areas]
        return [piece for piece in cut if piece[1] - piece[0] > 0.05 and piece[3] - piece[2] > 0.05]

    def layer(self, rows, key, height, y=0, x=0, z=0, cell=1):
        """A flat layer drawn as seen from above, one character per cell. Dots are empty."""
        rows = [list(row) for row in rows.split()]
        width, depth = len(rows[0]), len(rows)
        assert all(len(row) == width for row in rows), rows
        for top in range(depth):
            for left in range(width):
                char = rows[top][left]
                if char == ".":
                    continue
                right = left
                while right < width and rows[top][right] == char:
                    right += 1
                bottom = top
                while bottom < depth and rows[bottom][left:right] == [char] * (right - left):
                    bottom += 1
                for row in rows[top:bottom]:
                    row[left:right] = "." * (right - left)
                self.box(key[char], (right - left) * cell, height, (bottom - top) * cell,
                         x + ((left + right) / 2 - width / 2) * cell, y, z + ((top + bottom) / 2 - depth / 2) * cell)

    def build(self, texture_name):
        """Returns the model and its texture."""
        found, index = [], -1
        for matrix, origin, boxes in self.groups:
            for surface, low, high, glow in boxes:
                index += 1
                size = [high[n] - low[n] for n in range(3)]
                middle = [(high[n] + low[n]) / 2 for n in range(3)]
                middle = [origin[i] + sum(matrix[i][j] * middle[j] for j in range(3)) for i in range(3)]
                faces = []
                for face, (axis, side) in AXES.items():
                    across, down = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[axis]
                    edge = high[axis] if side > 0 else low[axis]
                    covered = any(
                        c[1][axis] - 0.001 <= edge + side * 0.002 <= c[2][axis] + 0.001 and c[1:3] != (low, high)
                        and all(c[1][n] - 0.001 <= low[n] and c[2][n] + 0.001 >= high[n] for n in (across, down))
                        for c in boxes)
                    if not covered:
                        faces.append(face)
                if faces:
                    found.append((index, surface, angles(matrix), middle, size, glow, faces))

        pictures = painting.bake(self.groups, self.ground, {(index, face) for index, *_, faces in found for face in faces})
        texture, places = painting.pack(pictures)
        pixel = 16 / len(texture)
        elements = []
        for index, surface, turn, middle, size, glow, faces in found:
            element = {"name": surface, "from": [round(middle[n] - size[n] / 2, 4) for n in range(3)],
                       "to": [round(middle[n] + size[n] / 2, 4) for n in range(3)]}
            if any(turn):
                pivot = [round(n, 4) for n in middle]
                used = [n for n in range(3) if turn[n]]
                element["rotation"] = ({"angle": turn[used[0]], "axis": "xyz"[used[0]], "origin": pivot} if len(used) == 1
                                       else {"x": turn[0], "y": turn[1], "z": turn[2], "origin": pivot})
            if glow:
                element["light_emission"] = glow
            element["faces"] = {}
            for face in faces:
                x, y = places[index, face]
                picture = pictures[index, face]
                element["faces"][face] = {"uv": [n * pixel for n in (x, y, x + len(picture[0]), y + len(picture))], "texture": "#food"}
            elements.append(element)
        # Glass comes last, so that what is in it is drawn first.
        for name, (matrix, origin, _), low, high, faces in self.clear:
            size = [b - a for a, b in zip(low, high)]
            middle = [origin[i] + sum(matrix[i][n] * (low[n] + high[n]) / 2 for n in range(3)) for i in range(3)]
            element = {"name": name, "from": [round(middle[n] - size[n] / 2, 4) for n in range(3)], "to": [round(middle[n] + size[n] / 2, 4) for n in range(3)]}
            x, y, z = angles(matrix)
            assert not x and not z, "glasses stand upright"
            if y:
                element["rotation"] = {"angle": y, "axis": "y", "origin": [round(n, 4) for n in middle]}
            element["faces"] = {face: {"uv": list(uv), "texture": "#glass"} for face, uv in faces.items()}
            elements.append(element)
        overlaps.separate(elements)
        textures = {"food": texture_name, "particle": texture_name} | ({"glass": "jehomestead:block/drink_glass"} if self.clear else {})
        return {"textures": textures, "elements": elements}, texture


# --- Bread, toast and sandwiches ---------------------------------------------

SLICE = """
    .ccccccc.
    cbbbbbbbc
    cbbbbbbbc
    .cbbbbbc.
    .cbbbbbc.
    .cbbbbbc.
    .cbbbbbc.
    .ccccccc."""
HALF = """
    .ccccccc.
    cbbbbbbbc
    cbbbbbbbc
    cbbbbbbbc"""
BREAD = {"c": "bread_crust_dark", "b": "bread_crumb"}
TOAST = {"c": "bread_crust_dark", "b": "toast_crumb"}
GRILLED = {"c": "grilled_crust", "b": "grilled_crumb"}


@food("jehomestead", "bread_slice")
def bread_slice(m):
    with m.at(yaw=12):
        m.layer(SLICE, BREAD, 1.25)


@food("jehomestead", "toast")
def toast(m):
    with m.at(yaw=12):
        m.layer(SLICE, TOAST, 1.25)


@food("jehomestead", "buttered_toast")
def buttered_toast(m):
    toast(m)
    with m.at(yaw=12, y=1.25):
        m.layer(".mmmm. mmmmmm mmmmmm .mmmm.", {"m": "butter_melted"}, 0.1, z=0.25)
        m.box("butter", 2.5, 0.75, 2.5, 0, 0.1, 0.25, yaw=25)


@food("jehomestead", "jam_on_toast")
def jam_on_toast(m):
    toast(m)
    with m.at(yaw=12, y=1.25):
        m.layer("""
            .jjjjj.
            jjjjjjj
            .jjjjj.
            .jjjjj.
            ..jjj..""", {"j": "jam"}, 0.3, z=-0.25)
        m.box("jam_shine", 1.5, 0.05, 0.5, -1.25, 0.3, -1.75)


def egg(m, y=0):
    """A fried egg about 7 wide."""
    shape = """
        .wwwww..
        wwwwwww.
        wwwwwwww
        wwwwwwww
        .wwwwwww
        ..wwwww."""
    # The golden edge keeps the egg visible on a white plate, also with bright shaders.
    m.layer(shape, {"w": "egg_edge"}, 0.2, y, cell=1)
    m.layer(shape, {"w": "egg_white"}, 0.2, y + 0.2, cell=0.88)
    m.layer(".yy. yyyy yyyy .yy.", {"y": "egg_yolk"}, 0.75, y + 0.4, -0.2, 0, 0.8)
    m.box("egg_yolk_shine", 0.8, 0.05, 0.8, -0.6, y + 1.15, -0.4)


@food("jehomestead", "fried_egg")
def fried_egg(m):
    with m.at(yaw=-10):
        egg(m)


@food("jehomestead", "egg_on_toast")
def egg_on_toast(m):
    toast(m)
    with m.at(yaw=24, z=0.2):
        egg(m, 1.25)


def sandwich(m, bread, thickness, filling):
    """Two halves, both with the cut side towards the player."""
    for z, yaw in ((-2.5, 3), (2.4, -5)):
        with m.at(z=z, yaw=yaw):
            m.layer(HALF, bread, 1)
            filling(m)
            m.layer(HALF, bread, 1, 1 + thickness)


@food("jehomestead", "fried_egg_sandwich")
def fried_egg_sandwich(m):
    def filling(m):
        m.box("egg_white", 8.4, 0.8, 4, 0, 1, 0.3)
        m.box("egg_yolk", 3, 0.5, 1, 0.5, 1.15, 1.85)
    sandwich(m, BREAD, 0.8, filling)


@food("jehomestead", "chicken_sandwich")
def chicken_sandwich(m):
    def filling(m):
        m.box("cooked_chicken_meat", 8.2, 0.9, 4, 0, 1, 0.3)
        m.box("cooked_chicken", 8.2, 0.35, 4, 0, 1.9, 0.3)
    sandwich(m, BREAD, 1.25, filling)


@food("jehomestead", "steak_sandwich")
def steak_sandwich(m):
    def filling(m):
        m.box("cooked_beef", 8.4, 1.25, 4, 0, 1, 0.3)
    sandwich(m, BREAD, 1.25, filling)


@food("jehomestead", "pork_sandwich")
def pork_sandwich(m):
    def filling(m):
        m.box("pork_slice", 8.2, 0.8, 4, 0, 1, 0.3)
        m.box("cooked_porkchop_fat", 8.2, 0.35, 4, 0, 1.8, 0.3)
    sandwich(m, BREAD, 1.15, filling)


@food("jehomestead", "cheese_sandwich")
def cheese_sandwich(m):
    def filling(m):
        m.box("cheese", 8.6, 0.75, 4.1, 0, 1, 0.3)
    sandwich(m, BREAD, 0.75, filling)


@food("jehomestead", "grilled_cheese")
def grilled_cheese(m):
    def filling(m):
        m.box("cheese", 8.6, 0.8, 4.1, 0, 1, 0.3)
        m.box("cheese", 1.75, 0.6, 0.3, -2, 0.4, 2.15)
    sandwich(m, GRILLED, 0.8, filling)


@food("jehomestead", "fish_sandwich")
def fish_sandwich(m):
    def filling(m):
        m.box("cod_belly", 8.4, 0.75, 4, 0, 1, 0.3)
        m.box("cooked_cod", 8.4, 0.35, 4, 0, 1.75, 0.3)
    sandwich(m, BREAD, 1.1, filling)


@food("jehomestead", "mushrooms_on_toast")
def mushrooms_on_toast(m):
    toast(m)
    for x, z, yaw in ((-1.7, -2, 35), (1.6, -0.6, -20), (-0.9, 1.6, 15)):
        with m.at(x, 1.25, z, yaw=yaw):
            m.layer(".bb. bbbb", {"b": "brown_mushroom"}, 0.6, z=-0.6, cell=0.8)
            m.box("mushroom_stem", 1.1, 0.45, 1.2, z=0.8)


@food("jehomestead", "honey_bun")
def honey_bun(m):
    with m.at(yaw=15):
        m.layer(".bbbbbb. bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb .bbbbbb.", {"b": "pastry_lid"}, 1.9)
        m.box("pastry_lid", 6.5, 0.4, 6.5, y=1.9)
        m.layer("""
            hhhhhh
            h....h
            h.hh.h
            h.h..h
            h.hhhh""", {"h": "honey_glaze"}, 0.15, 2.3, cell=0.95)


@food("minecraft", "bread")
def bread(m):
    with m.at(yaw=20):
        m.box("bread_crust", 9.5, 2.25, 4.75)
        m.box("bread_crust", 8.5, 0.75, 3.75, y=2.25)
        for x in (-2.6, 0, 2.6):
            m.box("bread_crumb", 0.8, 0.2, 3, x, 2.9, yaw=-25)


@food("jehomestead", "baguette")
def baguette(m):
    with m.at(yaw=28):
        m.box("baguette_crust", 10, 1.8, 2.8)
        m.box("baguette_crust", 11, 1.2, 2, y=0.3)
        m.box("baguette_crust", 9.5, 0.5, 2, y=1.8)
        for x in (-3.6, -1.8, 0, 1.8, 3.6):
            m.box("bread_crumb", 1.5, 0.2, 0.6, x, 2.2, yaw=35)


@food("jehomestead", "pretzel")
def pretzel(m):
    with m.at(yaw=12):
        m.layer("""
            ..pppp..pppp..
            .pppppppppppp.
            ppp..pppp..ppp
            pp....pp....pp
            pp....pp....pp
            pp...pppp...pp
            pp..pp..pp..pp
            pppppp..pppppp
            .ppppp..ppppp.
            ..pppppppppp..
            ...pppppppp...""", {"p": "pretzel_crust"}, 1.1, cell=0.62)
        for side in (-1, 1):
            m.box("pretzel_crust", 1.1, 0.5, 2.6, side * 1.5, 1, 1.3, yaw=side * 30)
            for x, z in ((3.7, -0.5), (3.3, 1.9), (2.2, -2.8), (0.5, -1.4), (1.2, 2.8)):
                m.box("salt", 0.4, 0.2, 0.4, side * x, 1.1, z + side * 0.3)


@food("jehomestead", "cheese_roll")
def cheese_roll(m):
    disc = "..bbbb.. .bbbbbb. bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb .bbbbbb. ..bbbb.."
    with m.at(yaw=-12):
        m.layer(disc, {"b": "bun"}, 2.2, cell=0.95)
        m.layer(".bbbb. bbbbbb bbbbbb bbbbbb bbbbbb .bbbb.", {"b": "bun"}, 0.6, 2.2, cell=0.95)
        m.layer(".cccc. ccccc. cccccc .ccccc cccccc .ccc..", {"c": "melted_cheese"}, 0.35, 2.8, cell=0.8)
        for x, z, width, depth in ((-0.9, 2.55, 1.6, 0.9), (2.55, 0.8, 0.9, 1.4), (-2.55, -0.6, 0.9, 1.7), (1.1, -2.55, 1.4, 0.9)):
            m.box("melted_cheese", width, 0.85, depth, x * 1.06, 2.2, z * 1.06)


# --- Dairy, eggs and spreads -------------------------------------------------

@food("jehomestead", "cheese")
def cheese(m):
    with m.at(yaw=28):
        m.layer("""
            rrrrrrrr
            cccccccc
            .cccccc.
            .cccccc.
            ..cccc..
            ..cccc..
            ...cc...
            ...cc...""", {"r": "cheese_rind", "c": "cheese"}, 2.75)
        m.box("cheese_hole", 1.5, 0.05, 1.5, -1, 2.75, -1.25)
        m.box("cheese_hole", 1, 0.05, 1, 1, 2.75, 0.5)
        m.box("cheese_hole", 0.05, 1, 1, 3, 0.9, -1)


def jam_jar(m, jam, shine):
    with m.at(yaw=20):
        m.box("jar_glass", 5.5, 0.5, 5.5)
        m.box(jam, 5.5, 3.25, 5.5, y=0.5)
        m.box("jar_glass", 4.75, 0.5, 4.75, y=3.75)
        m.box("jar_lid", 5.25, 1, 5.25, y=4.25)
        m.box(shine, 0.6, 1.75, 0.05, -1.75, 1.25, 2.75)


@food("jehomestead", "sweet_berry_jam", folder="placed")
def sweet_berry_jam(m):
    jam_jar(m, "jam", "jam_shine")


@food("jehomestead", "nether_wart_jam", folder="placed")
def nether_wart_jam(m):
    jam_jar(m, "nether_wart_jam", "nether_wart_jam_shine")


# --- Potatoes and roots ------------------------------------------------------

def fry_pile(m, surface):
    sticks = [(-2.8, 0, 0, 6), (-0.9, 0, 0.3, -7), (1, 0, -0.2, 5), (2.9, 0, 0.2, -4),
              (-0.2, 1.2, -1.5, 78), (0.3, 1.2, 1.6, 100), (0, 2.4, 0.2, 35)]
    for i, (x, y, z, yaw) in enumerate(sticks):
        m.box(surface, 1.2, 1.2, 6.5 + i % 3 * 0.6, x, y, z, yaw=yaw)


@food("jehomestead", "raw_fries")
def raw_fries(m):
    fry_pile(m, "fries_raw")


@food("jehomestead", "fries")
def fries(m):
    fry_pile(m, "fries")


def fries_behind(m):
    for i, (x, y, z, yaw) in enumerate(((-3, 0, -2.4, 8), (-1.2, 0, -2.6, -6), (0.7, 0, -2.4, 5), (2.6, 0, -2.6, -9), (-0.8, 1.1, -2.9, 62), (1.4, 1.1, -2.2, 110))):
        m.box("fries", 1.1, 1.1, 4.5 + i % 2 * 0.6, x, y, z, yaw=yaw)


@food("jehomestead", "fish_and_chips")
def fish_and_chips(m):
    fries_behind(m)
    with m.at(z=2.3, yaw=8):
        m.layer("""
            .ffffffff
            fffffffff
            fffffffff
            .fffffff.""", {"f": "fish_fillet"}, 1.4)
        m.box("fish_fillet", 6.5, 0.4, 2.6, 0.2, 1.4)
        for x in (-1.9, 0.2, 2.3):
            m.box("cod_belly", 0.6, 0.1, 2, x, 1.75, yaw=20)


def patties(m, surface):
    shape = ".hhhhhh. hhhhhhhh hhhhhhhh hhhhhhhh .hhhhhh."
    for x, y, z, yaw, pitch in ((-0.5, 0, -1.6, 10, 0), (0.5, 0.95, 1.4, -16, 14)):
        with m.at(x, y, z, yaw=yaw, pitch=pitch):
            m.layer(shape, {"h": surface}, 1.25)


@food("jehomestead", "raw_hash_brown")
def raw_hash_brown(m):
    patties(m, "hash_brown_raw")


@food("jehomestead", "hash_brown")
def hash_brown(m):
    patties(m, "hash_brown")


def tuber(m, skin):
    m.box(skin, 7.5, 3, 5)
    m.box(skin, 8.75, 1.75, 3.5, y=0.5)
    m.box(skin, 6, 0.6, 3.5, y=3)


@food("minecraft", "potato")
def potato(m):
    with m.at(yaw=25):
        tuber(m, "potato_skin")
        m.box("potato_eye", 0.8, 0.05, 0.6, -1.5, 3.6, 0.6)
        m.box("potato_eye", 0.8, 0.05, 0.6, 1.4, 3.6, -0.5)
        m.box("potato_eye", 0.8, 0.5, 0.05, 0.6, 1.4, 2.5)


@food("minecraft", "poisonous_potato")
def poisonous_potato(m):
    with m.at(yaw=25):
        tuber(m, "poisonous_potato_skin")
        m.box("poisonous_potato_spot", 1.4, 0.05, 1.2, -1.5, 3.6, 0.4)
        m.box("poisonous_potato_spot", 1.4, 1, 0.05, 1, 1.2, 2.5)


@food("minecraft", "baked_potato")
def baked_potato(m):
    with m.at(yaw=25):
        m.box("baked_potato_skin", 7.5, 2.75, 5)
        m.box("baked_potato_skin", 8.75, 1.75, 3.5, y=0.5)
        m.box("baked_potato_flesh", 5.75, 0.6, 3, y=2.75)
        m.box("butter", 1.6, 0.5, 1.6, 0.2, 3.35, yaw=20)


def root(m, body, leaves):
    with m.at(yaw=32, x=-0.3):
        for x, width, size in ((2, 3, 2.75), (-0.75, 2.5, 2.25), (-3, 2, 1.5)):
            m.box(body, width, size, size, x)
        for z, yaw, roll in ((-0.5, 22, 8), (0.5, -22, 18)):
            m.box(leaves, 2.6, 0.8, 0.8, 4.5, 1.1, z, yaw=yaw, roll=roll)


@food("jehomestead", "roasted_carrot")
def roasted_carrot(m):
    root(m, "roasted_carrot", "leaf_dark")
    with m.at(yaw=32, x=-0.3):
        for x, y, width in ((1.4, 2.7, 2.4), (2.6, 2.7, 2.4), (-0.8, 2.2, 1.9), (-2.8, 1.45, 1.2)):
            m.box("char", 0.5, 0.1, width, x, y)


@food("jehomestead", "cooked_rice")
def cooked_rice(m):
    with m.at(yaw=18):
        m.box("rice", 7, 1.1, 5.4)
        m.box("rice", 5.4, 1.1, 7)
        m.box("rice", 5.2, 0.9, 5, y=1.1)
        m.box("rice", 3.2, 0.5, 2.9, x=-0.2, y=2)
        # A few loose grains around it
        for x, z, yaw in ((-3.9, 2.9, 30), (3.7, 3, -40), (3.9, -2.7, 65), (-3.3, -3.4, 10)):
            m.box("rice", 0.9, 0.45, 0.5, x, 0, z, yaw=yaw)


@food("minecraft", "carrot")
def carrot(m):
    root(m, "carrot", "leaf")


@food("minecraft", "golden_carrot")
def golden_carrot(m):
    root(m, "golden_carrot", "golden_carrot_line")


@food("minecraft", "beetroot")
def beetroot(m):
    with m.at(yaw=30, x=-0.3):
        m.box("beetroot", 5, 3.25, 5)
        m.box("beetroot", 3.75, 0.6, 3.75, y=3.25)
        m.box("beetroot", 1.5, 1.2, 1.2, -3.2, 0.9)
        for z, yaw, roll in ((-0.6, 18, 8), (0.6, -18, 18)):
            m.box("beetroot_stem", 2.8, 0.8, 0.8, 3.6, 1.7, z, yaw=yaw, roll=roll)


# --- Meat --------------------------------------------------------------------

STEAK = """
    .fffffff..
    fmmmmmmmf.
    fmmmmmmmmf
    fmmmmmmmmf
    fmmmmmmmf.
    .ffffff..."""


@food("minecraft", "beef")
def beef(m):
    with m.at(yaw=15):
        m.layer(STEAK, {"f": "raw_fat", "m": "beef"}, 1.4)


@food("minecraft", "cooked_beef")
def cooked_beef(m):
    with m.at(yaw=15):
        m.layer(STEAK, {"f": "cooked_fat", "m": "cooked_beef"}, 1.4)
        for x in (-2.2, 0, 2.2):
            m.box("grill_mark", 0.6, 0.1, 3.4, x, 1.35, 0, yaw=-20)


CHOP = """
    ..ffffff.
    .fmmmmmmf
    fmmmmmmmf
    fmmmmmmmf
    fmmmmmmf.
    .ffffff.."""


def chop(m, meat, fat):
    with m.at(yaw=-15, z=-0.4):
        m.layer(CHOP, {"f": fat, "m": meat}, 1.4)
        m.box("bone", 1.2, 0.9, 2.25, -1.4, 0.2, 3.9)


@food("minecraft", "porkchop")
def porkchop(m):
    chop(m, "porkchop", "porkchop_fat")


@food("minecraft", "cooked_porkchop")
def cooked_porkchop(m):
    chop(m, "cooked_porkchop", "cooked_porkchop_fat")


def leg(m, meat):
    """A leg of mutton: a thick end that narrows down to the bone."""
    with m.at(yaw=35, x=0.2):
        m.box(meat, 5.5, 3, 5, -1.6)
        m.box(meat, 4.5, 0.6, 3.75, -1.6, 3)
        m.box(meat, 1.5, 2, 3.25, 1.9, 0.4)
        m.box("bone", 2.5, 1, 1, 3.9, 0.9)
        m.box("bone", 0.9, 1.25, 1.75, 5.2, 0.8)


@food("minecraft", "mutton")
def mutton(m):
    leg(m, "mutton")


@food("minecraft", "cooked_mutton")
def cooked_mutton(m):
    leg(m, "cooked_mutton")


def bird(m, meat):
    with m.at(yaw=-20, z=-0.6):
        m.box(meat, 6, 2.75, 7)
        m.box(meat, 4.75, 0.75, 5.5, 0, 2.75, -0.3)
        for side in (-1, 1):
            m.box(meat, 1, 1.5, 3, side * 3.4, 1, -1, pitch=-12)
            with m.at(side * 2.7, 1.3, 2.8, yaw=side * -14, pitch=-8):
                m.box(meat, 2.2, 2.2, 3.2, y=-1.1)
                m.box("bone", 1, 1, 1.4, 0, -0.5, 2.3)


@food("minecraft", "chicken")
def chicken(m):
    bird(m, "chicken")


@food("minecraft", "cooked_chicken")
def cooked_chicken(m):
    bird(m, "cooked_chicken")


def hare(m, meat):
    """Longer and slimmer than the chicken, with four legs."""
    with m.at(yaw=62):
        m.box(meat, 4, 2.25, 8)
        m.box(meat, 3, 0.5, 6.5, y=2.25)
        for side in (-1, 1):
            with m.at(side * 2.2, 0, 2.4, yaw=side * 24):
                m.box(meat, 1.75, 1.8, 3.6)
                m.box("bone", 0.9, 0.9, 1, 0, 0.4, 2.3)
            m.box(meat, 1.2, 1.2, 3, side * 2.2, 0, -2.3, yaw=side * 28)


@food("minecraft", "rabbit")
def rabbit(m):
    hare(m, "rabbit")


@food("minecraft", "cooked_rabbit")
def cooked_rabbit(m):
    hare(m, "cooked_rabbit")


def bacon_strip(m, meat, fat, x=0, y=0, z=0, yaw=0, length=8):
    """A wavy strip with a band of fat along it."""
    part = length / 4
    with m.at(x, y, z, yaw=yaw):
        for i in range(4):
            with m.at((i - 1.5) * part, 0.45, roll=14 if i % 2 else -14):
                m.box(meat, part + 0.25, 0.5, 2.5, y=-0.25)
                m.box(fat, part + 0.2, 0.1, 0.6, y=0.2, z=-0.35)


@food("jehomestead", "raw_bacon")
def raw_bacon(m):
    bacon_strip(m, "raw_bacon", "raw_bacon_fat", z=-1.6, yaw=8)
    bacon_strip(m, "raw_bacon", "raw_bacon_fat", x=0.4, z=1.6, yaw=16)


@food("jehomestead", "bacon")
def bacon(m):
    bacon_strip(m, "bacon", "bacon_fat", z=-1.6, yaw=8)
    bacon_strip(m, "bacon", "bacon_fat", x=0.4, z=1.6, yaw=16)


PATTY = """
    ..mmmm..
    .mmmmmm.
    mmmmmmmm
    mmmmmmmm
    mmmmmmmm
    mmmmmmmm
    .mmmmmm.
    ..mmmm.."""


@food("jehomestead", "raw_beef_patty")
def raw_beef_patty(m):
    with m.at(yaw=12):
        m.layer(PATTY, {"m": "raw_beef_patty"}, 1.5, cell=0.9)


@food("jehomestead", "beef_patty")
def beef_patty(m):
    with m.at(yaw=12):
        m.layer(PATTY, {"m": "beef_patty"}, 1.5, cell=0.9)
        for x in (-1.6, 0, 1.6):
            m.box("grill_mark", 0.5, 0.1, 3.6, x, 1.45, 0)


def finger(m, meat, x=0, y=0, z=0, yaw=0, pitch=0):
    """A strip of chicken, thicker in the middle."""
    with m.at(x, y, z, yaw=yaw, pitch=pitch):
        m.box(meat, 7.5, 1.2, 1.9)
        m.box(meat, 5, 1.6, 2.4, 0.3)


@food("jehomestead", "raw_chicken_strip")
def raw_chicken_strip(m):
    finger(m, "chicken", -0.2, 0, -1.5, 14)
    finger(m, "chicken", 0.3, 0, 1.7, -8)


@food("jehomestead", "chicken_strip")
def chicken_strip(m):
    finger(m, "cooked_chicken", -0.2, 0, -1.5, 14)
    finger(m, "cooked_chicken", 0.3, 0, 1.7, -8)


def mutton_chop(m, meat, fat):
    with m.at(-0.8, 0, -0.8, yaw=-40):
        m.layer("""
            .ffff.
            fmmmmf
            fmmmmf
            fmmmmf
            .fffff""", {"f": fat, "m": meat}, 1.4)
        m.box("bone", 3.4, 1.1, 1.4, 4, 0.2, 1.4, yaw=-12)


@food("jehomestead", "raw_mutton_chop")
def raw_mutton_chop(m):
    mutton_chop(m, "mutton", "raw_fat")


@food("jehomestead", "mutton_chop")
def cooked_mutton_chop(m):
    mutton_chop(m, "cooked_mutton", "cooked_fat")


def rabbit_leg(m, meat):
    with m.at(yaw=35):
        m.box(meat, 4.4, 2, 3.4, 1.4)
        m.box(meat, 3.4, 0.5, 2.4, 1.4, 2)
        m.box(meat, 1.8, 1.4, 2.2, -1.6, 0.2)
        m.box("bone", 2, 0.8, 0.8, -3.4, 0.4)
        m.box("bone", 0.8, 1, 1.5, -4.6, 0.3)


@food("jehomestead", "raw_rabbit_leg")
def raw_rabbit_leg(m):
    rabbit_leg(m, "rabbit")


@food("jehomestead", "rabbit_leg")
def cooked_rabbit_leg(m):
    rabbit_leg(m, "cooked_rabbit")


@food("minecraft", "rotten_flesh")
def rotten_flesh(m):
    with m.at(yaw=-12):
        m.layer("""
            .mmmmmm..
            mmmmmmmmm
            mmssmmmmm
            mmssmmmm.
            .mmmmssmm
            .mmmmssm.
            ..mmmmm..""", {"m": "rotten_flesh", "s": "rotten_flesh_spot"}, 1.1)


@food("jehomestead", "kelp_roll")
def kelp_roll(m):
    """One roll stands up, the other leans against it."""
    for x, y, z, yaw, roll in ((-1.7, 0, -1.2, 15, 0), (2, 0.35, 1.2, -20, -14)):
        with m.at(x, y, z, yaw=yaw, roll=roll):
            m.layer(".kkk. kfffk kfcfk kfffk .kkk.", {"k": "kelp", "f": "salmon_filling", "c": "carrot"}, 2.4, cell=0.95)


# --- On a stick --------------------------------------------------------------

def skewer(m, chunks):
    """Chunks lie next to each other along a stick. Each is a surface, its width and its size."""
    with m.at(yaw=28):
        m.box("stick", 11.5, 0.6, 0.6, 0, 1)
        x = -sum(width for _, width, _ in chunks) / 2
        for i, (surface, width, size) in enumerate(chunks):
            m.box(surface, width - 0.15, size, size, x + width / 2, (2.6 - size) / 2, 0, pitch=(-6, 5, -3, 7, -5)[i])
            x += width


@food("jehomestead", "mutton_skewer")
def mutton_skewer(m):
    skewer(m, (("skewer_mutton", 2.2, 2.6), ("roasted_carrot", 1.3, 2), ("skewer_mutton", 2.2, 2.6),
               ("roasted_carrot", 1.3, 2), ("skewer_mutton", 2, 2.4)))


@food("jehomestead", "fungus_skewer")
def fungus_skewer(m):
    skewer(m, (("crimson_fungus", 2.3, 2.6), ("warped_fungus", 2.1, 2.3), ("crimson_fungus", 2.3, 2.6), ("warped_fungus", 2.1, 2.3)))
    with m.at(yaw=28):
        for x, y, z in ((-3.3, 2.55, 0.5), (1.1, 2.55, -0.4)):
            m.box("crimson_fungus_spot", 0.8, 0.12, 0.8, x, y, z)
        for x, y, z in ((-1.1, 2.4, -0.3), (3.3, 2.4, 0.3)):
            m.box("warped_fungus_spot", 0.6, 0.12, 0.6, x, y, z)


# --- Fish, lying on their side with the head to the left -----------------------

def fish(m, back, belly, fin, stripe=None):
    key = {"b": back, "p": belly, "s": stripe or back}
    with m.at(yaw=20, x=-0.4):
        m.layer("""
            .bbsbbsb..
            bbbsbbsbbb
            pppsppsppp
            .ppsppsp..""", key, 1.5)
        m.layer("bbsbbs ppspps", key, 0.4, 1.5, x=-0.9)
        m.box(fin, 3, 0.6, 1, -0.2, 0.45, -2.4)
        m.box(fin, 1.5, 0.6, 0.9, 0.8, 0.45, 2.4)
        for side in (-1, 1):
            m.box(fin, 2.4, 0.7, 1.4, 5.3, 0.4, side * 0.9, yaw=side * -35)
        m.box("eye", 0.8, 0.1, 0.8, -3, 1.85, -0.5)


@food("minecraft", "cod")
def cod(m):
    fish(m, "cod", "cod_belly", "cod_fin")


@food("minecraft", "cooked_cod")
def cooked_cod(m):
    fish(m, "cooked_cod", "cod_belly", "cod_fin")


@food("minecraft", "salmon")
def salmon(m):
    fish(m, "salmon", "salmon_belly", "salmon_fin")


@food("minecraft", "cooked_salmon")
def cooked_salmon(m):
    fish(m, "cooked_salmon", "cooked_salmon_belly", "salmon_fin")


def fillet(m, flesh, flake, skin):
    shape = """
        ..aaaaaa.
        aaaaaaaaa
        aaaaaaaaa
        .aaaaaaa."""
    with m.at(yaw=24):
        m.layer(shape, {"a": skin}, 0.35)
        m.layer(shape, {"a": flesh}, 1, 0.35)
        m.box(flesh, 6, 0.35, 2.4, 0.2, 1.35)
        for x in (-2, 0, 2):
            m.box(flake, 0.35, 0.08, 2, x, 1.68, yaw=24)


@food("jehomestead", "raw_cod_fillet")
def raw_cod_fillet(m):
    fillet(m, "raw_cod_flesh", "raw_cod_flake", "cod")


@food("jehomestead", "cod_fillet")
def cod_fillet(m):
    fillet(m, "fish_fillet", "cod_flake", "cooked_cod")


def salmon_slab(m, flesh, stripe):
    m.layer("""
        .aaaaaa.
        aaaaaaaa
        aaaaaaaa
        aaaaaaaa
        .aaaaaa.""", {"a": flesh}, 1.1)
    m.box(flesh, 6.4, 0.3, 3.6, y=1.1)
    for x in (-2.2, -0.75, 0.7, 2.15):
        m.box(stripe, 0.4, 0.06, 3, x, 1.4, yaw=-22)


@food("jehomestead", "raw_salmon_slice")
def raw_salmon_slice(m):
    with m.at(yaw=20, roll=3):
        salmon_slab(m, "salmon_filling", "salmon_stripe")


@food("jehomestead", "salmon_slice")
def salmon_slice(m):
    with m.at(yaw=20, roll=3):
        salmon_slab(m, "cooked_salmon_flesh", "cooked_salmon_stripe")


@food("minecraft", "tropical_fish")
def tropical_fish(m):
    fish(m, "tropical_fish", "tropical_fish", "tropical_fish_fin", "tropical_fish_stripe")


@food("minecraft", "pufferfish")
def pufferfish(m):
    with m.at(yaw=-20):
        m.box("pufferfish_belly", 5.5, 1.75, 5.5)
        m.box("pufferfish", 5.5, 2.25, 5.5, y=1.75)
        m.box("pufferfish", 4.25, 0.5, 4.25, y=4)
        for x in (-1, 1):
            m.box("white", 1.2, 1.2, 0.1, x * 1.7, 2.1, 2.75)
            m.box("eye", 0.7, 0.7, 0.1, x * 1.6, 2.3, 2.82)
            m.box("pufferfish_fin", 1.4, 1.4, 0.6, x * 3.2, 1.4, 0.2, roll=x * -20)
            for z in (-1.3, 1.3):
                m.box("pufferfish", 0.6, 0.6, 0.6, x * 1.4, 4.4, z)


# --- Fruit and plants --------------------------------------------------------

def orchard_fruit(m, skin, shine):
    with m.at(yaw=22):
        m.box(skin, 5, 0.5, 5)
        m.box(skin, 6, 3.25, 6, y=0.5)
        m.box(skin, 4.75, 0.5, 4.75, y=3.75)
        m.box("stem", 0.8, 1.4, 0.8, 0, 4.1, 0, roll=-12)
        m.box("leaf", 2, 0.4, 1.2, 1.3, 4.5, 0, roll=12, yaw=20)
        m.box(shine, 1, 1, 0.05, -1.7, 2.1, 3)


@food("minecraft", "apple")
def apple(m):
    orchard_fruit(m, "apple", "shine")


@food("minecraft", "golden_apple", "enchanted_golden_apple")
def golden_apple(m):
    orchard_fruit(m, "golden_apple", "golden_shine")


@food("jehomestead", "melon_popsicle")
def melon_popsicle(m):
    with m.at(yaw=-28, z=-0.6):
        m.layer("""
            .rrrr.
            rrrrrr
            rrrrrr
            rrrrrr
            rrrrrr
            pppppp
            gggggg""", {"r": "melon", "p": "melon_pale", "g": "melon_rind"}, 1.6, cell=0.95)
        for x, z in ((-1.2, -1.7), (1.1, -1), (-0.5, 0.2)):
            m.box("eye", 0.5, 0.05, 0.6, x, 1.6, z)
        m.box("stick", 1, 0.6, 2.8, 0, 0.5, 4.6)


@food("jehomestead", "grilled_cactus")
def grilled_cactus(m):
    """Two thick pads, one leaning on the other."""
    for x, y, z, yaw, roll in ((-0.9, 0, -1.3, 18, 0), (1, 0.7, 1.4, -20, -9)):
        with m.at(x, y, z, yaw=yaw, roll=roll):
            m.layer(".cccccc. cccccccc cccccccc cccccccc .cccccc.", {"c": "cactus"}, 1.3)
            for bar in (-2.2, 0, 2.2):
                m.box("cactus_char", 0.6, 0.1, 3.4, bar, 1.25, 0, yaw=-20)


@food("minecraft", "melon_slice")
def melon_slice(m):
    with m.at(yaw=14, y=0.4, z=0.75, pitch=-14):
        rows = [".ggggggg.", "gpppppppg", "gprrrrrpg", "gprrrrrpg"]
        key = {"g": "melon_rind", "p": "melon_pale", "r": "melon"}
        for y, row in enumerate(rows):
            m.layer("\n".join([row] * 3), key, 1.05, y * 1.05, cell=1.05)
        for x, y in ((-1.5, 3), (0.1, 2.5), (1.6, 3.1)):
            m.box("eye", 0.5, 0.6, 0.05, x, y, 1.58)


def berries(m, skin, shine, leaf, spots, glow=0):
    for x, y, z, yaw, size in spots:
        with m.at(x, y, z, yaw=yaw):
            m.box(skin, size, size - 0.4, size, glow=glow)
            m.box(shine, 0.7, 0.7, 0.05, -0.5, size - 1.6, size / 2, glow=glow)
            m.box(leaf, 1.4, 0.3, 1.4, y=size - 0.4)


@food("minecraft", "sweet_berries")
def sweet_berries(m):
    berries(m, "sweet_berry", "berry_shine", "leaf_dark", ((-2.2, 0, 0.9, 15, 3), (1.7, 0, 1.6, -20, 3), (0.3, 0, -2.1, 35, 2.8)))
    m.box("leaf_dark", 2.8, 0.4, 1.8, 3.1, 0.2, -1.6, yaw=30, roll=8)


@food("minecraft", "glow_berries")
def glow_berries(m):
    m.box("vine", 7, 0.7, 0.7, 0, 0.2, -1, yaw=18)
    berries(m, "glow_berry", "glow_berry_shine", "vine", ((-2.3, 0, 1.4, 20, 3), (1.9, 0, 1.9, -15, 3), (0.4, 0, -2.6, 40, 2.6)), glow=10)
    m.box("leaf_dark", 2.4, 0.4, 1.6, 3.3, 0.5, -1.6, yaw=35, roll=8)


@food("minecraft", "chorus_fruit")
def chorus_fruit(m):
    with m.at(yaw=25):
        m.box("chorus", 5.75, 3.5, 5.75)
        m.box("chorus", 4.5, 0.6, 4.5, y=3.5)
        for x, y, z, w, h, d in ((-0.9, 4.1, 0.8, 1.5, 0.15, 1.5), (-1.3, 1.6, 2.9, 1.5, 1.3, 0.15), (1.5, 0.6, 2.9, 1.2, 1.1, 0.15),
                                 (2.9, 1.5, 0.6, 0.15, 1.4, 1.4)):
            m.box("chorus_light", w, h, d, x, y, z)


@food("minecraft", "dried_kelp")
def dried_kelp(m):
    for y, yaw, rows in ((0, 8, ".kkkkkkk kkkkkkkk kkkkkkkk kkkkkkkk kkkkkkk."), (0.6, -14, "kkkkkk kkkkkk kkkkkk .kkkkk")):
        with m.at(y=y, yaw=yaw):
            m.layer(rows, {"k": "kelp"}, 0.6)


# --- Sweets ------------------------------------------------------------------

@food("minecraft", "cookie")
def cookie(m):
    with m.at(yaw=15):
        m.layer("..ccc.. .ccccc. ccccccc ccccccc ccccccc .ccccc. ..ccc..", {"c": "cookie"}, 1.2)
        for x, z in ((-1.4, -1.2), (1.2, -1.4), (0.2, 0.5), (-1.7, 1.2), (1.8, 1.1)):
            m.box("chocolate", 1, 0.15, 1, x, 1.2, z)


@food("jehomestead", "jam_cookie")
def jam_cookie(m):
    with m.at(yaw=-15):
        m.layer("..cccc.. .cccccc. cccccccc cccccccc cccccccc cccccccc .cccccc. ..cccc..", {"c": "cookie_dough"}, 1.2, cell=0.9)
        m.layer("""
            .cccc.
            cc..cc
            c....c
            c....c
            cc..cc
            .cccc.""", {"c": "cookie_dough"}, 0.4, 1.2, cell=0.9)
        m.layer(".jj. jjjj jjjj .jj.", {"j": "berry_glaze"}, 0.25, 1.2, cell=0.9)
        m.box("glazed_berry", 0.9, 0.05, 0.5, -0.6, 1.45, -0.7)


@food("jehomestead", "croissant")
def croissant(m):
    """Rolled up from the middle to the tips, which bend towards the player."""
    with m.at(z=-0.9, yaw=10):
        m.box("croissant", 2.6, 2.8, 3.2)
        m.box("croissant", 1.8, 0.4, 2.2, y=2.8)
        for side in (-1, 1):
            for x, z, yaw, width, height, depth in ((1.9, 0.35, 22, 2, 2.3, 2.8), (3.2, 1.35, 48, 1.9, 1.8, 2.3), (3.9, 2.8, 74, 1.7, 1.3, 1.6)):
                with m.at(side * x, 0, z, yaw=-side * yaw):
                    m.box("croissant_dark", width + 0.3, height - 0.5, depth - 0.4, y=0.1)
                    m.box("croissant", width - 0.4, height, depth, side * 0.2)


def doughnut_ring(m, surface, height, y=0, cell=0.95):
    m.layer("..dddd.. .dddddd. dddddddd ddd..ddd ddd..ddd dddddddd .dddddd. ..dddd..", {"d": surface}, height, y, cell=cell)


def on_the_ring(m, surface, y):
    """Little pieces all around a doughnut."""
    for i in range(11):
        angle = math.radians(i * 360 / 11 + 8)
        reach = (1.9, 2.9, 2.4)[i % 3]
        m.box(surface, 0.7, 0.15, 0.35, reach * math.cos(angle), y, reach * math.sin(angle), yaw=i * 67)


@food("jehomestead", "doughnut")
def doughnut(m):
    with m.at(yaw=15):
        doughnut_ring(m, "doughnut", 1.9)
        doughnut_ring(m, "doughnut", 0.4, 1.9, 0.86)
        on_the_ring(m, "salt", 2.3)


@food("jehomestead", "chocolate_doughnut")
def chocolate_doughnut(m):
    with m.at(yaw=-15):
        doughnut_ring(m, "doughnut", 1.6)
        doughnut_ring(m, "chocolate_icing", 0.5, 1.6)
        doughnut_ring(m, "chocolate_icing", 0.3, 2.1, 0.86)
        on_the_ring(m, "pink_icing", 2.4)


@food("jehomestead", "brownie")
def brownie(m):
    with m.at(yaw=20):
        m.box("brownie", 6, 2.1, 6)
        m.box("brownie_top", 6, 0.5, 6, y=2.1)
        for x, z, yaw in ((-1.8, -1.7, 20), (0.9, -2, 65), (2, 0.3, -15), (-0.5, 0.2, 40), (-2, 1.8, -30), (0.9, 2, 10)):
            m.box("walnut", 0.9, 0.3, 0.6, x, 2.55, z, yaw=yaw)


@food("jehomestead", "eclair")
def eclair(m):
    with m.at(yaw=24):
        for surface, height, y, size in (("cookie_dough", 1.3, 0, 0), ("cream", 0.4, 1.3, 0.2), ("cookie_dough", 0.7, 1.7, 0), ("chocolate_icing", 0.5, 2.4, -0.3)):
            m.box(surface, 8.2 + size, height, 3.4 + size, y=y)
            for side in (-1, 1):
                m.box(surface, 0.8, height, 2.2 + size, side * (4.5 + size / 2), y)
        m.box("chocolate_icing", 7.6, 0.3, 2.2, y=2.9)


def pie(m, filling, edge=None):
    """The filling can be browned where it meets the crust."""
    m.layer("""
        ..ccccc..
        .ccccccc.
        ccccccccc
        ccccccccc
        ccccccccc
        ccccccccc
        ccccccccc
        .ccccccc.
        ..ccccc..""", {"c": "pie_crust"}, 0.5, cell=0.95)
    inside = """
        ..ccccc..
        .ceeeeec.
        ceefffeec
        cefffffec
        cefffffec
        cefffffec
        ceefffeec
        .ceeeeec.
        ..ccccc.."""
    m.layer(inside if edge else inside.replace("e", "f"), {"c": "pie_crust", "f": filling, "e": edge}, 1.1, 0.5, cell=0.95)
    m.layer("""
        ..ccccc..
        .c.....c.
        c.......c
        c.......c
        c.......c
        c.......c
        c.......c
        .c.....c.
        ..ccccc..""", {"c": "pie_crust"}, 0.4, 1.6, cell=0.95)


@food("jehomestead", "pie_crust")
def pie_crust(m):
    pie(m, "crust_inside")


@whole("jehomestead", "apple_pie", placed=1.5)
def apple_pie(m):
    pie(m, "apple_filling")
    with m.at(y=1.6):
        for n in (-2, 0, 2):
            m.box("pastry_lid", 0.8, 0.2, 6.5 if n == 0 else 5.6, n)
            m.box("pastry_lid", 6.5 if n == 0 else 5.6, 0.3, 0.8, z=n)


@food("jehomestead", "chorus_tart")
def chorus_tart(m):
    pie(m, "chorus_filling")
    for x, z, yaw in ((-1.4, -1.2, 20), (1.5, -0.5, -15), (-0.3, 1.5, 40)):
        m.box("chorus_light", 1.4, 0.35, 1.4, x, 1.6, z, yaw=yaw)


@whole("jehomestead", "rabbit_pot_pie", placed=1.5)
def rabbit_pot_pie(m):
    pie(m, "gravy")
    m.layer(".ppppp. ppppppp ppppppp ppppppp ppppppp ppppppp .ppppp.", {"p": "pastry_lid"}, 0.7, 1.6, cell=0.95)
    for x in (-1.4, 1.4):
        for z in (-1.4, 1.4):
            m.box("gravy", 0.5, 0.05, 1.7, x, 2.3, z, yaw=-20)


@food("jehomestead", "pancakes")
def pancakes(m):
    disc = "..ppppp.. .ppppppp. ppppppppp ppppppppp ppppppppp ppppppppp ppppppppp .ppppppp. ..ppppp.."
    for i, (x, z, yaw) in enumerate(((0, 0, 0), (0.3, -0.2, 14), (-0.2, 0.2, -10))):
        with m.at(x, i * 0.95, z, yaw=yaw):
            m.layer(disc, {"p": "pancake"}, 0.95, cell=0.85)
    with m.at(-0.2, 2.85, 0.2, yaw=-10):
        m.layer("..hhh. hhhhh. hhhhhh .hhhhh .hhh..", {"h": "honey_glaze"}, 0.15)
        m.box("honey_glaze", 1.2, 1.4, 0.15, 0.8, -1.25, 3.85)
        m.box("butter", 1.7, 0.6, 1.7, 0, 0.15, 0, yaw=25)


@food("jehomestead", "glow_berry_muffin")
def glow_berry_muffin(m):
    """Leans back a little, so the paper cup shows."""
    with m.at(y=0.7, z=0.6, yaw=12, pitch=-18):
        m.box("muffin_cup", 4.6, 2.5, 4.6)
        for x in (-1.5, 0, 1.5):
            m.box("wrapper_paper", 0.7, 2.4, 0.1, x, 0.05, 2.3)
        m.layer(".mmmm. mmmmmm mmmmmm mmmmmm mmmmmm .mmmm.", {"m": "muffin_top"}, 1.2, 2.5, cell=0.92)
        m.box("muffin_top", 3.8, 0.5, 3.8, y=3.7)
        for x, y, z in ((-1.1, 4, -0.8), (1, 4, 0.5), (-0.7, 4, 1.2)):
            m.box("glow_berry", 1, 0.35, 1, x, y, z, glow=10)
        m.box("glow_berry", 1, 0.8, 0.2, 1.1, 2.75, 2.76, glow=10)


@food("jehomestead", "cherry_cupcake")
def cherry_cupcake(m):
    """Leans back like the muffin."""
    with m.at(y=0.7, z=0.6, yaw=-12, pitch=-18):
        m.box("muffin_cup", 4.6, 2.5, 4.6)
        for x in (-1.5, 0, 1.5):
            m.box("wrapper_paper", 0.7, 2.4, 0.1, x, 0.05, 2.3)
        m.layer(".mmmm. mmmmmm mmmmmm mmmmmm mmmmmm .mmmm.", {"m": "pink_icing"}, 1, 2.5, cell=0.92)
        m.layer(".mmm. mmmmm mmmmm mmmmm .mmm.", {"m": "pink_icing"}, 0.9, 3.5, cell=0.8)
        m.box("pink_icing", 2.4, 0.6, 2.4, y=4.4)
        m.box("cherry", 1.5, 1.3, 1.5, y=4.9)
        m.box("cherry_shine", 0.4, 0.1, 0.4, -0.35, 6.15, -0.35)
        m.box("cherry_stem", 0.25, 1, 0.25, 0.15, 6.2, 0.1, roll=-15)


@food("jehomestead", "chocolate_bar")
def chocolate_bar(m):
    with m.at(yaw=-18):
        m.box("chocolate_bar", 6, 0.8, 8.5, y=0.1)
        for x in (-1.9, 0, 1.9):
            for z in (-3.1, -1.2):
                m.box("chocolate_square", 1.6, 0.3, 1.6, x, 0.9, z)
        m.box("wrapper", 6.5, 1.3, 4.4, z=2.3)
        m.box("wrapper_paper", 6.3, 1.15, 0.5, y=0.05, z=-0.1)


@whole("minecraft", "pumpkin_pie", placed=1.5)
def pumpkin_pie(m):
    pie(m, "pie_filling", "pie_filling_edge")


def crusted(m, crust, inside, width, height, depth, y=0, bottom=True):
    """A box with something else inside, which shows when it is cut."""
    edge = 0.5
    low = edge if bottom else 0
    if bottom:
        m.box(crust, width, edge, depth, y=y)
    m.box(crust, width, edge, depth, y=y + height - edge)
    for side in (-1, 1):
        m.box(crust, width, height - edge - low, edge, y=y + low, z=side * (depth - edge) / 2)
        m.box(crust, edge, height - edge - low, depth - 2 * edge, side * (width - edge) / 2, y + low)
    m.box(inside, width - 2 * edge, height - edge - low, depth - 2 * edge, y=y + low)


def frosted_cake(m, sponge, icing, filling=None):
    """filling is a thin layer in the middle, which shows when it is cut."""
    m.box(sponge, 8, 2 if filling else 2.5, 8)
    if filling:
        for side in (-1, 1):
            m.box(sponge, 8, 0.5, 0.5, y=2, z=side * 3.75)
            m.box(sponge, 0.5, 0.5, 7, side * 3.75, 2)
        m.box(filling, 7, 0.5, 7, y=2)
    crusted(m, icing, sponge, 8, 2, 8, 2.5, bottom=False)
    for x, drop in ((-2.5, 0.7), (0.5, 0.4), (2.75, 0.8)):
        for side in (-1, 1):
            m.box(icing, 1.5, drop + 0.3, 0.1, x * side, 2.5 - drop, side * 4.05)
            m.box(icing, 0.1, drop + 0.3, 1.5, side * 4.05, 2.5 - drop, x * side)


@whole("minecraft", "cake", from_the_right, slices=7)
def cake(m):
    frosted_cake(m, "cake_sponge", "cake_icing")
    for x, z in ((-2.2, -2.2), (1.8, -2), (0, 0.2), (-2.2, 2.2), (2.3, 2)):
        m.box("cake_cherry", 1.1, 0.3, 1.1, x, 4.5, z)


def cake_slices():
    """The middle of each of the seven slices, counted from the middle one, to give every slice its own topping."""
    return [(n, n * 8 / 7) for n in range(-3, 4)]


@whole("jehomestead", "chocolate_cake", from_the_right, slices=7, placed=1.75)
def chocolate_cake(m):
    frosted_cake(m, "chocolate_sponge", "chocolate_icing", "cream")
    for n, x in cake_slices():
        z = -2.6 if n % 2 == 0 else 2.6
        m.box("cake_icing", 0.9, 0.4, 0.9, x, 4.5, z)
        m.box("cake_icing", 0.5, 0.3, 0.5, x, 4.9, z)
        m.box("chocolate", 0.9, 0.2, 1.3, x, 4.5, -z / 3)


@whole("jehomestead", "carrot_cake", from_the_right, slices=7, placed=1.75)
def carrot_cake(m):
    frosted_cake(m, "carrot_sponge", "cake_icing", "cake_icing")
    for n, x in cake_slices():
        z = -1.8 if n % 2 == 0 else 1.6
        m.box("carrot", 0.8, 0.4, 1.2, x, 4.5, z)
        m.box("carrot", 0.5, 0.3, 0.7, x, 4.5, z + 0.95)
        m.box("leaf", 0.5, 0.3, 0.6, x, 4.5, z - 0.9)


@whole("jehomestead", "orange_cake", from_the_right, slices=7, placed=1.75)
def orange_cake(m):
    frosted_cake(m, "orange_sponge", "orange_icing", "orange_icing")
    for n, x in cake_slices():
        z = -2 if n % 2 == 0 else 2
        m.box("orange", 0.9, 0.35, 1.3, x, 4.5, z)
        m.box("orange", 0.5, 0.35, 2.1, x, 4.5, z)
        m.box("orange_inside", 0.5, 0.05, 1.5, x, 4.85, z)


@whole("jehomestead", "berry_cheesecake", from_the_right, slices=7, placed=1.75)
def berry_cheesecake(m):
    m.box("biscuit", 8, 0.75, 8)
    m.box("cheesecake", 8, 2.25, 8, y=0.75)
    m.box("berry_glaze", 7, 0.25, 7, y=3)
    for n, x in cake_slices():
        for z in (-2.4, 1.2) if n % 2 == 0 else (-0.8, 2.6):
            m.box("glazed_berry", 0.8, 0.5, 0.8, max(-2.9, min(2.9, x)), 3.25, z)


# --- Bowls, bottles and the rest ---------------------------------------------

def bowl(m, soup, toppings):
    """Each topping is a surface, its place, how far it is turned and its size."""
    m.box("bowl", 5, 0.75, 5)
    m.layer("..sss.. .sssss. sssssss sssssss sssssss .sssss. ..sss..", {"s": soup}, 1.6, 0.75)
    m.layer("""
        ..wwwww..
        .ww...ww.
        ww.....ww
        w.......w
        w.......w
        w.......w
        ww.....ww
        .ww...ww.
        ..wwwww..""", {"w": "bowl"}, 2.25, 0.75)
    for surface, x, z, yaw, size in toppings:
        m.box(surface, size, 0.3, size, x, 2.3, z, yaw=yaw)


@food("minecraft", "mushroom_stew", folder="placed")
def mushroom_stew(m):
    bowl(m, "mushroom_stew", (("red_mushroom", -1.2, -0.8, 20, 1.6), ("brown_mushroom", 1.4, -0.4, -15, 1.6), ("red_mushroom", 0.2, 1.7, 40, 1.4)))


@food("minecraft", "suspicious_stew", folder="placed")
def suspicious_stew(m):
    bowl(m, "suspicious_stew", (("red_mushroom", -1.3, 0.3, 20, 1.5), ("brown_mushroom", 1.4, -0.8, -15, 1.5),
                                ("stew_herb", 0.4, 1.7, 30, 1), ("stew_petal", 1.8, 1.1, 10, 1), ("stew_petal", -0.4, -1.8, 50, 1)))


@food("minecraft", "rabbit_stew", folder="placed")
def rabbit_stew(m):
    bowl(m, "rabbit_stew", (("cooked_rabbit", -1.2, -0.8, 20, 1.8), ("carrot", 1.4, -1, 40, 1.2),
                            ("baked_potato_flesh", 1.1, 1.3, 60, 1.3), ("carrot", -1.2, 1.6, 10, 1.2)))


@food("minecraft", "beetroot_soup", folder="placed")
def beetroot_soup(m):
    bowl(m, "beetroot_soup", (("beetroot", -1.2, -0.6, 20, 1.4), ("beetroot", 1.3, -0.9, -30, 1.4), ("beetroot", 0.4, 1.5, 45, 1.4)))


@food("jehomestead", "pumpkin_soup", folder="placed")
def pumpkin_soup(m):
    bowl(m, "pumpkin_soup", ())
    m.layer(".ccc c... .cc. ...c ccc.", {"c": "cream"}, 0.1, 2.35, cell=0.8)


@food("jehomestead", "garden_salad", folder="placed")
def garden_salad(m):
    bowl(m, "lettuce", (("beetroot", -1.4, 0.9, 20, 1.6), ("beetroot", 1.6, -1.1, -25, 1.6), ("carrot", 1.4, 1.4, 40, 1.3),
                        ("carrot", -1.5, -1.3, 15, 1.3), ("dandelion", 0, 0, 30, 1.2)))
    for x, z, yaw, roll in ((-0.4, 2, 25, 12), (0.1, -1.9, -20, -12), (2.3, 0.3, 70, 10)):
        m.box("leaf", 2, 0.3, 1.3, x, 2.45, z, yaw=yaw, roll=roll)


@food("minecraft", "honey_bottle", folder="placed")
def honey_bottle(m):
    with m.at(yaw=20):
        m.box("bottle_glass", 5.25, 0.4, 5.25)
        m.box("honey", 5.25, 2.75, 5.25, y=0.4)
        m.box("bottle_glass", 5.25, 0.75, 5.25, y=3.15)
        m.box("bottle_glass", 2.5, 1.5, 2.5, y=3.9)
        m.box("cork", 1.9, 0.9, 1.9, y=5.4)


@food("minecraft", "spider_eye")
def spider_eye(m):
    with m.at(yaw=-18):
        m.box("spider_eye", 5.5, 3.75, 5.5)
        m.box("spider_eye", 4.25, 0.5, 4.25, y=3.75)
        m.box("spider_eye_pupil", 2.4, 2.2, 0.1, 0.2, 0.9, 2.75)
        m.box("white", 0.8, 0.8, 0.1, -0.4, 2, 2.82)


# --- From the garden ---------------------------------------------------------

def round_fruit(m, skin, shine, size=5.5, height=3.75, y=0):
    """A box with a smaller step below and above, which reads as round."""
    m.box(skin, size - 1, 0.45, size - 1, y=y)
    m.box(skin, size, height - 0.9, size, y=y + 0.45)
    m.box(skin, size - 1.1, 0.45, size - 1.1, y=y + height - 0.45)
    m.box(shine, 0.9, 0.9, 0.05, -size / 2 + 1.2, y + height * 0.5, size / 2)


@food("jehomestead", "tomato")
def tomato(m):
    with m.at(yaw=20):
        round_fruit(m, "tomato", "tomato_shine", 5.75, 3.75)
        for yaw in (10, 100):
            m.box("leaf", 3.2, 0.25, 0.8, y=3.7 + yaw / 1000, yaw=yaw)
        m.box("leaf_dark", 0.6, 0.8, 0.6, y=3.9, roll=10)


@food("jehomestead", "lettuce")
def lettuce(m):
    with m.at(yaw=15):
        m.box("lettuce", 5.75, 3.5, 5.75)
        m.box("lettuce_core", 4.25, 0.5, 4.25, y=3.5)
        for x, z, yaw, roll in ((2.9, 0.2, 0, 14), (-2.9, -0.2, 180, 14), (0.2, 2.9, -90, 14), (-0.2, -2.9, 90, 14)):
            m.box("lettuce", 0.5, 3.3, 4.6, x, 0.15, z, yaw=yaw, roll=-roll)


@food("jehomestead", "onion")
def onion(m):
    """Leans over, with its dry neck to the side and the roots showing."""
    with m.at(0, 0.3, 0, yaw=25):
        m.box("onion", 4.4, 3.6, 4.4, -0.6, 0.3)
        m.box("onion", 3.4, 4.2, 3.4, -0.6, 0)
        m.box("onion", 3.4, 3, 5, -0.6, 0.6)
        m.box("onion", 5, 3, 3.4, -0.6, 0.6)
        m.box("onion", 1, 1.8, 1.8, 2.3, 1.2)
        m.box("onion_root", 1.8, 0.8, 0.8, 3.6, 1.7, 0, roll=10)
        m.box("onion_root", 0.3, 0.9, 0.9, -3.2, 1.6)


def disc(m, surface, size, height, y=0):
    for width, depth in ((1, 0.55), (0.55, 1), (0.82, 0.82)):
        m.box(surface, size * width, height, size * depth, y=y)


@food("jehomestead", "tomato_slices")
def tomato_slices(m):
    for x, y, z, yaw, roll in ((-1.7, 0, -0.9, 15, 0), (1.6, 0.35, 1, 40, 13)):
        with m.at(x, y, z, yaw=yaw, roll=roll):
            disc(m, "tomato", 4.8, 0.8)
            disc(m, "tomato_inside", 3.9, 0.06, 0.8)
            for side in (-1, 1):
                m.box("tomato_shine", 0.6, 0.05, 1.3, side * 0.9, 0.85)


@food("jehomestead", "onion_slices")
def onion_slices(m):
    for x, y, z, yaw, roll in ((-1.6, 0, -1, 10, 0), (1.6, 0.35, 0.9, 35, 13)):
        with m.at(x, y, z, yaw=yaw, roll=roll):
            disc(m, "onion", 4.6, 0.7)
            disc(m, "onion_inside", 4, 0.06, 0.7)
            disc(m, "onion_ring", 2.8, 0.05, 0.76)
            disc(m, "onion_inside", 1.9, 0.05, 0.81)
            m.box("onion_ring", 0.7, 0.05, 0.7, y=0.86)


@food("jehomestead", "cucumber_slices")
def cucumber_slices(m):
    for x, y, z, yaw, roll in ((-2.2, 0, -1.1, 15, 0), (1.9, 0, -1.6, 50, 0), (0.3, 0.35, 1.5, 30, 14)):
        with m.at(x, y, z, yaw=yaw, roll=roll):
            disc(m, "cucumber", 3.5, 0.7)
            disc(m, "cucumber_inside", 2.9, 0.06, 0.7)


@food("jehomestead", "carrot_sticks")
def carrot_sticks(m):
    for x, y, z, yaw in ((-0.4, 0, -1.5, 18), (0.5, 0, 1, 27), (0.2, 1.05, -0.2, -20)):
        m.box("carrot", 7.4, 1.05, 1.1, x, y, z, yaw=yaw)


def cob(m, kernels, husk):
    with m.at(yaw=-24):
        m.box(kernels, 6, 2.4, 2.4, 1, 0.1)
        m.box(kernels, 1.6, 1.7, 1.7, 4.6, 0.45)
        m.box(husk, 1.4, 1.2, 1.2, -4.6, 0.6)
        m.box(husk, 4, 0.4, 2.6, -2.2, 0, 1.5, pitch=24, yaw=-6)
        m.box(husk, 4, 0.4, 2.6, -2.2, 0, -1.5, pitch=-24, yaw=6)
        m.box(husk, 3, 0.4, 2.2, -2.8, 2.35, 0, roll=6)


@food("jehomestead", "corn")
def corn(m):
    cob(m, "corn", "corn_husk")


@food("jehomestead", "grilled_corn")
def grilled_corn(m):
    cob(m, "grilled_corn", "dry_husk")
    with m.at(yaw=-24):
        for x in (0, 1.6, 3.2):
            m.box("char", 0.5, 0.1, 2, x, 2.45)


def pepper(m, y=0, pitch=0):
    """Four lobes that meet in the middle."""
    with m.at(y=y, pitch=pitch):
        for x, z in ((-1.35, -1.35), (1.35, -1.35), (-1.35, 1.35), (1.35, 1.35)):
            m.box("bell_pepper", 2.6, 4, 2.6, x, 0, z)
        m.box("bell_pepper", 4.6, 3.6, 4.6, y=0.2)
        m.box("bell_pepper_shine", 0.7, 1.5, 0.05, -1.8, 1.8, 2.65)


@food("jehomestead", "bell_pepper")
def bell_pepper(m):
    with m.at(yaw=24):
        pepper(m)
        m.box("leaf", 1.8, 0.3, 1.8, y=3.8)
        m.box("leaf_dark", 0.7, 1.2, 0.7, 0, 4, 0, roll=14)


@food("jehomestead", "stuffed_pepper")
def stuffed_pepper(m):
    with m.at(yaw=24):
        pepper(m)
        m.box("cooked_beef", 4, 0.5, 4, y=3.8)
        m.box("cheese", 3.2, 0.3, 3, 0.2, 4.3, 0.1, yaw=12)
        m.box("cheese", 1, 1.2, 0.2, 1, 3.2, 2.7)


@food("jehomestead", "cucumber")
def cucumber(m):
    with m.at(yaw=26):
        m.box("cucumber", 8, 2.5, 2.5)
        m.box("cucumber", 9.5, 1.7, 1.7, y=0.4)
        for z in (-0.6, 0.6):
            m.box("cucumber_line", 6.4, 0.05, 0.4, z * 0.4, 2.5, z)


@food("jehomestead", "chickpeas")
def chickpeas(m):
    """A small heap, a few of them on top."""
    for x, y, z, yaw in ((-2.6, 0, -0.4, 20), (-0.9, 0, -2.2, 50), (1.3, 0, -1.8, 10), (2.7, 0, 0.3, 65), (1.2, 0, 2, 35), (-1.2, 0, 1.8, 5),
                         (0, 0, 0, 30), (-1, 1.5, -0.5, 40), (0.9, 1.5, -0.3, 15), (0, 1.5, 1, 70), (3.3, 0, -2.6, 25)):
        with m.at(x, y, z, yaw=yaw):
            m.box("chickpea", 1.9, 1.2, 1.9, y=0.2)
            m.box("chickpea", 1.4, 1.6, 1.4)


@food("jehomestead", "parsley")
def parsley(m):
    """A bunch that lies on its side."""
    with m.at(yaw=-28):
        for z, yaw in ((-0.8, 12), (0, 0), (0.8, -12)):
            m.box("parsley_stem", 5, 0.6, 0.6, -2.4, 0.3 + abs(z) / 10, z, yaw=yaw)
        for x, y, z, size, yaw in ((1.4, 0, -1.7, 2.6, 15), (1.4, 0, 1.7, 2.6, -15), (3.3, 0, 0, 2.8, 30), (1, 0.4, 0, 2.6, 5),
                                   (2.4, 1.4, -0.9, 1.9, 40), (2.4, 1.4, 0.9, 1.9, 20), (0.6, 1.5, 0.1, 1.7, 60)):
            m.box("parsley", size, 1.5, size, x, y, z, yaw=yaw)


def eggplant_cap(m, leaf, stem, x, y):
    m.box(leaf, 1.3, 2.6, 2.6, x, y - 0.2)
    m.box(leaf, 1.2, 0.3, 1, x - 1.1, y + 2.35)
    m.box(stem, 1.6, 0.8, 0.8, x + 1.4, y + 0.8, 0, roll=12)


@food("jehomestead", "eggplant")
def eggplant(m):
    with m.at(yaw=28, x=-0.3):
        m.box("eggplant", 4.2, 3.9, 3.9, -1.9)
        m.box("eggplant", 5.2, 3, 3, -1.9, 0.45)
        m.box("eggplant", 2.6, 2.9, 2.9, 1.4, 0.2)
        m.box("eggplant_shine", 2, 0.05, 0.6, -2.2, 3.9, 0.9)
        eggplant_cap(m, "leaf", "leaf_dark", 3.1, 0.5)


@food("jehomestead", "grilled_eggplant")
def grilled_eggplant(m):
    """Two halves with the cut side up."""
    for x, z, yaw in ((-0.4, -2, 14), (0.4, 2.1, 6)):
        with m.at(x, 0, z, yaw=yaw):
            m.layer(".pppp.... pppppppp. pppppppp. .pppp....", {"p": "eggplant"}, 1.5, cell=0.85)
            m.layer("iii... iiiiii iiiiii iii...", {"i": "grilled_eggplant"}, 0.1, 1.5, x=-0.5, cell=0.75)
            for bar in (-2.2, -0.9, 0.4):
                m.box("char", 0.4, 0.05, 2, bar, 1.6)
            m.box("dry_husk", 1.4, 1.1, 1.4, 3.6, 0.3)


@food("jehomestead", "blt_sandwich")
def blt_sandwich(m):
    def filling(m):
        m.box("lettuce", 8.8, 0.4, 4.1, 0, 1, 0.35)
        for x in (-2.7, 0.1, 2.8):
            m.box("bacon", 2.1, 0.5, 4.6, x, 1.4, 0.5)
            m.box("bacon_fat", 0.5, 0.46, 4.7, x, 1.42, 0.5)
        m.box("tomato", 8.4, 0.4, 4, 0, 1.9, 0.32)
    sandwich(m, BREAD, 1.3, filling)


@food("jehomestead", "vegetable_skewer")
def vegetable_skewer(m):
    skewer(m, (("bell_pepper", 1.9, 2.6), ("onion_inside", 1.4, 2.3), ("tomato", 2.1, 2.5), ("bell_pepper", 1.9, 2.6), ("onion_inside", 1.4, 2.2)))


@food("jehomestead", "fresh_salad", folder="placed")
def fresh_salad(m):
    bowl(m, "lettuce", (("tomato", -1.5, 0.8, 20, 1.5), ("tomato", 1.6, -1.2, -25, 1.5), ("cucumber", 1.3, 1.3, 40, 1.5),
                        ("cucumber", -1.4, -1.4, 15, 1.5), ("onion_inside", 0.1, -0.1, 30, 1.1)))
    m.box("cucumber_inside", 1.1, 0.05, 1.1, 1.3, 2.6, 1.3, yaw=40)
    m.box("cucumber_inside", 1.1, 0.05, 1.1, -1.4, 2.6, -1.4, yaw=15)
    for x, z, yaw, roll in ((-0.4, 2, 25, 12), (0.1, -1.9, -20, -12), (2.3, 0.3, 70, 10)):
        m.box("lettuce_core", 2, 0.3, 1.3, x, 2.45, z, yaw=yaw, roll=roll)


@food("jehomestead", "tomato_soup", folder="placed")
def tomato_soup(m):
    bowl(m, "tomato_soup", ())
    m.box("cream", 1.8, 0.1, 1.8, 0.2, 2.35, 0.1, yaw=20)
    m.box("leaf", 1.3, 0.2, 0.8, 0.2, 2.5, 0.1, yaw=-25, roll=8)


# --- From the orchard --------------------------------------------------------

@food("jehomestead", "pear")
def pear(m):
    """Lies on its side, so that its shape shows from above."""
    with m.at(yaw=24):
        m.box("pear", 4, 4, 4, -1.8, 0.2)
        m.box("pear", 3.2, 4.6, 3.4, -1.8, 0)
        m.box("pear", 3.2, 3.4, 4.6, -1.8, 0.5)
        m.box("pear", 4.6, 3.4, 3.4, -1.8, 0.5)
        m.box("pear", 1.5, 3, 3, 1.2, 0.4)
        m.box("pear", 1.6, 2.2, 2.2, 2.7, 0.6)
        m.box("pear_shine", 1, 0.05, 1, -2.4, 4.6, 0.6)
        m.box("stem", 1.5, 0.5, 0.5, 4.2, 1.5, 0, roll=12)
        m.box("leaf", 1.6, 0.3, 1, 4.1, 2, -0.6, yaw=30, roll=10)


@food("jehomestead", "baked_pear")
def baked_pear(m):
    """Two halves with the cut side up."""
    for x, z, yaw in ((-0.4, -2, 12), (0.4, 2, -10)):
        with m.at(x, 0, z, yaw=yaw):
            m.layer(".pppp... pppppp.. ppppppp. pppppp.. .pppp...", {"p": "baked_pear"}, 1.6, cell=0.85)
            m.layer("iiii. iiiii iiii.", {"i": "baked_pear_inside"}, 0.1, 1.6, x=-0.8, cell=0.85)
            m.box("char", 0.9, 0.05, 0.9, -1.2, 1.7)
            m.box("stem", 1.2, 0.5, 0.5, 3, 0.7)


@food("jehomestead", "cherries")
def cherries(m):
    for x, z, yaw, size in ((-2, 1, 15, 3.5), (2, 0.4, -20, 3.5)):
        with m.at(x, 0, z, yaw=yaw):
            round_fruit(m, "cherry", "cherry_shine", size, 3)
    m.box("cherry_stem", 0.4, 0.4, 4.2, -1.2, 3.2, -0.9, yaw=-24, pitch=6)
    m.box("cherry_stem", 0.4, 0.4, 3.8, 1, 3.2, -1.2, yaw=30, pitch=6)
    m.box("leaf", 2.4, 0.3, 1.4, 1.3, 3.1, -3, yaw=15, roll=8)


@food("jehomestead", "plum")
def plum(m):
    for x, z, yaw in ((-1.9, 0.9, 18), (2, -0.8, -24)):
        with m.at(x, 0, z, yaw=yaw):
            round_fruit(m, "plum", "plum_shine", 3.9, 3.4)
            m.box("stem", 0.5, 0.9, 0.5, 0, 3.3, 0, roll=12)


@food("jehomestead", "orange")
def orange(m):
    with m.at(yaw=18):
        round_fruit(m, "orange", "orange_shine", 5.5, 4.25)
        m.box("leaf_dark", 0.8, 0.3, 0.8, y=4.2)
        m.box("leaf", 1.9, 0.3, 1.1, 1.2, 4.4, 0, roll=10, yaw=-20)


@food("jehomestead", "lemon")
def lemon(m):
    """Longer than an orange, with a tip at each end."""
    with m.at(yaw=24):
        m.box("lemon", 4, 4, 4)
        m.box("lemon", 5.2, 3.1, 3.1, y=0.45)
        m.box("lemon", 6.8, 1.5, 1.5, y=1.25)
        m.box("lemon_shine", 1.1, 0.05, 1.1, -0.9, 4, -0.7)
        m.box("leaf", 1.9, 0.3, 1.1, 2.9, 3, -0.6, roll=14, yaw=25)


@food("jehomestead", "banana")
def banana(m):
    """Two bananas that share a stem. Each is three pieces that turn a little further."""
    for turn, z in ((0, 0.6), (-26, 0.2)):
        with m.at(-3.6, 0, z - 1.6, yaw=turn - 6):
            m.box("banana", 2.8, 1.7, 1.7, 1.4, 0.1, 0)
            m.box("banana", 3, 1.9, 1.9, 4, 0, 0.35, yaw=-12)
            m.box("banana", 2.3, 1.6, 1.6, 6.2, 0.1, 1.2, yaw=-32)
            m.box("banana_tip", 0.7, 0.9, 0.9, 7.35, 0.4, 1.95, yaw=-32)
    m.box("banana_tip", 1.4, 1.2, 1.4, -4, 0.4, -1.3, yaw=10)


@whole("jehomestead", "cherry_pie", placed=1.5)
def cherry_pie(m):
    pie(m, "cherry_filling")
    with m.at(y=1.6):
        for n in (-2, 0, 2):
            m.box("pastry_lid", 0.8, 0.2, 6.5 if n == 0 else 5.6, n)
            m.box("pastry_lid", 6.5 if n == 0 else 5.6, 0.3, 0.8, z=n)


@whole("jehomestead", "plum_pie", placed=1.5)
def plum_pie(m):
    pie(m, "plum_jam")
    with m.at(y=1.6):
        for n in (-2, 0, 2):
            m.box("pastry_lid", 0.8, 0.2, 6.5 if n == 0 else 5.6, n)
            m.box("pastry_lid", 6.5 if n == 0 else 5.6, 0.3, 0.8, z=n)


@whole("jehomestead", "banana_cream_pie", placed=1.5)
def banana_cream_pie(m):
    pie(m, "banana_custard")
    m.layer(".ccccc. ccccccc ccccccc ccccccc ccccccc ccccccc .ccccc.", {"c": "cake_icing"}, 0.5, 1.6, cell=0.9)
    for x in (-1, 1):
        for z in (-1, 1):
            m.box("cake_icing", 1.1, 0.5, 1.1, x * 0.75, 2.1, z * 0.75)
            for across, along, yaw in ((0.95, 2.5, 12), (2.5, 0.95, -12)):
                with m.at(x * across, 2.1, z * along, yaw=yaw):
                    m.box("banana", 1.2, 0.2, 1.2)
                    m.box("banana_slice", 0.9, 0.05, 0.9, y=0.2)


@whole("jehomestead", "banana_bread", from_the_right, placed=1.5)
def banana_bread(m):
    crusted(m, "banana_bread", "banana_bread_inside", 8, 2.5, 4.5)
    m.box("banana_bread", 7, 0.5, 3.5, y=2.5)
    for x, z, yaw in ((-2.7, 0.3, 10), (-1, -0.4, -8), (1, 0.4, 6), (2.7, -0.3, -10)):
        m.box("banana_slice", 1.4, 0.2, 1.4, x, 3, z, yaw=yaw)


@food("jehomestead", "fruit_salad", folder="placed")
def fruit_salad(m):
    bowl(m, "banana_slice", (("orange", -1.5, 0.8, 20, 1.5), ("orange", 1.5, -1.3, -25, 1.4), ("cherry", 1.3, 1.2, 40, 1.3),
                             ("cherry", -1.3, -1.4, 15, 1.3), ("pear", 0, 0, 30, 1.4), ("banana", 0.2, 2.1, 10, 1.2), ("pear", 2.3, 0.1, 60, 1.1)))


@food("jehomestead", "plum_jam", folder="placed")
def plum_jam(m):
    jam_jar(m, "plum_jam", "plum_shine")


# The width and height of each glass, where the drink starts and ends, and how thick the glass is.
GLASSES = {"short": (5.7, 4.9, 0.6, 4.1), "tall": (4.8, 6, 0.6, 5.4)}
WALL = 0.25


def round_box(m, surface, width, height, y):
    """A box with its corners cut out, as wide as what fits in a glass of this width."""
    far, near = width / 2 - WALL - 0.08, width / 3 - WALL - 0.08
    m.box(surface, near * 2, height, far * 2, y=y)
    for side in (-1, 1):
        m.box(surface, far - near, height, near * 2, x=side * (far + near) / 2, y=y)


def glass(m, width, height, floor):
    """Thin walls around a round shape: four wide ones and two narrow ones at each corner, and a thick bottom."""
    far, near = width / 2, width / 3
    wide, narrow, wide_rim, narrow_rim = (0, 0, 8, 13), (8, 0, 12, 13), (0, 0, 8, 1), (8, 0, 12, 1)
    edge = (7, 0, 8, 13)
    for side in (-1, 1):
        a, b = sorted((side * far, side * (far - WALL)))
        m.pane("glass", (-near, 0, a), (near, height, b), {"north": wide, "south": wide, "up": wide_rim, "east": edge, "west": edge})
        m.pane("glass", (a, 0, -near), (b, height, near), {"east": wide, "west": wide, "up": wide_rim, "north": edge, "south": edge})
        for other in (-1, 1):
            x = sorted((side * near, side * (near - WALL)))
            z = sorted((other * near, other * (far - WALL)))
            m.pane("glass", (x[0], 0, z[0]), (x[1], height, z[1]), {"east": narrow, "west": narrow, "up": narrow_rim})
            x = sorted((side * near, side * (far - WALL)))
            z = sorted((other * near, other * (near - WALL)))
            m.pane("glass", (x[0], 0, z[0]), (x[1], height, z[1]), {"north": narrow, "south": narrow, "up": narrow_rim})
    far, near = far - WALL - 0.04, near - WALL - 0.04
    side = (0, 13, 12, 16)
    m.pane("bottom", (-near, 0.02, -far), (near, floor - 0.02, far), {"north": side, "south": side, "down": (0, 14, 12, 16)})
    for way in (-1, 1):
        a, b = sorted((way * near, way * far))
        m.pane("bottom", (a, 0.02, -near), (b, floor - 0.02, near), {"east": side, "west": side, "down": (0, 14, 4, 16)})


def straw(m, colors, x, z, roll, length=7.2, y=0.9):
    """Leans on the rim. Several colors make stripes."""
    with m.at(x, y, z, roll=roll):
        part = length / (1 if len(colors) == 1 else 11)
        for i in range(round(length / part)):
            m.box(colors[i % len(colors)], 0.75, part, 0.75, y=i * part)


def rim_slice(rows, key, y=0.2, x=0, yaw=0, roll=-8, cell=0.5):
    """A slice of fruit that is stuck on the right of the rim. Drawn as seen from the front."""
    def add(m, width, height):
        with m.at(width / 2 - 0.1 + x, height + y, 0.5, pitch=90, yaw=yaw, roll=0):
            with m.at(yaw=roll):
                m.layer(rows, key, 0.55, -0.27, cell=cell)
    return add


ROUND = "..ccc.. .cbbbc. cbabbbc cbbabbc cbbbabc .cbbbc. ..ccc.."
CITRUS = "..ccc.. .cbabc. cbababc caabaac cbababc .cbabc. ..ccc.."


def floating(m, surface, shine, height, spots, size=1.45, glow=0):
    """Berries that are half in the drink."""
    for x, z, yaw in spots:
        with m.at(x, height - size * 0.45, z, yaw=yaw):
            m.box(surface, size, size, size, glow=glow)
            m.box(shine, 0.5, 0.5, 0.05, -size / 4, size * 0.55, size / 2, glow=glow)


def lemon_slice_and_straw(m, width, height):
    rim_slice(CITRUS, {"c": "lemon", "b": "lemon_inside", "a": "citrus_pith"})(m, width, height)
    straw(m, ["straw_green"], -0.3, -0.5, 16)


def ice(m, width, height):
    for x, y, z, yaw, roll in ((-0.95, -1.4, 0.6, 25, 12), (1.0, -1.65, -0.5, -20, -10)):
        m.box("ice", 1.6, 1.6, 1.6, x, height + y, z, yaw=yaw, roll=roll)


def cherries(m, width, height):
    """Two that hang over the rim by their stems."""
    edge = width / 2
    for z, drop, yaw in ((1.35, 2.3, 20), (-0.35, 1.9, -15)):
        with m.at(edge + 0.85, height - drop, z, yaw=yaw):
            m.box("cherry", 1.5, 1.4, 1.5)
            m.box("cherry_shine", 0.45, 0.45, 0.05, -0.3, 0.75, 0.75)
        m.box("cherry_stem", 0.3, drop - 0.9, 0.3, edge + 0.8, height - drop + 1.4, z)
    m.box("cherry_stem", 0.3, 0.3, 2, edge + 0.8, height + 0.5, 0.5)
    m.box("cherry_stem", 1.9, 0.3, 0.3, edge - 0.3, height + 0.5, 0.5)


def umbrella(m, width, height):
    with m.at(0.7, height - 2.2, 0.3, yaw=-20, roll=-20):
        m.box("toothpick", 0.3, 4.5, 0.3)
        with m.at(y=3.1):
            # Three steps of a roof in four quarters.
            for y, rows in enumerate(("..pw.. .ppww. pppwww wwwppp .wwpp. ..wp..", ".pw. ppww wwpp .wp.", "pw wp")):
                m.layer(rows, {"p": "umbrella_pink", "w": "straw_white"}, 0.35, y * 0.35, cell=0.85)


def one_cherry(m, x, y, z):
    with m.at(x, y, z, yaw=20):
        m.box("cherry", 1.8, 1.6, 1.8)
        m.box("cherry", 1.3, 0.25, 1.3, y=1.6)
        m.box("cherry_shine", 0.55, 0.55, 0.05, -0.35, 0.8, 0.9)
        m.box("cherry_stem", 0.3, 1.5, 0.3, 0.3, 1.75, 0, roll=-18)


def cherry_on_top(m, width, height):
    one_cherry(m, 0.2, height + 0.1, 0.1)


def sweet_berries(m, width, height):
    floating(m, "sweet_berry", "berry_shine", height - 0.8, ((-0.9, 0.7, 15), (0.95, -0.4, -25)))


def floating_glow_berry(m, width, height):
    floating(m, "glow_berry", "glow_berry_shine", height - 0.8, ((0, 0.2, 20),), size=1.9, glow=10)
    m.box("vine", 1.2, 0.3, 1.2, 0, height + 0.25, 0.2, yaw=50)


# The shapes of the touches in tools/drink_art.py.
TOUCHES = {
    "orange_slice": rim_slice(CITRUS, {"c": "orange", "b": "orange_inside", "a": "citrus_pith"}),
    "lemon_slice_and_straw": lemon_slice_and_straw,
    "ice": ice,
    "pear_slice": rim_slice("...t... ..ccc.. ..cac.. .caaac. caaaaac caataac caaaaac .ccccc.", {"c": "pear", "a": "pear_inside", "t": "fruit_seed"}, y=0.5),
    "cherries": cherries,
    "plum_slice": rim_slice("..ccc.. .caaac. caaaaac caataac caaaaac .caaac. ..ccc..", {"c": "plum", "a": "plum_inside", "t": "fruit_seed"}),
    "melon_wedge": rim_slice("...a... ..aaa.. ..ata.. .aaaaa. .ataaa. aaaaata ppppppp ggggggg", {"a": "melon", "t": "eye", "p": "melon_pale", "g": "melon_rind"}, y=0.9, roll=-12),
    "sweet_berries": sweet_berries,
    "glow_berry": floating_glow_berry,
    "banana_slice": rim_slice("..ccc.. .caaac. caataac catatac caaaaac .caaac. ..ccc..", {"c": "banana", "a": "banana_slice", "t": "fruit_seed"}),
    "umbrella": umbrella,
    "cherry": cherry_on_top,
    "apple_slice": rim_slice("..ccc. aaaacc ataaac aaaaac ataaac aaaacc ..ccc.", {"c": "apple", "a": "apple_inside", "t": "fruit_seed"}),
    "striped_straw": lambda m, width, height: straw(m, ["straw_red", "straw_white"], 0.1, -0.3, -14, 7.6, 1),
}


def whipped_cream(m, width, height, crumbs):
    """Three turns of cream that get smaller, crumbs on it, and a straw."""
    with m.at(-0.25, height - 0.55, 0.1):
        for size, thick, y, yaw in ((3.9, 0.95, 0, 0), (2.9, 0.85, 0.95, 20), (1.8, 0.7, 1.8, 45)):
            with m.at(y=y, yaw=yaw):
                disc(m, "whipped_cream", size, thick)
        m.box("whipped_cream", 0.8, 0.6, 0.8, 0.1, 2.5, 0, yaw=15)
        for x, y, z, yaw in ((-1.5, 0.95, 0.7, 10), (-0.2, 0.95, 1.6, 40), (1.25, 0.95, 1.1, 70), (-0.9, 1.8, -0.8, 20), (0.7, 1.8, 0.95, 50), (-0.75, 1.8, 0.75, 30), (0.4, 2.5, -0.5, 0)):
            m.box(crumbs, 0.5, 0.2, 0.5, x, y, z, yaw=yaw)
    straw(m, ["straw_red", "straw_white"], 0.9, -0.7, -14, 7.6, 1)


TOUCHES |= {f"whipped_{flavor}": functools.partial(whipped_cream, crumbs=f"{flavor}_bits") for flavor in drink_art.CRUMBS}


def drink(name):
    """A glass with its drink and its touch, as tools/drink_art.py lists them. Smoothies have layers in two colors and foam."""
    shape, touch, _ = drink_art.DRINKS[name]
    width, height, floor, full = GLASSES[shape]

    def build(m):
        with m.at(yaw=20):
            y = floor
            layers = (((name, 1.1), (name + "_swirl", 0.6), (name, 0.8), (name + "_swirl", 0.5), (name, 0.9), (name + "_foam", full - floor - 3.9))
                      if shape == "tall" else ((name, full - floor),))
            for surface, thick in layers:
                round_box(m, surface, width, thick, y)
                y += thick
            glass(m, width, height, floor)
            TOUCHES[touch](m, width, height)
    food("jehomestead", name, folder="placed")(build)


for drink_name in drink_art.DRINKS:
    drink(drink_name)


# --- Dishes with cuts of meat ------------------------------------------------

def burger(m, filling, height):
    """A bun with something between its halves. It is a little smaller than the plate."""
    disc = "..bbbb.. .bbbbbb. bbbbbbbb bbbbbbbb bbbbbbbb bbbbbbbb .bbbbbb. ..bbbb.."
    with m.at(yaw=14):
        m.layer(disc, {"b": "bun"}, 1, cell=0.95)
        m.layer(disc, {"b": "bun_inside"}, 0.15, 1, cell=0.9)
        with m.at(y=1.15):
            filling(m)
        top = 1.15 + height
        m.layer(disc, {"b": "bun"}, 1.3, top, cell=0.95)
        m.layer(".bbbb. bbbbbb bbbbbb bbbbbb bbbbbb .bbbb.", {"b": "bun"}, 0.5, top + 1.3, cell=0.95)
        for x, z, yaw in ((-1.4, -1.2, 20), (0.6, -1.7, 70), (1.6, 0.2, -30), (-0.3, 0.3, 45), (-1.7, 1.3, -15), (0.9, 1.7, 10)):
            m.box("sesame", 0.7, 0.1, 0.4, x, top + 1.8, z, yaw=yaw)


@food("jehomestead", "burger_bun")
def burger_bun(m):
    burger(m, lambda m: None, 0)


@food("jehomestead", "hamburger")
def hamburger(m):
    def filling(m):
        m.layer(PATTY, {"m": "beef_patty"}, 1.1, cell=0.98)
        m.box("onion_inside", 6.2, 0.25, 6.2, 0, 1.1, 0, yaw=45)
        m.box("tomato", 6.6, 0.45, 6.6, 0, 1.35, 0, yaw=20)
        m.box("lettuce", 7.6, 0.3, 7.6, 0, 1.8, 0, yaw=-12)
    burger(m, filling, 2.1)


@food("jehomestead", "bacon_cheeseburger")
def bacon_cheeseburger(m):
    def filling(m):
        m.layer(PATTY, {"m": "beef_patty"}, 1.1, cell=0.98)
        m.box("cheese", 6.9, 0.3, 6.9, 0, 1.1, 0, yaw=45)
        for x in (-1.7, 1.5):
            m.box("bacon", 2, 0.4, 9, x, 1.4, 0, yaw=x * 3)
            m.box("bacon_fat", 0.5, 0.36, 9.1, x, 1.42, 0, yaw=x * 3)
    burger(m, filling, 1.8)


@food("jehomestead", "bacon_and_eggs")
def bacon_and_eggs(m):
    with m.at(-1.8, 0, -0.3, yaw=-10, scale=0.78):
        egg(m)
    with m.at(2.5, 0, 0.2, yaw=78, scale=0.85):
        bacon_strip(m, "bacon", "bacon_fat", z=-1.4, yaw=4, length=9)
        bacon_strip(m, "bacon", "bacon_fat", z=1.6, yaw=-4, length=9)


@food("jehomestead", "full_breakfast")
def full_breakfast(m):
    with m.at(-2.5, 0, -2.2, yaw=8, scale=0.55):
        m.layer(SLICE, TOAST, 1.6)
    with m.at(2.2, 0, 2, yaw=-15, scale=0.66):
        egg(m)
    with m.at(-2.6, 0, 2.7, yaw=-8, scale=0.55):
        m.layer(".hhhhhh. hhhhhhhh hhhhhhhh hhhhhhhh .hhhhhh.", {"h": "hash_brown"}, 1.8)
    with m.at(2.4, 0, -2.4, yaw=12, scale=0.8):
        bacon_strip(m, "bacon", "bacon_fat", z=-1.4, length=6)
        bacon_strip(m, "bacon", "bacon_fat", z=1.3, yaw=-6, length=6)


@food("jehomestead", "loaded_potato")
def loaded_potato(m):
    with m.at(yaw=25):
        m.box("baked_potato_skin", 7.5, 2.75, 5)
        m.box("baked_potato_skin", 8.75, 1.75, 3.5, y=0.5)
        m.box("baked_potato_flesh", 6.2, 0.4, 3.6, y=2.75)
        m.layer("..ccc. ccccc. cccccc .ccccc", {"c": "cheese"}, 0.4, 3.1, cell=0.95)
        m.box("cheese", 1.3, 1.5, 0.3, -0.9, 1.75, 2.55)
        m.box("cheese", 0.9, 1, 0.3, 1.5, 2.25, 2.55)
        m.box("cheese", 1.1, 1.2, 0.3, 0.6, 2.05, -2.55)
        for x, z, yaw in ((-1.6, 0.3, 20), (0, -0.9, 60), (0.4, 0.8, -25), (1.9, 0, 40)):
            m.box("bacon", 1.1, 0.35, 0.8, x, 3.45, z, yaw=yaw)


@food("jehomestead", "chicken_and_fries")
def chicken_and_fries(m):
    fries_behind(m)
    finger(m, "cooked_chicken", -0.4, 0, 1.4, 10)
    finger(m, "cooked_chicken", 0.4, 0, 3.7, -6)


@food("jehomestead", "mutton_chops_and_corn")
def mutton_chops_and_corn(m):
    with m.at(0.2, 0, -2.7, yaw=14, scale=0.85):
        grilled_corn(m)
    for x, z, yaw in ((-2.4, 1.9, 0), (1.9, 2.4, 12)):
        with m.at(x, 0, z, yaw=yaw, scale=0.7):
            mutton_chop(m, "cooked_mutton", "cooked_fat")


@food("jehomestead", "rabbit_and_carrots")
def rabbit_and_carrots(m):
    with m.at(-0.6, 0, -2.2, yaw=-14, scale=0.8):
        roasted_carrot(m)
    with m.at(0.5, 0, 1.9, yaw=-16, scale=0.9):
        rabbit_leg(m, "cooked_rabbit")


@food("jehomestead", "chicken_salad", folder="placed")
def chicken_salad(m):
    bowl(m, "lettuce", (("cucumber", -1.4, -1.4, 15, 1.5), ("cucumber", 1.5, 1.4, 40, 1.5)))
    m.box("cucumber_inside", 1.1, 0.05, 1.1, -1.4, 2.6, -1.4, yaw=15)
    m.box("cucumber_inside", 1.1, 0.05, 1.1, 1.5, 2.6, 1.4, yaw=40)
    for x, z, yaw in ((-1.2, 1.1, 35), (1.3, -1, 20), (0.1, 0, -40)):
        m.box("cooked_chicken", 2.6, 0.7, 1.1, x, 2.3, z, yaw=yaw)
    for x, z, yaw, roll in ((-0.4, 2.2, 25, 12), (0.1, -2.1, -20, -12), (2.4, 0.3, 70, 10)):
        m.box("lettuce_core", 2, 0.3, 1.3, x, 2.45, z, yaw=yaw, roll=roll)


@food("jehomestead", "chicken_caesar_sandwich")
def chicken_caesar_sandwich(m):
    def filling(m):
        m.box("cheese", 8.5, 0.3, 4.1, 0, 1, 0.3)
        for x in (-2.8, 0, 2.8):
            m.box("cooked_chicken", 2.3, 0.85, 4.1, x, 1.3, 0.4)
            m.box("cooked_chicken_meat", 1.7, 0.5, 0.1, x, 1.45, 2.47)
        m.box("lettuce", 8.9, 0.4, 4.2, 0, 2.15, 0.35)
        for x, width in ((-1.4, 0.9), (2.1, 0.7)):
            m.box("cream", width, 0.8, 0.2, x, 1.5, 2.55)
    sandwich(m, TOAST, 1.55, filling)


def caesar(m, croutons, shavings):
    """Romaine with cubes of toast, shaved cheese and a little dressing."""
    bowl(m, "lettuce", ())
    for x, z, yaw, roll in ((-0.4, 2.2, 25, 12), (0.2, -2.1, -20, -12), (2.4, 0.4, 70, 10), (-2.3, -0.3, 80, -10)):
        m.box("lettuce_core", 2, 0.3, 1.3, x, 2.4, z, yaw=yaw, roll=roll)
    for x, z, yaw in croutons:
        m.box("toast_crumb", 1.1, 1, 1.1, x, 2.3, z, yaw=yaw)
        m.box("bread_crust_dark", 1.14, 0.3, 1.14, x, 2.28, z, yaw=yaw)
    for x, y, z, yaw, roll in shavings:
        m.box("cheese", 1.7, 0.2, 0.8, x, y, z, yaw=yaw, roll=roll)


@food("jehomestead", "caesar_salad", folder="placed")
def caesar_salad(m):
    caesar(m, ((-1.4, 1.1, 20), (1.4, 1.3, -30), (0.9, -1.2, 40), (-1.3, -1.4, 5)),
           ((0, 2.6, 0.1, 35, 6), (-0.2, 2.65, 1.9, -20, -8), (2, 2.65, -0.2, 75, 8), (-0.2, 2.65, -2, 10, 6)))


@food("jehomestead", "chicken_caesar_salad", folder="placed")
def chicken_caesar_salad(m):
    caesar(m, ((-1.8, 1.4, 20), (1.9, 1.3, -30), (0.4, -2.1, 40)), ((-1.7, 2.65, -1.5, 30, 6), (0.2, 3.05, 1.2, -25, -6), (1.9, 2.65, -1, 75, 8)))
    for x, z, yaw in ((-0.6, 0.5, 30), (0.5, 0, 25), (0.9, -0.9, 34)):
        m.box("cooked_chicken", 2.8, 0.7, 0.9, x, 2.35, z, yaw=yaw)


# --- Fish and rice -------------------------------------------------------------

def maki(m, left, right):
    """Three pieces of a roll, two standing up and one leaning on them."""
    for x, y, z, yaw, roll in ((-2.3, 0, -1.4, 15, 0), (2, 0, -1.8, 40, 0), (0.4, 0.4, 2, -10, 16)):
        with m.at(x, y, z, yaw=yaw, roll=roll):
            m.layer("..kkk.. .kwwwk. kwaaawk kwaabwk kwabbwk .kwwwk. ..kkk..",
                    {"k": "kelp", "w": "rice", "a": left, "b": right}, 2, cell=0.58)


@food("jehomestead", "salmon_roll")
def salmon_roll(m):
    maki(m, "salmon_filling", "cucumber_inside")


@food("jehomestead", "garden_roll")
def garden_roll(m):
    maki(m, "cucumber_line", "carrot")


@food("jehomestead", "salmon_nigiri")
def salmon_nigiri(m):
    with m.at(yaw=22):
        m.box("rice", 8, 1.9, 3.8)
        m.box("rice", 7.2, 1.7, 4.8, y=0.1)
        m.box("salmon_filling", 7.4, 0.8, 3, y=1.9)
        m.box("salmon_filling", 6.2, 0.25, 2.5, y=2.7)
        for x in (-2.3, -0.75, 0.8, 2.35):
            m.box("salmon_stripe", 0.4, 0.06, 2.1, x, 2.95, yaw=-22)


@food("jehomestead", "salmon_rice_bowl", folder="placed")
def salmon_rice_bowl(m):
    bowl(m, "rice", ())
    m.layer(".rrrr. rrrrrr rrrrrr rrrrrr rrrrrr .rrrr.", {"r": "rice"}, 0.45, 2.35, cell=0.95)
    for x, z, yaw in ((-1.3, -1, 25), (-0.7, 1.4, 12)):
        with m.at(x, 2.8, z, yaw=yaw):
            m.box("cooked_salmon_flesh", 3, 0.6, 1.9)
            for stripe in (-0.9, 0, 0.9):
                m.box("cooked_salmon_stripe", 0.3, 0.05, 1.4, stripe, 0.6, yaw=-22)
    for x, y, z, yaw in ((1.7, 2.8, -1.1, 10), (2, 2.95, 0.7, 40)):
        with m.at(x, y, z, yaw=yaw):
            disc(m, "cucumber", 2, 0.35)
            disc(m, "cucumber_inside", 1.5, 0.05, 0.35)


@food("jehomestead", "fried_rice", folder="placed")
def fried_rice(m):
    bowl(m, "fried_rice", ())
    m.layer(".rrrr. rrrrrr rrrrrr rrrrrr rrrrrr .rrrr.", {"r": "fried_rice"}, 0.45, 2.35, cell=0.95)
    m.layer(".rr. rrrr rrrr .rr.", {"r": "fried_rice"}, 0.4, 2.8, cell=0.95)
    for surface, w, d, x, y, z, yaw in (
            ("egg_yolk", 1.5, 1.1, -1.2, 3.05, -0.8, 20), ("egg_yolk", 1.3, 1, 1.3, 3.05, 0.9, -35), ("egg_white", 1.2, 0.9, 0.9, 3.05, -1.1, 50),
            ("carrot", 1.9, 0.5, -0.4, 3.05, 1.1, 35), ("carrot", 1.6, 0.5, 2.2, 2.65, -0.5, 75), ("carrot", 1.6, 0.5, -2.2, 2.65, 0.8, -60),
            ("onion_inside", 1, 0.5, 0.1, 3.05, 0, -20), ("onion_inside", 1.1, 0.5, 0.3, 2.65, 2.4, 10)):
        m.box(surface, w, 0.35, d, x, y, z, yaw=yaw)


@food("jehomestead", "fish_stew", folder="placed")
def fish_stew(m):
    bowl(m, "fish_broth", (("tomato", 1.8, 0.9, 35, 1.3), ("tomato", -1.9, -0.9, 10, 1.2),
                           ("onion_inside", 0, 0.2, 40, 1.1), ("onion_inside", 0.4, -2.3, 15, 1)))
    for x, z, yaw in ((-1.1, 1.5, 25), (1.2, -0.9, -20)):
        m.box("fish_fillet", 2.2, 0.75, 1.4, x, 2.25, z, yaw=yaw)
    m.box("cooked_salmon_flesh", 1.7, 0.65, 1.2, 0.9, 2.25, 2.2, yaw=-15)
    m.box("cooked_salmon_flesh", 1.5, 0.65, 1.1, -0.8, 2.25, -1.6, yaw=30)
    for x, z, yaw in ((-2.4, 0.4, 70), (2.6, -0.3, 80)):
        m.box("carrot", 1.7, 0.45, 0.6, x, 2.3, z, yaw=yaw)


@food("jehomestead", "fish_burger")
def fish_burger(m):
    def filling(m):
        with m.at(yaw=-10):
            m.box("fish_fillet", 8.4, 1, 5)
            m.box("fish_fillet", 6.8, 0.9, 6.6)
        m.box("tomato", 6.4, 0.45, 6.4, y=1, yaw=30)
        m.box("lettuce", 7.6, 0.3, 7.6, y=1.45, yaw=-12)
    burger(m, filling, 1.75)


def tacos(m, first, second):
    """Each taco lies on its side, with the filling and tomato showing along the round edge."""
    for x, z, yaw in ((-0.6, -2.7, 10), (0.7, 1.7, 20)):
        with m.at(x, 0, z, yaw=yaw, scale=0.85):
            m.layer("tttttttt tttttttt tttttttt .tttttt. ..tttt..", {"t": "tortilla"}, 0.45)
            for surface, w, d, fx, fz, turn in ((first, 2.2, 1.6, -1.9, 1.5, 20), (first, 2.2, 1.6, 1.3, 1.9, -15),
                                                ("tomato", 1.5, 1.4, -0.3, 2.3, 10), (second, 1.4, 1.1, -3.2, 0.5, 40),
                                                ("tomato", 1.5, 1.3, 3.1, 0.7, 30), (second, 1.2, 1, 2.5, 1.7, -40)):
                m.box(surface, w, 1.1 + fx / 50, d, fx, 0.45, fz, yaw=turn)
            with m.at(0, 0.9, -1, pitch=-14):
                m.layer("tttttttt tttttttt .tttttt. ..tttt..", {"t": "tortilla"}, 0.45)


@food("jehomestead", "fish_tacos")
def fish_tacos(m):
    tacos(m, "fish_fillet", "onion_inside")


# --- More from the kitchen -------------------------------------------------------

@food("jehomestead", "beef_tacos")
def beef_tacos(m):
    tacos(m, "beef_patty", "lettuce")


@whole("jehomestead", "cornbread", placed=1.6)
def cornbread(m):
    crusted(m, "cornbread_crust", "cornbread", 8, 2.5, 8)
    m.box("butter", 2.4, 0.4, 2.4, y=2.5)
    for x, z in ((-2.6, -2.2), (-1.2, -3), (2.4, -2.7), (3, -1), (-3, 1.2), (-1.9, 2.8), (1.3, 2.9), (2.8, 1.9)):
        m.box("corn", 0.6, 0.15, 0.6, x, 2.5, z)


@whole("jehomestead", "pizza", placed=1.375)
def pizza(m):
    m.layer("""
        ..ccccc..
        .ccccccc.
        ccccccccc
        ccccccccc
        ccccccccc
        ccccccccc
        ccccccccc
        .ccccccc.
        ..ccccc..""", {"c": "pie_crust"}, 0.5, cell=1.05)
    m.layer("""
        ..ccccc..
        .cfffffc.
        cfffffffc
        cfffffffc
        cfffffffc
        cfffffffc
        cfffffffc
        .cfffffc.
        ..ccccc..""", {"c": "pie_crust", "f": "cheese"}, 0.4, 0.5, cell=1.05)
    m.layer("""
        ..ccccc..
        .c.....c.
        c.......c
        c.......c
        c.......c
        c.......c
        c.......c
        .c.....c.
        ..ccccc..""", {"c": "pie_crust"}, 0.5, 0.9, cell=1.05)
    for x, z, yaw in ((-1.1, -2.6, 15), (-2.6, -1.1, 40), (1.7, -1.8, 5), (-1.7, 1.6, 60), (1.1, 2.6, 30), (2.6, 1.1, 75)):
        with m.at(x, 0.9, z, yaw=yaw):
            disc(m, "tomato", 1.7, 0.25)
            disc(m, "tomato_inside", 1.2, 0.05, 0.25)


ROUND = "..ccccc.. .ccccccc. ccccccccc ccccccccc ccccccccc ccccccccc ccccccccc .ccccccc. ..ccccc.."


@whole("jehomestead", "knafeh", placed=1.375)
def knafeh(m):
    """Cheese between two layers of crisp, orange dough, with pistachios."""
    m.layer(ROUND, {"c": "kataifi"}, 0.3, cell=1.05)
    m.layer(ROUND, {"c": "white_cheese"}, 0.6, 0.3, cell=1.02)
    m.layer(ROUND, {"c": "kataifi"}, 0.5, 0.9, cell=1.05)
    for side in (-1, 1):
        for x, z, yaw, size in ((0.7, 0.8, 20, 1.1), (1.5, 1.9, 50, 0.7), (3.2, 1.1, 30, 0.7)):
            m.box("pistachio", size, 0.25, size * 0.8, x * side, 1.4, z, yaw=yaw * side)
            m.box("pistachio", size * 0.8, 0.25, size, z * side, 1.4, -x, yaw=yaw)


# --- Slices -------------------------------------------------------------------

def quarter(m, build):
    """One of four slices, with its tip towards the player."""
    with m.at(yaw=-30, scale=1.35), m.at(2, 0, 2), m.cut(quarters(1, 4)):
        build(m)


for name, build in (("apple_pie", apple_pie), ("cherry_pie", cherry_pie), ("pumpkin_pie", pumpkin_pie), ("rabbit_pot_pie", rabbit_pot_pie), ("plum_pie", plum_pie),
                    ("banana_cream_pie", banana_cream_pie), ("pizza", pizza), ("cornbread", cornbread), ("knafeh", knafeh)):
    food("jehomestead", name + "_slice")(functools.partial(quarter, build=build))


@food("jehomestead", "cake_slice")
def cake_slice(m):
    with m.at(yaw=25), m.cut([(-1.2, 1.2, -FAR, FAR)]):
        cake(m)


def two_slices(m, build):
    """One real slice would look lost on a plate."""
    with m.at(yaw=25), m.at(x=4 / 7), m.cut([(-12 / 7, 4 / 7, -FAR, FAR)]):
        build(m)


for name, build in (("chocolate_cake", chocolate_cake), ("carrot_cake", carrot_cake), ("orange_cake", orange_cake), ("berry_cheesecake", berry_cheesecake)):
    food("jehomestead", name + "_slice")(functools.partial(two_slices, build=build))


@food("jehomestead", "banana_bread_slice")
def banana_bread_slice(m):
    with m.at(yaw=20):
        m.box("banana_bread", 6, 1.2, 4.5, z=0.4)
        m.box("banana_bread", 5, 1.2, 0.8, z=-2.25)
        m.box("banana_bread_inside", 5, 0.05, 3.5, y=1.2, z=0.4)
        m.box("banana_bread_inside", 4, 0.05, 0.6, y=1.2, z=-1.65)
        for x, z in ((-1.2, 0.9), (1.1, -0.3)):
            m.box("banana_slice", 1.4, 0.05, 1.4, x, 1.25, z, yaw=15 * x)


@food("jehomestead", "omelette")
def omelette(m):
    """Folded in half, with the filling showing along the round edge."""
    with m.at(z=-0.6, yaw=-14):
        shape = ".oooooooo. oooooooooo oooooooooo oooooooooo .oooooooo. ...oooo..."
        m.layer(shape, {"o": "omelette"}, 0.8, cell=0.9)
        for surface, w, d, x, z, yaw in (("cream", 2.4, 1.8, -2.4, 2.1, 12), ("orange", 1.9, 1.4, -0.5, 2.8, -10),
                                         ("cream", 2.2, 1.8, 1.3, 2.6, -8), ("orange", 1.8, 1.4, 3, 1.9, 35), ("orange", 1.4, 1.2, -4, 1.2, -30)):
            m.box(surface, w, 0.7 + x / 50, d, x, 0.8, z, yaw=yaw)
        with m.at(0, 1.4, -0.5, pitch=-5):
            m.layer(shape, {"o": "omelette"}, 0.8, cell=0.85)
            for x, z, w, d in ((-2, -0.6, 1.8, 0.6), (0.6, 0.5, 2.2, 0.6), (2.4, -0.9, 1.2, 0.6)):
                m.box("omelette_browned", w, 0.06, d, x, 0.8, z, yaw=-20)


@food("jehomestead", "popcorn")
def popcorn(m):
    for i, (x, y, z) in enumerate((
            (-3, 0, -0.8), (-2.6, 0, 1.4), (-1.3, 0, -2.6), (-0.8, 0, 2.7), (1, 0, -2.9), (1.4, 0, 2.6), (2.8, 0, -1.3), (3, 0, 1),
            (-1, 0, 0), (1, 0, 0), (-1.5, 1.3, -1), (-1.2, 1.3, 1.2), (0.6, 1.3, -1.6), (1.5, 1.3, 0.2), (0.4, 1.3, 1.6), (0, 2.5, -0.1))):
        with m.at(x, y, z, yaw=i * 37 % 90, roll=i * 23 % 24 - 12):
            m.box("popcorn", 1.9, 1.6, 1.9)
            m.box("popcorn", 1.2, 1.1, 2.6, 0.2, 0.3)
            if i % 3 != 1:
                m.box("corn", 0.8, 0.12, 0.8, -0.3, 1.55, 0.2)


@food("jehomestead", "orange_chicken", folder="placed")
def orange_chicken(m):
    bowl(m, "rice", ())
    m.layer(".rrrr. rrrrrr rrrrrr rrrrrr rrrrrr .rrrr.", {"r": "rice"}, 0.45, 2.35, cell=0.95)
    for x, y, z, yaw in ((-1.6, 2.8, -1, 20), (0.4, 2.8, -1.5, -25), (-1.3, 2.8, 1, -15), (-0.4, 3.3, -0.3, 40)):
        m.box("orange_glaze", 1.9, 0.9, 1.4, x, y, z, yaw=yaw)
    for x, y, z, yaw, roll in ((1.6, 2.8, 0.5, 10, 0), (0.6, 2.95, 1.7, 40, 8)):
        with m.at(x, y, z, yaw=yaw, roll=roll):
            disc(m, "orange", 2.3, 0.35)
            disc(m, "orange_inside", 1.8, 0.05, 0.35)


@food("jehomestead", "rice_pudding", folder="placed")
def rice_pudding(m):
    bowl(m, "rice_pudding", ())
    m.layer(".rrrr. rrrrrr rrrrrr rrrrrr rrrrrr .rrrr.", {"r": "rice_pudding"}, 0.35, 2.35, cell=0.95)
    m.layer(".rr. rrrr rrrr .rr.", {"r": "rice_pudding"}, 0.3, 2.7, cell=0.9)
    for x, y, z, yaw in ((-0.8, 3, -0.4, 20), (0.6, 3, 0.6, 50), (0.5, 3, -0.9, 0), (-0.5, 3, 0.9, 70), (-2.2, 2.7, 0.6, 35), (2.2, 2.7, -0.5, 15), (0.2, 2.7, 2.3, 60)):
        m.box("cinnamon", 0.6, 0.06, 0.5, x, y, z, yaw=yaw)


# --- Lebanese dishes -------------------------------------------------------------

ROUND_TOPPED = "..ccccc.. .ctttttc. ctttttttc ctttttttc ctttttttc ctttttttc ctttttttc .ctttttc. ..ccccc.."
SPOTS = ((-2.3, -1.6, 15), (0.3, -2.9, 40), (2.4, -0.9, 70), (-0.5, 0.2, 25), (-2.9, 1.3, 50), (1.2, 1.9, 10), (-0.9, 3, 65), (3, 1.4, 30))


@food("jehomestead", "pita_bread")
def pita_bread(m):
    """Two, one leaning on the other."""
    for x, y, z, yaw, roll in ((-0.9, 0, -0.9, 12, 0), (1, 0.55, 1, 38, 7)):
        with m.at(x, y, z, yaw=yaw, roll=roll, scale=0.84):
            m.layer(ROUND, {"c": "pita"}, 0.6, cell=0.95)
            m.layer(".ppppp. ppppppp ppppppp ppppppp ppppppp ppppppp .ppppp.", {"p": "pita"}, 0.35, 0.6, cell=0.9)
            for px, pz, turn in SPOTS[:6]:
                m.box("pita_browned", 0.9, 0.05, 0.7, px * 0.8, 0.95, pz * 0.8, yaw=turn)


def flatbread(m, topping):
    m.layer(ROUND, {"c": "pita"}, 0.6, cell=1.02)
    m.layer(ROUND_TOPPED, {"c": "pita", "t": topping}, 0.35, 0.6, cell=1.02)


@food("jehomestead", "manoushe_jebneh")
def manoushe_jebneh(m):
    with m.at(yaw=14):
        flatbread(m, "white_cheese")
        for x, z, yaw in SPOTS:
            m.box("pita_browned", 1, 0.06, 0.8, x, 0.95, z, yaw=yaw)


@food("jehomestead", "lahm_bi_ajin")
def lahm_bi_ajin(m):
    with m.at(yaw=14):
        flatbread(m, "minced_meat")
        for i, (x, z, yaw) in enumerate(SPOTS):
            m.box(("tomato", "parsley", "onion_inside")[i % 3], (1, 0.7, 0.8)[i % 3], 0.2, 0.7, x, 0.95, z, yaw=yaw)


@food("jehomestead", "sambousek")
def sambousek(m):
    """Two half moons, with the round edge pressed together."""
    for x, z, yaw in ((0.5, -2, -12), (-0.5, 2.3, 6)):
        with m.at(x, 0, z, yaw=yaw):
            m.layer("....eeee.... ..eeeeeeee.. .eeeeeeeeee. .eeeeeeeeee. eeeeeeeeeeee eeeeeeeeeeee", {"e": "pastry_lid"}, 0.5, cell=0.7)
            m.layer("...ffff... .ffffffff. .ffffffff. ffffffffff ffffffffff", {"f": "fried_pastry"}, 0.95, 0.1, z=0.3, cell=0.7)
            m.layer("..ffff.. .ffffff. ffffffff ffffffff", {"f": "fried_pastry"}, 0.4, 1.05, z=0.55, cell=0.7)


@food("jehomestead", "rakakat")
def rakakat(m):
    for x, y, z, yaw in ((-0.3, 0, -1.7, 20), (0.4, 0, 0.9, 27), (0.1, 1.5, -0.3, -18)):
        with m.at(x, y, z, yaw=yaw):
            m.box("fried_pastry", 6.8, 1.5, 1.6)
            m.box("white_cheese", 7.4, 0.9, 1, y=0.3)
            m.box("pastry_lid", 0.5, 0.05, 1.5, 1.2, 1.5, yaw=14)


def ball(m, surface, size, height):
    """Rounded at the top and the bottom."""
    disc(m, surface, size * 0.72, height)
    disc(m, surface, size, height * 0.56, height * 0.22)


def falafel_balls(m, skin, inside=None):
    """Three balls. One is cut open to show the herbs inside."""
    for x, z, yaw in ((-1.9, 0.9, 20), (1.9, 1.3, 45), (0.2, -2.1, 10)):
        with m.at(x, 0, z, yaw=yaw):
            if inside and x > 1:
                disc(m, skin, 2.6, 0.5)
                disc(m, skin, 3.6, 1.3, 0.5)
                disc(m, inside, 2.9, 0.1, 1.8)
            else:
                ball(m, skin, 3.6, 3)


@food("jehomestead", "raw_falafel")
def raw_falafel(m):
    falafel_balls(m, "raw_falafel")


@food("jehomestead", "falafel")
def falafel(m):
    falafel_balls(m, "falafel", "falafel_inside")


def wrap(m, meat, *vegetables):
    """Rolled in pita, with the filling looking out at the open end."""
    with m.at(yaw=28, x=-0.2):
        # Each part of the roll is wide in the middle and narrow at the top and bottom.
        for x, length, size in ((-1.1, 6.6, 1), (-4.8, 0.9, 0.8), (2.5, 0.8, 1.08)):
            m.box("pita", length, 3.6 * size, 2.2 * size, x)
            m.box("pita", length, 2.9 * size, 3.2 * size, x, 0.35)
            m.box("pita", length, 1.9 * size, 3.9 * size, x, 0.85)
        m.box("pita", 6.2, 0.25, 1.7, -1.1, 3.6, -0.3)
        for x, z, yaw in ((-3.2, -0.1, 12), (-1.1, -0.5, -15), (0.9, -0.2, 20)):
            m.box("pita_browned", 1, 0.05, 0.7, x, 3.85, z, yaw=yaw)
        m.box(meat, 1.7, 1.6, 2.9, 3.4, 0.6)
        for i, (x, y, z, size, yaw) in enumerate(((3.5, 2.1, -0.9, 1.3, 15), (3.6, 2.1, 0.5, 1.3, -20), (3.9, 1.2, 1, 1.1, 30), (4, 0.9, -0.9, 1.1, -12), (4.1, 0.7, 0.1, 1, 40))):
            m.box((*vegetables, meat)[i % (len(vegetables) + 1)], size, size * 0.85, size, x, y, z, yaw=yaw)


@food("jehomestead", "falafel_wrap")
def falafel_wrap(m):
    wrap(m, "falafel", "tomato", "parsley")


@food("jehomestead", "chicken_shawarma")
def chicken_shawarma(m):
    wrap(m, "cooked_chicken", "lettuce", "cucumber_inside")


@food("jehomestead", "beef_shawarma")
def beef_shawarma(m):
    wrap(m, "beef_patty", "tomato", "onion_inside", "parsley")


KAAK = "....ccc.... ..ccccccc.. .ccc...ccc. .cc.....cc. .cc.....cc. cccc...cccc ccccccccccc ccccccccccc .ccccccccc. ..ccccccc.."
KAAK_TOP = "........... ...ccccc... ..c.....c.. ..c.....c.. ..c.....c.. .cc.....cc. .ccccccccc. ..ccccccc.. ...ccccc... ..........."


@food("jehomestead", "kaak")
def kaak_bread(m):
    with m.at(yaw=-24, scale=1.08):
        kaak(m)


def kaak(m):
    """A small sesame bread with a handle."""
    m.layer(KAAK, {"c": "kaak"}, 0.8, cell=0.84)
    m.layer(KAAK_TOP, {"c": "kaak"}, 0.3, 0.8, cell=0.84)
    for x, z, yaw in ((-3, 0.6, 20), (-1.6, 1.9, 60), (0.2, 0.9, 10), (1.4, 2.2, 40), (2.9, 0.9, 75), (-0.5, 2.9, 30), (-2.6, 2.1, 50), (0.8, -3, 15), (-1.2, -2.9, 70),
                      (-2.6, -1.6, 30), (2.6, -1.4, 55), (2.4, 1.7, 5), (-1.9, 0.9, 35), (1.2, 1, 65), (0.5, 2, 80), (-0.7, 1.6, 15), (1.6, 3, 25), (-1.7, 2.9, 5),
                      (1.9, -2.8, 50), (-2.5, -0.5, 80), (2.6, -0.3, 20)):
        m.box("sesame", 0.55, 0.15, 0.35, x, 1.1, z, yaw=yaw)


@food("jehomestead", "knafeh_sandwich")
def knafeh_sandwich(m):
    """Kaak cut open at the wide side, with the cheese running out."""
    with m.at(yaw=-24, z=0.1):
        m.layer(KAAK, {"c": "kaak"}, 0.8, cell=0.84)
        m.layer("ccccccc ccccccc ccccccc .ccccc.", {"c": "white_cheese"}, 1.15, 0.8, z=2.25, cell=1.06)
        m.layer("ccccccc ccccccc ccccccc .ccccc.", {"c": "kataifi"}, 0.45, 1.95, z=2.15, cell=1.02)
        for x, z, width, height in ((-1.8, 4.4, 1, 1), (1.1, 4.45, 1.3, 1.5)):
            m.box("white_cheese", width, height, 0.6, x, 1.6 - height, z)
        with m.at(y=0.95, z=-4.2, pitch=-15), m.at(z=4.2):
            kaak(m)
        for x, z, yaw, size in ((-2.2, 3.75, 20, 0.6), (-0.3, 3.8, 45, 0.5), (1.7, 3.7, 10, 0.7)):
            m.box("pistachio", size, 0.25, size * 0.8, x, 2.4, z, yaw=yaw)


@food("jehomestead", "shish_taouk")
def shish_taouk(m):
    skewer(m, (("cooked_chicken", 2.1, 2.6), ("bell_pepper", 1.2, 2.3), ("cooked_chicken", 2.1, 2.5), ("bell_pepper", 1.2, 2.3), ("cooked_chicken", 2, 2.4)))


@food("jehomestead", "kafta_skewer")
def kafta_skewer(m):
    """Minced meat pressed around the stick in one piece."""
    with m.at(yaw=28):
        m.box("stick", 11.5, 0.6, 0.6, 0, 1)
        for length, size in ((8.4, 0.75), (7.6, 1)):
            m.box("kafta", length, 2.7 * size, 1.5 * size, 0, 1.35 - 1.35 * size)
            m.box("kafta", length - 0.1, 2.1 * size, 2.2 * size, 0, 1.35 - 1.05 * size)
            m.box("kafta", length - 0.2, 1.2 * size, 2.7 * size, 0, 1.35 - 0.6 * size)
        for x, z, yaw in ((-2.8, 0.2, 20), (-1, -0.3, 60), (0.9, 0.3, 35), (2.6, -0.2, 10)):
            m.box("parsley", 0.6, 0.08, 0.5, x, 2.7, z, yaw=yaw)


def dip(m, surface, topping):
    """Spread with a spoon, so that a ridge runs around the oil in the middle."""
    bowl(m, surface, ())
    m.layer(".rrrrr. rrrrrrr rr...rr rr...rr rr...rr rrrrrrr .rrrrr.", {"r": surface}, 0.35, 2.3, cell=0.95)
    m.layer(".rrrr. r....r r....r r..... r....r .rrrr.", {"r": surface}, 0.25, 2.65, cell=0.85)
    m.layer("ooo ooo ooo", {"o": "olive_oil"}, 0.15, 2.35, cell=0.95)
    for x, z, yaw in ((-0.5, -0.4, 20), (0.6, 0, 50), (-0.1, 0.7, 5)):
        m.box(topping, 0.8, 0.5, 0.8, x, 2.45, z, yaw=yaw)
    for x, z, yaw in ((-1.6, 0.9, 25), (1.5, -1.5, -30), (1.2, 1.7, 60)):
        m.box("parsley", 0.8, 0.25, 0.6, x, 2.75, z, yaw=yaw)


@food("jehomestead", "hummus", folder="placed")
def hummus(m):
    dip(m, "hummus", "chickpea")


@food("jehomestead", "moutabal", folder="placed")
def moutabal(m):
    dip(m, "moutabal", "grilled_eggplant")


@food("jehomestead", "tabbouleh", folder="placed")
def tabbouleh(m):
    bowl(m, "parsley", (("tomato", -1.5, 0.9, 20, 1.2), ("tomato", 1.5, -1.3, -25, 1.2), ("tomato", 1.2, 1.5, 40, 1.1), ("tomato", -0.9, -1.8, 10, 1),
                        ("onion_inside", 0.2, 0.1, 30, 0.9), ("onion_inside", -2.2, -0.6, 60, 0.8)))
    for x, z, yaw in ((-0.5, 1.9, 25), (0.4, -0.9, -20), (2.2, 0.2, 70), (-1, -0.5, 50)):
        m.box("parsley", 1.5, 0.6, 1.2, x, 2.35, z, yaw=yaw, roll=8)
    for x, z, yaw in ((-0.3, 1, 15), (1.1, 0.3, 60), (-1.8, 2, 30), (0.2, -2.3, 75), (1.9, -0.4, 5)):
        m.box("rice", 0.5, 0.35, 0.4, x, 2.5, z, yaw=yaw)


@food("jehomestead", "baklawa")
def baklawa(m):
    """Four diamonds, each of thin layers with nuts in between."""
    for x, z in ((0, -2.35), (-2.35, 0), (2.35, 0), (0, 2.35)):
        with m.at(x, 0, z, yaw=45):
            for y in (0, 0.9, 1.8):
                m.box("phyllo", 3, 0.6, 3, y=y)
            for y in (0.6, 1.5):
                m.box("pistachio", 2.8, 0.3, 2.8, y=y)
            m.box("pistachio", 1.2, 0.25, 1.2, y=2.4)


@food("jehomestead", "maamoul")
def maamoul(m):
    """Three cookies from a carved mould, dusted with sugar."""
    for x, z, yaw in ((-2, 0.9, 20), (2, 1.3, 45), (0.1, -2.1, 5)):
        with m.at(x, 0, z, yaw=yaw):
            disc(m, "maamoul", 3.7, 1.1)
            disc(m, "maamoul", 2.9, 0.7, 1.1)
            disc(m, "powdered_sugar", 2.1, 0.3, 1.8)
            for turn in (0, 90):
                with m.at(yaw=turn):
                    for side in (-1, 1):
                        m.box("powdered_sugar", 0.5, 0.15, 0.6, side * 1.2, 1.8)


@food("jehomestead", "awamat")
def awamat(m):
    """A heap of fried dough balls in syrup."""
    m.layer(".hhhhh. hhhhhhh hhhhhhh hhhhhhh .hhhhh.", {"h": "honey_glaze"}, 0.15, cell=1.05)
    for x, y, z, yaw in ((-1.6, 0, -1.4, 5), (1.5, 0, -1.6, -10), (-1.5, 0, 1.6, 12), (1.6, 0, 1.4, -8), (0, 1.9, -0.1, 20)):
        with m.at(x, y, z, yaw=yaw):
            ball(m, "awamat", 3, 2.3)
            m.box("powdered_sugar", 0.5, 0.05, 0.4, -0.3, 2.3, -0.2)


# --- Ice cream and what goes with it -----------------------------------------------------

@food("jehomestead", "chocolate_sauce", folder="placed")
def chocolate_sauce(m):
    jam_jar(m, "chocolate_sauce", "chocolate_sauce_shine")


def sandwich_cookie(m, size=5):
    """Two dark cookies with a pressed ring, and cream in between."""
    disc(m, "oreo_cookie", size, size * 0.17)
    disc(m, "oreo_cream", size * 0.93, size * 0.13, size * 0.17)
    disc(m, "oreo_cookie", size, size * 0.17, size * 0.3)
    m.layer(".cc. c..c c..c .cc.", {"c": "oreo_cookie"}, 0.15, size * 0.47, cell=size * 0.15)


@food("jehomestead", "oreo")
def oreo(m):
    """Two lie flat, and one leans on them so that its cream shows."""
    for x, z, yaw in ((-2.2, -1.5, 15), (2.3, -1.3, 40)):
        with m.at(x, 0, z, yaw=yaw):
            sandwich_cookie(m, 4.4)
    with m.at(0.1, 0.35, 2.1, yaw=-8, pitch=24):
        sandwich_cookie(m, 4.4)


WEDGE = """
    ...ccccc...
    .ccccccccc.
    ccccccccccc
    ccccccccccc
    .ccccccccc.
    .ccccccccc.
    ..ccccccc..
    ...ccccc...
    ...ccccc...
    ....ccc....
    .....c....."""


def folded_crepe(m):
    """Folded twice, so that four thin layers fan out a little."""
    for i, (x, yaw) in enumerate(((-0.25, 7), (0.2, -5), (0, 2))):
        with m.at(x, i * 0.45, 0.2, yaw=yaw):
            m.layer(WEDGE, {"c": "crepe"}, 0.45, cell=0.86)
    with m.at(0, 1.35, 0.2, yaw=2):
        for x, z, width, yaw in ((-3, -2.6, 0.9, 0), (-0.8, -3.5, 0.7, 0), (1.3, -2.6, 0.5, 0), (3.1, -2.1, 0.8, 0), (-1.9, -0.4, 0.7, 0), (0.1, -1.1, 0.5, 0), (1.7, 0.4, 0.8, 0), (-0.5, 1.9, 0.6, 0)):
            m.box("crepe_browned", width, 0.06, width * 0.75, x, 0, z, yaw=yaw)


@food("jehomestead", "crepe")
def crepe(m):
    with m.at(yaw=-14):
        folded_crepe(m)


def scoop(m, flavor):
    """A ball with the rough edge that the scoop leaves."""
    ice = f"{flavor}_ice_cream"
    for turn in range(0, 360, 45):
        with m.at(yaw=turn + 10):
            m.box(ice, 1.7, 1 + 0.25 * (turn // 45 % 2), 1.3, z=2.75)
    for size, height, y in ((5.9, 0.8, 0), (5.6, 2, 0.8), (5.1, 0.6, 2.8), (4.4, 0.5, 3.4), (3.5, 0.4, 3.9), (2.4, 0.25, 4.3)):
        disc(m, ice, size, height, y)
    bits = f"{flavor}_bits"
    for x, z, y in ((-0.5, 0.4, 4.55), (0.5, -0.5, 4.55), (-1.45, -0.5, 4.3), (1.45, 0.5, 4.3), (0.2, 1.9, 3.9)):
        m.box(bits, 0.5, 0.06, 0.5, x, y, z)
    for x, y in ((-0.9, 2.2), (0.9, 1.7), (-0.2, 1.1)):
        m.box(bits, 0.5, 0.5, 0.06, x, y, 2.8)
        m.box(bits, 0.06, 0.5, 0.5, 2.8, y, -x)
        m.box(bits, 0.06, 0.5, 0.5, -2.8, y, x)


def sauce(m):
    """Over a scoop, with a few drops that run down."""
    for size, height, y in ((4.7, 0.53, 3.45), (3.8, 0.42, 3.95), (2.7, 0.28, 4.37)):
        disc(m, "chocolate_sauce", size, height, y)
    for x, z, width, depth, length in ((-0.95, 2.5, 0.8, 0.8, 1.8), (0.7, 2.5, 0.9, 0.8, 1), (2.5, 0.8, 0.8, 0.9, 1.3), (-2.5, 0.9, 0.8, 0.8, 1),
                                       (-2.5, -0.7, 0.8, 0.8, 1.8), (0.3, -2.5, 0.9, 0.8, 1.4)):
        m.box("chocolate_sauce", width, length, depth, x, 3.7 - length, z)


def loaded_crepe(m, flavor):
    """A scoop under chocolate sauce on a crepe, with two Oreos leaning on it."""
    with m.at(yaw=-14):
        folded_crepe(m)
        # Back and forth across the lower half.
        m.layer("ccccccccc .......cc .ccccccc. .cc...... ..ccccc.. .....cc.. ...ccc...", {"c": "chocolate_sauce"}, 0.15, 1.35, z=2.3, cell=0.5)
        with m.at(-0.9, 1.35, -1.5, scale=0.84):
            scoop(m, flavor)
            sauce(m)
        for x, z, yaw, tilt in ((2.9, -2.2, 62, 66), (2.5, 0.5, 105, 58)):
            with m.at(x, 2.9, z, yaw=yaw, pitch=tilt), m.at(y=-0.8):
                sandwich_cookie(m, 3.2)


CONE_LENGTH = 7


def cone(m):
    """Four square pieces, with the tip at the bottom."""
    for i in range(4):
        m.box("waffle", 1.5 + i, CONE_LENGTH / 4, 1.5 + i, y=i * CONE_LENGTH / 4)


def lying(m, x=0, z=0, yaw=0):
    """On one of its sides, with its tip at this place and its wide end towards the player, or turned."""
    return m.at(x, 0.6, z, yaw=yaw, pitch=76)


@food("jehomestead", "waffle_cone")
def waffle_cone(m):
    with lying(m, -3, -2.9, 48):
        cone(m)
        m.box("waffle_inside", 3.5, 0.1, 3.5, y=CONE_LENGTH)
        m.layer("ccccc c...c c...c c...c ccccc", {"c": "waffle"}, 0.8, CONE_LENGTH, cell=0.9)


def ice_cream_cone(m, flavor):
    """The scoop has large, flat sides, like the cone."""
    ice, bits = f"{flavor}_ice_cream", f"{flavor}_bits"
    with lying(m, -5, 2.3, 112):
        cone(m)
        with m.at(y=CONE_LENGTH):
            for size, height, y in ((5.8, 1, -0.4), (5.2, 2.4, 0.6), (3.6, 0.9, 3)):
                m.box(ice, size, height, size * 0.6, y=y)
                m.box(ice, size * 0.6, height, size, y=y)
            for x, y in ((-0.9, 2.1), (0.1, 1.2), (1, 2.3)):
                for side in (-1, 1):
                    m.box(bits, 0.5, 0.5, 0.1, x * side, y, 2.6 * side)
                    m.box(bits, 0.1, 0.5, 0.5, 2.6 * side, y, -x * side)
            for x, z in ((-0.8, 0.4), (0.3, -0.9), (0.6, 0.7)):
                m.box(bits, 0.5, 0.1, 0.5, x, 3.85, z)


for flavor in ice_cream_art.FLAVORS:
    food("jehomestead", f"{flavor}_ice_cream")(functools.partial(scoop, flavor=flavor))
    food("jehomestead", f"loaded_{flavor}_crepe")(functools.partial(loaded_crepe, flavor=flavor))
    food("jehomestead", f"{flavor}_ice_cream_cone")(functools.partial(ice_cream_cone, flavor=flavor))


@food("jehomestead", "banana_split")
def banana_split(m):
    """Three scoops between the halves of a banana, whose ends go up."""
    with m.at(yaw=-12):
        for side in (-1, 1):
            for x, width, y, roll in ((0, 4.6, 0, 0), (-3.5, 3.1, 0.3, -12), (3.5, 3.1, 0.3, 12)):
                with m.at(x, y, side * (2.35 - abs(x) * 0.1), yaw=-side * x * 3, roll=roll):
                    m.box("banana", width, 1.3, 1.6, z=side * 0.15)
                    # The cut side, towards the ice cream and up.
                    m.box("banana_slice", width, 0.3, 1.4, y=1.3, z=side * 0.05)
            for end in (-1, 1):
                m.box("banana_tip", 0.7, 0.9, 0.9, end * 5.1, 0.85, side * 1.95, roll=end * 16)
        for x, flavor in ((-3.1, "sweet_berry"), (3.1, "chocolate"), (0, "vanilla")):
            with m.at(x, 0.1, 0, yaw=x * 20, scale=0.6 if x else 0.68):
                scoop(m, flavor)
                if not x:
                    sauce(m)
        for x in (-3.1, 3.1):
            with m.at(x, 2.85, 0, yaw=x * 7):
                m.layer("cc.. .cc. ..cc", {"c": "chocolate_sauce"}, 0.12, cell=0.5)
        one_cherry(m, 0, 3.1, 0)


@food("jehomestead", "brownie_sundae")
def brownie_sundae(m):
    brownie(m)
    with m.at(0.1, 2.6, 0.1, yaw=-8, scale=0.86):
        scoop(m, "vanilla")
        sauce(m)
        one_cherry(m, 0, 4.6, 0)


@food("jehomestead", "ice_cream_sandwich")
def ice_cream_sandwich(m):
    """Lies flat, with the chips of its cookies on top and around the edge."""
    with m.at(yaw=18):
        disc(m, "cookie", 7.4, 1.2)
        disc(m, "vanilla_ice_cream", 7, 2, 1.2)
        disc(m, "cookie", 7.4, 1.2, 3.2)
        for x, z, yaw in ((-1.6, -1.4, 10), (1.1, -2.2, 40), (0.3, 0.2, 20), (-2, 1.3, 60), (2.3, 0.6, 5), (0.9, 2.3, 30)):
            m.box("chocolate", 1, 0.15, 1, x, 4.4, z, yaw=yaw)
        for x, y in ((-1.3, 0.3), (0.8, 3.5)):
            m.box("chocolate", 0.9, 0.6, 0.1, x, y, 3.72)
            m.box("chocolate", 0.1, 0.6, 0.9, 3.72, y, -x)
        for x, y in ((-0.6, 1.7), (1.1, 2.3), (0.3, 1.4)):
            m.box("vanilla_bits", 0.5, 0.5, 0.06, x, y, 3.52)
            m.box("vanilla_bits", 0.06, 0.5, 0.5, 3.52, y, -x)


@food("jehomestead", "apple_pie_a_la_mode")
def apple_pie_a_la_mode(m):
    quarter(m, apple_pie)
    with m.at(0.2, 2.5, -0.9, yaw=12, scale=0.8):
        scoop(m, "vanilla")


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content, indent="\t") + "\n", newline="\n")


def make(food):
    """Writes one model. Returns its number of boxes and its problems."""
    name, number = food
    namespace, file_name, build, folder = FOODS[name][number]
    model = Model(CENTERS[folder])
    build(model)
    path = f"{folder}/{namespace}/{file_name}"
    built, texture = model.build(f"jehomestead:block/{path}")
    file = ASSETS / f"textures/block/{path}.png"
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_bytes(png(texture))
    write(ASSETS / f"models/block/{path}.json", built)
    write(ASSETS / f"items/{path}.json", {"model": {"type": "minecraft:model", "model": f"jehomestead:block/{path}"}})
    return len(built["elements"]), [f"{path}: {problem}" for problem in overlaps.find(built["elements"])]


def main(names):
    unknown = [name for name in names if name not in FOODS]
    if unknown:
        raise SystemExit(f"No such food: {', '.join(unknown)}")
    foods = [(name, number) for name in names or FOODS for number in range(len(FOODS[name]))]
    with multiprocessing.Pool(min(8, multiprocessing.cpu_count())) as pool:
        results = pool.map(make, foods, chunksize=1)
    problems = [problem for _, found in results for problem in found]
    print(*problems, sep="\n", end="\n" if problems else "")
    print(f"Wrote {len(results)} models of at most {max(boxes for boxes, _ in results)} boxes, with {len(problems)} flickering surfaces")


if __name__ == "__main__":
    main(sys.argv[1:])
