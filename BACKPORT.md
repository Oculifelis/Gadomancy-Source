# NeoForge 1.21.1 backport

This folder builds Gadomancy Awakened 0.9.1 for Minecraft 1.21.1 (NeoForge 21.1, Thaumaturge 1.1.0 for 1.21.1,
Curios 9.5). It starts from the 26.1.2 code at commit 4899d22 and keeps its content, data, values, ids and art.

## Cuts and changes

- `LegacyIds` is removed. It moved items, blocks and research from the older `gadomancy` namespace in 26.1.2 worlds,
  and no 1.21.1 world has them.
- The armour disguise craft stores the chosen look in the `gadomancyawakened:disguise` component on the armour piece. An
  armour layer mixin draws the look item in place of the worn piece, instead of swapping the equipment asset. A
  disguise made with a potion of invisibility hides the piece, as before.
- Item models live in `models/item`, since 1.21.1 has no `items/` item definitions. Block items point at their block
  model.
- The Aura Core and the familiar augment runes switch models through item properties (`gadomancyawakened:core_aspect`
  and `gadomancyawakened:augment`) with the same textures as before.
- Remote Jar items are drawn by Thaumaturge's jar item renderer, so they show their essentia in the inventory.
- Recipes use 1.21.1 ingredient objects (`{"item": ...}`, `{"tag": ...}`) and the NeoForge component ingredient.
- Datapack folders stay singular (`recipe`, `loot_table`, `tags/item`, `tags/block`), as 1.21.1 reads them.
- The maze loot modifiers are listed in `data/neoforge/loot_modifiers/global_loot_modifiers.json`, which 1.21.1 needs to
  load them.
- The Ancient Stones built-in pack uses pack format 48.
- The Arcane Dropper keeps its slots in a NeoForge item handler.
- The Arcane Packager exposes its slots through a sided item handler.
- Machines drop their contents in `onRemove`.
- Machines read redstone changes through the 1.21.1 neighbour update.
- Node changes from growing nodes, node outcomes and the Node Stabiliser no longer reset the node's refill timer, since
  Thaumaturge for 1.21.1 works out the refill interval each tick.
- The Arcane Packager screen draws its background in `renderBg`.
- The JEI plugin uses the JEI 19 recipe type API.
- Block entity saving uses compound tags with codecs run against the world's registries.

## 0.9.1 verification

Run `gradlew.bat build runGameTestServer --offline` with the documented local dependencies. The dedicated checks cover machine capabilities, transfer simulation, packager automation, the placed dropper's render shape, item models and loaded recipes. The Gradle client script from 0.9.0 remains available separately.

## 0.9.1 local build

December 3, 2026. Minecraft 1.21.1, NeoForge 21.1.259, Thaumaturge 1.1.0.

- Source commit `ce52309399718326243c3e6e6d88af188753db21`
- Artifact `build/libs/gadomancyawakened-1.21.1-0.9.1.jar`
- SHA-256 `561f4d92ee32fe70334b74d2639766f2fe996b5669f6735af9330c74975740b5`
- `gradlew.bat build runGameTestServer --offline` passed four Gadomancy GameTests and seven Gadomancy startup self-checks.
- The isolated client passed 23 scripted checks. It loaded 58 base recipes, checked models for 36 items and 111 block states, and placed all 16 blocks. A survival player placed the Arcane Packager, packed three diamonds using leather, string and redstone, then opened the package and recovered all three diamonds.
- The JAR passed archive integrity and resource checks. The gameplay checks used the Gradle development runtime. The artifact remains local.
