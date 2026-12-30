"""Draws every texture in the mod.

Each item sprite is a 16x16 PNG made from a grid of characters plus a palette. Edit a character, then run:

    python tools/textures.py

Style rules, taken from vanilla's food sprites: no partial transparency, few
colors, light from the top left, and an outline in a dark shade of the item's
own color that is heaviest at the bottom right.
"""
import pathlib
import random
import struct
import zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/jeconfections"

# --- Palettes. o/p = light/dark outline, l m s d = light to dark shading. ---

CRUST = {"o": "#654b17", "p": "#3f2e0e", "g": "#bc8927", "f": "#a27924", "e": "#8c661e"}
SOFT_CRUMB = {"w": "#e8cd8e", "x": "#d8b670"}
TOASTED_CRUMB = {"w": "#d09a45", "x": "#b57c2f"}

EGG = {"O": "#93865f", "P": "#665d45", "W": "#f7f1dc", "V": "#dfd3ae",
       "Y": "#ffd95e", "y": "#f4b52c", "z": "#d48a1e"}
BUTTER = {"o": "#94701f", "p": "#6a4e12", "l": "#fce891", "m": "#f3d25e", "s": "#dfb743", "d": "#c4972f"}
CHEESE = {"o": "#9c6c18", "p": "#6d460f", "l": "#ffdf78", "m": "#f8c647", "s": "#eaae30", "d": "#cf9124", "h": "#b8761b"}
RAW_POTATO = {"o": "#8d7738", "p": "#64531f", "l": "#f2e6ab", "m": "#dfcc83", "s": "#c5ad60", "d": "#a88f47"}
FRIED_POTATO = {"o": "#8f5f1b", "p": "#5e3a0e", "l": "#f3c763", "m": "#dca33c", "s": "#bd7f29", "d": "#99611d"}
JAM = {"R": "#d8473c", "r": "#b42f2b", "D": "#8a1d20", "H": "#f39a86"}
JAR = {"k": "#5b7480", "K": "#3f535e", "i": "#dcecf0"}

# --- Shared shapes ---

SLICE = """
................
...ooooooooo....
..oggggggggfo...
.oggwwwwwwwffp..
.ogwwwwwwxwwfp..
.ogwwxwwwwwwep..
..ogwwwwwwwfp...
..ogwwwwwxwfp...
..ogwxwwwwwfp...
..ogwwwwwwwep...
..ogwwwxwwwep...
..ogwwwwwwxep...
..offffffeeep...
...pppppppppp...
................
................
"""

FRIES = """
................
.....oo...oo....
..oo.olo.olmo...
.olmoolmoolmo...
.olmsolmsolmpoo.
..olmolmsolmolmp
..olmolmsolmolmp
..olmslmsolmlmp.
...olmlmsolmlmp.
...olmlmsolmlsp.
...olmlmsolmsp..
...osmlmsolmsp..
....osmssolssp..
....psmsdpssp...
.....ppppppp....
................
"""

HASH_BROWN = """
................
................
................
.......oooooo...
.....oolmllllo..
...oollllmllmmo.
..olmlllmllmlmp.
..ollllmllllmsp.
.ollmllllmlmmsp.
.olllmlmlllmsp..
.omlllllmlmsdp..
.osmmlmmlmsdp...
..pdssmmssdp....
...ppddddpp.....
.....pppp.......
................
"""


def rows(grid):
    lines = grid.strip("\n").split("\n")
    assert len(lines) == 16 and all(len(line) == 16 for line in lines), [(i, len(l)) for i, l in enumerate(lines) if len(l) != 16]
    return lines


def overlay(base, top):
    """Puts one grid on another; '.' in the top grid shows the base."""
    return "\n".join("".join(b if t == "." else t for b, t in zip(*pair)) for pair in zip(rows(base), rows(top)))


# --- Toppings for toast ---

EGG_TOPPING = """
................
................
................
....VWWWWV......
...VWWWWWWWV....
...WWWyyyWWW....
...WWyYyyyWW....
...WWyyyyzWWV...
...VWyyyyzWWV...
....WWzzzWWV....
....VWWWWWV.....
......VVV.......
................
................
................
................
"""

BUTTER_TOPPING = """
................
................
................
................
.....mm..m......
....mlllllm.....
....mllllllm....
...mmlllllsm....
....mlllllsm....
....mssssssm....
.....mmm.mm.....
.....m..........
................
................
................
................
"""

JAM_TOPPING = """
................
................
................
....rRRRRRr.....
...RHHRRRRRr....
...RHRRRRRrr....
...RRRRrRRRr....
...RRrRRRRRD....
....RRRRRrRD....
...rRRRRRRrD....
....rRrRRrD.....
.....DrrDD......
................
................
................
................
"""

# --- Sandwiches: a half cut corner to corner. 1 2 3 are the filling, light to dark. ---

SANDWICH = """
................
................
..........ooo...
........oogffo..
......oogwwwfo..
....oogwwwwwwfo.
..oogwwwxwwwwfo.
.ogwwwwwwwwxwwfp
.oxwwxwwwwwwwxep
.11112111112113p
.21222212222233p
.33x2333x33x333p
.owwwwwwxwwwwxep
.oxwxwwwwwwxxxep
..pppppppppppppp
................
"""


YOLK = """
................
................
................
................
................
................
................
................
................
.....YYyyy......
.....Yyyyyz.....
......zzzz......
................
................
................
................
"""

# Cheese running down over the lower slice.
MELTED_CHEESE = """
................
................
................
................
................
................
................
................
................
................
................
...3.......3....
..22......22....
..3........3....
................
................
"""


def sandwich(light, middle, dark, crumb=SOFT_CRUMB, crust=CRUST):
    return {**crust, **crumb, "1": light, "2": middle, "3": dark}


SPRITES = {
    "bread_slice": (SLICE, {**CRUST, **SOFT_CRUMB}),
    "toast": (SLICE, {**CRUST, **TOASTED_CRUMB}),
    "fried_egg": ("""
................
................
.....OOOOO......
...OOWWWWWOO....
..OWWWWWWWWWO...
..OWWWyyyWWWWO..
.OWWWyYYyyWWWP..
.OWWyYYyyyyWWVP.
.OWWyYyyyyzWWVP.
..OWyyyyyyzWVVP.
..OWWyyyyzWWVP..
...OWWzzzWWWVP..
...OVWWWWWVVP...
....PVVWWVPP....
.....PPPPP......
................
""", EGG),
    "butter": ("""
................
................
................
................
.......oooo.....
.....oolllloo...
...oolllllllloo.
..ollllllllllmsp
..ommllllllmmssp
..ossmmllmmssssp
..osssssmssssddp
..odssssdsssdpp.
...ppdssdsdpp...
.....ppddpp.....
.......pp.......
................
""", BUTTER),
    "cheese": ("""
................
................
............oo..
..........oollo.
........oolllmp.
......oollllmmp.
....oolllllmmsp.
..oolllllmmmssp.
..ommmmmmmssssp.
..osshhsssssssp.
..oshhdsssshhsp.
..osshsssssshsp.
..ossssshssssdp.
..odddddddddddp.
...pppppppppppp.
................
""", CHEESE),
    "sweet_berry_jam": ("""
................
.....oooooo.....
....oggggffo....
....ogfffeep....
.....pppppp.....
....kiRRRRrK....
...kiHRRRRrDK...
...kHHRRrRRrK...
...kHRRRRRRDK...
...kRRrRRRrDK...
...kRRRRRRRDK...
...kRRRRrRrDK...
...krRrRRrDDK...
....KDDDDDDK....
.....KKKKKK.....
................
""", {**CRUST, **JAM, **JAR}),
    "raw_fries": (FRIES, RAW_POTATO),
    "fries": (FRIES, FRIED_POTATO),
    "raw_hash_brown": (HASH_BROWN, RAW_POTATO),
    "hash_brown": (HASH_BROWN, FRIED_POTATO),
    "egg_on_toast": (overlay(SLICE, EGG_TOPPING), {**CRUST, **TOASTED_CRUMB, **EGG}),
    "buttered_toast": (overlay(SLICE, BUTTER_TOPPING), {**CRUST, **TOASTED_CRUMB, **{k: v for k, v in BUTTER.items() if k in "lms"}}),
    "jam_on_toast": (overlay(SLICE, JAM_TOPPING), {**CRUST, **TOASTED_CRUMB, **JAM}),
    "fried_egg_sandwich": (overlay(SANDWICH, YOLK), {**sandwich("#f7f1dc", "#efe6c8", "#cdbf96"), "Y": EGG["Y"], "y": EGG["y"], "z": EGG["z"]}),
    "chicken_sandwich": (SANDWICH, sandwich("#e6bea4", "#d28e62", "#ac5d31")),
    "steak_sandwich": (SANDWICH, sandwich("#985c43", "#673728", "#3f2116")),
    "pork_sandwich": (SANDWICH, sandwich("#cdae74", "#a88148", "#7a5626")),
    "cheese_sandwich": (SANDWICH, sandwich("#ffdf78", "#f8c647", "#cf9124")),
    "grilled_cheese": (overlay(SANDWICH, MELTED_CHEESE), sandwich("#ffdf78", "#f8c647", "#e0a02a", TOASTED_CRUMB,
                       {"o": "#573a10", "p": "#33230a", "g": "#a8701f", "f": "#875518", "e": "#6b4212"})),
}


# Blocks. The plate is seen from above; row 0 is the side of the rim and row 15
# the side of the foot, both used by the model in tools/plate.bbmodel.
BLOCKS = {
    "plate": ("""
.ssssssssssssss.
...hhhhhhhhhh...
..hwwwwwwwwwwm..
.hwsmmmmmmmmmwm.
.hwmmwwwwwwwwwm.
.hwmwwmmmmwwwwm.
.hwmwmwwwwhwwwm.
.hwmwmwwwwhwwwm.
.hwmwmwwwwhwwwm.
.hwmwmwwwwhwwwm.
.hwmwwhhhhwwwwm.
.hwmwwwwwwwwwwm.
.hwmwwwwwwwwwwm.
..mwwwwwwwwwwm..
...mmmmmmmmmm...
.dddddddddddddd.
""", {"h": "#f6f1e6", "w": "#e7e0d1", "m": "#d0c7b5", "s": "#b7ac98", "d": "#978c78"}),
}


# Surfaces of the foods modelled on plates: a pattern, then its colors with how
# much of the surface each covers. These are 32x32, so 1 model unit is 2 pixels.
# Patterns are (width, height) of the patches: long ones make grain or fibers.
SPECKLE, PATCHES, LARGE = (2, 2), (4, 4), (8, 8)
GRAIN, FIBER = (8, 2), (12, 3)

# How far the colors of a surface are from their average. Lower is smoother.
CONTRAST = 0.5

SURFACES = {
    # Bread and pastry
    "bread_crust": (PATCHES, "8c661e:3 a27924:5 bc8927:4"),
    "bread_crust_dark": (PATCHES, "654b17:3 7a5a1b:4 8c661e:3"),
    "bread_crumb": (SPECKLE, "dfc07c:2 ebd29a:7 f1dcab:3"),
    "toast_crumb": (SPECKLE, "c48a3a:2 d9a552:6 e6ba6e:3"),
    "grilled_crust": (PATCHES, "6b4212:2 875518:4 a8701f:4"),
    "grilled_crumb": (GRAIN, "8f5a1c:2 b57c2f:4 cc9440:5"),
    "pie_crust": (PATCHES, "c08a48:2 d59f4b:4 eab563:4"),
    "pie_filling": (PATCHES, "d88b50:2 ea9e60:5 f1b87b:2"),
    "pie_swirl": (SPECKLE, "a45413:2 b75c12:4 db7422:3"),
    "cookie": (PATCHES, "b97335:3 d9833e:5 e89850:5"),
    "chocolate": (SPECKLE, "452a13:4 572f1a:3"),
    "cake_sponge": (SPECKLE, "8d4324:2 a75320:4 b85d27:5"),
    "cake_icing": (PATCHES, "f5e6c6:2 fff8e2:4 fffdfe:5"),
    "cake_cherry": (SPECKLE, "b02132:2 d3212d:4 e83535:3"),
    # Eggs, dairy and spreads
    "egg_white": (PATCHES, "e6dcbd:2 f3ecd6:5 fbf7ea:5"),
    "egg_yolk": (PATCHES, "e59a20:2 f4b52c:6 ffc845:3"),
    "egg_yolk_shine": (PATCHES, "ffd95e:4 ffe78f:2"),
    "butter": (PATCHES, "ecca58:3 f6d968:6 fce891:3"),
    "butter_melted": (PATCHES, "e8b83c:4 f0c54c:4"),
    "cheese": (PATCHES, "f0b838:3 f8c647:6 ffd662:3"),
    "cheese_hole": (SPECKLE, "b8761b:3 cf9124:4"),
    "cheese_rind": (GRAIN, "cf9124:3 dfa02a:4"),
    "jam": (PATCHES, "a82a28:3 c43831:5 d8473c:4"),
    "jam_shine": (SPECKLE, "e8695c:4 f39a86:1"),
    "jar_glass": (GRAIN, "9fbcc8:3 b9d3dc:4 dcecf0:2"),
    "jar_lid": (SPECKLE, "8c661e:3 a27924:4 bc8927:2"),
    # Potatoes and roots
    "fries_raw": (GRAIN, "d3bd72:2 e6d58f:5 f2e6ab:4"),
    "fries": (GRAIN, "c8862c:2 dfa53c:5 f3c763:4"),
    "hash_brown_raw": (GRAIN, "b99f52:2 dfcc83:5 f2e6ab:4"),
    "hash_brown": (GRAIN, "99611d:2 c98932:5 e8b552:4"),
    "potato_skin": (PATCHES, "af8444:2 c8973a:5 d9aa51:6"),
    "potato_eye": (SPECKLE, "7e5a24:3 9d772e:3"),
    "baked_potato_skin": (PATCHES, "8a5714:3 9d772e:5 af8444:3"),
    "baked_potato_flesh": (SPECKLE, "e0be50:3 f0cd5a:5 f8e08a:3"),
    "poisonous_potato_skin": (PATCHES, "6b863e:4 af8444:3 c8973a:4 9ab03c:3"),
    "poisonous_potato_spot": (SPECKLE, "49673f:3 6b863e:3"),
    "carrot": (GRAIN, "d36a0d:3 f07f0a:6 ffa73f:3"),
    "golden_carrot": (GRAIN, "b27a18:2 dba213:4 eccb45:5 eaee57:2"),
    "golden_carrot_line": (GRAIN, "8a5c0c:3 b26411:3"),
    "beetroot": (PATCHES, "8f1c22:3 a4272c:6 b6484c:3"),
    "beetroot_stem": (GRAIN, "8f2d2f:3 c07279:4"),
    "leaf": (PATCHES, "1c7a1a:3 1f9a1c:5 33be30:3"),
    "leaf_dark": (PATCHES, "1d3822:3 295230:5 286240:3"),
    # Meat
    "beef": (PATCHES, "ad1d17:3 cc2f29:5 e03e35:5 e2625a:2"),
    "cooked_beef": (PATCHES, "522f1f:3 673728:5 7c4835:5"),
    "grill_mark": (GRAIN, "2a160d:4 3f2116:3"),
    "raw_fat": (PATCHES, "ea8873:2 f0b0a0:4 f6cbbe:4"),
    "cooked_fat": (PATCHES, "985c43:3 b57a58:4 c89470:2"),
    "bone": (GRAIN, "cfc6ad:2 e4ddc8:5 f4efe0:3"),
    "porkchop": (PATCHES, "ef7070:3 ff7f7f:5 ff9a9a:4"),
    "porkchop_fat": (PATCHES, "ffadad:3 ffc6c6:5 ffdada:2"),
    "cooked_porkchop": (PATCHES, "bca474:3 c9b37c:5 dacba4:3"),
    "cooked_porkchop_fat": (PATCHES, "8c6932:2 a88449:5 bca474:2"),
    "pork_slice": (GRAIN, "c67f68:3 d9987f:5 e8b5a0:3"),
    "mutton": (PATCHES, "ad332e:3 d12e26:5 dd3830:4 e2625a:2"),
    "cooked_mutton": (PATCHES, "6b3a2a:3 82483a:5 9d6147:4"),
    "rabbit": (PATCHES, "daa08c:3 efbcac:6 fee5d2:3"),
    "cooked_rabbit": (PATCHES, "a95f32:3 c47a48:4 d28e62:5 dba581:2"),
    "chicken": (PATCHES, "dfa996:3 efbcac:6 f7d5ca:4"),
    "cooked_chicken": (PATCHES, "ac5d31:3 c4713e:5 d28e62:4 de9d7b:2"),
    "cooked_chicken_meat": (FIBER, "d6a888:2 e6bea4:5 f0d3bf:3"),
    "rotten_flesh": (PATCHES, "8b3418:4 b44420:5 c56541:3"),
    "rotten_flesh_spot": (SPECKLE, "6f4d1b:3 6a5d18:3 7d7024:2"),
    # Fish
    "cod": (PATCHES, "986d4e:3 b18953:5 c6a271:4"),
    "cooked_cod": (PATCHES, "ae8b67:3 c6a271:4 d6c5ad:4"),
    "cod_belly": (GRAIN, "d6c5ad:4 e4d8c6:4"),
    "cod_fin": (GRAIN, "6b442b:3 83593a:3"),
    "salmon": (PATCHES, "902928:3 ab3533:5 be4644:4"),
    "cooked_salmon": (PATCHES, "9e441f:2 ba4f23:4 df7d53:4"),
    "salmon_belly": (GRAIN, "99736d:2 bd928b:5"),
    "cooked_salmon_belly": (GRAIN, "bc7d49:2 d39c74:5"),
    "salmon_fin": (GRAIN, "3e4e43:3 5d7764:4"),
    "tropical_fish": (PATCHES, "df590a:2 f46f20:6 f58a48:3"),
    "tropical_fish_stripe": (PATCHES, "efbda1:2 fbd8c2:5"),
    "tropical_fish_fin": (GRAIN, "a44222:3 bb502c:4"),
    "pufferfish": (PATCHES, "d8951a:3 fba70c:6 ffc908:3"),
    "pufferfish_belly": (PATCHES, "eecf9b:3 fce5bc:6"),
    "pufferfish_fin": (GRAIN, "358aa8:2 429bba:4"),
    "eye": (SPECKLE, "101014:5 1d2c26:1"),
    # Fruit and plants
    "apple": (PATCHES, "b4131e:3 dd1725:6 ff1c2b:4"),
    "golden_apple": (PATCHES, "dba213:3 eccb45:5 eaee57:4"),
    "shine": (SPECKLE, "ff969d:3 ff5e69:3"),
    "golden_shine": (SPECKLE, "feffe6:3 f6f892:3"),
    "stem": (GRAIN, "542409:3 752802:4"),
    "sweet_berry": (SPECKLE, "820b05:3 a50700:5 c21c1c:3"),
    "berry_shine": (SPECKLE, "df467e:4 f07aa4:1"),
    "glow_berry": (SPECKLE, "d57219:2 f19645:5 f4c05e:4"),
    "glow_berry_shine": (SPECKLE, "f7e26b:4 fff3a8:2"),
    "vine": (GRAIN, "387233:3 527b21:4 64922d:3"),
    "chorus": (PATCHES, "654864:3 785978:5 8e678d:4"),
    "chorus_light": (PATCHES, "ba9bba:4 e1d7e1:3"),
    "melon": (PATCHES, "af160b:2 bf3123:6 cf4636:3"),
    "melon_pale": (GRAIN, "c69278:2 d6b69b:4 dfd0a4:3"),
    "melon_rind": (GRAIN, "444f0e:3 59661a:4 848920:2"),
    "kelp": (FIBER, "26231e:3 3c3324:5 473f31:4 615c50:1"),
    # Bowls, bottles and the rest
    "bowl": (GRAIN, "45320d:2 533909:4 714f0f:5"),
    "mushroom_stew": (PATCHES, "be785e:4 cd8c6f:6 d9a088:2"),
    "suspicious_stew": (PATCHES, "986a56:3 b48664:5 c5a45e:3"),
    "rabbit_stew": (PATCHES, "984a2c:4 b86a40:5 d28155:3"),
    "beetroot_soup": (PATCHES, "84160d:4 9e2119:5 b82a30:3"),
    "red_mushroom": (SPECKLE, "a81c1c:3 c92a29:5"),
    "brown_mushroom": (SPECKLE, "8a6a50:3 a3805f:5"),
    "stew_herb": (SPECKLE, "5bf354:1 8fbf50:3 a8d475:3"),
    "stew_petal": (SPECKLE, "8e5fa5:4 a77bbd:3"),
    "honey": (PATCHES, "d76f18:2 ff9116:5 ffb01f:4 ffd32d:2"),
    "bottle_glass": (GRAIN, "8badd0:2 b3cfec:5 d4e5f7:4"),
    "cork": (SPECKLE, "a94725:3 ba5f1b:4"),
    "spider_eye": (PATCHES, "550222:3 7b0d27:5 9d1e2d:4"),
    "spider_eye_pupil": (SPECKLE, "1c0008:4 2a0010:3"),
    "white": (SPECKLE, "e0c9cc:2 f4eaea:4"),
}


def surface(name, size=32):
    """Paints soft random patches that wrap around, then sorts them into the colors."""
    (patch_width, patch_height), spec = SURFACES[name]
    colors = [part.split(":") for part in spec.split()]
    colors = [(bytes.fromhex(color), int(weight)) for color, weight in colors]
    total = sum(weight for _, weight in colors)
    average = [sum(color[n] * weight for color, weight in colors) / total for n in range(3)]
    colors = [(tuple(round(average[n] + (color[n] - average[n]) * CONTRAST) for n in range(3)), weight) for color, weight in colors]
    rng = random.Random(name)
    across, down = -(-size // patch_width), -(-size // patch_height)
    lattice = [[rng.random() for _ in range(across)] for _ in range(down)]

    def height(x, y):
        gx, gy = x / patch_width, y / patch_height
        x0, y0 = int(gx), int(gy)
        fx, fy = gx - x0, gy - y0
        corner = lambda i, j: lattice[(y0 + j) % down][(x0 + i) % across]
        top = corner(0, 0) * (1 - fx) + corner(1, 0) * fx
        bottom = corner(0, 1) * (1 - fx) + corner(1, 1) * fx
        return top * (1 - fy) + bottom * fy + rng.random() * 0.04

    ranked = sorted((height(x, y), x, y) for y in range(size) for x in range(size))
    pixels = [[None] * size for _ in range(size)]
    start = covered = 0
    for color, weight in colors:
        covered += weight
        end = len(ranked) * covered // total
        for _, x, y in ranked[start:end]:
            pixels[y][x] = (*color, 255)
        start = end
    return pixels


def png(pixels):
    height, width = len(pixels), len(pixels[0])
    raw = b"".join(b"\0" + b"".join(bytes(p) for p in row) for row in pixels)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))

    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def render(name):
    grid, palette = SPRITES.get(name) or BLOCKS[name]
    colors = {char: (*bytes.fromhex(value[1:]), 255) for char, value in palette.items()}
    colors["."] = (0, 0, 0, 0)
    return [[colors[char] for char in row] for row in rows(grid)]


def upscale(pixels, factor):
    return [[p for p in row for _ in range(factor)] for row in pixels for _ in range(factor)]


def main():
    for kind, sprites in (("item", SPRITES), ("block", BLOCKS)):
        folder = ASSETS / "textures" / kind
        folder.mkdir(parents=True, exist_ok=True)
        for name in sprites:
            (folder / f"{name}.png").write_bytes(png(render(name)))
    folder = ASSETS / "textures/block/plated"
    folder.mkdir(parents=True, exist_ok=True)
    for name in SURFACES:
        (folder / f"{name}.png").write_bytes(png(surface(name)))
    (ASSETS / "icon.png").write_bytes(png(upscale(render("fried_egg_sandwich"), 8)))
    print(f"Wrote {len(SPRITES) + len(BLOCKS) + len(SURFACES)} textures and the mod icon")


if __name__ == "__main__":
    main()
