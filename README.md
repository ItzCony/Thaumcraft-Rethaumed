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
> Early development. The mod builds and loads, but most of Thaumcraft is not ported yet: no research,
> no infusion, no casting, no golems. Do not use it in worlds you care about.

## Progress

<!-- progress:start -->
**Overall: 11.8 % ported** (each subsystem weighted by its share of the original code).

| | Subsystem | Progress | Notes |
|---|---|---|---|
| 🚧 | **Core & registries** | `███░░░░░░░` 28% | Mod entry point, deferred registries, data components, chunk attachments, client sync payload, delayed server tasks, Salis Mundus dust triggers, menus, GameTests. Config, network packets and most events still to do. |
| 🚧 | **World blocks & materials** | `██████░░░░` 55% | 56 blocks (ores, stone, greatwood/silverwood, slabs/stairs, metal blocks, amber, paving stones, pillars, vis crystals), 22 item types, recipes, loot tables, tags, 9 languages. |
| 🚧 | **Aspects & aura** | `████████░░` 80% | All 37 aspects, aspect lists as item data, aspect data maps (387 items, 52 entities), recipe-based aspect generation, aura chunks with vis/flux regeneration. Flux effects and scanning missing. |
| 🚧 | **Alchemy & essentia** | `██░░░░░░░░` 25% | Crucible done: boiling over heat sources, dissolving items into aspects, crucible recipes (new thaumcraft:crucible recipe type, 46 recipes), flux spill into the aura, water renderer, sounds. Salis Mundus turns a cauldron into a crucible. Alchemical furnace, jars, tubes and essentia transport still to do. |
| 🚧 | **Arcane crafting & infusion** | `██░░░░░░░░` 15% | Arcane workbench and workbench charger done: vis and crystal costs, GUI, arcane recipes (15 of 73 so far, the rest wait for their items). Vanilla-style shaped/shapeless and smelting recipes done. Infusion altar and infusion recipes still to do. |
| ⬜ | **Research & Thaumonomicon** | `░░░░░░░░░░` 0% | Knowledge, theorycrafting, research table, Thaumonomicon book. |
| 🚧 | **Devices** | `░░░░░░░░░░` 1% | Only the paving stone barrier block entity so far. |
| ⬜ | **Tools, armor & casting** | `░░░░░░░░░░` 0% | Thaumium/void/elemental tools, robes and fortress armor, curios, casting gauntlets and foci. |
| ⬜ | **Golems & seals** | `░░░░░░░░░░` 0% | Golem crafting, AI, seals. |
| ⬜ | **Entities & mobs** | `░░░░░░░░░░` 0% | Wisps, pechs, eldritch mobs, cultists, taint creatures, projectiles. |
| ⬜ | **Worldgen & structures** | `░░░░░░░░░░` 0% | Ore and tree features, magical forests, obelisks, eldritch structures. |
| 🚧 | **Rendering, GUI & FX** | `█░░░░░░░░░` 6% | Block models incl. OBJ crystals and pillars, tint handlers, creative tab, crucible water renderer, arcane workbench GUI. Other block entity renderers, GUIs and particles still to do. |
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
- **Salis Mundus:** turns a cauldron into a crucible and a crafting table into an arcane workbench.
- **Crucible:** boils over a heat source, dissolves items into aspects and crafts 46 alchemy recipes. Leftover
  essentia spills into the aura as flux.
- **Arcane workbench:** crafts vanilla recipes and 15 arcane ones, paid with vis from the chunk aura and with vis
  crystals. The workbench charger lets it draw from the 3x3 chunks around it.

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
