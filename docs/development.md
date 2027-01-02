# Development

Building needs JDK 25.

- Build: `./gradlew build` (jar goes to `build/libs/`)
- Run a dev client: `./gradlew runClient`
- Regenerate recipes, models and translations: `./gradlew runDatagen`
- Test the recipes, blocks and plants: `./gradlew runGameTest`
- Photograph the foods, blocks and plants: `./gradlew runClientGameTest` (pictures go to `build/run/clientGameTest/screenshots/`)
- Also test the photos on a real server: `./gradlew runClientGameTest -Peula=true`. With this you accept the [Minecraft EULA](https://aka.ms/MinecraftEULA)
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
- The icons of saints are made from photos by `tools/icon_art.py`, and `tools/icon_gold.py` gives them all the same gold or silver. They write their textures and models
- Rebuild the 3D foods and their textures: `python tools/plated_foods.py` (add names, such as `toast`, to rebuild only those)

After changing items or recipes, run `runDatagen` before `build`.

Plates and trays hold anything edible. Food that comes in a bowl or bottle is placed on its own instead: sneak and use it on a surface, then pick it up with an empty hand.

Foods on plates and trays use the item model `jehomestead:plated/<mod>/<food>`, and placed bowls and jars use `jehomestead:placed/<mod>/<food>`. Their block models are in `src/main/resources/assets/jehomestead/models/block/` and open in Blockbench as Java block models. Rebuilding a food with the script replaces edits made in Blockbench. Foods without such a model show their flat sprite instead.

To add a plant, add it to the list in `ModPlants.java`, then add its name, biomes and textures (`tools/plant_art.py`).

The buttons and the rows of foods in the README are drawn by `python tools/readme_art.py`.

## Wiki

The website is in `wiki/` and goes online with every push to `main` that changes it. Run `python tools/wiki.py` after changing items, recipes, models or textures: it starts the game for half a minute and writes names, recipes, pictures and models to `wiki/data`. The texts are in `tools/wiki_texts.py`, and new foods show up by themselves.

Each release gets an entry at the top of `wiki/changelog.json`. Its `summary` and its first six `items` are shown in a banner until the reader closes it, and the next version brings the banner back.

Minecraft's own pictures in `wiki/data` are not covered by this mod's license, see `wiki/NOTICE.md`.
