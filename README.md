# JEHomestead

A cooking, farming and kitchen mod for Minecraft 26.4.1 on Fabric. Foods are made from vanilla ingredients, wild vegetables and fruit that grows on vanilla's trees. Requires JDK 25 to build.

There are 178 foods, drinks and ingredients: sandwiches, toasts, pizza, tacos, potato dishes, dairy, fish and meat meals, Lebanese dishes, sushi, salads, soups, breads, pastries, cakes, pies, sweets, and foods from the Nether and End. Most only restore hunger, about as much as their ingredients. Five also give a short level I effect: Pumpkin Soup (Regeneration), Chocolate Bar (Speed), Glow Berry Muffin (Glowing), Fungus Skewer (Fire Resistance) and Chorus Tart (Slow Falling). Grilled Cactus needs a smoker or campfire, because a furnace turns cactus into green dye.

**[Wiki](https://joeabouserhal.github.io/JEHomestead/):** every food, plant and piece of furniture, with its recipe and 3D model.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.4.1, and put [Fabric API](https://modrinth.com/mod/fabric-api) in the `mods` folder.
2. Download `jehomestead-<version>.jar` from the [latest release](https://github.com/joeabouserhal/JEHomestead/releases/latest) and put it there too.

On a server, both the server and the players need it. Just Enough Items is optional.

## Guidebook

Craft a book and wheat into a Guidebook, then use it. It shows every recipe, where each vegetable and fruit tree grows and how likely it is there, and what grows in each biome. Click an ingredient to see how to get it. The book opens where you closed it.

It is written from the world's recipes and biome tags, so it also shows what data packs change.

## Advancements

A small tab with thirteen goals leads through the mod. The first one, finding a wild vegetable or its seeds, gives the guidebook.

## Furniture

All furniture is made at the **Furniture Workbench** (an iron ingot and a stick over four planks). It has tabs for tables and chairs, the kitchen, the bakery, and plates and trays. Choose a wood, a piece and, for counters, the top, or for plates the color: it shows a picture and what the piece needs, and takes that from your inventory when you take the piece. Shift-clicking makes as many as possible. In creative mode it is free.

Tables, chairs, counters, sinks, wall cabinets, display cases, wooden plates and trays come in all 13 vanilla woods. Plates, trays, cutting boards and blenders stand on tables and counters.

- **Table:** three planks. Tables of the same wood join in every direction, with legs only at the outer corners.
- **Chair:** two planks. Use one to sit down, and sneak to stand up. Next to a table, a chair turns to it. Chairs side by side join into a bench: sneak while placing to keep them apart. Use wool on a chair for a cushion in its color, and shears to take it off.
- **Plates:** white, white with a rim in 15 colors, glazed in 15 colors, round or square stoneware (terracotta and deepslate), and wood. Three bricks and a dye (or bone meal for white), one block of the stone or one plank make two.
- **Tray:** one plank. Trays of the same wood side by side join into one long tray, with feet only at its ends: sneak while placing to keep them apart. Each one holds a food.
- **Counter:** four planks and two stripped logs make four. Where a row goes around a corner, they join by themselves, like stairs.
- **Stone tops:** all counters and sinks can have a top of stone instead: stone, cobblestone, smooth stone, stone bricks, bricks, granite, diorite and andesite (also polished), polished deepslate or smooth quartz. It costs two of these for four plain counters, in place of the logs, and one more for a sink or a counter with drawers or doors. Counters with the same stone join into one top, whatever their wood.
- **Counter with Drawers:** four planks and a chest. Holds 27 stacks.
- **Counter with Doors:** four planks, a chest and a trapdoor of the same wood. Holds 27 stacks.
- **Sink:** four planks and three iron ingots. It fits into a row of counters. Use a bucket or a glass bottle on it to fill it, as often as you like. A water bucket is emptied into it.
- **Wall Cabinet:** three planks, a chest and a trapdoor of the same wood. Hangs on the side of a block and holds 27 stacks. Rows join around the corners of a room and around pillars.
- **Stove:** six iron ingots and a smoker. It fits into a row of counters and cooks four foods at once, each on its own burner. See [Stove](#stove).
- **Fridge:** six iron ingots, two chests, and a snow block or ice. Two blocks high, holds 54 stacks of anything. It doesn't cool or need power, because food doesn't spoil.
- **Baker's Oven:** four brick blocks, two iron ingots and a furnace. It fits into a row of counters. See [Baking](#baking).
- **Cooking Station:** a stove, a cutting board, two diamonds, four copper blocks and a netherite ingot, made in a crafting table. It fits into a row of counters. See [Cooking station](#cooking-station).
- **Display Case:** three planks and two glass. As high as a counter, with four places on two shelves, each for a stack of food. Point at a place and use food to put it in, or an empty hand to take it out. Cases of the same wood side by side join into one.
- **Cake Stand:** three bricks and a glass. Holds a whole cake or pie, with the same rules as a plate, or up to four small foods of one kind.
- **Bread Basket:** four sticks and two wheat. Holds six small foods or loaves of any kind. An empty hand takes out the last one, or all of them when sneaking.
- **Chest Freezer:** four iron ingots, a chest, and a snow block or ice. Holds 27 stacks of anything. Two side by side join into one with 54, exactly like chests: sneak while placing to keep them apart, and a solid block on top keeps the lid shut.

Hoppers and comparators work with everything that has storage, and with both halves of the fridge. Tables, chairs and counters use vanilla's own textures, so resource packs change them too.

## Storage

Chests come in four more tiers. They have the wood of vanilla's chest with metal edges, join into double chests, and do everything that vanilla's do.

| | Slots | Double chest | Fridge of this tier |
|---|---|---|---|
| **Iron Chest** | 72 | 144 | 108 |
| **Golden Chest** | 108 | 216 | 144 |
| **Diamond Chest** | 162 | 324 | 180 |
| **Netherite Chest** | 216 | 432 | 252 |

No explosion breaks a netherite chest, and its item doesn't burn.

- **Storage upgrades:** four iron ingots, gold ingots or diamonds in the corners and four planks between them. The netherite one has a netherite ingot in the middle, obsidian in the corners and four planks. A chest and the next upgrade also make the next chest in the crafting grid.
- **Upgrading:** sneak and use an upgrade on a chest, fridge, chest freezer, wall cabinet or counter with drawers or doors that is already placed. What is inside stays there, and so do its name and direction. The tiers go in order. Furniture holds as much as a chest of the same tier, and a fridge a bit more. A double chest needs two upgrades. Joined freezers are upgraded one at a time.
- **Upgraded furniture** looks the same from outside, and has handles and edges of metal in its screen. When it is broken, it drops what is inside but keeps its upgrade.
- **Sorting:** the small button at the top right of these screens fills up stacks and puts similar items together. Double chests and joined freezers are sorted as one. Your inventory stays as it is.

What doesn't fit in the window scrolls with the mouse wheel or the bar at the side.

## Windows

Six designs to put in place of glass panes: Grid, Lattice, Gothic, Scalloped, Star and Rose, each in clear glass and in vanilla's 16 colors. They drop when broken, even without Silk Touch.

- **Glass Cutter:** an iron ingot and glass over four planks. Put any glass pane in it and choose a design, with a picture of the finished window next to it. The design stays chosen while it is open, so other colors can follow, and shift-clicking cuts the whole stack.
- **Joining:** windows of the same design become one, in every direction and around corners. The pattern goes on, and only the outside gets a frame. The color of the glass doesn't matter, so colors can be mixed. Gothic windows have their arches at the top.
- **Frames** are dark. Use white dye on a window to turn its whole frame white, or black dye to turn it back.

## Cutting board

Put meat, fish or a vegetable on a cutting board, then use a knife on it. The pieces pop out. Together, they are worth about as much as the whole food. An empty hand takes the food back.

- **Meat:** porkchops give bacon, beef gives patties, chicken gives strips, mutton gives chops and rabbits give legs.
- **Fish:** cod gives fillets and salmon gives slices.
- **Vegetables:** tomatoes, onions and cucumbers give slices, carrots give sticks and potatoes give raw fries.

Raw meat and fish give raw pieces, and cooked ones give cooked pieces.

Data packs can add more with recipes of the type `jehomestead:cutting` (`ingredient` and `result`, like a stonecutter's). Anything in the item tags `jehomestead:knives` or `c:tools/knife` can cut.

## Stove

Four smokers over one fire. Every burner cooks its own stack at the speed of a smoker and has its own place for the finished food, and one piece of fuel heats all four. So a piece of coal cooks up to 32 foods instead of 8. It cooks everything that a smoker does, also from other mods, and gives the same experience. What is cooking lies in pans on top.

Shift-clicking puts each food on a burner of its own. Drag a stack over the burners to spread it. Hoppers put food in from above, spread over the burners, and fuel in from the sides, and take the finished food out below. Comparators show how full it is.

A bell rings when everything on a stove or in a baker's oven is done, or when there is no room for more, and finished food steams until someone takes it. Point at an arrow or at the food in the menu to see how long it takes. A red mark shows what it waits for: fuel, or room for finished food.

## Cooking station

Makes 86 foods at once from what is in your inventory: dishes, and single foods like eggs, toast, rice, steak and bacon. It takes no fuel and no time, so it is expensive: it needs a Stove, a Cutting Board, four blocks of copper, two diamonds and a netherite ingot. Everything can still be made in a crafting table, furnace or smoker.

1. Choose a tab: Breakfast, Sandwiches, Salads and Soups, Main Dishes, Rice and Sushi, Sides, or Meat and Fish. What you have the ingredients for comes first, and the rest is faded.
2. Choose a dish. Below the list are the items that it will take. What is missing is red and has a mark. Point at an ingredient to see what else will do.
3. Click **Make**, or shift-click for up to a full stack, or up to eight of food that doesn't stack.

Whole food is cut and raw food is cooked for you, and the pieces that are left over come back. Food that is ready is always used up first.

Data packs can add more with recipes of the type `jehomestead:cooking`. Each tab has room for 20.

## Baking

Make flour from wheat in the crafting grid, and a Baker's Oven at the Furniture Workbench. It takes the ingredients straight from your inventory.

1. Choose a recipe in one of the four tabs: Bread, Pastries, Cakes and Pies.
2. Click **Bake**, again for more, or shift-click for up to a full stack, or up to eight of what doesn't stack, like cakes. Up to 64 wait in line. Empty buckets and bottles come back to you.
3. It bakes each batch in 10 seconds on any furnace fuel. Click the food in the window to take back the ingredients of what hasn't started yet.
4. What is done cools on top until you take it out of the menu.

It bakes one kind at a time. Hoppers bring fuel from the sides and take the finished food out below. Comparators show how full it is. Breaking the oven drops everything in it.

**Whole goods:** cakes have seven slices. Pies, pizza, knafeh, banana bread and cornbread have four. Use one on a table, the ground, a plate, a tray or a cake stand to place it. Pumpkin pie can still be eaten from the hand, so sneak to place it. Vanilla's cake is placed as always. Then:

- Use it to eat a slice.
- Use a knife on it to cut off a slice to keep.
- Sneak and use an empty hand to pick it up: whole if it is untouched, and otherwise the slices that are left.

In the crafting grid, a whole good splits into all its slices, without a knife.

Data packs can add more with recipes of the type `jehomestead:baking`: a `tab` (`bread`, `pastries`, `cakes` or `pies`), up to five `ingredients` (each with an `ingredient` and optionally a `count`), a `result`, and optionally a `time` in ticks and `experience`.

## Blender

Put three fruits and a glass bottle in a blender to make a drink in 5 seconds. It needs no fuel, but only starts once all three fruit slots and the bottle slot are filled. Changing the fruit starts over. Shift-clicking fruit spreads it over the three slots.

- **Limonada:** three lemons.
- **Juices:** three oranges, apples, pears, cherries, plums, melon slices, sweet berries or glow berries.
- **Banana Smoothie:** three bananas.
- **Tropical Smoothie:** orange, banana and melon slice.
- **Berry Smoothie:** sweet berries, glow berries and cherries.
- **Orchard Smoothie:** apple, pear and plum.
- **Mixed Fruit Smoothie:** any other three of these fruits.

Hoppers put fruit in from above and bottles in from the sides, and take drinks out below. Comparators show how full it is.

Data packs can add drinks with recipes of the type `jehomestead:blending` (three `ingredients` in any order, a `result`, and optionally `"fallback": true` for a recipe that is only used when no other fits). Only items in the item tag `jehomestead:blendable` fit in the fruit slots.

## Just Enough Items

With JEI installed, the stove is shown with the smoking recipes, and the arrows in its menu open them. The cutting board, the blender, the baker's oven, the cooking station, the glass cutter and the furniture workbench have their own recipe pages. Click the arrow in the blender's menu to see every drink, and the + button on a page to put its fruit and bottle in the blender.

## Plants

These appear only in newly generated land.

- **Vegetables:** tomatoes, lettuce, onions, corn, bell peppers, cucumbers, chickpeas, parsley, eggplants and rice grow wild in small patches. A patch grows in about 1 in 16 chunks where a vegetable is at home, 1 in 40 in similar biomes and 1 in 120 elsewhere. Wild plants drop seeds for farmland. Rice grows in shallow water at the edge of swamps, mangrove swamps and rivers. Plant its seeds on dirt under exactly one block of water. It has to be cooked before it can be eaten.
- **Fruit:** about 1 in 10 oaks, birches, cherry trees, dark oaks, acacias and jungle trees bear apples, pears, cherries, plums, oranges, lemons or bananas (1 in 25 outside their usual biomes). Acacias can bear oranges or lemons. Lemons are at home in windswept savannas, and oranges in the other savannas. Use ripe leaves to pick 1 or 2 fruits. They ripen again in about 20 minutes, as long as the leaves are near a log. Fruit leaves drop saplings that always grow a tree with fruit.

Data packs can change where plants grow with the biome tags `jehomestead:grows_<plant>_common`, `_uncommon` and `_rare` (and `_riverbank`).

To add a plant, add it to the list in `ModPlants.java`, then add its name, biomes and textures (`tools/plant_art.py`).

## Villages and chests

- **Farmers** buy tomatoes, onions, corn, bell peppers and rice. Some sell seeds of one vegetable (level 2) or a fruit sapling (level 4).
- **Butchers** buy raw bacon, beef patties and mutton chops, and sell bacon, hamburgers and full breakfasts.
- **Wandering traders** sometimes sell seeds for an emerald or a fruit sapling for five, which also brings the plants to worlds that are already explored.
- **Chests** in village houses, butchers' and fishers' huts, shipwrecks and jungle temples have a 60 % chance of one extra stack of food or seeds.

Data packs can change the trades with vanilla's `villager_trade` tags, and the chests with the loot tables in `jehomestead:chests/`.

## Development

- Build: `./gradlew build` (jar goes to `build/libs/`)
- Run a dev client: `./gradlew runClient`
- Regenerate recipes, models and translations: `./gradlew runDatagen`
- Test the recipes, blocks and plants: `./gradlew runGameTest`
- Photograph the foods, blocks and plants: `./gradlew runClientGameTest` (pictures go to `build/run/clientGameTest/screenshots/`)
- The blender was modelled in Blockbench: `tools/blender.bbmodel`
- The counters were modelled there too: `tools/counters/`. Export them as `template_<name>.json` and keep the `textures` part that is there now; `runDatagen` makes all woods from them
- So were the sink and the wall cabinets: `tools/kitchen/`. `sink_basin` and `sink_tap` are exported under their own names
- So were the plates, trays and the cutting board: `tools/tableware/`. Their textures are drawn in `tools/tableware_art.py`
- So were the tables, chairs and cushions, and the furniture workbench: `tools/furniture/`. `Furniture.java` lists what the workbench makes and what it costs
- The fridge is in `tools/fridge/` and the chest freezer in `tools/chest_freezer/`. Export each file under its own name, and keep the `textures` and `display` parts that are there now
- The baker's oven, the display case, the cake stand and the bread basket are `bakers_oven.json`, `template_display_case*.json`, `cake_stand.json` and `bread_basket.json` in the same folder as the stove below. Their textures are drawn in `tools/bakery_art.py`
- The cooking station is `cooking_station.json` in the same folder. Its textures are drawn in `tools/cooking_art.py`
- The stove and its pan are `stove.json` and `stove_pan.json` in `src/main/resources/assets/jehomestead/models/block/`. Both open in Blockbench
- Redraw the textures: `python tools/textures.py`
- The windows' patterns and colors are in `tools/window_art.py`. The game makes a texture for every glass and frame from one picture of each pattern (`atlases/blocks.json`)
- Rebuild the 3D foods and their textures: `python tools/plated_foods.py` (add names, such as `toast`, to rebuild only those)

After changing items or recipes, run `runDatagen` before `build`.

Plates and trays hold anything edible. Food that comes in a bowl or bottle is placed on its own instead: sneak and use it on a surface, then pick it up with an empty hand.

Foods on plates and trays use the item model `jehomestead:plated/<mod>/<food>`, and placed bowls and jars use `jehomestead:placed/<mod>/<food>`. Their block models are in `src/main/resources/assets/jehomestead/models/block/` and open in Blockbench as Java block models. Rebuilding a food with the script replaces edits made in Blockbench. Foods without such a model show their flat sprite instead.

### Wiki

The website is in `wiki/` and goes online with every push to `main` that changes it. Run `python tools/wiki.py` after changing items, recipes, models or textures: it starts the game for half a minute and writes names, recipes, pictures and models to `wiki/data`. The texts are in `tools/wiki_texts.py`, and new foods show up by themselves.

Minecraft's own pictures in `wiki/data` are not covered by this mod's license, see `wiki/NOTICE.md`.

## License

[MIT](LICENSE)
