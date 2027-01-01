"""The pictures of the vegetables, fruits, seeds, crops and fruit leaves, used by textures.py.

Crops follow vanilla's: a few clumps of thin leaves rising from the bottom edge,
drawn in the same four greens as carrots, potatoes and beetroots. Fruit leaves and
fruit saplings are vanilla's own textures, so only what goes on top is drawn here.
"""


def low(grid):
    """Fills up a grid of short rows from the bottom, for plants that do not reach the top."""
    lines = grid.strip("\n").split("\n")
    return "\n".join(["." * 16] * (16 - len(lines)) + lines)


def mirror(grid):
    return "\n".join(line[::-1] for line in grid.strip("\n").split("\n"))


def dense(grid):
    """Fills the gaps deep inside a plant with the darkest green, the way vanilla's thicker crops look."""
    lines = low(grid).split("\n")
    green = lambda x, y: 0 <= x < 16 and y < 16 and lines[y][x] != "."
    return "\n".join("".join(
        "d" if char == "." and y > 4 and sum((green(x - 1, y), green(x + 1, y), green(x, y - 1), green(x, y + 1))) > 3 else char
        for x, char in enumerate(line)) for y, line in enumerate(lines))


def scatter(stamp, places):
    """Puts a small picture at every (x, y) of an otherwise empty texture."""
    lines = [["."] * 16 for _ in range(16)]
    for left, top in places:
        for y, row in enumerate(stamp.split()):
            for x, char in enumerate(row):
                if char != ".":
                    lines[top + y][left + x] = char
    return "\n".join("".join(line) for line in lines)


# The greens of vanilla's crops, light to dark.
LEAF = {"a": "#55ab2d", "b": "#4a8f28", "c": "#2b702a", "d": "#266325"}

TOMATO = {"o": "#7a1410", "p": "#520b0b", "l": "#ff8a6a", "m": "#e8352a", "s": "#c9241f", "d": "#a3191a", "g": "#55ab2d", "G": "#2b702a"}
LETTUCE = {"o": "#2f5a1c", "l": "#b5dc6a", "m": "#8cc04a", "s": "#6ba536", "d": "#4a8128", "w": "#dcedb4"}
ONION = {"o": "#7d4a12", "p": "#552f08", "l": "#f6cf86", "m": "#dc9a3e", "s": "#c07c28", "d": "#9c5f1b", "t": "#c9b27a", "T": "#8f7a45"}
CORN = {"o": "#9a6a14", "l": "#ffe978", "m": "#f7c93a", "s": "#dda024", "g": "#7cc24a", "b": "#55a02d", "c": "#2b702a", "d": "#1f5220"}
BELL_PEPPER = {"o": "#a8640f", "p": "#6f3d08", "l": "#fff0a0", "m": "#ffd23c", "s": "#f3ac22", "d": "#d4861a", "g": "#55ab2d", "c": "#2b702a", "b": "#4a8f28"}
CUCUMBER = {"o": "#1f4a1c", "p": "#153413", "l": "#86c05a", "m": "#4f9138", "s": "#3d7a2e", "d": "#2d6124", "w": "#a9d27c"}
CHICKPEAS = {"o": "#9c7a3c", "p": "#6e5222", "l": "#fbeabb", "m": "#ecd093", "s": "#d2ae6a"}
PARSLEY = {"o": "#2b702a", "p": "#1f5220", "l": "#8fd04e", "m": "#62b234", "s": "#4a8f28", "t": "#a5cf6a", "T": "#6f9c3e"}
EGGPLANT = {"o": "#341643", "p": "#200b2c", "l": "#a673bf", "m": "#6a3a84", "s": "#55296d", "d": "#421c57", "g": "#6fb53a", "b": "#4a8f28", "c": "#2b702a"}
RICE = {"o": "#a08a56", "p": "#756338", "w": "#fffdf0", "l": "#f8efd2", "m": "#e8d9ac", "s": "#c9b57e"}
PEAR = {"o": "#6c7d1c", "p": "#47540f", "l": "#eef59a", "m": "#c5d646", "s": "#a5ba34", "d": "#839726", "t": "#752802", "g": "#55ab2d", "b": "#4a8f28", "c": "#2b702a"}
CHERRIES = {"o": "#7d0f20", "p": "#45060f", "l": "#ff8790", "m": "#d11f33", "s": "#a91328", "t": "#4a8f28", "T": "#2b702a", "g": "#55ab2d", "b": "#4a8f28", "c": "#2b702a"}
PLUM = {"o": "#3c1746", "p": "#270c30", "l": "#b57bc9", "m": "#7d3b94", "s": "#662c7c", "d": "#4f2063", "x": "#4f2063", "t": "#542409", "g": "#55ab2d", "b": "#4a8f28", "c": "#2b702a"}
ORANGE = {"o": "#a8520a", "p": "#713404", "l": "#ffcb7a", "m": "#ff9b1f", "s": "#ef7f12", "d": "#cf640b", "t": "#542409", "g": "#55ab2d", "b": "#4a8f28", "c": "#2b702a"}
LEMON = {"o": "#a8860f", "p": "#735a08", "l": "#fff7a0", "m": "#ffe83c", "s": "#f0cc22", "d": "#d2a916", "t": "#542409", "g": "#55ab2d", "b": "#4a8f28", "c": "#2b702a"}
BANANA = {"o": "#8a6410", "p": "#5c3f08", "l": "#fff19a", "m": "#ffdb3d", "s": "#eebb27", "t": "#4a3010"}

PEAR_SHAPE = """
................
.........tt.....
........tgg.....
.......t.gbc....
......oooo......
.....olmmso.....
.....olmmso.....
....olmmmsso....
...olmmmmssdo...
..ollmmmmmssdp..
..olmmmmmmssdp..
..olmmmmmmssdp..
..osmmmmmsssdp..
...osmmsssddp...
....ppsddddp....
......pppp......
"""

CORN_SHAPE = """
................
...........ooo..
..........olmlo.
.........olmsmo.
........olmlmso.
.......olmsmsso.
..gg..olmlmsmo..
..gbgolmsmssoc..
..cbbomlmsmobc..
...cbbmsmsobbd..
...dbgbmsobbcd..
....cbgbbbgcd...
...dcbbgbbcd....
..dccdcbbcd.....
..dd..dddd......
................
"""

SMALL_SEEDS = """
................
................
.....ab.........
.....bc...ab....
..........bc....
...ab...........
...bc..ab...ab..
.......bc...bc..
.ab.............
.bc..ab...ab....
.....bc...bc....
..ab............
..bc...ab..ab...
.......bc..bc...
................
................
"""

LONG_SEEDS = """
................
................
....a.....ab....
...ab....ab.....
...b.....b......
..........a..a..
.....a....ab.ab.
....ab.....b..b.
.a..b...a.......
.ab....ab...a...
..b....b...ab...
....a......b....
....ab..a.......
.....b.ab.......
.......b........
................
"""

BIG_SEEDS = """
................
..........oo....
....oo...olmo...
...olmo..omsp...
...olmp...pp....
...omsp.........
....pp....oo....
.........olmo...
..oo.....olmp...
.olmo....omsp...
.omsp.....pp....
..pp..oo........
.....olmo..oo...
.....omsp.olmo..
......pp..omsp..
...........pp...
"""

EGGPLANT_SHAPE = """
................
............cc..
...........cgc..
.........ccgbc..
........cgggbb..
.......ocbgcbc..
......olmmbmsc..
.....olmmmmmsp..
....ollmmmmmsp..
...ollmmmmmssp..
..ollmmmmmssdp..
..olmmmmmmsdp...
..ommmmmmssdp...
..osmmmsssdp....
...opsssddp.....
....ppppp.......
"""

# --- Items: vegetables, fruits and seeds ---

PRODUCE = {
    "tomato": ("""
................
................
.......G........
....G.gG.GG.....
...oGGgggGGo....
..ommGgGGgmmo...
..ollmmGmmmsso..
.omllmmmmmmssso.
.omlmmmmmmmssdp.
.ommmmmmmmsssdp.
.ommmmmmmmsssdp.
.osmmmmmmsssddp.
..osmmmsssssdp..
..posssssdddpp..
...ppddddddpp...
.....pppppp.....
""", TOMATO),
    "lettuce": ("""
................
................
.....ooo.ooo....
...oollloollo...
..ollmmlommmlo..
..olmsmwmsmmso..
.olmmsmwmmsmmso.
.olmsmmwwmmsmso.
.osmsmmwlmmsmdo.
.olmmsmwlmsmmdo.
.osmmsmwmmsmsdo.
..osmmswsmmsdo..
..odsmmwmmssdo..
...oddsssdddo...
....oooooooo....
................
""", LETTUCE),
    "onion": ("""
................
.......t........
......tt.t......
......tTt.......
.......ot.......
......ommo......
.....olmmso.....
...oolmlmssoo...
..ollmmlmmssdo..
..olmmlmmmsssp..
.ollmmlmmmsssdp.
.olmmmlmmmsssdp.
..omsmmsmssddp..
..posmmsmsddpp..
....ppsssddp....
......tttt......
""", ONION),
    "corn": (CORN_SHAPE, CORN),
    "bell_pepper": ("""
................
.........cc.....
........gc......
........gc......
...ooo.cggc.oo..
..ollmobbgboomo.
.ollmmmmobommsso
.olmmmmsommmsssp
.olmmmmsommmssdp
.olmmmmsommmssdp
..ommmmsommssdp.
..osmmmsommssdp.
..osmmssomssdp..
...osmssomsddp..
...opsspsssdp...
....pp..pppp....
""", BELL_PEPPER),
    "cucumber": ("""
................
............oo..
..........oomlo.
.........olmwmo.
........olwmmso.
.......olmmwmsp.
......olwmmmsp..
.....olmmwmsp...
....olwmmmsdp...
...olmmwmmsp....
..olwmmmwsdp....
..olmmwmsdp.....
..omwmmsdp......
..osmmsdp.......
...ppppp........
................
""", CUCUMBER),
    "chickpeas": (scatter("""
..oo..
.olmo.
olmmso
ommssp
.ossp.
..pp..
""", ((5, 1), (1, 5), (8, 4), (5, 6), (0, 9), (10, 9), (5, 10))), CHICKPEAS),
    "parsley": ("""
.....oo..oo.....
...oolmoolmoo...
..olmsllmslmso..
.olmslmsmlmslmo.
.omslmslmmslmso.
olmsmlmsmlmsmmso
omslmmslmslmsmsp
.osmsslmsmslssp.
..ppsmspsmspsp..
....pptsptspp...
......otTto.....
......oTtTp.....
.......tTt......
......tT.tT.....
.....tT..t.T....
.....T...T......
""", PARSLEY),
    "eggplant": (EGGPLANT_SHAPE, EGGPLANT),
    "pear": (PEAR_SHAPE, PEAR),
    "cherries": ("""
................
.........TTcc...
........TtTgbc..
.......Tt.T.bc..
......Tt..T.....
.....Tt...Tt....
.....T.....T....
...ooTo....To...
..olmTmo..oTooo.
.ollmmmso.olTmso
.olmmmmspollmmsp
.ommmmsspommmmsp
.osmmsssposmmssp
..psssspp.psssp.
...pppp....ppp..
................
""", CHERRIES),
    "plum": ("""
................
........t.......
........tgg.....
.......t.gbc....
.....ooopoo.....
...oolmmmxmso...
..ollmmmmxmsso..
..ollmmmmxmssp..
.olmmmmmxmmssdp.
.olmmmmmxmmssdp.
.ommmmmmxmsssdp.
.osmmmmmxmsssdp.
..osmmmxmsssdp..
...osmmxssddp...
....ppssdddp....
......ppppp.....
""", PLUM),
    "orange": ("""
................
.........gb.....
.......tgbbc....
.......tbc......
.....ootooo.....
...oollmmmmoo...
..ollmmmmsmmso..
..ollmsmmmmmsp..
.olmmmmmmmsmssp.
.olmmmsmmmmmssp.
.ommmmmmmmmsmsp.
.osmsmmmsmmsssp.
..osmmmmmmsssp..
..psssmmssssdp..
...ppsssssdpp...
.....pppppp.....
""", ORANGE),
    "lemon": ("""
................
..........gg....
........tggbc...
.....oootobc....
...oolllmmoo....
..ollllmmmmso...
.olllmmmmmmmso..
.ollmmsmmmmmsp..
.olmmmmmmsmmssp.
.olmmmmmmmmmssp.
.osmmsmmmmmsssp.
..osmmmmsmsssdp.
...osmmmmsssddsp
....pssssssddpsp
.....ppsdddpppp.
.......pppp.....
""", LEMON),
    "banana": ("""
................
............tt..
...........tmo..
...........omo..
...........olmo.
...........olmo.
..........olmsp.
..........olmsp.
.........olmmsp.
........olmmsp..
.tt...oollmmsp..
.tmoooolllmmsp..
..osmlllmmmsp...
...opssmmssp....
.....ppsspp.....
.......pp.......
""", BANANA),
    "rice": ("""
................
................
................
.......oo.......
.....oolmoo.....
....olmlwlmo....
...olwlmslwmo...
..omlslwlmslso..
..olmwlslmwlmo..
.olslmlwmlslwso.
.omlwslmlwmlmso.
.osmlmwslmslmsp.
..psmslmsmmssp..
...ppsssspspp...
.....ppppp......
................
""", RICE),
    # Cut on a cutting board
    "tomato_slices": (scatter("""
..ooooo..
.ommmmmo.
ommlmlmmo
omlylylmo
ommlmlmmo
omlylylmo
ommlmlmmp
.ommmmmp.
..opppp..
""", ((1, 1), (6, 6))), {"o": "#a3191a", "p": "#7a1410", "m": "#e8352a", "l": "#f4705a", "y": "#ffd98a"}),
    "onion_slices": (scatter("""
..ooooo..
.owwwwwo.
owvvvvvwo
owvwwwvwo
owvwvwvwo
owvwwwvwo
owvvvvvwp
.owwwwwp.
..opppp..
""", ((1, 1), (6, 6))), {"o": "#9c5f1b", "p": "#6b4110", "w": "#fbf6ee", "v": "#d9c3d4"}),
    "cucumber_slices": (scatter("""
..ooo..
.owwwo.
owylywo
owlllwo
owylywp
.owwwp.
..opp..
""", ((1, 2), (8, 3), (4, 8))), {"o": "#2d6124", "p": "#1f4a1c", "w": "#a9d27c", "l": "#e3f2c0", "y": "#b5cf7c"}),
    "carrot_sticks": (scatter("""
.......oo.
......olmo
.....olmsp
....olmsp.
...olmsp..
..olmsp...
.olmsp....
olmsp.....
omsp......
.pp.......
""", ((0, 0), (3, 3), (6, 6))), {"o": "#ac3900", "p": "#752802", "l": "#ffc177", "m": "#ff8e09", "s": "#d36a0d"}),
    "tomato_seeds": (SMALL_SEEDS, {"a": "#f4dda4", "b": "#cf9d5c", "c": "#935f34"}),
    "lettuce_seeds": (LONG_SEEDS, {"a": "#9a8562", "b": "#4c3e2a"}),
    "onion_seeds": (mirror(SMALL_SEEDS), {"a": "#5a5a63", "b": "#33333a", "c": "#17171b"}),
    "corn_seeds": (BIG_SEEDS, {"o": "#9a6a14", "p": "#6b470c", "l": "#ffe978", "m": "#f7c93a", "s": "#dda024"}),
    "bell_pepper_seeds": (mirror(BIG_SEEDS), {"o": "#c2a05c", "p": "#8d6f38", "l": "#fdf5d0", "m": "#f0dfa6", "s": "#dcc27e"}),
    "cucumber_seeds": (mirror(LONG_SEEDS), {"a": "#f1f3da", "b": "#b9c08d"}),
    "chickpea_seeds": (BIG_SEEDS, {"o": "#7d5c2c", "p": "#553c18", "l": "#e2c184", "m": "#c79e5c", "s": "#a87f42"}),
    "parsley_seeds": (LONG_SEEDS, {"a": "#a3a05c", "b": "#5f5a2c"}),
    "eggplant_seeds": ("\n".join(reversed(SMALL_SEEDS.strip("\n").split("\n"))), {"a": "#f0e6c4", "b": "#c9b585", "c": "#8f7a4c"}),
    "rice_seeds": (LONG_SEEDS, {"a": "#ecd48a", "b": "#a9863a"}),
}

# --- Blocks: crops. The wild plants use the last stage. ---

ON_TOMATO = {**LEAF, "R": "#f0503c", "r": "#c0221d", "y": "#f2d43a"}
ON_LETTUCE = {k: LETTUCE[k] for k in "lmsdw"}
ON_ONION = {**LEAF, "O": "#dc9a3e", "o": "#9c5f1b", "L": "#f6cf86"}
ON_CORN = {**LEAF, "t": "#d9b45a", "Y": "#f7c93a", "l": "#dda024"}
ON_PEPPER = {**LEAF, "Y": "#ffd23c", "y": "#eda31f", "k": "#b8710f", "w": "#f3f0e0"}
ON_CUCUMBER = {**LEAF, "U": "#a9d27c", "u": "#6fae45", "v": "#1c4a22", "y": "#f2d43a"}
ON_CHICKPEA = {**LEAF, "P": "#e6cf92", "p": "#bb9a58", "w": "#f4eef8"}
ON_PARSLEY = {"a": "#8fd04e", "b": "#62b234", "c": "#3f8a2a", "d": "#266325"}
ON_EGGPLANT = {**LEAF, "L": "#a673bf", "V": "#6a3a84", "v": "#421c57", "w": "#c3a0dc", "y": "#f2d43a"}
ON_RICE = {**LEAF, "G": "#f3e3a4", "g": "#dcc070", "h": "#a98a3e"}

CORN_FOOT = """
.a..b...a..b..a.
..b.b.a..b.b.ab.
..bbbab...bbab..
...bbb.....bb...
....bcc....bc...
....b...a..b....
.a..b.a..b.b..a.
.ba.bab...bbbab.
..bbbb.....bbb..
...cb......cb...
....b......b....
....c......c....
....c......c....
....c......c....
...cdc....cdc...
...d.d....d.d...
"""

# The part of the rice that stands in the water, below every stage but the first
RICE_FOOT = """
...c..cc..c..c..
...b..bc..b..c..
...b.ab...b..b..
.a.b.b.b..ba.b.a
.b.ba..b.ab..b.b
..bb...ba.b..bb.
...b..ab..b.ab..
...ba.b..ab.b...
....b.b.a.bb..a.
.a..bab.b.b..ab.
.ba.bb.ab.b.a.b.
..b..b.b..bab.b.
..cb.b.b.cb.cb..
...c.cbc..c.c...
...c..cc..c.c...
....c..c..cc....
"""

CROPS = {
    "rice_crop_stage0": (low("""
...a.......a....
...b..a....b....
..ab..b..a.b..a.
...b.ab..b.ba.b.
...b.b.a.b.b..b.
.a.ba..b.ba..ab.
.ba.b..b.b...b..
..b.ba.b.bc.cb..
..cb.b.c..c.c...
...c.c.c..c.c...
"""), LEAF),
    "rice_crop_bottom": (RICE_FOOT, LEAF),
    "rice_crop_stage1_top": (low("""
..a...a....a....
..b.a.b..a.b..a.
..b.b.ba.b.b.ab.
.ab.b.bb..ba.b..
..b.bab.b.b..b..
..cb.bc..cb.bc..
...c..cc..c..c..
"""), LEAF),
    "rice_crop_stage2_top": (low("""
....a.....a.....
.a..b..a..b..a..
.b..b..b..ba.b.a
.ba.b.ab.ab..b.b
..b.ba.b..b.ab.b
..b.b..ba.b..bab
.ab.b.ab..ba.b.b
..bab..b.ab..bb.
...bb.bb..b.ab..
...cb.bc..cbbc..
...c..cc..c..c..
"""), LEAF),
    "rice_crop_stage3_top": (low("""
....gG.......g..
...gGh..gG..gGg.
...Ggb.gGh..Ggh.
..gGhb.Ggb..gG..
..Gg.b.gGb.agh..
a.gh.b.Gh.bb.h.a
b.h.ab.gh.b.b..b
ba..b..h.ab.b.ab
.b.ab.a..b..ba.b
.ba.b.ab..b.ab.b
..b.ba.ba.b.b.ab
..bab..b.bb.bab.
...bb.ab..bab.b.
...cb.bc..cb.bc.
...c..cc..c..c..
"""), ON_RICE),
    "tomato_crop_stage0": (low("""
....a......a....
.a..ba..a..b..a.
.ba..b.ab.ab.ab.
..c..c..c..c..c.
"""), LEAF),
    "tomato_crop_stage1": (low("""
.......a........
..a...ab...a....
..ba...b..ab.a..
...b.a.c.ab..b..
.a.cab.ba.c.ab..
.ba.cb.cb.bab.a.
..cb.cabdc.cb.b.
..d..d.c..d.cd..
"""), LEAF),
    "tomato_crop_stage2": (dense("""
.....a....a.....
..a.ab...ab.a...
..ba.b.a..b.ba..
...bab.ba.cab...
.a.ycb.cb.bc.a..
.ba.ca.bab.yab..
..cb.bacb.ab.b..
.a.cabdcab.cba..
.ba.dcb.cba.c.a.
..cb.cabdc.bcab.
..dcab.cbcabd.b.
...d.c.d.cd.c.d.
"""), ON_TOMATO),
    "tomato_crop_stage3": (dense("""
......a...a.....
..a..ab..ab..a..
..ba..b.a.b.ab..
.a.babRr.bcab...
.ba.cbrr.abc..a.
..cabc.bab.cRrb.
.a.Rr.acb.abrrc.
.barrab.cabc.ab.
..cb.dcRrb.dcb..
.a.cab.rrcab.ca.
.ba.dcb.cba.Rrb.
..cRrcabdc.brrc.
..drrb.cbcabd.b.
.a..dcabc.dcbad.
..d.c.d.cd.c.d..
"""), ON_TOMATO),
    "lettuce_crop_stage0": (low("""
...m....m....m..
..lms..lms..lms.
...d....d....d..
"""), ON_LETTUCE),
    "lettuce_crop_stage1": (low("""
...l....l....l..
.m.lm.m.lm.m.lm.
.lmms.lmms.lmms.
..smd..smd..smd.
...d....d....d..
"""), ON_LETTUCE),
    "lettuce_crop_stage2": (low("""
..l.l...l....l..
.lm.lm.lml..lml.
.mlmms.mlms.mlms
lmsmlm.lmsmlmsm.
.smmsd.smmd.smmd
.dsmd..dsd..dsd.
..dd....d....d..
"""), ON_LETTUCE),
    "lettuce_crop_stage3": (low("""
...ll......ll...
..lmml.l..lmml..
.lmllmlm.lmllml.
.mlmwmmslmlwmms.
lmsmwlmsmmswlmsl
mlmmwmmsmlmwmmsm
smsmwmsdsmmwmsds
.smmwmsd.smwmsd.
.dssmsd..dssmsd.
..dddd....ddd...
"""), ON_LETTUCE),
    "onion_crop_stage0": (low("""
...a....a....a..
...b....b....b..
..ab...ab...ab..
..c....c....c...
"""), LEAF),
    "onion_crop_stage1": (low("""
...a.....a....a.
...b..a..b..a.b.
.a.b..b.ab..b.b.
.b.ba.ba.b..b.ba
.ba.b..bab..ba.b
..bcb..cb...cb.c
..cc...cc...cc..
"""), LEAF),
    "onion_crop_stage2": (low("""
....a...a.......
.a..b...b..a..a.
.b..b.a.b..b..b.
.b.ab.b.ba.b.ab.
.ba.b.b..b.bab..
..b.b.ba.bab.b..
..bab..b.b.b.b..
..cbc..bcb.bcb..
..cbc..cbc.cbc..
...oo...oo..oo..
..oOOo.oOOooOOo.
"""), ON_ONION),
    "onion_crop_stage3": (low("""
..a.....a.....a.
..b..a..b..a..b.
..b..b..ba.b.ab.
.ab..b.a.b.b.b..
.b.a.b.b.b.bab..
.ba.bb.ba.b.b.a.
..b.b.a.b.bab.b.
..bab.b.b.b.b.b.
..cbc.bab.cbcb..
..cbc..bcb.cbc..
..cbc..cbc.cbc..
..oLo..oLo.oLo..
.oLOOooLOOoLOOo.
.oOOoooOOooOOoo.
"""), ON_ONION),
    "corn_crop_stage0": (low("""
...a.......a....
..ab......ab.a..
...b.a..a..ba...
.a.ba....b.b....
..bc......bc....
"""), LEAF),
    "corn_crop_stage1": (low("""
....a......a....
.a..b...a..b..a.
.ba.b.a..b.b.ab.
..b.bab..b.bab..
...bb.....bb....
....b.a....b....
.a..bab.a..b..a.
..b.bb...b.b.ab.
...bb.....bbb...
....b......b....
....c......c....
....c......c....
"""), LEAF),
    "corn_crop_stage2_bottom": (CORN_FOOT, LEAF),
    "corn_crop_stage2_top": (low("""
....a......a....
.a..b...a..b....
..b.b.a..b.b.a..
..bab.b...bbab..
...bbb.....bb...
....b......b....
....ba.....ba...
....b......b....
"""), LEAF),
    "corn_crop_stage3_bottom": (CORN_FOOT, LEAF),
    "corn_crop_stage3_top": ("""
....t......t....
..t.t.t...tt.t..
...ttt.....ttt..
....t......t....
....b...a..b..a.
.a..b.a..b.b.ab.
..b.bab...bbab..
...bbb.....bb...
....bc.....b....
.a..b...a..cb...
.ba.bYa..b.bYl..
..bbaYl...baYla.
...baYl...baYlb.
....bYb....bYbb.
....bab....bab..
....b......b....
""", ON_CORN),
    "bell_pepper_crop_stage0": (low("""
.....a.....a....
..a.ab..a.ab.a..
..ba.b..ba.b.ba.
...c.c...c.c..c.
"""), LEAF),
    "bell_pepper_crop_stage1": (low("""
....a.....a.....
...aba.a.aba....
.a.bcb.ba.cb.a..
.ba.c.abcbc.aba.
..cbcab.c.cabc..
...c.bc.cbab.c..
....cdc..dc.cd..
.....d...d..d...
"""), LEAF),
    "bell_pepper_crop_stage2": (low("""
.....a...a......
...aab..aba.a...
..abcba.bcbab...
.abc.cbac.cbcba.
.bcwabcbabwac.b.
..c.bccbcb.cbac.
.a.abcdc.cabcb..
.ba.cbcabcbc.ab.
..cabdwcbdc.abc.
...cb.cb.cbacb..
....cdcbdc.cd...
.....d..d..d....
"""), ON_PEPPER),
    "bell_pepper_crop_stage3": (low("""
.....a...a......
...aab..aba.a...
..abcba.bcbab...
.abcYcbacbcbcba.
.bcYycbabcYac.b.
..cYycbcbYyabac.
.a.kbcdc.Yyacb..
.baccbYabckc.ab.
..cabYycbdcYabc.
.a.cbYycbaYyacb.
.ba.ckccbcYycba.
..cbcdcabckcdc..
...c.dcb.cd.d...
.....d..d..d....
"""), ON_PEPPER),
    "cucumber_crop_stage0": (low("""
....a......a....
...aba....aba...
.a..b..a...b..a.
..c.c...c.c..c..
"""), LEAF),
    "cucumber_crop_stage1": (low("""
..a........a....
.aba..a...aba...
..bc.aba...b.a..
...b..b...bc.ba.
.a.cb.ca.ab..c..
aba.cbc.aba.bc..
.b.a.cdb.b.cdab.
..cd..d..cd..d..
"""), LEAF),
    "cucumber_crop_stage2": (dense("""
...a......a.....
..aba....aba.a..
...bc.a...b..ba.
.y..b.ba.bc..c..
.aba.cb..b..ab..
..bc..bcab.abay.
...b.a.cb...bc..
.a.cbba.cba.c.a.
.ba..cbyab.cb.b.
..cb.ac.b.a.cbc.
..d.cbdc.cbdc.b.
...d..d...d..d..
"""), ON_CUCUMBER),
    "cucumber_crop_stage3": (dense("""
...a......a.....
..aba....aba.a..
...bc.a...bc.ba.
.vuv.ba.bc.vuvc.
.uUu.cb..b.uUub.
.uUu..bcab.uUuy.
.uUu.a.cb..uUu..
.vuvbba.cbavuva.
.bvacbvuvb.cvcb.
.acb.auUuca.acb.
.ba.cbuUuc.cb.b.
..c.b.uUucab.bc.
..d.cbvuvbduc.b.
...d..dvd..d.d..
"""), ON_CUCUMBER),
    "chickpea_crop_stage0": (low("""
....a......a....
..a.b.a..a.b.a..
...bcb....bcb...
....c......c....
"""), LEAF),
    "chickpea_crop_stage1": (low("""
...a.....a......
.a.b.a.a.b.a.a..
..bcb...bcb.b.a.
.a.b.a.a.b.acb..
..bcb...bcb.b.a.
...c.a.a.c.acb..
...cb...bc..c...
...d.....d..d...
"""), LEAF),
    "chickpea_crop_stage2": (low("""
....a.....a.....
..a.b.a.a.b.a...
...bcb...bcb..a.
.a..b.a.a.b.a.b.
..b.cb...bc..bcb
.bcb.b.wab.a..b.
..b.acb..cb.abc.
.acb.b.a.b.wcb..
..cb.cb.bc.b.b..
...cbc.a.cbcb...
....c.cb..cc....
....d..d..d.....
"""), ON_CHICKPEA),
    "chickpea_crop_stage3": (low("""
....a.....a..a..
..a.b.a.a.b.ab..
...bcb...bcb.ba.
.a..bPp.a.b.a.b.
..b.cPp..bc.Ppcb
.bcb.b.a.b.aPpb.
..b.acb..cb.abc.
.acPp.b.ab.a.cb.
..cPpcb.bcPp.b..
.a.cb.b.a.Ppbc..
..bc.cPpb.cb.b..
...cbcPpc.b.cb..
....cb.cb.cbc...
....d..d..d.d...
"""), ON_CHICKPEA),
    "parsley_crop_stage0": (low("""
...a...a....a...
..aba.aba..aba..
...c...c....c...
"""), ON_PARSLEY),
    "parsley_crop_stage1": (low("""
..a...a....a....
.aba.aba..aba.a.
..bcabcb.abcbaba
.a.c.acb..c.acb.
abac.abac.cabac.
.bcb..cb.bcb.c..
..d...d...d..d..
"""), ON_PARSLEY),
    "parsley_crop_stage2": (low("""
...a...a....a...
..abaaaba..aba..
.abcbabcbaabcba.
..bc.a.bcab.cb.a
.a.cabac.bacaaba
abacbcbcabac.bcb
.bcbc..cbcbcabc.
..cb.cbc.cb.bcb.
...cbc.c.cbccb..
....d..d..d.d...
"""), ON_PARSLEY),
    "parsley_crop_stage3": (low("""
....a....a...a..
..aaba..aba.aba.
.ababcbabcbabcba
abcbacbabcbacbb.
.bcababcba.bacab
.a.bcbacbababcba
abacbabcbcbacbcb
bcbcbcbac.bcbac.
.cbacbcbcbacbcb.
..cbc.cbcbcbcb..
..cb.cbc.cbc.bc.
...cbc.c.cb.bc..
....d..d..d.d...
"""), ON_PARSLEY),
    "eggplant_crop_stage0": (low("""
....aa.....aa...
...abb.a..abb.a.
..a.cba.a..cba..
.....c......c...
"""), LEAF),
    "eggplant_crop_stage1": (low("""
...aa.....aa....
..abba..aabba...
..bcb.a.bbcb.aa.
.a.c.abb..c.abb.
abbcabbc.acabbc.
.bbcbbc.abcbbc..
..cccc...bcc....
....d....d......
"""), LEAF),
    "eggplant_crop_stage2": (dense("""
....aa...aa.....
...abba.abba.aa.
.a.bcb.a.bcbabba
abb.cwabb.c.bbc.
.bbcwywbcac.bc..
..bccwbc.bbcc.a.
.aa.cabb.cbc.abb
abbacbbc.ccwabbc
bbcbcbc.a.wywbc.
.bc.ccabb.cwbc..
..ccc.bbcbcc....
....dccc.dd.....
"""), ON_EGGPLANT),
    "eggplant_crop_stage3": (dense("""
.....aa...aa....
..a.abba.abba.a.
.abbbcb.a.bcbabb
.bbc.cb.abb.cbbc
..bccbcabbcbccb.
.abcLVcbbc.LVca.
abbcVVvcc.cVVvbb
.bbcVVvab.cVVvbc
..bcvVvbba.vVvc.
.aa.cvcbbcc.vc..
abbacb.ccLVb.cab
.bbcbc.abVVvcabb
..bccabb.VVvbbbc
...ccbbc.vVvcbc.
....dcc.d.vcd...
"""), ON_EGGPLANT),
}

# --- Blocks: what goes on vanilla's leaves and saplings ---

FRUIT_PLACES = ((2, 1), (10, 3), (4, 8), (11, 11))
FLOWER_PLACES = ((1, 2), (8, 0), (12, 6), (4, 7), (9, 11), (2, 13))
FLOWER = ".w. wyw .w."
STEM = {"t": "#542409", "g": "#55ab2d"}

# Fruit, its colors, the colors of its flower, and where it hangs on the sapling.
ON_TREES = {
    "apple": (".tg. Hmms mmms .sd.", {**STEM, "H": "#ff969d", "m": "#dd1725", "s": "#b4131e", "d": "#7d0b14"},
              ("#fbe3ea", "#e98aa6"), ((3, 8), (10, 5), (11, 11))),
    "pear": ("..t. .Hm. Hmms msds", {**STEM, "H": "#eef59a", "m": "#c5d646", "s": "#93a72a", "d": "#839726"},
             ("#ffffff", "#e8d36a"), ((3, 9), (9, 4), (9, 10))),
    "sweet_cherry": ("..g.. .g.g. Hm.Hm ms.ms", {"g": "#2f7a2a", "H": "#f04a56", "m": "#c0172b", "s": "#8a0d1e"},
                     ("#ffffff", "#c43a78"), ((1, 5), (10, 4), (8, 8))),
    "plum": (".t. Hms mms .sd", {**STEM, "H": "#c08ad4", "m": "#7d3b94", "s": "#5b2670", "d": "#3c1746"},
             ("#f4e2f7", "#b06cc4"), ((4, 4), (11, 3), (10, 7))),
    "orange": (".gg. Hmms mmms .sd.", {**STEM, "H": "#ffcb7a", "m": "#ff9b1f", "s": "#df7410", "d": "#b9560a"},
               ("#fffdf2", "#f2c83a"), ((3, 4), (10, 3), (5, 8))),
    "lemon": (".gg. Hmm. Hmms .msd", {**STEM, "H": "#fff7a0", "m": "#ffe83c", "s": "#dcb31a", "d": "#b08a10"},
              ("#fffdf2", "#c99ad0"), ((3, 4), (10, 3), (5, 8))),
    "banana": (".tt.. Hmmm. mHmms .mHms ..s.s", {**STEM, "H": "#fff19a", "m": "#ffdb3d", "s": "#c9921c"},
               ("#c45a9a", "#ffdb3d"), ((2, 5), (9, 3), (8, 9))),
}

# It climbs up a log: the vine lies flat against it, and the flowers and pods stand out.
CROPS |= {
    "vanilla_orchid_vine": ("""
.......bc.......
...aab.bc.......
..abbbcbc..aa...
.abbbbccbc.abb..
.bbbbcc.bcabbbc.
..bccc..bcbbbbcc
....c...cbcbbbcd
.......bc.cbccd.
.......bc..ccd..
..aab..bc.......
.abbbb.cb..aab..
.bbbbbcbc.abbbb.
.cbbbccbc.bbbbcc
..cccc.bccbbbccd
...cd..bc.cccdd.
.......cb...d...
""", {"a": "#76b542", "b": "#549433", "c": "#37722a", "d": "#245321"}),
    "vanilla_orchid_flowers": ("""
................
.......bc.......
.....w.bc.w.....
....wyw.bwyw....
...wwYyw.wYww...
....yw.wb.wy....
.....w.wyw.w....
......wwYyw.....
.......ywb......
....w...w.......
...wyw.b........
..wwYyb.........
...yw...........
................
................
................
""", {"w": "#fbf8d4", "y": "#dfe394", "Y": "#eeb43a", "b": "#549433", "c": "#37722a"}),
    "vanilla_orchid_pods": ("""
................
......bcb.......
.....bbcbb......
....gm.gm.gm....
....gmpgmpgm....
...gmpgmp.gmp...
...gmpgmp.gmp...
...gmpgmp..gmp..
...nkpgmp..gmp..
...nkp.nkp.gmp..
....kp.nkp.nkp..
.......nkp.nkp..
........kp..kp..
................
................
................
""", {"b": "#549433", "c": "#37722a", "g": "#bfae52", "m": "#93823a", "n": "#85582a", "k": "#5c3714", "p": "#38200b"}),
}

LEAVES = {}
for fruit, (stamp, colors, (petal, heart), places) in ON_TREES.items():
    LEAVES[f"{fruit}_leaves_ripe"] = (scatter(stamp, FRUIT_PLACES[1:] if fruit == "banana" else FRUIT_PLACES), colors)
    LEAVES[f"{fruit}_leaves_flowering"] = (scatter(FLOWER, FLOWER_PLACES), {"w": petal, "y": heart})
    LEAVES[f"{fruit}_sapling_fruit"] = (scatter(stamp, places), colors)
