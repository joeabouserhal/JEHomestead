"""Draws the wood, the parchment and the small icons of the web wiki into wiki/img. Run: python tools/wiki_art.py"""
import random
from pathlib import Path

from textures import png

FOLDER = Path(__file__).parent.parent / 'wiki' / 'img'

SHANK = ('.OOOO....', 'OaaabO...', 'OaabbbO..', 'ObbbbbO..', 'ObbbbcO..', '.ObbccO..', '..OOOOwO.', '......Oww', '.......wO')
SHANK_COLORS = {'O': (43, 24, 12), 'a': (232, 168, 100), 'b': (196, 116, 58), 'c': (150, 78, 36), 'w': (240, 230, 212)}


DOWNLOAD = ('....OOOOO....', '....OwwsO....', '....OwwsO....', '....OwwsO....', '.OOOOwwsOOOO.', '.OwwwwwwwwsO.', '..OwwwwwwsO..', '...OwwwwsO...',
            'OOO.OwwsO.OOO', 'OwO..OsO..OsO', 'OwOOOOOOOOOsO', 'OwwwwwwwwwwsO', 'OOOOOOOOOOOOO')
DOWNLOAD_COLORS = {'O': (67, 33, 6), 'w': (255, 255, 255), 's': (214, 196, 160)}


def rgba(color, alpha=255):
    return (*color, alpha)


def shade(color, amount):
    return tuple(max(0, min(255, round(c * amount))) for c in color)


def planks(color, seed, size=32, height=8):
    """Four boards that end in different places. Repeats in both directions."""
    rng = random.Random(seed)
    picture = [[None] * size for _ in range(size)]

    for board in range(size // height):
        joint = (board * 13 + 5) % size
        tone = 1 + rng.uniform(-0.06, 0.06)

        for row in range(height):
            y = board * height + row
            grain = tone * (1 + rng.uniform(-0.05, 0.05))
            x = 0

            while x < size:
                length = rng.randint(3, 9)
                value = grain * (1 + rng.uniform(-0.05, 0.05))

                for i in range(x, min(size, x + length)):
                    picture[y][i] = rgba(shade(color, value))

                x += length

            if row == 0:
                picture[y] = [rgba(shade(p[:3], 1.1)) for p in picture[y]]
            elif row == height - 1:
                picture[y] = [rgba(shade(p[:3], 0.68)) for p in picture[y]]

            picture[y][joint] = rgba(shade(color, tone * 0.72))

    return picture


def parchment(color, seed, size=32):
    rng = random.Random(seed)
    picture = [[rgba(color)] * size for _ in range(size)]

    for _ in range(44):
        x, y, tone = rng.randrange(size), rng.randrange(size), rng.choice((0.965, 0.98, 1.02))

        for i in range(rng.randint(2, 5)):
            picture[y][(x + i) % size] = rgba(shade(color, tone))

    return picture


def drawing(rows, colors):
    return [[(0, 0, 0, 0) if pixel == '.' else rgba(colors[pixel]) for pixel in row] for row in rows]


def shank(half):
    picture = drawing(SHANK, SHANK_COLORS)

    if half:
        # The eaten half is only a shadow.
        for y, row in enumerate(SHANK):
            for x, pixel in enumerate(row):
                if pixel != '.' and x + y < 6:
                    picture[y][x] = rgba(SHANK_COLORS['O'], 70)

    return picture


if __name__ == '__main__':
    FOLDER.mkdir(parents=True, exist_ok=True)

    for name, picture in {
        'wall': planks((58, 39, 24), 3),
        'board': planks((122, 88, 54), 8),
        'parchment': parchment((233, 216, 176), 5),
        'hunger': shank(False),
        'hunger_half': shank(True),
        'download': drawing(DOWNLOAD, DOWNLOAD_COLORS),
    }.items():
        (FOLDER / f'{name}.png').write_bytes(png(picture))
