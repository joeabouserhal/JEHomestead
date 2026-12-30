# JEConfections

A cooking mod for Minecraft 26.4.1 on Fabric. Foods are made from vanilla ingredients. Requires JDK 25 to build.

There are 39 foods and ingredients: sandwiches, toasts, potato dishes, dairy, fish and meat meals, soups, pies, sweets, and foods from the Nether and End. Most only restore hunger, about as much as their ingredients. Five also give a short level I effect: Pumpkin Soup (Regeneration), Chocolate Bar (Speed), Glow Berry Muffin (Glowing), Fungus Skewer (Fire Resistance) and Chorus Tart (Slow Falling). Grilled Cactus needs a smoker or campfire, because a furnace turns cactus into green dye.

- Build: `./gradlew build` (jar goes to `build/libs/`)
- Run a dev client: `./gradlew runClient`
- Regenerate recipes, models and translations: `./gradlew runDatagen`
- Test the recipes: `./gradlew runGameTest`
- Photograph served plates: `./gradlew runClientGameTest` (pictures go to `build/run/clientGameTest/screenshots/`)
- Redraw the textures: `python tools/textures.py`
- Rebuild the 3D foods: `python tools/plated_foods.py` (add names, such as `toast`, to rebuild only those)

The plate model is `tools/plate.bbmodel`. After editing it in Blockbench, export it as a Java block model to `src/main/resources/assets/jeconfections/models/block/plate.json`.

After changing items or recipes, run `runDatagen` before `build`.

Plates hold anything edible. Food that comes in a bowl or bottle is placed on its own instead: sneak and use it on a surface, then pick it up with an empty hand.

Foods on plates use the item model `jeconfections:plated/<mod>/<food>`, and placed bowls and jars use `jeconfections:placed/<mod>/<food>`. Their block models are in `src/main/resources/assets/jeconfections/models/block/` and open in Blockbench as Java block models. Rebuilding a food with the script replaces edits made in Blockbench. Foods without such a model show their flat sprite instead.
