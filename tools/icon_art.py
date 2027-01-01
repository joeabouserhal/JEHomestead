"""Makes the textures and models of the icons of saints from photos. Needs ffmpeg, and only runs when a photo changes:

    python tools/icon_art.py <folder with a photo for each name below>

The pictures have eight pixels for each one of a block, so that faces can be recognized, and few colors, like pixel art.
Widths must match block/Icons.java.
"""
import json
import pathlib
import subprocess
import sys
from concurrent.futures import ProcessPoolExecutor

import icon_gold
from textures import png

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/jehomestead"
SCALE, HEIGHT, TEXTURE, FINE = 8, 15, 128, 4
WOOD = "minecraft:block/stripped_dark_oak_log"

# The width in the game, and how much of the photo's left, top, right and bottom is cut off.
ICONS = {
    "christ_of_sinai": (8, 0.02, 0.01, 0.02, 0.03),
    "mother_of_god": (9, 0, 0, 0.02, 0),
    "saint_paisios": (9, 0, 0.02, 0, 0.05),
    "archangel_michael": (11, 0, 0, 0, 0),
    "holy_face": (14, 0.03, 0.04, 0.03, 0.04),
    "christ_pantocrator": (10.5, 0.06, 0.05, 0.06, 0.05),
    "john_the_baptist": (12.5, 0.016, 0.014, 0.016, 0.014),
    "saint_spyridon": (10, 0.1, 0.065, 0.1, 0.085),
    "saint_barbara": (10, 0, 0, 0, 0.01),
    "saint_charbel": (11.5, 0.058, 0.044, 0.081, 0.066),
    "saint_george": (9.5, 0.042, 0.027, 0.042, 0.025),
    "patriarch_elias_hoayek": (11, 0.053, 0.037, 0.05, 0.045),
    "glykophilousa": (10, 0.068, 0.046, 0.069, 0.05),
    "christ_the_teacher": (10, 0.064, 0.04, 0.078, 0.045),
}


def ffmpeg(*arguments, data=None):
    return subprocess.run(["ffmpeg", "-v", "error", *arguments, "-f", "rawvideo", "-pix_fmt", "rgb24", "-"], input=data, check=True, stdout=subprocess.PIPE).stdout


def rows(data, width):
    pixels = [tuple(data[i:i + 3]) for i in range(0, len(data), 3)]
    return [pixels[i:i + width] for i in range(0, len(pixels), width)]


def texture(photo, width, left, top, right, bottom):
    size = subprocess.check_output(["ffprobe", "-v", "error", "-show_entries", "stream=width,height", "-of", "csv=p=0", photo], text=True)
    full_width, full_height = map(int, size.strip().split(",")[:2])
    x, y, w, h = full_width * left, full_height * top, full_width * (1 - left - right), full_height * (1 - top - bottom)
    # Cuts off a little more where the shape is not quite the same.
    if w / h > width / HEIGHT:
        x, w = x + (w - h * width / HEIGHT) / 2, h * width / HEIGHT
    else:
        h = w * HEIGHT / width
    wide, high = round(width * SCALE), HEIGHT * SCALE
    # Four times as large at first, so that the edge between the figure and the ground is clean.
    large = ffmpeg("-i", photo, "-vf", f"format=gbrp,crop={int(w)}:{int(h)}:{int(x)}:{int(y)},scale={wide * FINE}:{high * FINE}:flags=area,eq=contrast=1.08:saturation=1.15", "-frames:v", "1")
    amounts = None
    if photo.stem in icon_gold.GROUNDS:
        pixels, amounts = icon_gold.regild(photo.stem, [tuple(large[i:i + 3]) for i in range(0, len(large), 3)], wide * FINE, high * FINE, FINE)
        large = bytes(channel for pixel in pixels for channel in pixel)
    small = rows(ffmpeg("-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{wide * FINE}x{high * FINE}", "-i", "-", "-vf",
                        f"format=gbrp,scale={wide}:{high}:flags=area,unsharp=3:3:0.9:3:3:0,format=rgb24,split[a][b];"
                        f"[a]palettegen=max_colors={96 if photo.stem in icon_gold.SILVERED else 48}:reserve_transparent=0[p];[b][p]paletteuse=dither=none", data=large), wide)
    result = [[tuple(bytes.fromhex("4b3320"))] * TEXTURE for _ in range(TEXTURE)]
    for row in range(high):
        for column in range(wide):
            covered = amounts and sum(amounts[(row * FINE + dy) * wide * FINE + column * FINE + dx] for dy in range(FINE) for dx in range(FINE)) / FINE ** 2
            result[row + (TEXTURE - high) // 2][column + (TEXTURE - wide) // 2] = icon_gold.leaf(photo.stem, column, row) if covered and covered > 0.9 else small[row][column]
    (ASSETS / f"textures/block/icon_of_{photo.stem}.png").write_bytes(png([[(*pixel, 255) for pixel in row] for row in result]))


def box(name, start, end, sides="north east south west up down", texture="#wood", uv=None):
    """Takes as much of the texture as the side is large, like vanilla."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    sizes = {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0), "west": (z1 - z0, y1 - y0), "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}
    return {"name": name, "from": list(start), "to": list(end),
            "faces": {side: {"uv": uv or [0, 0, *sizes[side]], "texture": texture} for side in sides.split()}}


def panel(width, front):
    """The picture in a frame that stands out a little. North is the front."""
    left, right = 8 - width / 2, 8 + width / 2
    picture, back = front + 0.5, front + 1.5
    return [box("picture", (left, 0.5, picture), (right, 15.5, back), "north", "#picture", [left, 0.5, right, 15.5]),
            box("back", (left, 0.5, picture), (right, 15.5, back), "south"),
            box("top", (left - 0.5, 15.5, front), (right + 0.5, 16, back)),
            box("bottom", (left - 0.5, 0, front), (right + 0.5, 0.5, back)),
            box("left", (left - 0.5, 0.5, front), (left, 15.5, back), "north east south west"),
            box("right", (right, 0.5, front), (right + 0.5, 15.5, back), "north east south west")]


def model(name, elements, **more):
    textures = {"particle": "minecraft:block/dark_oak_planks", "wood": WOOD, "picture": f"jehomestead:block/icon_of_{name.split('/')[0]}"}
    write(name.replace("/", "_"), {"parent": "block/block", "textures": textures, **more, "elements": elements})


def write(name, model):
    (ASSETS / f"models/block/icon_of_{name}.json").write_text(json.dumps(model, indent="\t") + "\n", encoding="utf-8", newline="\n")


def hand(turn, x, y, z, size):
    return {"rotation": turn, "translation": [x, y, z], "scale": [size] * 3}


DISPLAY = {
    "gui": {"rotation": [0, 180, 0], "scale": [1, 1, 1]},
    "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0]},
    "thirdperson_righthand": hand([0, 0, 0], 0, 3, 1, 0.55),
    "thirdperson_lefthand": hand([0, 0, 0], 0, 3, 1, 0.55),
    "firstperson_righthand": hand([0, 170, 0], 0, 3, 0, 0.36),
    "firstperson_lefthand": hand([0, 190, 0], 0, 3, 0, 0.36),
}


SMALL_DISPLAY = {
    "gui": {"rotation": [0, 180, 0], "scale": [0.65] * 3},
    "ground": {"translation": [0, 2, 0], "scale": [0.25] * 3},
    "fixed": {"rotation": [0, 180, 0], "scale": [0.5] * 3},
    "thirdperson_righthand": hand([0, 0, 0], 0, 2, 1, 0.3),
    "thirdperson_lefthand": hand([0, 0, 0], 0, 2, 1, 0.3),
    "firstperson_righthand": hand([0, 170, 0], 0, 3, 0, 0.2),
    "firstperson_lefthand": hand([0, 190, 0], 0, 3, 0, 0.2),
}


def models(name, width):
    model(name, panel(width, 14.5))
    model(f"{name}/item", panel(width, 7.25), gui_light="front", display=DISPLAY)
    write(f"{name}_small", {"parent": f"jehomestead:block/icon_of_{name}_item", "display": SMALL_DISPLAY})
    # Leans back on a leg, around the lower edge of its back.
    standing = panel(width, 3.5)
    for element in standing:
        element["rotation"] = {"origin": [8, 0, 5], "axis": "x", "angle": 22.5}
    leg = box("leg", (7, 0, 12), (9, 10.5, 12.5), "north east south west down")
    leg["rotation"] = {"origin": [8, 0, 12.5], "axis": "x", "angle": -22.5}
    model(f"{name}/standing", [*standing, leg])


def make(name):
    width, *cut = ICONS[name]
    texture(next(pathlib.Path(sys.argv[1]).glob(f"{name}.*")), width, *cut)
    models(name, width)


if __name__ == "__main__":
    with ProcessPoolExecutor(6) as workers:
        list(workers.map(make, ICONS))
