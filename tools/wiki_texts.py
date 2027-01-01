"""The written parts of the web wiki. Everything else comes from the game. Change these together with docs/guide.md."""

# What is special about an entry, by its id. The popup shows it, and the tab "How to" lists those in HOW_TO.
ABOUT = {
    'install': [
        'Install Fabric Loader 0.20.1 or newer for Minecraft 26.4.1.',
        'Put Fabric API and the JEHomestead jar in your mods folder.',
        'On a server, both the server and the players need the mod. Just Enough Items is optional.',
        'In the game, craft a Guidebook from a book and wheat. It shows every recipe and where each plant grows.',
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
        'Put in three fruits and a glass bottle, and it makes a drink in 5 seconds. It needs no fuel.',
        'Three of the same fruit make juice. Some mixes have a name, and any other mix is a Mixed Fruit Smoothie.',
        'Hoppers put fruit in from above and bottles in from the sides, and take drinks out below.',
    ],
    'furniture_workbench': [
        'Choose a wood, a piece and, for counters, the top. It takes what the piece needs from your inventory.',
        'Shift-click to make as many as possible.',
        'Tables, chairs, counters, sinks, cabinets, display cases, wooden plates and trays come in all 13 woods.',
    ],
    'glass_cutter': [
        'Put in any glass pane and choose a design. It stays chosen, so other colors can follow.',
        'Shift-click to cut the whole stack.',
    ],
    'buffs': [
        'Sweets give Haste, for digging faster.',
        'Juices give Speed, Jump Boost or Night Vision, and smoothies give Speed and Jump Boost. You can also drink them on a full stomach.',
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
        'Sneak and use an upgrade on a placed chest, fridge, freezer, wall cabinet or counter with storage. What is inside stays there.',
        'Iron comes first, then gold, diamond and netherite. A double chest needs two.',
        'Furniture holds as much as a chest of the same tier, and a fridge a bit more.',
        'The small button at the top right of the screen sorts what is inside.',
    ],
    'table': ['Tables of the same wood join in every direction, with legs only at the outer corners.'],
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
    'guidebook': ['Shows every recipe, and where each plant grows. It opens where you closed it.'],
    'grid_window': ['Windows of the same design join in every direction. Only the outside gets a frame.',
                    'Use white dye on a window for a white frame, and black dye for a dark one.'],
    'netherite_chest': ['No explosion breaks it, and its item doesn\'t burn.'],
    'grilled_cactus': ['A furnace turns cactus into green dye, so use a smoker, a stove or a campfire.'],
    'rice': ['Has to be cooked before you can eat it.'],
}
ABOUT |= {f'{design}_window': ABOUT['grid_window'] for design in ('lattice', 'gothic', 'scalloped', 'star', 'rose')}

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
    ('Cut windows', 'glass_cutter'),
    ('Upgrade storage', 'iron_storage_upgrade'),
]
