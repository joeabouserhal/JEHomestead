"""Makes the data of the web wiki (wiki/data) from the running game.

Run it after changing items, recipes, models or textures: python tools/wiki.py
It starts the game for about half a minute, without touching any world. With --pack, it only repacks what the last run wrote.
A new version of the mod needs an entry in wiki/changelog.json.
The website itself is in wiki/, its texts are in tools/wiki_texts.py, and its wood and paper are drawn by tools/wiki_art.py.
"""
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import zlib
from collections import defaultdict
from pathlib import Path

from wiki_texts import ABOUT, HOW_TO

ROOT = Path(__file__).parent.parent
RAW = ROOT / 'build' / 'wiki'
OUT = ROOT / 'wiki' / 'data'
TESTS = ROOT / 'src' / 'gametest' / 'resources' / 'fabric.mod.json'


def export():
    """Runs WikiExport in place of the client tests."""
    before = TESTS.read_bytes()
    tests = json.loads(before)
    tests['entrypoints']['fabric-client-gametest'] = ['com.jehomestead.gametest.WikiExport']
    gradle = str(ROOT / ('gradlew.bat' if os.name == 'nt' else 'gradlew'))

    try:
        TESTS.write_text(json.dumps(tests, indent='\t'), encoding='utf-8')
        subprocess.run([gradle, 'runClientGameTest', '--console=plain', '-q'], cwd=ROOT, check=True)
    finally:
        TESTS.write_bytes(before)


def smaller(source, target):
    """Copies a PNG with its pixels compressed as well as possible."""
    data = source.read_bytes()
    place, pixels, head = 8, b'', b''

    while place < len(data):
        length, kind = struct.unpack('>I4s', data[place:place + 8])
        body = data[place + 8:place + 8 + length]

        if kind == b'IDAT':
            pixels += body
        elif kind == b'IHDR':
            head = body

        place += length + 12

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body))

    packed = zlib.compress(zlib.decompress(pixels), 9)
    target.write_bytes(data[:8] + chunk(b'IHDR', head) + chunk(b'IDAT', packed) + chunk(b'IEND', b''))


def models(raw):
    """Stores equal shapes once. Counters, for example, have the same shape in every wood."""
    names = {name: i for i, name in enumerate(raw['sprites'])}
    shapes, items = {}, {}

    for item, faces in raw['models'].items():
        skins, shape = [], []

        for name, color, glows, *corners in faces:
            skin = (names[name], color)

            if skin not in skins:
                skins.append(skin)

            shape += [skins.index(skin), glows]
            # Places in 1/100 pixels, and those on the texture in 1/1000 of it.
            shape += [round(value * (1600 if i % 5 < 3 else 1000)) for i, value in enumerate(corners)]

        items[item] = [shapes.setdefault(tuple(shape), len(shapes)), [part for skin in skins for part in skin]]

    return {
        'sprites': [[sprite[key] for key in ('x', 'y', 'width', 'height')] + [int(sprite['translucent'])] for sprite in raw['sprites'].values()],
        'shapes': list(shapes),
        'items': items,
    }


def entries(raw):
    """One entry for each food and each piece of furniture. Returns them with the recipes of the furniture."""
    names = {key: item['name'] for key, item in raw['items'].items()}
    found, recipes = {}, []

    for piece in raw['furniture']:
        makes, styles = piece['makes'], piece['styles']
        items = [make['item'] for make in makes]
        axes = []

        if piece['wooden']:
            woods = [names[item].replace(' ' + piece['title'], '').replace(' Plate', '') for item in items[::styles]]
            axes.append({'name': 'Wood', 'options': [[wood, next(k for k in names if names[k] == wood + ' Planks')] for wood in woods]})

        if styles > 1 and piece['wooden']:
            tops = [make['top'] for make in makes[:styles]]
            stones = ['minecraft:' + top for top in tops[1:]]
            axes.append({'name': 'Top', 'options': [['Wood', 'minecraft:stripped_oak_log']] + [[names[stone], stone] for stone in stones]})

            for make in makes:
                if '/' in make['item']:
                    names[make['item']] += f', {names["minecraft:" + make["top"]]} Top'
        elif piece['name'] == 'pendant_lamp':
            axes.append({'name': 'Trim', 'options': [[make['trim'].removesuffix(' Trim'), make['item']] for make in makes]})
            names |= {make['item']: f'{piece["title"]}, {make["trim"]}' for make in makes[1:]}
        elif piece['name'] == 'curtain':
            axes.append({'name': 'Color', 'options': [[names[item].removesuffix(' Curtain'), item] for item in items]})
        elif piece['name'] in ('icon', 'small_icon'):
            axes.append({'name': 'Icon', 'options': [[names[item].removeprefix('Small ').removeprefix('Icon of ').removeprefix('the '), item] for item in items]})
        elif styles > 1:
            axes.append({'name': 'Style', 'options': [[names[item], item] for item in items]})

        found[piece['name'] if axes else items[0]] = {'title': piece['title'], 'items': items, 'axes': axes}
        recipes += [{'type': 'furniture', 'in': make['costs'], 'out': make['item'], 'count': make['count']} for make in makes]

    for design in raw['windows']:
        windows = design['windows']
        items = [trim['item'] for window in windows for trim in window['trims']]
        glass = ['Clear' if window['glass'] == 'clear' else window['glass'].replace('_', ' ').title() for window in windows]
        found[items[0]] = {'title': names[items[0]], 'items': items, 'axes': [
            {'name': 'Glass', 'options': [[name, window['plain']] for name, window in zip(glass, windows)]},
            {'name': 'Trim', 'options': [[trim['title'].removesuffix(' Trim'), trim['item']] for trim in windows[0]['trims']]}]}

        for window in windows:
            for trim in window['trims']:
                if '/' in trim['item']:
                    names[trim['item']] += f', {trim["title"]}'

                costs = [window['plain'], *([trim['nugget']] if 'nugget' in trim else [])]
                recipes.append({'type': 'windows', 'in': [{'items': [cost], 'count': 1} for cost in costs], 'out': trim['item'], 'count': 1})

    return found, recipes, names


def same_by_fire(recipes):
    """Furnaces, smokers and campfires often cook the same things, so these share one recipe."""
    out, fires = [], {}

    for recipe in recipes:
        if recipe['type'] not in ('smelting', 'smoking', 'campfire_cooking'):
            out.append(recipe)
            continue

        key = (tuple(recipe['in'][0]['items']), recipe['out'])

        if key not in fires:
            fires[key] = {'type': 'fire', 'in': recipe['in'], 'out': recipe['out'], 'count': recipe['count'], 'times': {}}
            out.append(fires[key])

        fires[key]['times'][recipe['type']] = recipe['time']

    for recipe in fires.values():
        recipe['times'] = {kind: recipe['times'][kind] for kind in ('smelting', 'smoking', 'campfire_cooking') if kind in recipe['times']}

    return out


# The menus in the game don't tell sweet from savory. These are listed elsewhere in the wiki.
SAVORY_BAKES = ['pizza', 'manoushe_jebneh', 'lahm_bi_ajin', 'sambousek', 'rakakat', 'rabbit_pot_pie']
SWEETS = ['knafeh', 'knafeh_sandwich', 'baklawa', 'maamoul', 'awamat', 'rice_pudding', 'baked_pear', 'chocolate_bar', 'melon_popsicle']
SWEET_LOAVES = ['banana_bread']
SAVORY_SLICES = ['pizza_slice', 'rabbit_pot_pie_slice', 'cornbread_slice']


def tabs(raw, found):
    """What is listed where. Foods go where the oven or the cooking station lists them, except for the ones above."""
    batches = {kind: defaultdict(list) for kind in ('cooking', 'baking')}

    for recipe in raw['recipes']:
        if recipe['type'] in batches:
            batches[recipe['type']][recipe['tab'], recipe['tabTitle']].append(recipe['out'])

    foods, done = raw['foods'], set()

    def section(title, items):
        # Minecraft's own items only appear as ingredients.
        new = [item for item in dict.fromkeys(items) if item not in done and not item.startswith('minecraft:')]
        done.update(new)
        return {'title': title, 'entries': new}

    def ordered(items):
        return sorted(items, key=lambda item: foods.index(item) if item in foods else -1)

    def order(kind, *names):
        groups = {name: (title, items) for (name, title), items in batches[kind].items()}
        assert set(groups) == set(names), groups.keys()
        return [section(groups[name][0], ordered(groups[name][1])) for name in names]

    # These come first, so that the menus' groups only list what is left.
    savory, sweets = section('Pizza and Savory Bakes', SAVORY_BAKES), section('Sweets', SWEETS)
    batches['baking']['cakes', 'Cakes'] += SWEET_LOAVES
    savory_slices = section('Savory Slices', SAVORY_SLICES)
    cakes, bread, pastries, pies = order('baking', 'cakes', 'bread', 'pastries', 'pies')
    *meals, crepes, ice_cream = order('cooking', 'breakfast', 'sandwiches', 'bowls', 'mains', 'rice', 'sides', 'meats', 'crepes', 'ice_cream')
    plants = raw['plants']
    drinks = [recipe['out'] for recipe in raw['recipes'] if recipe['type'] == 'blending']
    groups = {piece['group']: piece['groupTitle'] for piece in raw['furniture']}
    of_group = {group: [id for id, entry in found.items() if entry['items'][0] in {p['makes'][0]['item'] for p in raw['furniture'] if p['group'] == group}] for group in groups}
    # Made with the furniture, but people look for them next to the chests.
    cupboards = ['fridge', 'chest_freezer', 'pantry']
    out = [
        {'id': 'plants', 'title': 'Plants', 'sections': [
            section('Vegetables', [plant['food'] for plant in plants if 'leaves' not in plant and plant['food'] != plant['from']]),
            section('Fruit', [plant['food'] for plant in plants if 'leaves' in plant]),
            section('Seeds and Beans', [plant['from'] for plant in plants if 'leaves' not in plant]),
            section('Saplings and Leaves', [item for plant in plants if 'leaves' in plant for item in (plant['from'], plant['leaves'])])]},
        {'id': 'meals', 'title': 'Meals', 'sections': meals},
        {'id': 'baking', 'title': 'Baking and Sweets', 'sections': [
            bread, savory, savory_slices, pastries, cakes, pies, section('Pastry Slices', [good['slice'] for good in raw['slices']]), sweets, crepes, ice_cream]},
        {'id': 'drinks', 'title': 'Drinks', 'sections': [section('From the Blender', ordered(drinks))]},
        {'id': 'ingredients', 'title': 'Ingredients', 'sections': [
            section('Cut on the Cutting Board', ordered(r['out'] for r in raw['recipes'] if r['type'] == 'cutting')),
            section('Basics', foods)]},
        {'id': 'furniture', 'title': 'Furniture', 'sections': [
            section('Tools and Workstations', raw['tools']), *(section(title, [id for id in of_group[group] if id not in cupboards]) for group, title in groups.items())]},
        {'id': 'storage', 'title': 'Storage', 'sections': [
            section('Chests', [chest['chest'] for chest in raw['chests']]), section('Fridges, Freezers and Pantries', cupboards),
            section('Upgrades', [chest['upgrade'] for chest in raw['chests']])]},
        {'id': 'windows', 'title': 'Windows', 'sections': [
            section(title, [design['windows'][0]['trims'][0]['item'] for design in raw['windows'] if design['shape'] == shape])
            for shape, title in (('pane', 'Windows'), ('block', 'Glass Blocks'))]},
    ]
    out.sort(key=lambda tab: ('meals', 'baking', 'drinks', 'ingredients', 'plants', 'furniture', 'storage', 'windows').index(tab['id']))
    next(tab for tab in out if tab['id'] == 'ingredients')['sections'].reverse()
    return [{**tab, 'sections': [part for part in tab['sections'] if part['entries']]} for tab in out]


def pack():
    raw = json.loads((RAW / 'raw.json').read_text(encoding='utf-8'))
    found, recipes, names = entries(raw)
    recipes = same_by_fire(raw['recipes']) + recipes
    listed = tabs(raw, found)
    slices = {good['whole']: good for good in raw['slices']}
    parts = {good['slice']: good['whole'] for good in raw['slices']}
    items = {}

    for key, item in raw['items'].items():
        fact = {'name': names[key]}
        fact |= {kind: item[kind] for kind in ('hunger', 'remainder') if item.get(kind)}

        if item.get('effects'):
            fact['effects'] = item['effects']

        if key in slices:
            fact['slices'] = slices[key]['slices']

        if key in parts:
            fact['whole'] = parts[key]

        items[key] = fact

    for chest in raw['chests']:
        items[chest['chest']]['slots'] = chest['slots']

    for recipe in recipes:
        for unused in ('id', 'tabTitle'):
            recipe.pop(unused, None)

    data = {'items': items, 'icons': raw['icons'], 'entries': found, 'tabs': listed, 'recipes': recipes, 'plants': raw['plants'],
            'about': ABOUT, 'howTo': HOW_TO}
    shapes = models(raw)
    check(raw, data, shapes)
    OUT.mkdir(parents=True, exist_ok=True)

    for name, content in {'items.json': data, 'models.json': shapes}.items():
        (OUT / name).write_text(json.dumps(content, ensure_ascii=False, separators=(',', ':')) + '\n', encoding='utf-8', newline='\n')

    for name in ('icons.png', 'variants.png', 'windows.png', 'models.png'):
        smaller(RAW / name, OUT / name)

    print(f'{len(raw["recipes"])} recipes of the game, {len(recipes)} with furniture and windows, {len(items)} items, '
          f'{sum(len(part["entries"]) for tab in listed for part in tab["sections"])} entries')
    print(', '.join(f'{file.name} {file.stat().st_size // 1024} KB' for file in sorted(OUT.iterdir())))


def check(raw, data, shapes):
    """Stops before anything is written if a link, a picture or a model would be missing."""
    problems = []
    items, found = data['items'], data['entries']
    pictures = {item for sheet in data['icons'].values() for item in sheet}
    listed = [entry for tab in data['tabs'] for part in tab['sections'] for entry in part['entries']]
    shown = {item for entry in listed for item in (found[entry]['items'] if entry in found else [entry])}

    def needs(item, why):
        if item not in items or item not in pictures or not shapes['items'].get(item):
            problems.append(f'{item}: no item, picture or model ({why})')

    for item in items:
        needs(item, 'item')

    for recipe in data['recipes']:
        needs(recipe['out'], 'result')

        if recipe['out'] not in shown and not recipe['out'].startswith('minecraft:'):
            problems.append(f'{recipe["out"]} has a recipe, but is not listed')

        for slot in recipe['in']:
            for item in [item for part in [slot, *slot.get('or', [])] for item in part['items']]:
                needs(item, recipe['out'])

    made = {recipe['out'] for recipe in data['recipes']} | {plant[key] for plant in data['plants'] for key in ('food', 'from', 'leaves') if key in plant}
    problems += [f'{item}: nothing says how to get it' for item in shown if item not in made]
    problems += [f'{item} is not listed' for item in items if ':' not in item and item not in shown]
    problems += [f'{entry} is listed twice' for entry in set(listed) if listed.count(entry) > 1]
    problems += [f'The text about {entry} belongs to nothing' for entry in data['about'] if entry not in listed and entry not in ('install', 'buffs', 'photos_on_servers')]
    fires = sum(len(recipe['times']) for recipe in data['recipes'] if recipe['type'] == 'fire')
    others = sum(recipe['type'] not in ('fire', 'furniture', 'windows') for recipe in data['recipes'])

    if fires + others != len(raw['recipes']):
        problems.append(f'{fires + others} of {len(raw["recipes"])} recipes')

    # The changelog is written by hand.
    changelog = json.loads((ROOT / 'wiki' / 'changelog.json').read_text(encoding='utf-8'))
    version = re.search(r'^version=(.+)$', (ROOT / 'gradle.properties').read_text(encoding='utf-8'), re.M)[1].strip()

    if changelog[0]['version'] != version:
        problems.append(f'wiki/changelog.json says nothing about version {version}')

    for item in [item for release in changelog for item in release.get('items', [])]:
        needs(item, 'changelog')

    if problems:
        sys.exit('\n'.join(problems))


if __name__ == '__main__':
    if '--pack' not in sys.argv:
        shutil.rmtree(RAW, ignore_errors=True)
        export()

    pack()
