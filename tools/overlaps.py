"""Finds surfaces of a model that lie in the same place and would flicker in the game, and lifts one off the other.

    python tools/overlaps.py                    checks all block models of the mod
    python tools/overlaps.py cake_stand         fixes these models in models/block

plated_foods.py does this for every model that it makes. wiki/viewer.js does the same for models from elsewhere.
"""
import json
import math
import pathlib
import sys

MODELS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/jehomestead/models/block"
SAME_PLACE = 0.005
LIFT = 0.02  # in 1/16 of a block: too little to see, and enough for the game from far away
SIDES = {"west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1), "north": (2, -1), "south": (2, 1)}


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def turned(element):
    """The directions of the element's own x, y and z. The game turns around x first, then y, then z."""
    turn = element.get("rotation", {})
    angles = [math.radians(turn.get(axis, turn.get("angle", 0) if turn.get("axis") == axis else 0)) for axis in "xyz"]
    (cx, cy, cz), (sx, sy, sz) = map(math.cos, angles), map(math.sin, angles)
    return [(cz * cy, sz * cy, -sy), (cz * sy * sx - sz * cx, sz * sy * sx + cz * cx, cy * sx),
            (cz * sy * cx + sz * sx, sz * sy * cx - cz * sx, cy * cx)]


class Face:
    def __init__(self, element, side):
        self.element, self.side = element, side
        self.axis, self.direction = SIDES[side]
        axes, low, high = turned(element), element["from"], element["to"]
        pivot = element.get("rotation", {}).get("origin", (0, 0, 0))
        self.normal = tuple(n * self.direction for n in axes[self.axis])
        middle = [(low[n] + high[n]) / 2 for n in range(3)]
        middle[self.axis] = (high if self.direction > 0 else low)[self.axis]
        self.middle = [pivot[i] + sum(axes[n][i] * (middle[n] - pivot[n]) for n in range(3)) for i in range(3)]
        self.edges = [(axes[n], (high[n] - low[n]) / 2) for n in range(3) if n != self.axis]
        self.area = self.edges[0][1] * self.edges[1][1]
        self.height = dot(self.normal, self.middle)

    def covers(self, other):
        away = [a - b for a, b in zip(self.middle, other.middle)]
        return all(abs(dot(axis, away)) + 0.03 < sum(half * abs(dot(axis, edge)) for edge, half in self.edges + other.edges)
                   for axis, _ in self.edges + other.edges)

    def lift(self, by):
        """Makes the box longer on this side."""
        end = self.element["to" if self.direction > 0 else "from"]
        end[self.axis] = round(end[self.axis] + by * self.direction, 4)
        self.height += by


def pairs(elements):
    """Faces that lie on each other, the lower one first. In the same place, small ones come on top, or else the later ones."""
    faces = [Face(element, side) for element in elements for side in element["faces"]]
    faces.sort(key=lambda face: (round(face.height / SAME_PLACE), -round(face.area, 1)))
    found = []
    for i, below in enumerate(faces):
        for above in faces[i + 1:]:
            # Two equal boxes are layers of one block, like those of vanilla's grass block. The game draws them in order.
            if (abs(above.height - below.height) < 0.1 and dot(below.normal, above.normal) > 0.9999 and below.covers(above)
                    and any(below.element.get(key) != above.element.get(key) for key in ("from", "to", "rotation"))):
                found.append((below, above))
    return found


def find(elements):
    return [f"{a.element.get('name')} and {b.element.get('name')} share their {a.side} and {b.side} side near {[round(n, 2) for n in a.middle]}"
            for a, b in pairs(elements) if abs(a.height - b.height) < SAME_PLACE]


def separate(elements):
    # A lifted face makes the sides of its box longer, and they can then lie on others.
    for _ in range(10):
        moved = False
        # From the lowest up, so each face is lifted before those above it are.
        for below, above in pairs(elements):
            missing = below.height + LIFT - above.height
            if missing > 0.0005:
                above.lift(missing)
                moved = True
        if not moved:
            return


def main(names):
    for name in names:
        path = MODELS / f"{name}.json"
        model = json.loads(path.read_text())
        separate(model["elements"])
        path.write_text(json.dumps(model, indent="\t") + "\n", newline="\n")
    problems = [f"{path.relative_to(MODELS).as_posix()}: {problem}" for path in sorted(MODELS.rglob("*.json"))
                for problem in find(json.loads(path.read_text()).get("elements", []))]
    print(*problems, sep="\n", end="\n" if problems else "")
    print(f"{len(problems)} flickering surfaces")


if __name__ == "__main__":
    main(sys.argv[1:])
