"""The textures and the model of picture frames. Wooden ones use vanilla's stripped logs. Run by tools/textures.py."""
import json

PAPER = ((232, 222, 200), (226, 215, 191), (219, 207, 182), (211, 198, 172))
# One in this many pixels of metal is a brush stroke, and each is this long.
STROKES, LENGTH = 5, 5
SIDES = ("north", "east", "south", "west", "up", "down")


def metal(edge, middle, shade, grain):
    """Brushed from top to bottom. The left edge is the outer edge of a frame."""
    rows = [[middle] * 16 for _ in range(16)]
    for x in range(16):
        for y in range(16):
            if (x * 7 + y // LENGTH * 11 + x * x) % STROKES == 0:
                rows[y][x] = grain
        # A little wear, so that it isn't all even.
        rows[(x * 5 + 3) % 16][x] = tuple((a + b) // 2 for a, b in zip(middle, shade))
    for y in range(16):
        rows[y][0] = edge
    return [[(*pixel, 255) for pixel in row] for row in rows]


def paper():
    """What an empty frame shows: old card with a few fibers."""
    rows = [[PAPER[1]] * 16 for _ in range(16)]
    for i in range(26):
        x, y = i * 7 % 16, i * 11 % 16
        rows[y][x] = PAPER[i % 3 * 2 if i % 3 < 2 else 3] if i % 4 else PAPER[0]
        rows[y][(x + 1) % 16] = PAPER[0] if i % 2 else PAPER[2]
    return [[(*pixel, 255) for pixel in row] for row in rows]


def textures(metals):
    return {f"block/picture_frame_{name}": metal(*colors) for name, colors in metals.items()} | {"block/picture_frame_paper": paper()}


def bar(name, start, end, sideways):
    """Its grain goes along it, and its outer edge is the left edge of the texture."""
    (x0, y0, z0), (x1, y1, z1) = start, end
    faces = {}
    for side in SIDES:
        if side in ("north", "south"):
            first, last = (y0, y1) if sideways else (x0, x1)
            across = (16 - last, 16 - first) if first >= 8 else (first, last)
            along = (x0, x1) if sideways else (y0, y1)
        else:
            across = (0, z1 - z0)
            along = (x0, x1) if sideways else (y0, y1)
            if (side in ("east", "west")) == sideways:
                along = (0, min(x1 - x0, y1 - y0))
        faces[side] = {"uv": [across[0], along[0], across[1], along[1]], "texture": "#frame"}
        if sideways and side != "east" and side != "west":
            faces[side]["rotation"] = 90
    return {"name": name, "from": list(start), "to": list(end), "faces": faces}


def model():
    """The smallest frame, for items. Larger ones are made in the same way by PictureFrameRenderer."""
    elements = []
    for name, near, far, front in (("rim", 0, 1, 14.5), ("lip", 1, 2, 15)):
        elements += [bar(f"top {name}", (near, 16 - far, front), (16 - near, 16 - near, 16), True),
                     bar(f"bottom {name}", (near, near, front), (16 - near, far, 16), True),
                     bar(f"left {name}", (near, far, front), (far, 16 - far, 16), False),
                     bar(f"right {name}", (16 - far, far, front), (16 - near, 16 - far, 16), False)]
    elements.append({"name": "paper", "from": [2, 2, 15.5], "to": [14, 14, 16], "faces": {
        "north": {"uv": [2, 2, 14, 14], "texture": "#paper"}, "south": {"uv": [2, 2, 14, 14], "texture": "#frame"}}})
    hand = {"rotation": [0, 180, 0], "translation": [0, 3, -5], "scale": [0.5, 0.5, 0.5]}
    return json.dumps({"parent": "block/block", "textures": {"particle": "#frame", "paper": "jehomestead:block/picture_frame_paper"}, "gui_light": "front", "display": {
        "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
        "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 180, 0]},
        "thirdperson_righthand": hand, "thirdperson_lefthand": hand,
        "firstperson_righthand": {"rotation": [0, 200, 0], "translation": [0, 2, -4], "scale": [0.6, 0.6, 0.6]},
        "firstperson_lefthand": {"rotation": [0, 160, 0], "translation": [0, 2, -4], "scale": [0.6, 0.6, 0.6]}},
        "elements": elements}, indent="\t") + "\n"
