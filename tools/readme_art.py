"""Draws the README's buttons and its rows of foods into docs/."""
from pathlib import Path

from textures import png, render, upscale
from wiki_art import DOWNLOAD, DOWNLOAD_COLORS, drawing, rgba

FOLDER = Path(__file__).resolve().parent.parent / 'docs'
LETTERS = {
    'D': ('####.', '#...#', '#...#', '#...#', '#...#', '#...#', '####.'),
    'W': ('#...#', '#...#', '#...#', '#.#.#', '#.#.#', '##.##', '#...#'),
    'a': ('.....', '.....', '.###.', '....#', '.####', '#...#', '.####'),
    'd': ('....#', '....#', '.####', '#...#', '#...#', '#...#', '.####'),
    'i': ('#', '.', '#', '#', '#', '#', '#'),
    'k': ('#...', '#...', '#..#', '#.#.', '##..', '#.#.', '#..#'),
    'l': ('#', '#', '#', '#', '#', '#', '#'),
    'n': ('.....', '.....', '####.', '#...#', '#...#', '#...#', '#...#'),
    'o': ('.....', '.....', '.###.', '#...#', '#...#', '#...#', '.###.'),
    'w': ('.....', '.....', '#...#', '#...#', '#.#.#', '#.#.#', '.#.#.'),
}
BOOK = ('.OOOO...OOOO.', 'OwwwwO.OwwwwO', 'OwsswwOwwsswO', 'OwwwwwOwwwwwO', 'OwsswwOwwsswO', 'OwwwwwOwwwwwO', 'OwsswwOwwsswO', 'OwwwwwOwwwwwO', 'OOOOOwOwOOOOO', '....OOOOO....')
GOLD = {'border': (29, 18, 10), 'face': (247, 195, 49), 'light': (255, 243, 160), 'dark': (184, 116, 15), 'text': (67, 33, 6)}
WOOD = {'border': (29, 18, 10), 'face': (122, 88, 54), 'light': (168, 126, 82), 'dark': (74, 50, 29), 'text': (255, 243, 216)}
FOODS = {
    'foods_1': ('hamburger', 'pizza', 'falafel_wrap', 'hummus', 'chicken_shawarma', 'salmon_nigiri', 'caesar_salad', 'fish_tacos', 'salmon_roll', 'fries', 'pancakes', 'fried_egg_sandwich'),
    'foods_2': ('croissant', 'doughnut', 'cherry_cupcake', 'chocolate_cake', 'berry_cheesecake', 'apple_pie', 'baklawa', 'knafeh', 'chocolate_bar', 'limonada', 'berry_smoothie', 'banana'),
}


def button(icon, text, colors, height=23):
    width = 7 + len(icon[0]) + 5 + sum(len(LETTERS[letter][0]) + 1 for letter in text) + 6
    face = {part: rgba(color) for part, color in colors.items()}
    picture = [[face['face']] * width for _ in range(height)]

    for y in range(height):
        for x in range(width):
            if x in (0, width - 1) or y in (0, height - 1):
                picture[y][x] = face['border']
            elif y >= height - 3 or x == width - 2:
                picture[y][x] = face['dark']
            elif y == 1 or x == 1:
                picture[y][x] = face['light']

    def put(pixels, left, top):
        for y, row in enumerate(pixels):
            for x, pixel in enumerate(row):
                if pixel[3]:
                    picture[top + y][left + x] = pixel

    put(icon, 7, (height - 1 - len(icon)) // 2)
    left = 7 + len(icon[0]) + 5

    for letter in text:
        put(drawing(LETTERS[letter], {'#': colors['text']}), left, 7)
        left += len(LETTERS[letter][0]) + 1

    for y in (0, height - 1):
        for x in (0, width - 1):
            picture[y][x] = (0, 0, 0, 0)

    return picture


def row(names, gap=4):
    """The foods' sprites next to each other, on a clear background."""
    lines = [[] for _ in range(16)]

    for i, name in enumerate(names):
        for y, line in enumerate(render(name)):
            lines[y] += ([(0, 0, 0, 0)] * gap if i else []) + list(line)

    return lines


if __name__ == '__main__':
    FOLDER.mkdir(exist_ok=True)

    for name, picture, size in (
        ('download', button(drawing(DOWNLOAD, DOWNLOAD_COLORS), 'Download', GOLD), 6),
        ('wiki', button(drawing(BOOK, DOWNLOAD_COLORS), 'Wiki', WOOD), 6),
        *((name, row(foods), 6) for name, foods in FOODS.items()),
    ):
        (FOLDER / f'{name}.png').write_bytes(png(upscale(picture, size)))
        print(name, len(picture[0]), 'x', len(picture))
