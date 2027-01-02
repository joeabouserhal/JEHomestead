"""The written parts of the web wiki. Everything else comes from the game. Change these together with docs/guide.md."""

CHANGE_TRIM = ('A placed one can still change: use black or white dye, a gold nugget or a copper nugget on it, and the whole piece gets that trim. '
               'Oxidized copper only comes from the cutter.')

# What is special about an entry, by its id. The popup shows it, and the tab "How to" lists those in HOW_TO.
PHOTOS = [
    'Use it on a wall to hang it up. On top of a block, a table or a counter it stands, in the smallest size only.',
    'Use it again to choose one of nine sizes, from 1x1 to 4x2, and a photo from your computer. You can also drop a PNG or JPG file onto the game.',
    'Drag the photo to move it and scroll to zoom. The slider turns it into pixel art, from 64 down to 8 pixels per block.',
    'Only the player who hung it up, or an operator, can change it. Broken frames keep their photo and size.',
]

ABOUT = {
    'install': [
        'Install Fabric Loader 0.20.1 or newer for Minecraft 26.4.1.',
        'Put Fabric API and the JEHomestead jar in your mods folder.',
        'On a server, both the server and the players need the mod. Just Enough Items is optional.',
    ],
    'cooking_station': [
        'Choose a dish, and it takes the ingredients from your inventory. It needs no fuel and no time.',
        'It cuts what is whole and cooks what is raw. Pieces that are left over come back to you.',
        'Shift-click Make for up to a full stack, or up to eight of food that doesn\'t stack.',
        'It is expensive, but never required: a crafting table, a furnace or a smoker makes the same foods.',
    ],
    'bakers_oven': [
        'Choose a recipe and click Bake. It takes the ingredients from your inventory, and empty buckets and bottles come back.',
        'Each batch takes 10 seconds on any furnace fuel. Up to 64 wait in line, all of one kind.',
        'Click the food in the window to take back what hasn\'t started. A bell rings when everything is done.',
        'Hoppers bring fuel from the sides and take the food out below.',
    ],
    'stove': [
        'Four smokers over one fire. Each burner cooks its own stack, and one piece of fuel heats all four.',
        'So a piece of coal cooks up to 32 foods instead of 8. It cooks everything that a smoker does.',
        'Drag a stack over the burners to spread it, or shift-click to use a burner of its own.',
        'It fits into a row of counters. A bell rings when everything is done.',
    ],
    'cutting_board': [
        'Put meat, fish or a vegetable on the board, then use a knife on it. The pieces pop out.',
        'Raw food gives raw pieces, and cooked food gives cooked pieces.',
        'An empty hand takes the food back.',
    ],
    'blender': [
        'Put in three fruits or scoops of ice cream and a glass bottle, and it makes a drink in 5 seconds. It needs no fuel.',
        'Three of the same fruit make juice, and three scoops of the same flavor make a milkshake.',
        'Some mixes of fruit have a name, and any other is a Mixed Fruit Smoothie. With ice cream in the mix it is a Swirl Milkshake.',
        'Hoppers put fruit and scoops in from above and bottles in from the sides, and take drinks out below.',
    ],
    'furniture_workbench': [
        'Choose a wood, a piece and, for counters, the top. It takes what the piece needs from your inventory.',
        'Shift-click to make as many as possible.',
        'Wooden furniture comes in all 13 woods, curtains in every wool color, and lamps in five trims.',
    ],
    'glass_cutter': [
        'Put in panes or blocks of glass, then choose a design and a trim. They stay chosen, so other colors can follow.',
        'Black and white trims are free. Gold and both coppers take a nugget from your inventory for each one.',
        'Shift-click to cut as many as you can. Glass that was cut before can go in again.',
    ],
    'buffs': [
        'Sweets give Haste, for digging faster.',
        'Juices give Speed, Jump Boost or Night Vision, smoothies give Speed and Jump Boost, and milkshakes give Speed and Haste. You can also drink them on a full stomach.',
        'Beef and mutton meals give Strength, and fish meals give Water Breathing.',
        'Other big meals give Absorption, which is two extra hearts. Rabbit gives Jump Boost.',
        'Soups and salads give a few seconds of Regeneration.',
        'Point at a food in any menu to see its buff. Bigger meals give it for longer.',
    ],
    'plate': [
        'Use food on a plate to serve it, and use an empty hand to take it back.',
        'Food in a bowl or a bottle needs no plate: sneak and use it on any surface.',
        'Cakes, pies, loaves and pizza are for sharing. Place one, then use it to eat a slice.',
        'A knife cuts off a slice to keep. In a crafting grid, a whole one splits into all its slices.',
        'To pick up a whole one or what is left of it, sneak and use an empty hand.',
    ],
    'iron_storage_upgrade': [
        'Sneak and use an upgrade on a placed chest, fridge, freezer, pantry, wall cabinet or counter with storage. What is inside stays there.',
        'Iron comes first, then gold, diamond and netherite. A double chest needs two.',
        'Furniture holds as much as a chest of the same tier, and a fridge or a pantry a bit more.',
        'The small button at the top right of the screen sorts what is inside.',
    ],
    'table': [
        'Tables of the same wood join in every direction, with legs only at the outer corners.',
        'Use a carpet on a table for a tablecloth. It covers one block, so a stripe down the middle works too. Shears take it off.',
    ],
    'bar_stool': [
        'A high seat for counters. Use it to sit down, and sneak to stand up. It turns to a counter or table next to it.',
        'Use wool on it for a cushion, and shears to take it off.',
    ],
    'chair': [
        'Use one to sit down, and sneak to stand up. Next to a table, a chair turns to it.',
        'Chairs side by side join into a bench. Sneak while placing to keep them apart.',
        'Use wool on a chair for a cushion, and shears to take it off.',
    ],
    'counter': [
        'Counters with the same top join, also around corners.',
        'The top can be the wood\'s own stripped log or one of 13 stones.',
    ],
    'counter_with_drawers': ['Holds 27 stacks, and more with storage upgrades.'],
    'counter_with_doors': ['Holds 27 stacks, and more with storage upgrades.'],
    'sink': ['Use a bucket or a glass bottle on it to fill it. It never runs dry.', 'It fits into a row of counters.'],
    'wall_cabinet': ['Hangs on the side of a block and holds 27 stacks. Rows join around the corners of a room.'],
    'pantry': ['Two blocks high, and holds 54 stacks. It takes storage upgrades and works with hoppers.'],
    'range_hood': [
        'Hangs in a row with the wall cabinets. Use it to turn its light on or off.',
        'With one up to three blocks above a stove or oven, no smoke rises into the room.',
    ],
    'drinks_rack': ['Hangs on a wall and shows six drinks, jams or honey bottles. Point at a place to fill or empty it.', 'It works with hoppers.'],
    'utensil_rail': ['Hangs on a wall with four hooks, each for any one item. Point at a hook to hang or take something.'],
    'curtain': [
        'Hangs flat against a wall, in front of a window. The same color joins sideways and down.',
        'Use it to open or close the whole curtain. Open ones gather at the two ends.',
    ],
    'icon': ['Use it on a wall to hang it. On top of a block, a table or a counter, it stands and leans back on a small leg.', 'Any planks and any egg will do.'],
    'small_icon': [
        'Up to four fit in one block, on a wall or standing on a surface, in any mix. Each goes where you point.',
        'Use an empty hand on one to take it out again. Any planks and any egg will do.',
    ],
    'picture_frame': PHOTOS,
    'metal_picture_frame': PHOTOS,
    'photos_on_servers': [
        'Only the finished picture is sent, cut and made smaller to fit its frame. The original file, its name and hidden data such as the place stay on your computer.',
        'Everyone on the server who comes near the frame can see the photo.',
        'Photos from players whom you hide or block in the Social Interactions are not shown to you.',
        'Operators can turn new photos off with the game rule jehomestead:photo_uploads.',
        '/jehomestead photos remove <player> removes all photos of a player, also of one who is not there. The server log says who hung up what.',
    ],
    'church_candle': [
        'Up to nine stand in one block. Use more on them to add them.',
        'Light them with flint and steel, and put them out with an empty hand. The more there are, the brighter it gets.',
    ],
    'pendant_lamp': ['Hangs from a ceiling or a chain, as bright as a lantern. Use it to turn it off or on.'],
    'fridge': ['Two blocks high, and holds 54 stacks of anything. It needs no power, because food doesn\'t spoil.'],
    'chest_freezer': ['Holds 27 stacks of anything. Two side by side join into one with 54, like chests.'],
    'display_case': ['Four places for a stack of food each. Point at a place to fill or empty it.', 'Cases of the same wood side by side join into one.'],
    'cake_stand': ['Holds a whole cake or pie, or up to four small foods of one kind.'],
    'bread_basket': ['Holds six small foods or loaves of any kind. An empty hand takes out the last one.'],
    'glazed_plate': ['Use food on a plate to serve it.'],
    'stoneware_plate': ['Use food on a plate to serve it.'],
    'wooden_plate': ['Use food on a plate to serve it.'],
    'tray': ['Holds a food. Trays of the same wood side by side join into one long tray.'],
    'knife': ['Cuts food on a cutting board, and slices off cakes, pies, loaves and pizza.'],
    'grid_window': ['Windows with the same design and trim join in every direction. Only the outside gets a frame.', CHANGE_TRIM],
    'grid_glass': ['Blocks with the same design and trim join in every direction. Only the outer edges get bars.',
                   'They don\'t join with windows. They drop without Silk Touch and color beacon beams.', CHANGE_TRIM],
    'netherite_chest': ['No explosion breaks it, and its item doesn\'t burn.'],
    'grilled_cactus': ['A furnace turns cactus into green dye, so use a smoker, a stove or a campfire.'],
    'rice': ['Has to be cooked before you can eat it.'],
}
ABOUT |= {f'{design}_{shape}': ABOUT[f'grid_{shape}'] for design in ('lattice', 'gothic', 'scalloped', 'star', 'rose') for shape in ('window', 'glass')}

# The tab "How to": a title and the entry that it is about.
HOW_TO = [
    ('Install the mod', 'install'),
    ('Cook at the cooking station', 'cooking_station'),
    ('Bake in the baker\'s oven', 'bakers_oven'),
    ('Use the stove', 'stove'),
    ('Cut food', 'cutting_board'),
    ('Blend drinks', 'blender'),
    ('Choose food for its buff', 'buffs'),
    ('Serve food and share cakes', 'plate'),
    ('Build furniture', 'furniture_workbench'),
    ('Cut windows and glass', 'glass_cutter'),
    ('Upgrade storage', 'iron_storage_upgrade'),
    ('Hang up your own photos', 'picture_frame'),
    ('Share photos on a server', 'photos_on_servers'),
]
