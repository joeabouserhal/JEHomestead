"""Paints the 3D foods in the style of the item pictures, used by plated_foods.py.

Every food has a texture of its own, 2 pixels to a model unit, painted for the place
of each pixel on the food: bright edges towards the light at the back left, dark ones
at the front right, and shadows below and beside whatever sticks out.
"""
import functools
import math
import random

import drink_art
import ice_cream_art
import shading

# The surfaces: a pattern, then colors from dark to light with how much of the surface each covers.
# Patterns are the length and width of the patches in pixels: long ones make grain or fibers.
SPECKLE, PATCHES, LARGE = (2, 2), (4, 4), (8, 8)
GRAIN, FIBER = (8, 2), (12, 3)

SURFACES = {
    # Bread and pastry
    "bread_crust": (PATCHES, "8c661e:3 a27924:5 bc8927:4"),
    "bread_crust_dark": (PATCHES, "74551a:3 8c661e:5 a27924:3"),
    "bread_crumb": (SPECKLE, "dfc07c:2 ebd29a:7 f1dcab:3"),
    "toast_crumb": (SPECKLE, "c48a3a:2 d9a552:6 e6ba6e:3"),
    "grilled_crust": (PATCHES, "6b4212:2 875518:4 a8701f:4"),
    "grilled_crumb": (GRAIN, "8f5a1c:2 b57c2f:4 cc9440:5"),
    "pie_crust": (PATCHES, "c08a48:2 d59f4b:4 eab563:4"),
    "pie_filling": (LARGE, "e07b2c:3 e8873a:5 ec9040:3"),
    "pie_filling_edge": (LARGE, "cc6a20:3 d97428:5 e07b2c:2"),
    "cookie": (PATCHES, "b97335:3 d9833e:5 e89850:5"),
    "chocolate": (SPECKLE, "452a13:4 572f1a:3"),
    "cake_sponge": (SPECKLE, "8d4324:2 a75320:4 b85d27:5"),
    "cake_icing": (PATCHES, "f5e6c6:2 fff8e2:4 fffdfe:5"),
    "chocolate_sponge": (SPECKLE, "42220f:3 512b16:5 5f3520:3"),
    "chocolate_icing": (PATCHES, "6b3c20:3 7d4a28:5 8f5a34:3"),
    "carrot_sponge": (SPECKLE, "a8622a:3 c07a38:6 d08a44:2 e8791a:1"),
    "orange_sponge": (SPECKLE, "cf7a20:2 e39232:6 f2aa4e:3"),
    "orange_icing": (PATCHES, "f7d39c:2 ffe6bd:5 fff3dc:4"),
    "cheesecake": (PATCHES, "ecd9a2:2 f8eac0:6 fdf4d8:4"),
    "biscuit": (SPECKLE, "8f5e2a:3 a87436:5 bd8a48:3"),
    "berry_glaze": (PATCHES, "a81a20:3 c2272b:6 d63c3c:3"),
    "glazed_berry": (SPECKLE, "e2453f:3 f06058:5 ff8a80:2"),
    "baguette_crust": (PATCHES, "b0702a:3 c98536:6 dda04c:3"),
    "pretzel_crust": (PATCHES, "8a4a1a:3 a35d22:6 bd7432:3"),
    "salt": (SPECKLE, "ece4d2:3 fffaf0:4"),
    "melted_cheese": (PATCHES, "f0b030:3 fcc940:6 ffdc6a:3"),
    "cookie_dough": (PATCHES, "c98f40:3 dfa958:6 edc078:3"),
    "croissant": (GRAIN, "b87428:3 cf8f3a:5 e4aa56:4"),
    "croissant_dark": (GRAIN, "96601e:3 ae7228:4"),
    "doughnut": (PATCHES, "c0823a:3 d49a4c:6 e4b066:3"),
    "pink_icing": (PATCHES, "ee9fb4:3 f7bccb:6 ffd6de:3"),
    "brownie_top": (PATCHES, "7a4c2c:3 8c5c38:5 9d6c46:3"),
    "brownie": (SPECKLE, "42220f:3 522b15:5 633820:3"),
    "walnut": (SPECKLE, "c39352:3 dcb070:4 f0d29a:2"),
    "banana_custard": (PATCHES, "e8c662:3 f2d67c:6 f8e298:3"),
    "cornbread_crust": (PATCHES, "b5751f:3 cf8c2c:6 e3a544:3"),
    "cornbread": (SPECKLE, "dcae48:2 edc864:6 f8de8c:3"),
    "cake_cherry": (SPECKLE, "b02132:2 d3212d:4 e83535:3"),
    # Eggs, dairy and spreads
    "egg_white": (PATCHES, "e6dcbd:2 f3ecd6:5 fbf7ea:5"),
    "egg_edge": (PATCHES, "c98f40:3 dba85a:5 e6bd78:3"),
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
    "hash_brown": (GRAIN, "b5782a:2 c98932:5 e8b552:4"),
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
    # Second batch of foods
    "stick": (GRAIN, "493615:2 6b4f1d:4 896727:4"),
    "skewer_mutton": (PATCHES, "6b3a2a:3 82483a:5 9d6147:4"),
    "roasted_carrot": (GRAIN, "b85c12:3 dd7a1c:6 f6a13f:3"),
    "char": (GRAIN, "5a2c0c:3 7a3a0c:4"),
    "cactus": (PATCHES, "648730:3 7fa63f:6 9cc254:3"),
    "cactus_char": (GRAIN, "2f3d14:3 3f5020:4"),
    "crimson_fungus": (PATCHES, "8a1a1e:3 a8262a:5 c23a30:3"),
    "crimson_fungus_spot": (SPECKLE, "e8502a:3 f58a3a:3"),
    "warped_fungus": (PATCHES, "11706a:3 17978a:5 2bb39f:3"),
    "warped_fungus_spot": (SPECKLE, "e8502a:3 f58a3a:2"),
    "mushroom_stem": (GRAIN, "d8c8ae:3 f0e4d0:5"),
    "pastry_lid": (PATCHES, "d59f4b:3 eab563:6 f4c97e:3"),
    "crust_inside": (PATCHES, "b57c35:3 c89048:5"),
    "gravy": (PATCHES, "6f3818:3 8c4a22:4"),
    "apple_filling": (PATCHES, "a85416:3 c8701f:5 dd8a30:3"),
    "chorus_filling": (PATCHES, "785978:3 8e678d:5 a681a5:3"),
    "pancake": (PATCHES, "d39a4c:3 e3b064:6 edc078:4"),
    "honey_glaze": (PATCHES, "f08a12:3 ffa31f:5 ffbb3a:3"),
    "muffin_top": (PATCHES, "c98f40:3 e0ac5a:6 edc078:3"),
    "muffin_cup": (GRAIN, "b59d74:3 c9b48e:4"),
    "chocolate_square": (PATCHES, "5a311a:3 6f4022:5 804c2a:3"),
    "chocolate_bar": (PATCHES, "3a2012:4 4a2a14:4"),
    "wrapper": (PATCHES, "a32a28:3 b83430:5 c43831:3"),
    "wrapper_paper": (PATCHES, "d8cbab:3 efe4c8:4"),
    "nether_wart_jam": (PATCHES, "5c101c:3 751826:5 8f1f2c:4"),
    "nether_wart_jam_shine": (SPECKLE, "b8485a:4 d0566a:2"),
    "pumpkin_soup": (PATCHES, "d57c14:3 e88f22:6 f2a53c:3"),
    "fish_fillet": (PATCHES, "bd9356:3 d2ae74:5 e4c994:4"),
    "raw_cod_flesh": (PATCHES, "e2b5a6:2 f3d3c6:5 fdeee6:4"),
    "raw_cod_flake": (SPECKLE, "dba996:3 e2b5a6:2"),
    "cod_flake": (SPECKLE, "bd9356:2 a97e42:2"),
    "salmon_stripe": (SPECKLE, "ffc4a4:3 ffd6bc:3"),
    "cooked_salmon_flesh": (PATCHES, "c97c48:3 e39a68:5 efb084:3"),
    "cooked_salmon_stripe": (SPECKLE, "f6cfa4:3 fbdcb8:3"),
    "salmon_filling": (PATCHES, "d06a5a:3 e8816e:5 f29a86:3"),
    "whipped_cream": (PATCHES, "efe6d6:3 fbf6ec:5 fffefa:4"),
    "cream": (PATCHES, "f3dcae:3 fbeccb:4"),
    "lettuce": (PATCHES, "5f9432:3 75ab3c:5 8cc04a:4"),
    "dandelion": (SPECKLE, "f2c21c:3 ffe03a:4"),
    # Bowls, bottles and the rest
    # From the garden and the orchard
    "tomato": (PATCHES, "c0221d:3 dc3028:6 ee4a38:3"),
    "tomato_shine": (SPECKLE, "f58a72:4 ffab94:2"),
    "tomato_inside": (SPECKLE, "e0503a:4 ec6a50:5 f4b08a:1"),
    "lettuce_core": (PATCHES, "b5dc6a:4 cfe89a:4"),
    "onion": (GRAIN, "c07c28:3 d8953a:6 eab35c:3"),
    "onion_root": (SPECKLE, "a58a58:3 c9b27a:4"),
    "onion_ring": (SPECKLE, "c9afc5:3 d9c3d4:4"),
    "onion_inside": (PATCHES, "e6d3e4:3 f4ecf2:6"),
    "corn": (SPECKLE, "dda024:3 f3c133:6 ffdc5e:4"),
    "corn_husk": (GRAIN, "4a9128:3 5fae38:5 7cc24a:3"),
    "grilled_corn": (SPECKLE, "a86a18:2 dd9c2a:5 f2ba42:4"),
    "dry_husk": (GRAIN, "a8904e:3 bfa964:5 d6c07a:3"),
    "bell_pepper": (PATCHES, "eda31f:3 fbc02e:6 ffd65a:3"),
    "bell_pepper_shine": (SPECKLE, "ffe99a:4 fff3c4:2"),
    "cucumber": (GRAIN, "2d6124:3 3d7a2e:5 4f9138:4"),
    "cucumber_line": (GRAIN, "86c05a:4 a9d27c:3"),
    "cucumber_inside": (PATCHES, "c2dc96:3 d8eab4:5"),
    "chickpea": (SPECKLE, "deb566:3 f2d48a:6 fdebb4:3"),
    "parsley": (SPECKLE, "4a8f28:3 62b234:6 8fd04e:3"),
    "parsley_stem": (GRAIN, "7fab48:3 a5cf6a:5"),
    "eggplant": (PATCHES, "4c2363:3 62347b:6 784793:3"),
    "eggplant_shine": (SPECKLE, "a673bf:4 c49ad8:2"),
    "grilled_eggplant": (PATCHES, "c49450:3 dcb36a:6 efcf90:3"),
    "lemon": (SPECKLE, "f0cc22:3 ffe338:7 fff06a:3"),
    "lemon_shine": (SPECKLE, "fff7a8:4 fffccc:2"),
    "pita": (PATCHES, "d3a55c:3 e8c07c:6 f5dca4:3"),
    "pita_browned": (SPECKLE, "b98642:3 c9974e:4"),
    "kaak": (PATCHES, "b8702c:3 d08a40:6 e4a85c:3"),
    "white_cheese": (PATCHES, "ecdcae:3 f8eed0:6 fffae8:3"),
    "minced_meat": (SPECKLE, "853320:3 a84a2e:6 c0603c:3"),
    "fried_pastry": (PATCHES, "c4853a:3 dca450:6 f0c678:3"),
    "raw_falafel": (SPECKLE, "a09650:3 c0b66c:6 d6cc8c:2 7fa048:1"),
    "falafel": (SPECKLE, "70401a:3 96591f:6 b87830:3"),
    "falafel_inside": (SPECKLE, "8fa04a:3 b0b868:5 ccc888:2"),
    "hummus": (PATCHES, "dcc088:3 eed6a2:6 f9eac4:3"),
    "moutabal": (PATCHES, "b8a88a:3 cfc1a6:6 e4dac6:3"),
    "olive_oil": (PATCHES, "c98f1c:3 dfa527:5 f0c04c:2"),
    "kataifi": (SPECKLE, "c96a1a:3 ee8c2c:6 ffae4e:3"),
    "phyllo": (PATCHES, "d6963a:3 eab04c:6 fbd07a:3"),
    "pistachio": (SPECKLE, "5b8429:3 7fae3c:6 a9cf5e:3"),
    "maamoul": (PATCHES, "d6ac68:3 ecc98a:6 f8dfae:3"),
    "powdered_sugar": (PATCHES, "efe6d8:3 fbf6ec:6 ffffff:3"),
    "awamat": (PATCHES, "e08a22:3 f4a636:6 ffc862:3"),
    "kafta": (SPECKLE, "5f3526:3 7c4835:6 945c46:3"),
    "pear": (PATCHES, "a9be36:3 c2d446:6 d8e468:3"),
    "pear_shine": (SPECKLE, "e4ee8e:4 f2f7b8:2"),
    "baked_pear": (PATCHES, "c07c32:3 dc9c46:6 ecb868:3"),
    "baked_pear_inside": (PATCHES, "ecc88a:3 f6dca8:5"),
    "cherry": (PATCHES, "9c1124:3 c0172e:6 d62c40:3"),
    "cherry_shine": (SPECKLE, "f0707e:4 ff9aa4:2"),
    "cherry_stem": (GRAIN, "2f7a2a:3 4a8f28:4"),
    "cherry_filling": (PATCHES, "8f1024:3 b01a30:5 c8304a:3"),
    "plum": (PATCHES, "5c2873:3 74368a:6 8b4ca0:3"),
    "plum_shine": (SPECKLE, "a878bc:4 c8a0d8:2"),
    "plum_jam": (PATCHES, "57246c:3 6d3282:5 8444a0:4"),
    "orange": (SPECKLE, "ee8416:3 fb961c:7 ffa93c:3"),
    "orange_shine": (SPECKLE, "ffc070:4 ffd69c:2"),
    "banana": (GRAIN, "eab526:3 fbd03a:6 ffe266:3"),
    "banana_tip": (SPECKLE, "4a3010:4 6b4818:3"),
    "banana_slice": (PATCHES, "f2dc92:3 fbeeb8:5"),
    "banana_bread": (PATCHES, "8a531f:3 a4682c:6 b87c3a:3"),
    "banana_bread_inside": (SPECKLE, "c89c52:3 deb770:6 eccb8c:3"),
    "bacon": (GRAIN, "8f3a22:4 b85a3c:4 e0a08a:2"),
    "bacon_fat": (GRAIN, "cc8a62:3 e0a57c:5 eab48c:3"),
    "raw_bacon": (GRAIN, "d95c5c:3 ef7070:6 ff8c8c:2"),
    "raw_bacon_fat": (GRAIN, "ffadad:3 ffc6c6:6 ffdada:2"),
    "beef_patty": (SPECKLE, "5b3224:3 6f3e2c:5 84503b:3"),
    "raw_beef_patty": (SPECKLE, "b92a23:3 d63a31:5 e8786a:3"),
    "bun": (PATCHES, "c0823a:3 d79c4e:6 e8b468:3"),
    "bun_inside": (SPECKLE, "e8cd8e:3 f1dcab:6 f9ebc8:3"),
    "sesame": (SPECKLE, "f3e2b0:3 fbf0cf:4"),
    "tomato_soup": (PATCHES, "c23a1c:3 d84c28:6 e8663c:3"),

    "bowl": (GRAIN, "45320d:2 533909:4 714f0f:5"),
    "mushroom_stew": (PATCHES, "be785e:4 cd8c6f:6 d9a088:2"),
    "suspicious_stew": (PATCHES, "986a56:3 b48664:5 c5a45e:3"),
    "fried_rice": (SPECKLE, "dcc088:3 f0dcae:6 fbeecb:4"),
    "orange_glaze": (PATCHES, "c9641a:3 e07f2a:6 f5a24a:3"),
    "orange_inside": (PATCHES, "ffb648:4 ffc86a:5"),
    "rice_pudding": (SPECKLE, "e9d7ac:2 f7ebcb:6 fff8e6:4"),
    "cinnamon": (SPECKLE, "a56a30:3 bd8344:3"),
    "omelette": (PATCHES, "e8b63a:3 f7cf55:6 ffe28a:4"),
    "omelette_browned": (PATCHES, "c98a2e:3 d99c3a:3"),
    "popcorn": (PATCHES, "d6b566:3 f0dda6:4 fff4d2:4"),
    "fish_broth": (PATCHES, "c9651f:3 d9772e:6 ee9a4a:3"),
    "tortilla": (SPECKLE, "d39a36:2 f0bf55:7 ffe08a:3"),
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
    "rice": (SPECKLE, "ddd6c2:2 f1ede0:5 ffffff:5"),
    "ice": (PATCHES, "c4e0ee:3 dceef7:5 f4fbff:3"),
    "straw_green": (GRAIN, "5cbfa9:3 7fd6c2:5"),
    "straw_red": (SPECKLE, "d22e38:3 e8444d:5"),
    "straw_white": (SPECKLE, "efe4dc:3 fff8f0:5"),
    "umbrella_pink": (GRAIN, "d8456a:3 ea6284:5"),
    "toothpick": (GRAIN, "a5793a:3 c0965a:4"),
    "lemon_inside": (PATCHES, "ffec6a:4 fff49a:5"),
    "citrus_pith": (SPECKLE, "fff2c8:3 fffbe6:5"),
    "pear_inside": (PATCHES, "efe9b8:3 faf7da:6"),
    "apple_inside": (PATCHES, "f4e4b4:3 fdf5d6:6"),
    "plum_inside": (PATCHES, "e09a44:3 f2bc62:5"),
    "fruit_seed": (SPECKLE, "5a3a14:3 74501e:4"),
    "white": (SPECKLE, "e0c9cc:2 f4eaea:4"),
}


SURFACES |= ice_cream_art.surfaces(PATCHES, SPECKLE)

for drink, (glass, _, colors) in drink_art.DRINKS.items():
    _, top, middle, _, *swirl = (color[1:] for color in colors.split())
    SURFACES[drink] = (PATCHES, f"{middle}:3 {top}:7")
    if glass == "tall":
        bright, shaded = (color[1:] for color in drink_art.foam(drink))
        SURFACES[drink + "_swirl"] = (PATCHES, f"{swirl[0]}:1")
        SURFACES[drink + "_foam"] = (SPECKLE, f"{shaded}:3 {bright}:5")

DRINKS = tuple(drink_art.DRINKS)

FACES = {"west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1), "north": (2, -1), "south": (2, 1)}
# The axes along which the game lays a texture's u and v on each face, and their directions.
LAYOUT = {"up": ((0, 1), (2, 1)), "down": ((0, 1), (2, -1)), "north": ((0, -1), (1, -1)), "south": ((0, 1), (1, -1)),
          "west": ((2, 1), (1, -1)), "east": ((2, -1), (1, -1))}
# Towards the light: from above, the back and the left, as seen by whoever placed the food.
LIGHT = (-0.55, 0.65, -0.5)
# How far the patches of a surface are from its average color. Lower is smoother.
CONTRAST = 0.6
# The edges of the glass around drinks and jam, on the side of the light and on the other.
GLASS = (212, 229, 247, 255), (139, 173, 208, 255)


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def turn(matrix, v):
    return tuple(dot(row, v) for row in matrix)


def step(point, direction, length):
    return tuple(p + d * length for p, d in zip(point, direction))


shift = functools.lru_cache(None)(shading.shift)


@functools.lru_cache(None)
def palette(surface):
    pattern, spec = SURFACES[surface]
    colors = [part.split(":") for part in spec.split()]
    colors = [(bytes.fromhex(color), int(weight)) for color, weight in colors]
    total, covered, result = sum(weight for _, weight in colors), 0, []
    average = [sum(color[n] * weight for color, weight in colors) / total for n in range(3)]
    for color, weight in colors:
        covered += weight
        result.append((covered / total, tuple(round(a + (c - a) * CONTRAST) for a, c in zip(average, color))))
    return pattern, result


@functools.lru_cache(None)
def corner(surface, x, y, z):
    return random.Random(f"{surface} {x} {y} {z}").random()


def base_color(surface, point, lengthwise):
    """The color of a surface before it is lit: soft patches of its palette."""
    (long, wide), colors = palette(surface)
    cells = [point[axis] * 2 / (long if axis == lengthwise else wide) for axis in range(3)]
    low = [math.floor(c) for c in cells]
    part = [c - l for c, l in zip(cells, low)]
    value = sum(corner(surface, low[0] + i, low[1] + j, low[2] + k)
                * (part[0] if i else 1 - part[0]) * (part[1] if j else 1 - part[1]) * (part[2] if k else 1 - part[2])
                for i in (0, 1) for j in (0, 1) for k in (0, 1))
    # The average of random numbers stays near the middle, so spread it out.
    value = 0.5 + (value - 0.5) * 1.5
    return next((color for limit, color in colors if value <= limit), colors[-1][1])


class Solid:
    """A turned box, to find out what is next to a pixel."""
    def __init__(self, matrix, origin, low, high):
        self.matrix, self.origin, self.low, self.high = matrix, origin, low, high
        self.middle = step(origin, turn(matrix, [(a + b) / 2 for a, b in zip(low, high)]), 1)
        self.radius = math.dist(low, high) / 2

    def contains(self, point):
        x, y, z = (p - o for p, o in zip(point, self.origin))
        m, low, high = self.matrix, self.low, self.high
        return (low[0] < m[0][0] * x + m[1][0] * y + m[2][0] * z < high[0]
                and low[1] < m[0][1] * x + m[1][1] * y + m[2][1] * z < high[1]
                and low[2] < m[0][2] * x + m[1][2] * y + m[2][2] * z < high[2])


def paint(surface, solid, face, solids, span, lengthwise, ground, glow):
    """The pixels of one face. span is how far its part of the food reaches from the light to the shade."""
    axis, side = FACES[face]
    (across, u_way), (down, v_way) = LAYOUT[face]
    size = [b - a for a, b in zip(solid.low, solid.high)]
    width, height = max(1, round(size[across] * 2)), max(1, round(size[down] * 2))
    normal = turn(solid.matrix, [side if n == axis else 0 for n in range(3)])
    near = [s for s in solids if math.dist(s.middle, solid.middle) < s.radius + solid.radius + 2]
    inside = lambda point: any(s.contains(point) for s in near)
    ways = []
    for n, pixel in (across, size[across] / width), (down, size[down] / height):
        for way in (-1, 1):
            direction = turn(solid.matrix, [way if i == n else 0 for i in range(3)])
            ways.append((direction, pixel, dot(direction, LIGHT)))
    # Sides away from the light are darker. The game darkens all sides a little by itself.
    facing = 0 if normal[1] > 0.7 else -2 if normal[1] < -0.7 else 0.6 * (normal[0] * -0.7 + normal[2] * -0.7)
    # Things as thin as this lie flat on something and have no edges worth drawing.
    thin = min(size) < 0.3
    pixels = []
    for row in range(height):
        line = []
        for column in range(width):
            local = [0, 0, 0]
            local[axis] = solid.high[axis] if side > 0 else solid.low[axis]
            u, v = (column + 0.5) / width, (row + 0.5) / height
            local[across] = solid.low[across] + size[across] * (u if u_way > 0 else 1 - u)
            local[down] = solid.low[down] + size[down] * (v if v_way > 0 else 1 - v)
            point = step(solid.origin, turn(solid.matrix, local), 1)
            color = base_color(surface, local, lengthwise)
            if surface.endswith("shine"):
                line.append((*color, 255))
                continue
            steps = facing - 1.1 * ((point[0] + point[2] - span[0]) / span[1])
            above = step(point, normal, 0.12)
            if inside(above) or any(inside(step(above, LIGHT, length)) for length in (0.4, 0.8, 1.3)):
                steps -= 1.6
            elif not thin:
                edges = [light for direction, pixel, light in ways if not inside(step(step(point, direction, pixel), normal, -0.1))]
                if edges:
                    steps += 1.2 if max(edges) > 0 and min(edges) > -0.2 else -1.4
            if normal[1] < 0.7 and point[1] - ground < 0.5:
                steps -= 1
            if surface == "waffle":
                # Lines that cross, pressed in by the iron.
                a, b = math.floor(local[across] * 2), math.floor(local[down] * 2)
                steps = steps * 0.6 + (-1.7 if (a + b) % 6 == 0 or (a - b) % 6 == 0 else 0.4)
            elif (row + column) % 2 == 0:
                steps += 0.3
            if surface.startswith(DRINKS) and normal[1] < 0.7:
                # Light shines through a drink, so its sides are hardly in the shade.
                steps = 0.5 * steps + 1.4
            line.append(shift(color, max(-4, min(2, round(steps * (0.4 if glow else 1))))))
        pixels.append(line)
    return pixels


def paint_behind_glass(surface, solid, face, bottom, top, lengthwise):
    """The side of a drink or jam in its bottle or jar: bright at the top left, and with the glass at its edges."""
    (across, u_way), _ = LAYOUT[face]
    size = [b - a for a, b in zip(solid.low, solid.high)]
    width, height = round(size[across] * 2), max(1, round(size[1] * 2))
    pixels = []
    for row in range(height):
        y = solid.high[1] - (row + 0.5) / height * size[1]
        line = []
        for column in range(width):
            u = (column + 0.5) / width
            local = [solid.high[0], y, solid.high[2]]
            local[across] = solid.low[across] + size[across] * (u if u_way > 0 else 1 - u)
            depth = (top - y) / (top - bottom)
            steps = 2.4 - 1.9 * u - 1.9 * depth + (0.3 if (row + column) % 2 == 0 else 0) + (1 if column == 1 and depth < 0.5 else 0)
            line.append(shift(base_color(surface, local, lengthwise), max(-2, min(3, round(steps)))))
        pixels.append([GLASS[0], *line[1:-1], GLASS[1]])
    return pixels


def bake(groups, ground, visible):
    """Paints the visible faces of a model's boxes. Returns the pictures by box and side."""
    boxes = [(surface, Solid(matrix, origin, low, high), glow, group)
             for group, (matrix, origin, parts) in enumerate(groups) for surface, low, high, glow in parts]
    solids = [solid for _, solid, _, _ in boxes]
    extents = {}
    for surface, solid, _, group in boxes:
        low, high, along = extents.setdefault((group, surface), ([99] * 3, [-99] * 3, []))
        for n in range(3):
            low[n], high[n] = min(low[n], solid.low[n]), max(high[n], solid.high[n])
        for corner_of in range(8):
            point = turn(solid.matrix, [(solid.low, solid.high)[corner_of >> n & 1][n] for n in range(3)])
            along.append(point[0] + point[2] + solid.origin[0] + solid.origin[2])
    pictures = {}
    for index, (surface, solid, glow, group) in enumerate(boxes):
        low, high, along = extents[group, surface]
        size = [b - a for a, b in zip(low, high)]
        span = ((min(along) + max(along)) / 2, max(1.5, (max(along) - min(along)) / 2))
        for face in FACES:
            if (index, face) not in visible:
                continue
            inside = [other for name, other, _, member in boxes if member == group and name.endswith("_glass")]
            if inside and not surface.endswith(("_glass", "shine")) and min(size[0], size[2]) >= 5 and FACES[face][0] != 1:
                bottom, top = inside[0].high[1], max(other.low[1] for other in inside if other.high[0] - other.low[0] > 4)
                pictures[index, face] = paint_behind_glass(surface, solid, face, bottom, top, 0)
            else:
                pictures[index, face] = paint(surface, solid, face, solids, span, 2 if size[2] > 2 * size[0] else 0, ground, glow)
    return pictures


def pack(pictures):
    """Puts the pictures on one square texture. Returns it, and the corner of each picture on it."""
    unique = {}
    for key, pixels in pictures.items():
        unique.setdefault(tuple(map(tuple, pixels)), []).append(key)
    order = sorted(unique, key=lambda pixels: (-len(pixels), -len(pixels[0])))
    size = 16
    while True:
        places, x, y, shelf = {}, 0, 0, 0
        for pixels in order:
            if x + len(pixels[0]) > size:
                x, y, shelf = 0, y + shelf, 0
            places[pixels] = (x, y)
            x, shelf = x + len(pixels[0]), max(shelf, len(pixels))
        if y + shelf <= size and max(len(pixels[0]) for pixels in order) <= size:
            break
        size *= 2
    # The rest is filled up, so that no holes show from far away.
    every = [pixel for pixels in order for line in pixels for pixel in line]
    average = tuple(sum(pixel[n] for pixel in every) // len(every) for n in range(4))
    texture = [[average] * size for _ in range(size)]
    for pixels, (x, y) in places.items():
        for row, line in enumerate(pixels):
            texture[y + row][x:x + len(line)] = line
    return texture, {key: places[pixels] for pixels, keys in unique.items() for key in keys}
