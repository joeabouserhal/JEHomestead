"""The windows' patterns, frames and palettes. Used by textures.py.

A pattern is a tile that goes on in the next block. The game itself makes a texture
for every glass and trim from it and the palettes: see atlases/blocks.json.

# +  lead, and lead that catches the light
a s  glass, and the short streaks on it
b c  thicker glass, for shading
g G R r Y  leaves and roses, always in the same colors
"""
import json

from furniture_art import dark, light, solid, sunken, table

KEYS = "#+asbcgGRrY"

PATTERNS = {
    "grid": """
+####+####+####+
#asaaaa##aaaaaa#
#saaaaa#+aaaaaa#
#aaaaaa+#aaaaaa#
#aaaaas##aaaaaa#
+aaaasa##aaaaaa+
#aaaaaa##aaaaaa#
###+####+####+##
##+####+####+###
#aaaaaa##aasaaa#
+aaaaaa##asaaaa+
#aaaaaa##aaaaaa#
#aaaaaa#+aaaaaa#
#aaaaaa+#aaaaas#
#aaaaaa##aaaaaa#
+####+####+####+
""",
    "lattice": """
+aaaaaa##aaaaaa+
b#aaaa#bb+aaaa+b
bb#aa#bbbb#aa+bb
bbb##bbbbbb#+bbb
bbb##bbbbbb+#bbb
bb#aa+bbbb+aa#bb
b#aaaa#bb+aaaa+b
#aaaaaa#+aaaaaa#
#aaaaaa+#aaaaaa#
b+aaaa+bb#aaaa#b
bb#aa+bbbb+aa#bb
bbb#+bbbbbb##bbb
bbb+#bbbbbb##bbb
bb+aa#bbbb#aa#bb
b+aaaa+bb#aaaa#b
+aaaaaa##aaaaaa+
""",
    "gothic": """
+aaaaaa##aaaaaa+
#aaaaaa##aaaaaa#
#aaaaaa#+aaaaaa#
#aaaasa+#aaaaaa#
#aaasaa##aaaaaa#
+aasaaa##aaaaaa+
#aaaaaa##aaaaaa#
#aaaaaa#+aaaaaa#
#aaaaaa+#aaaaaa#
#aaaaaa##aaaaaa#
+aaaaaa##aaaaaa+
#aaaaaa##aaaaaa#
#aaaaaa#+aaaaaa#
#aaaaaa+#aaaaaa#
#aaaaaa##aaaaaa#
+aaaaaa##aaaaaa+
""",
    "scalloped": """
cccaaab##baaaccc
cccaabb##bbaaccc
ccaaabb#+bbaaacc
aaaabb#+##bbaaaa
aaabbb+aa#bbbaaa
abbbb+aaaa+bbbba
bbb#+aaaaaa##bbb
###+aaaaaaaa#+##
#baaaccccccaaab#
#bbaaccccccaabb#
+bbaaaccccaaabb+
##bbaaaaaaaabb+#
a#bbbaaaaaabbb#a
aa+bbbbaabbbb#aa
aaa##bbbbbb+#aaa
aaaa#+####+#aaaa
""",
    "star": """
+#aaaaaaaaaaaa#+
#aaaaaa##aaaaaa#
aaaaaa#bb#aaaaaa
aaa####+####+aaa
aaa##bbbbbb+#aaa
aaa#bbbccbbb#aaa
aa##bbccccbb##aa
a#b+bccccccb#b#a
a#b#bccccccb+b#a
aa##bbccccbb##aa
aaa#bbbccbbb#aaa
aaa#+bbbbbb##aaa
aaa+####+####aaa
aaaaaa#bb#aaaaaa
#aaaaaa##aaaaaa#
+#aaaaaaaaaaaa#+
""",
    "rose": """
aaaaaa#gg#aaaaaa
aaaaaaa#g+aaaaaa
aaaa##a#g#aaaaaa
aaa#gG#+g#a#+aaa
aaa#gGG####Gg#aa
aaaa#GG#RR+Gg#aa
aaaaa##RRrr##aaa
aaaa#RR#RR#rr+aa
aaaa#Rr+YY#Rr#aa
aaaa#rr#YY#rr#aa
aaaaa+#RRrr##aaa
aaaaaa##rr##aaaa
aaaaaaa#+##aaaaa
aaaaaaaa#g#aaaaa
aaaaaaaa#g#aaaaa
aaaaaaa#gg+aaaaa
""",
    "gothic_top": """
+####+####+####+
####+####+####+#
###+####+####+##
##+####cc###+###
#+####cccc#+####
+##bb+#cc#+bb##+
##bbbb###+bbbb+#
##bbbb##+#bbbb##
#aaaaaa+#aaaaaa#
#aaaaaa##aaaaaa#
+aaaaaa##aaaaaa+
#aaaasa##aaaaaa#
#aaasaa#+aaaaaa#
#aasaaa+#aaaaaa#
#aaaaaa##aaaaaa#
+aaaaaa##aaaaaa+
""",
}

# The same colors as vanilla's stained glass, which has only three strengths: 102 for the pane, 155 for the streaks and 163 for the edge.
STAINED = {
    "white": (255, 255, 255), "light_gray": (153, 153, 153), "gray": (76, 76, 76), "black": (25, 25, 25),
    "brown": (102, 76, 51), "red": (153, 51, 51), "orange": (216, 127, 51), "yellow": (229, 229, 51),
    "lime": (127, 204, 25), "green": (102, 127, 51), "cyan": (76, 127, 153), "light_blue": (102, 153, 216),
    "blue": (51, 76, 178), "purple": (127, 63, 178), "magenta": (178, 76, 216), "pink": (242, 127, 165),
}
PANE, STREAK, EDGE = 102, 155, 163
# Vanilla's clear glass, but hardly visible where it isn't lit.
CLEAR = (208, 234, 233)

# The trims of Trim.java. Gold and copper have the colors of vanilla's blocks. The lead is a little darker than the frame.
LEAD = {"black": ((42, 42, 48, 255), (51, 51, 58, 255)), "white": ((218, 218, 214, 255), (229, 229, 225, 255)),
        "gold": ((220, 160, 40, 255), (249, 205, 55, 255)), "copper": ((167, 90, 64, 255), (200, 116, 86, 255)),
        "oxidized_copper": ((62, 129, 107, 255), (83, 167, 138, 255))}
ROSES = [(74, 143, 40, 255), (43, 112, 42, 255), (224, 64, 72, 255), (176, 34, 58, 255), (255, 213, 74, 255)]
# Lit edge, middle, shaded edge and grain.
FRAMES = {"black": ((56, 56, 64), (50, 50, 57), (45, 45, 51), (54, 54, 61)),
          "white": ((236, 236, 232), (229, 229, 225), (221, 221, 217), (234, 234, 230)),
          "gold": ((255, 236, 79), (245, 204, 39), (211, 150, 50), (254, 220, 66)),
          "copper": ((227, 130, 108), (194, 107, 76), (154, 80, 56), (210, 120, 90)),
          "oxidized_copper": ((110, 197, 159), (79, 171, 144), (57, 110, 89), (89, 178, 146))}


# The glass cutter: spruce wood in vanilla's colors, a pane that is being cut, and finished panes on the shelf.
WOOD = {"0": "#553a1f", "1": "#5a4424", "2": "#614b2e", "3": "#70522e", "4": "#7a5a34", "5": "#82613a", "6": "#886539", "x": "#2e2112", "X": "#3d2b17"}
PANES = {"g": "#a9cdd6", "G": "#c9e4ea", "k": "#88aeb9", "#": "#2a2a30", "+": "#33333a",
         "r": "#993333", "R": "#b84a4a", "b": "#334cb2", "B": "#5068cc", "y": "#d8c93a", "Y": "#eee27a", "l": "#6699d8", "L": "#8db6e6"}
CUTTER = {
    "glass_cutter_top": ("""
5456656666656654
5664554555455652
45xxxxxxxxxxxx41
56xgk#ggGg#kgg52
65xg#r#Gg#b#gg42
54x#rRr##bBb#g51
65x+rrr#+bbb+g42
56xk#r#gg#b#Gg52
46xgg#gGgg#Ggg41
65xg#y#gG#l#gk42
55x#yYy##lLl#k51
46x+yyy#+lll+g42
55xg#y#gg#l#gg52
65xgk+gggg+ggG41
5555455455545442
2212110211012110
""", WOOD | PANES),
    "glass_cutter_front": ("""
5555555555555555
5555555555555555
5555555555555555
5555555555555555
6656665666656665
5455554555545543
1021100120110010
45xxxxxxxxxxxx42
56xxxxxxxxxBbx51
55xRrxxxxxxBbx42
46xRrxxGgxxBbx42
55xRrxxGgxxBbx51
56xRrxxGgxxBbx42
45XXXXXXXXXXXX41
5455545554555442
1101201101120110
""", WOOD | PANES),
    "glass_cutter_side": ("""
5555555555555555
5555555555555555
5555555555555555
5555555555555555
6656665666656665
5455554555545543
1021100120110010
4533434334334342
5622322232223251
5510010100100142
4634334343343442
5522322322232251
5600100101001042
4533433434334341
5455545554555442
1101201101120110
""", WOOD),
    "glass_cutter_bottom": ("""
4343443434434343
4232232322322331
4322322232232231
0010010010010010
4434344343443443
3223223223222321
3232232232322231
0100100100100100
3443443434434434
2322322322322321
3223223223223221
0010010010010010
4343443443434434
2232232232232231
3223223223223221
0100100100100100
""", WOOD),
}


def glass(name):
    """The pane, streaks, thicker glass, and the thickest."""
    if name == "clear":
        return [(*CLEAR, 10), (*CLEAR, 130), (*CLEAR, 85), (*CLEAR, 50)]
    return [(*STAINED[name], alpha) for alpha in (PANE, STREAK, STREAK, EDGE)]


def key_color(key):
    """What stands for a character in the patterns and in the palettes' key."""
    shade = 20 + 20 * KEYS.index(key)
    return shade, shade, shade, 255


def frame(light, middle, dark, grain):
    """Runs along the frame without seams. Every side shows the part that is at the same place in the block."""
    rows = [[grain if (x * 5 + y * 3) % 11 == 0 else middle for x in range(16)] for y in range(16)]
    rows[0], rows[15] = [light] * 16, [dark] * 16
    return [[(*color, 255) for color in row] for row in rows]


def item_frame(light, _, dark, __):
    """Around the icon of a window, and around the picture in the cutter's menu."""
    edge = [(*light, 255)] + [(0, 0, 0, 0)] * 14 + [(*dark, 255)]
    return [[(*light, 255)] * 16] + [edge] * 14 + [[(*dark, 255)] * 16]


def textures():
    """All pictures, by their path in the folder of textures."""
    pictures = {f"window/{name}": [[key_color(key) for key in row] for row in pattern.split()] for name, pattern in PATTERNS.items()}
    pictures |= {f"block/window_frame_{trim}": frame(*colors) for trim, colors in FRAMES.items()}
    pictures |= {f"block/window_item_frame_{trim}": item_frame(*colors) for trim, colors in FRAMES.items()}
    pictures["palettes/window/key"] = [[key_color(key) for key in KEYS]]
    for name in ("clear", *STAINED):
        for trim, lead in LEAD.items():
            pictures[f"palettes/window/{name}_{trim}"] = [[*lead, *glass(name), *ROSES]]
    return pictures


def atlas(mod):
    """Tells the game to color all patterns with all palettes."""
    return json.dumps({"sources": [{
        "type": "minecraft:paletted_permutations",
        "textures": [f"{mod}:window/{name}" for name in PATTERNS],
        "palette_key": f"{mod}:window/key",
        "permutations": {f"{name}_{trim}": f"{mod}:window/{name}_{trim}" for name in ("clear", *STAINED) for trim in LEAD},
    }]}, indent=2) + "\n"


# The menu of the glass cutter, which GlassCutterMenu and GlassCutterScreen describe.
MENU_HEIGHT, MENU_GLASS, MENU_PICTURE, MENU_RESULT = 84, (20, 27), (128, 14, 32, 32), (136, 57)


def menu():
    """The cutter's table with a sheet of glass, the cutter itself, and a frame for the finished window."""
    c = table(MENU_HEIGHT)
    x, y = MENU_GLASS
    c.fill(x - 7, y - 7, x + 25, y + 25, dark(90))
    c.fill(x - 8, y - 8, x + 24, y + 24, solid("a9cdd6"))
    c.frame(x - 8, y - 8, x + 24, y + 24, solid("e4f2f5"), solid("7fa3ad"))
    for step in range(5):
        c.fill(x - 6 + step, y - 2 - step, x - 4 + step, y - 1 - step, solid("d6eef2"))
        c.fill(x + 17 + step, y + 21 - step, x + 19 + step, y + 22 - step, solid("d6eef2"))
    sunken(c, x, y, 16, 16, solid("8fb4be"), solid("6b8f99"), solid("d6eef2"))
    # The cutter: a brass head with a small wheel, and a wooden handle.
    for x0, y0, x1, y1, color in ((10, 66, 41, 71, dark(100)), (8, 64, 12, 69, solid("c4c4c4")), (8, 64, 11, 65, solid("ececec")), (12, 65, 18, 69, solid("d8a93a")),
                                  (12, 65, 18, 66, solid("f2d06b")), (18, 64, 39, 70, solid("a85f32")), (18, 64, 39, 65, solid("c97f4b")), (18, 69, 39, 70, solid("7d4322"))):
        c.fill(x0, y0, x1, y1, color)
    x, y, width, height = MENU_PICTURE
    c.fill(x - 2, y - 2, x + width + 3, y + height + 3, dark(110))
    c.fill(x - 3, y - 3, x + width + 3, y + height + 3, solid("c29d62"))
    c.frame(x - 3, y - 3, x + width + 3, y + height + 3, solid("d9b87c"), solid("7e6237"))
    sunken(c, x, y, width, height, solid("3d2b17"), solid("2e2112"), solid("67502c"))
    x, y = MENU_RESULT
    sunken(c, x - 4, y - 4, 24, 24, dark(110), dark(190), light(60))
    return c.pixels
