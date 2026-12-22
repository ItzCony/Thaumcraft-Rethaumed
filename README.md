<p align="center">
  <img src="docs/progress.svg" alt="Thaumcraft — Rethaumed: port progress" width="960">
</p>

# Thaumcraft — Rethaumed

An unofficial, work-in-progress port of **Thaumcraft 6.1.BETA26** (Minecraft 1.12.2, Forge) by Azanor to
**Minecraft 26.1.2** on **NeoForge**.

The goal is a faithful port of the original gameplay, not a reimagining: same aspects, same numbers, same
recipes. Where 1.12 mechanics no longer exist, they are rebuilt with the closest modern equivalent:

| 1.12.2 | 26.1.2 |
|---|---|
| block metadata / variants | separate blocks and items (flattening) |
| item NBT tags | data components (`thaumcraft:aspects`, …) |
| `ConfigAspects` hard-coded tables | data maps (`data/thaumcraft/data_maps/…`), overridable by datapacks |
| `OreDictionary` | item and block tags (`c:ingots/thaumium`, …) |
| chunk NBT for aura | chunk data attachments |
| Java recipe registration | JSON recipes |
| `.obj` models with custom loaders | NeoForge OBJ loader |

> [!WARNING]
> Early development. The mod builds and loads, but most of Thaumcraft is not ported yet: no research table,
> no casting, no golems. Do not use it in worlds you care about.

## Progress

<!-- progress:start -->
**Overall: 24.7 % ported** (each subsystem weighted by its share of the original code).

| | Subsystem | Progress | Notes |
|---|---|---|---|
| 🚧 | **Core & registries** | `███░░░░░░░` 33% | Mod entry point, deferred registries, data components, chunk attachments, player knowledge, sync payloads, delayed server tasks, Salis Mundus dust triggers, menus, GameTests. Config and many events still to do. |
| 🚧 | **World blocks & materials** | `██████░░░░` 63% | 75 world and material blocks (ores, stone, greatwood/silverwood, slabs/stairs, metal blocks, amber, paving stones, pillars, vis crystals, magical plants, tallow candles), 22 item types, recipes, loot tables, tags, 9 languages. Vis crystals grow, spread and dissolve with the aura. |
| 🚧 | **Aspects & aura** | `████████░░` 85% | All 37 aspects, aspect lists as item data, aspect data maps (411 items, 52 entities), recipe-based aspect generation, aura chunks with vis/flux regeneration. Scanning with the thaumometer. Flux effects missing. |
| 🚧 | **Alchemy & essentia** | `█████░░░░░` 50% | Crucible (56 recipes), nitor in 16 colours, alumentum, three essentia smelteries with GUI, arcane alembic, warded and void jars, phials, labels and jar braces done. Tubes and essentia transport, bellows, slurry pump, venting port, centrifuge and brain jar still to do. |
| 🚧 | **Arcane crafting & infusion** | `████░░░░░░` 40% | Arcane workbench and charger: vis and crystal costs, GUI, arcane recipes (29 of 73 so far, the rest wait for their items). Infusion altar: runic matrix, three kinds of pillars and pedestals, essentia from jars, symmetry, instability, recipe type with 7 of 56 recipes. Infusion enchantments, runic shielding and stabilizers still to do. |
| 🚧 | **Research & Thaumonomicon** | `████░░░░░░` 39% | Player knowledge, observations, research stages and addenda, thaumometer scanning (things, creatures, enchantments, effects and the sky), celestial notes, warp from research, Thaumonomicon with browser, pages, recipes and search, 49 of 148 entries (the rest wait for their content). Recipes are locked behind their research. Research table, theorycrafting and the effects of warp still to do. |
| 🚧 | **Devices** | `░░░░░░░░░░` 1% | Only the paving stone barrier block entity so far. |
| 🚧 | **Tools, armor & casting** | `░░░░░░░░░░` 2% | Thaumometer scans, shows the aura and the aspects of creatures; caster's gauntlet starts the infusion altar, no casting yet. Thaumium/void/elemental tools, robes and fortress armor, curios, casting gauntlets and foci still to do. |
| ⬜ | **Golems & seals** | `░░░░░░░░░░` 0% | Golem crafting, AI, seals. |
| 🚧 | **Entities & mobs** | `░░░░░░░░░░` 1% | Thrown alumentum done. Wisps, pechs, eldritch mobs, cultists, taint creatures and other projectiles still to do. |
| 🚧 | **Worldgen & structures** | `██░░░░░░░░` 25% | Cinnabar, quartz and amber ores and vis crystal clusters generate (overworld, nether, end). Greatwood and silverwood trees grow from saplings and in the wild, with shimmerleaf and cinderpearl. Magical forests, obelisks and eldritch structures still to do. |
| 🚧 | **Rendering, GUI & FX** | `██░░░░░░░░` 23% | Block models incl. OBJ crystals and pillars, tint handlers, creative tab, crucible, jar, alembic, pedestal and runic matrix renderers, arcane workbench, smeltery and Thaumonomicon GUIs, aura gauge, aspect tags above creatures, 3D structures in the book, research toasts, first particles (nitor, alumentum, infusion, scanning). Other block entity renderers, GUIs and particles still to do. |
<!-- progress:end -->

### What works right now

- **World blocks:** amber, cinnabar and quartz ores, arcane, ancient and eldritch stone, greatwood and silverwood
  (logs, planks, leaves, saplings, stairs, slabs), metal blocks, amber blocks, matrix blocks, paving stones of
  travel and warding (incl. the invisible barrier), infusion pillars, and the seven vis crystal types with their
  original OBJ models.
- **Materials:** ingots, nuggets, native clusters, plates, crystal essence, salis mundus, mechanisms, resonators
  and the other crafting components, with their recipes, smelting, loot tables and tags.
- **Aspects:** all 37 aspects. Every item gets its aspects from the original tables or, as in 1.12, computed
  from its recipes. Tool, armor and enchantment bonuses are included. The table is built on the server and
  synced to players.
- **Aura:** every chunk stores vis, flux and a base value generated from its biome, and regenerates on the
  server tick the same way the 1.12 aura thread did.
- **World generation:** cinnabar, quartz and amber ores and clusters of vis crystals, in newly
  generated chunks. Crystals drop their essence, and grow, spread or dissolve with the aura.
- **Trees and plants:** greatwood (four saplings, some wild ones hide a cave spider nest) and silverwood
  (its leaves refill the aura) with shimmerleaf around it; cinderpearl in deserts. Vishroom waits for the magical forest.
- **Salis Mundus:** crafted from a bowl, flint, redstone and three different vis crystals. It turns a
  bookshelf into the Thaumonomicon, a crafting table into an arcane workbench and a cauldron into a crucible.
- **Crucible:** boils over a heat source, dissolves items into aspects and crafts 56 alchemy recipes. Leftover
  essentia spills into the aura as flux.
- **Arcane workbench:** crafts vanilla recipes and 29 arcane ones, paid with vis from the chunk aura and with vis
  crystals. The workbench charger lets it draw from the 3x3 chunks around it.
- **Essentia:** the three smelteries melt items down, alembics on top collect the essentia by aspect, and phials or
  the jars themselves carry it off. Warded and void jars keep their contents and label when broken. No tubes yet.
- **Infusion altar:** Salis Mundus on the finished structure raises the pillars, a caster's gauntlet starts it. It
  draws essentia from open jars within 12 blocks, then takes the pedestal items one by one. Symmetry, candles and
  skulls keep it stable; below zero things go wrong. Recipes so far: the seven vis crystal clusters.
- **Research:** pick up a vis crystal and sleep on it, and the dream tells you how to begin. The thaumometer scans blocks,
  items, creatures, enchantments and potion effects for observations, and shows the aspects of the creature in sight. The
  Thaumonomicon spends them on 49 of the 148 original entries, stage by stage, and shows the recipes; drag a structure to
  turn it. Arcane, crucible and infusion recipes and the Salis Mundus tricks need their research. Until
  the research table is ported, a theory costs two observations instead.
- **Sky and warp:** with scribing tools and paper, the thaumometer takes celestial notes on the sun, moon and stars.
  Forbidden research and failing infusions give warp; it is counted, but does nothing to the player yet.
- **Nitor and alumentum:** nitor in 16 colours heats a crucible; alumentum is a strong fuel and explodes when thrown.

## Building

Requires **JDK 25**.

```sh
./gradlew build              # mod jar in build/libs/
./gradlew runClient          # start the game with the mod
./gradlew runGameTestServer  # headless server: loads the mod and data packs, runs the game tests, then exits
```

## Updating the progress card

The card above and the table are generated from [`docs/progress.json`](docs/progress.json):

```sh
python3 tools/progress.py
```

## Credits and license

**Thaumcraft** was created by **Azanor**. All original code, textures, models, sounds and text are his work
and remain **All Rights Reserved**. This is an unofficial fan port and is not affiliated with or endorsed by
Azanor. It is not distributed as a release. If you are the rights holder and want it taken down, open an issue
and it will be removed.

The NeoForge project template is provided by the [NeoForged](https://neoforged.net) team.
