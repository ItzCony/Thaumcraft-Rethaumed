<p align="center">
  <img src="docs/progress.svg" alt="Thaumcraft — Rethaumed: port progress" width="960">
</p>

# Thaumcraft — Rethaumed

An unofficial, work-in-progress port of **Thaumcraft 6.1.BETA26** (Minecraft 1.12.2, Forge) by Azanor to
**Minecraft 26.1.2** on **NeoForge**.

The goal is a faithful port of the original gameplay, not a reimagining: same aspects, same numbers, same
recipes. Bugs of 1.12 are fixed where the old code clearly meant something else. Where 1.12 mechanics no longer
exist, they are rebuilt with the closest modern equivalent:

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
> In development. Nearly all of Thaumcraft is ported; it has been tested by machine, in single player, in an opened world and on a dedicated server with two players, but nobody has played it from start to end yet.
> Do not use it in worlds you care about.

## Progress

<!-- progress:start -->
**Overall: 99.2 % ported** (each subsystem weighted by its share of the original code).

| | Subsystem | Progress | Notes |
|---|---|---|---|
| ✅ | **Core & registries** | `██████████` 100% | Mod entry point, deferred registries, data components, chunk attachments, player knowledge, sync payloads, delayed server tasks, Salis Mundus dust triggers, menus, config file with the original options and a screen for them, the /thaumcraft command, research events for other mods, GameTests. All events of 1.12 are gone through. Runs on a dedicated server, also over a restart. |
| 🚧 | **World blocks & materials** | `██████████` 99% | 85 world and material blocks (ores, stone, greatwood/silverwood, slabs/stairs, metal blocks, amber, paving stones, pillars, vis crystals, magical plants, tallow candles, tables, banners), 22 item types, recipes, loot tables, tags, 9 languages without leftover English texts. Amber ore hides curios, porous stone crystals and gems. Vis crystals grow, spread and dissolve with the aura. Purifying fluid and liquid death flow as in 1.12; flux goo dries up, breeds slimes and leaves fibres. The taint spreads over soil, stone and trees while a taint seed lives. |
| 🚧 | **Aspects & aura** | `██████████` 99% | All 37 aspects, aspect lists as item data, aspect data maps (493 items, 72 entities), recipe-based aspect generation, aura chunks with vis/flux regeneration. Scanning with the thaumometer, aspects in item tooltips. Flux pollution shows, and too much flux opens a rift. |
| 🚧 | **Alchemy & essentia** | `██████████` 99% | Crucible (74 recipes, takes water from pipes), nitor in 16 colours, alumentum, three essentia smelteries with GUI, arcane alembic, warded and void jars, phials, labels and jar braces done. All six essentia tubes with suction, venting and the caster's controls, essentia transfusers, bellows, slurry pump, venting port, centrifuge and resonator. Thaumatorium with GUI and mnemonic matrices, essentia mirrors. |
| 🚧 | **Arcane crafting & infusion** | `██████████` 99% | Arcane workbench and charger: vis and crystal costs, GUI, all 74 arcane recipes, arcane pattern crafter. Infusion altar: runic matrix, three kinds of pillars and pedestals, essentia from jars, symmetry, instability, all its visual effects, recipe type with all 56 recipes. Infusion stabilizers with their redstone inlay. Infusion enchantments, each level dearer than the last. Goggles and masks are built into a helmet that stays what it was. Runic shielding raises armor and baubles, each level dearer than the last. |
| 🚧 | **Research & Thaumonomicon** | `██████████` 99% | Player knowledge, observations, research stages and addenda, thaumometer scanning (things, creatures, enchantments, effects and the sky), celestial notes, warp with its events and seven effects, curios, sanity checker, Thaumonomicon with browser, pages, recipes and search, all 148 entries. Recipes are locked behind their research. Research table with theorycrafting: all 33 cards that 1.12 used and 13 of its 14 aids (the last one asked for a block that 1.12 never had). The spiders, the portals of the cult and the guardians in the mist come with the warp. |
| 🚧 | **Devices** | `██████████` 99% | Paving stone barrier, arcane bellows, the brain in a jar, magic and essentia mirrors (also between dimensions), the arcane lamp and the lamps of growth and fertility, arcane levitator, recharge pedestal, vis battery, vis generator, flux condenser with its lattice, hungry chest, infernal furnace with its smelting bonuses, redstone relay, arcane ears, thaumic dioptra, everfull urn, arcane spa and potion sprayer. Void siphon with GUI. |
| 🚧 | **Tools, armor & casting** | `██████████` 99% | Thaumometer scans, shows the aura and the aspects of creatures; caster's gauntlet starts the infusion altar, works the tubes and casts foci for vis from the aura: all of the media (touch, bolt, projectile, cloud, mine, plan, spellbat), scatter and the two splits, with all of the effects (fire, frost, air, earth, flux, break, curse, heal, rift, exchange). The focal manipulator shapes the foci for crystals, levels and vis. Focus pouch and the ring of foci. Loot bags, the wand of a pech, causality collapser and flux sponge. Essentia resonator, the magic hand mirror, items that store vis, the boots of the traveller and the primordial pearl. Tools and armor of thaumium and of void metal, the robes of a thaumaturge and the Goggles of Revealing, with vis discount, warp and what goggles show. Elemental tools, the primal crusher and all eight infusion enchantments of tools and weapons. Thaumium fortress armor with its three masks and the void robes, which take their share of a blow by the rules of 1.12. Baubles have the seven slots and the inventory screen of the mod Baubles built in; all of Thaumcraft are there, with the runic shield. The armor and the blade of the Crimson Cult. The arcane grappler, which reels its shooter in. Bath salts and sanity soap wash warp off. |
| ✅ | **Golems & seals** | `██████████` 100% | Golems of six materials with all of their heads, arms, legs and addons: they walk, roll, climb or fly, follow their owner or stay at home, fight with claws and darts, carry things and gain ranks. All 17 seals with their tasks: collect, store, empty, provide, stock, harvest, butcher, guard, lumberjack, break and use, the advanced ones among them, with areas, filters, priorities, colours, locks and redstone in their window. The golem press, raised with Salis Mundus, builds golems out of the chosen parts and machina. The bell opens the logistics, where golems are sent for anything that provider seals offer. |
| 🚧 | **Entities & mobs** | `██████████` 99% | Thrown alumentum, the ball of a focus, the hovering and the following item, the causality collapser and flux rifts with all of their events, the cloud, the mine and the spellbat of the foci. Creatures of the taint: seeds, tentacles, crawlers, swarms, thaumic slimes, falling crust and the Bottle of Taint. Wisps, fire bats, mind spiders, angry zombies and the pechs with their trade. The Crimson Cult: knights, clerics, the praetor, both portals and their ball lightning. The eldritch: guardians, crabs, the husks they live in, and the bosses warden, construct and giant taintacle. Champions with all of their fourteen kinds, and the creatures that flux taint takes over. The globe of the grappler and the dart of the golems. Golems. The automated crossbows, plain and advanced, and the arcane bore, on foot or in a cart on the arcane activator rail. |
| ✅ | **Worldgen & structures** | `██████████` 100% | Cinnabar, quartz and amber ores and vis crystal clusters generate (overworld, nether, end), also in chunks from before the mod if the config asks for it. Greatwood and silverwood trees grow from saplings and in the wild, with shimmerleaf and cinderpearl. Lesser crimson portals open on bare ground. Magical forests with their big oaks, giant mushrooms, vishrooms and glowing grass, taking the share of the land that 1.12 gave them. Barrows with spawners and a crypt. The eerie and the eldritch biome, which no world has by itself, as in 1.12. The barrow is compared with the old one block for block. The creatures of each biome spawn on their own. |
| 🚧 | **Rendering, GUI & FX** | `██████████` 99% | Block models incl. OBJ crystals and pillars, tint handlers, creative tab, crucible, jar, alembic, pedestal, runic matrix, research table, tube, bellows, centrifuge, brain jar, Thaumatorium, hungry chest, dioptra, pattern crafter, focal manipulator and mirror renderers (with the star fields of the old end portal), arcane workbench, smeltery, Thaumatorium, hand mirror, focal manipulator, golem press, golem logistics, turrets and arcane bore with its beam, research table and Thaumonomicon GUIs, aura gauge, the gauntlet's dial and ring of foci, aspect tags above creatures, 3D structures in the book, researched recipes in JEI, research toasts, the particle engine with the original sheet and the effects of everything ported (sparkles, essentia streams, arcs, bamfs, runes, froth), screen shaders, the star shader of the rifts, mist and vignette of warp, sanity gauge, knowledge gains, the particles and colours of champions and the fibres over tainted creatures. Every renderer, GUI and effect that 1.12 used is there. |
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
  (its leaves refill the aura) with shimmerleaf around it; cinderpearl in deserts.
  Chunks from before the mod can get all of this too, one kind at a time, with the `regen` options of the config.
- **Magical forest:** a biome of the overworld with blue-green leaves, big oaks, greatwoods, silverwoods, giant mushrooms,
  vishrooms next to the trees, and grass that lets motes rise in the dark. Wisps, pechs and witches live there. It takes the
  place of some of the vanilla forests, plains, swamps, hills and taigas, as often as in 1.12 (`biomeMagicalForestWeight`;
  `generateMagicForest` turns it off, `blueBiome` brings the old blue back). Land that is already generated stays as it is.
- **Barrows:** a grassy mound with a skeleton and a zombie spawner inside, and a crypt with urns and a chest under it. Every third
  chest is a trap.
- **Salis Mundus:** crafted from a bowl, flint, redstone and three different vis crystals. It turns a
  bookshelf into the Thaumonomicon, a crafting table into an arcane workbench and a cauldron into a crucible.
- **Crucible:** boils over a heat source, dissolves items into aspects and crafts 61 alchemy recipes. Leftover
  essentia spills into the aura as flux. Pipes can fill it with water.
- **Arcane workbench:** crafts vanilla recipes and 66 arcane ones, paid with vis from the chunk aura and with vis
  crystals. The workbench charger lets it draw from the 3x3 chunks around it.
- **Essentia:** the three smelteries melt items down, alembics on top collect the essentia by aspect, and phials or
  the jars themselves carry it off. Warded and void jars keep their contents and label when broken. Bellows speed a
  smeltery (or a furnace) up, slurry pumps fill more alembics, venting ports catch flux.
- **Tubes:** essentia flows towards the strongest suction, one point at a time; two aspects pulling equally hard make
  a tube vent. Valves (redstone or by hand), filters, restricted, directional and buffer tubes; a caster's gauntlet
  closes arms and turns valves, a resonator tells what is inside. Transfusers carry essentia through the air to jars
  up to 16 blocks away, the centrifuge splits compound aspects.
- **Thaumatorium:** Salis Mundus on two blocks of alchemical metal over a crucible. It draws essentia from tubes and
  brews the recipes chosen in its GUI on its own, without waste; every mnemonic matrix on its sides adds room for two.
- **Mirrors:** what is thrown or piped into a magic mirror comes out of the one it is linked to, even in another
  dimension. Essentia mirrors do the same for devices that draw essentia from jars, and a hand mirror sends items from
  anywhere.
- **Brain in a jar:** eats experience orbs, gives some back on a click, helps enchanting like five bookshelves and
  adds its cards to the research table.
- **Lamps:** the arcane lamp puts invisible lights into the dark places around it. The lamp of growth burns herba to
  make plants grow, the lamp of fertility burns desiderium to pair animals. Redstone turns them off.
- **Levitator:** pushes creatures and items away from its face for a little vis, up to 32 blocks; the button on its back
  sets how far.
- **Stabilizer:** gathers energy, one point a second at the cost of a little flux, and spends it on calming the
  flux rifts within 8 blocks and the failing infusions. Redstone inlay carries the energy to the pedestals, which
  then hold on to their items.
- **Vis battery and generator:** the battery stores vis from a full aura and gives it back when the aura runs low
  or on a redstone signal. The generator turns vis into energy for the machine in front of it.
- **Flux condenser:** with essentia and a lattice on top it takes flux out of the aura. The lattice clogs up and is
  cleaned with a filter.
- **Infernal furnace:** Salis Mundus on a cube of nether brick and obsidian around lava. It smelts what falls in
  without fuel, faster with vis and bellows, and adds nuggets of metal, rare earth or meat. Three kinds of meat
  nugget and sugar make a triple meat treat.
- **Hungry chest:** swallows the items that land on it.
- **Pattern crafter:** crafts one kind of item from the inventory above into the one below, in one of ten patterns.
- **Redstone:** the relay has a knob for the signal it needs and one for the signal it gives. The arcane ears hear
  their note from a note block within 64 blocks.
- **Dioptra:** a landscape of the vis or flux in the 13x13 chunks around it.
- **Everfull urn:** makes water out of vis and pours it into the tanks and cauldrons around it.
- **Liquid death:** a bucket boiled in the crucible. It dissolves what touches it into the crystals of its aspects.
- **Warp cures:** bath salts dissolve in a source of water and make purifying fluid. A bath in it wards off warp for a
  while, longer for those with less permanent warp. Sanity soap washes off temporary warp and maybe a little more.
- **Arcane spa:** keeps the 5x5 blocks above it filled with purifying fluid, out of water and bath salts, or with the
  fluid it holds. Redstone stops it.
- **Potion sprayer:** copies the potion inside out of essentia, up to eight doses, and sprays one on a redstone signal.
- **Vis in items:** the recharge pedestal fills an item with vis from the aura. The boots of the traveller live on it:
  faster steps, higher jumps, whole blocks without jumping and softer falls.
- **Arcane grappler:** shoots a globe on a rope that sticks to whatever it hits and reels you in, for one vis a shot.
  Crouch to let go; it does not save you from the fall.
- **Primordial pearl:** lasts for eight crafts and shrinks on the way. The advanced alchemical construct, and with it
  the void smeltery, needs one. A collapsing flux rift may leave one behind, and some hide in loot bags.
- **Flux rifts:** too much flux tears a crack into the world. It feeds on flux, grows, eats the blocks and creatures it
  touches and gets less stable, with bad surprises. A causality collapser destroys it and leaves void seeds.
- **Taint:** fibres creep from a taint seed over everything within 32 blocks and turn soil, stone and trees into
  taint. Crust falls, geysers breathe out flux and swarms, swollen growths hide crawlers. Kill the seed and the land
  slowly heals. A rift can turn into a giant seed. Two options of the config set how fast and how far it spreads.
- **Flux goo:** flows, dries up into flux and fibres, and now and then a thaumic slime crawls out. A Bottle of Taint
  splashes it about, a bad infusion or warp may leave some too.
- **Wisps:** lights of one aspect that drift through the Nether and zap whoever annoys them, now and then also
  who only passes by. They leave a crystal of their aspect. A flux rift may let one out.
- **Fire bats:** they hang under the ceilings of the Nether, bite, burn and blow themselves up. At Halloween they
  come to the overworld.
- **Angry zombies:** they walk among the others, hit harder and may still have a brain. The giant one grows with every
  hit it takes.
- **Pechs:** foragers, mages and stalkers pick up whatever lies around. Hit one and all of them come for you; give one
  something it values and it trades: throw the dice and see what it has in its pack. They live in magical
  forests.
- **Crimson Cult:** lesser portals open on bare ground and wake up when somebody comes near. Knights fight with swords,
  clerics throw fire and ball lightning (hit it to send it back), and whoever hurts one has all of them against him.
  The greater portal puts up banners and crates, sends twelve waves and then the praetor, who heals those around him.
  All of their armor can be worn. Their book opens the research of the Crimson Rites to a mind that is warped enough.
- **Eldritch creatures:** guardians fade in the distance, bring their own mist, throw dark orbs and scream until you
  wither. A crab without a helm jumps on your head and bites; a husk is a dead knight with such a crab inside. The warden
  hides behind a shield, and when that is gone it goes home and floods the floor with sap. The construct loses its head
  before it dies, and then throws lightning. A giant taintacle takes no more than 35 damage at once. As in 1.12
  only the guardians come by themselves, with the mist of warp; the others have spawn eggs.
- **Champions:** stronger monsters with a name, a colour and particles of their own, in fourteen kinds: bold, spined,
  armored, mighty, grim, warded, warped, undying, fiery, sickly, venomous, vampiric, infested and tainted. They leave
  more experience and a loot bag. The giant taintacle is always one, and now and
  then a zombie, spider, blaze, enderman, skeleton, witch, eldritch crab, taintacle or inhabited zombie, which 1.12
  meant but never got. The data map `thaumcraft:champions` has that list, and `allowChampionMobs` turns it off.
- **Tainted creatures:** an animal or a monster that is about to die of flux taint may live on, covered in fibres, and
  go after the players, axolotls, frogs and hoglins included.
- **Golems:** of wood, iron, clay, brass, thaumium or void metal, with the heads, arms, legs and addons of 1.12, each with
  its good and bad traits. Put one down and it is yours: it guards its home, or follows you when told with the
  golemancer's bell. A dye paints its flag, crouching puts it back in your pocket. Those with an aggression module
  fight, the smart ones learn and gain ranks. Crouch with the bell in hand to see them through walls.
- **Golem logistics:** crouch and click with the bell to see all that your provider seals within 32 blocks offer, search it,
  and have golems bring it to the block you clicked, into its inventory, or to you when you clicked the air.
- **Golem press:** Salis Mundus on a piston that looks up, with iron bars on top and a cauldron, an anvil and a stone table
  around it. Choose a material, head, arms, legs and an addon; it takes the parts from you or from chests that touch
  the press, and machina from a tube or a jar. Break any part of it to get the blocks back.
- **Control seals:** all 17 of them tell golems what to do: collect, store, empty, provide, stock, harvest and replant,
  butcher, guard, fell trees, break blocks and use things like a player. Click one with the bell to set its area, filter,
  options, priority and colour, to lock it to your golems or to let redstone stop it; crouch and click to take it off.
  Only golems with the traits that a seal asks for obey it.
- **Turrets:** the automated crossbow shoots at monsters with the arrows that you give it, or that a dispenser below it holds.
  The advanced one is tougher and lets you choose between animals, monsters, players and friends. Crouch and click to
  take them back.
- **Arcane bore:** give it a pickaxe and a redstone signal, and it digs a round tunnel in front of it with vis from the
  aura; the enchantments of the pickaxe count. It fills a container next to it, or throws all of it out behind. Hit it
  to turn it.
- **Arcane activator rail:** puts turrets and bores in carts to sleep while it has a signal, and does nothing to the cart.
- **Banners:** in 16 colours, on the ground or on a wall. A phial paints its aspect on them, sneaking wipes it off.
- **Void siphon:** makes void seeds from the rifts within 8 blocks, at the cost of their stability. Redstone stops it.
- **Loot:** loot bags, urns and crates in three rarities. Champions and bosses drop them, and
  urns and crates stand in barrows.
- **Infusion altar:** Salis Mundus on the finished structure raises the pillars, a caster's gauntlet starts it. It
  draws essentia from open jars within 12 blocks, then takes the pedestal items one by one. Symmetry, candles and
  skulls keep it stable; below zero things go wrong.
  Essentia streams, arcs and runes look as they did. Recipes so far: the seven vis crystal clusters,
  the brain in a jar, the three mirrors, two lamps, the boots of the traveller,
  the causality collapser, the void siphon, the elemental tools, the infusion enchantments, fortress
  armor with its goggles and masks, the void robes, the baubles, runic shielding, the advanced and
  the greater focus.
- **Research:** pick up a vis crystal and sleep on it, and the dream tells you how to begin. The thaumometer scans blocks,
  items, creatures, enchantments and potion effects for observations, and shows the aspects of the creature in sight. The
  Thaumonomicon spends them on 132 of the 148 original entries, stage by stage, and shows the recipes; drag a structure to
  turn it. Arcane, crucible and infusion recipes and the Salis Mundus tricks need their research.
- **Research table:** scribing tools on a wooden table make one. Pick the aids that stand nearby (bookshelf, enchanting
  table, beacon, crucible, arcane workbench, runic matrix, focal manipulator, glyphed stone, brain in a jar, portals, the crimson ones too),
  draw cards for paper, play them for ink and inspiration, and turn the progress into theories. Every card works as it did, with its items, warp and bonus draws.
- **Sky:** with scribing tools and paper, the thaumometer takes celestial notes on the sun, moon and stars.
- **Warp:** forbidden research, failing infusions and some curios give warp, and warp has its consequences: whispers,
  mist, unnatural hunger, blurred vision, a deadly gaze, skin that burns in the sun and more. Milk does not help. The
  sanity checker shows how bad it is, and gear of void metal makes it worse. The spiders it calls are at first only in
  your head, later real; a crimson portal may open nearby, and eldritch guardians walk in the mist.
- **Curios:** amber ore hides one now and then; use it to learn. Cultists carry the Crimson Rites.
  The other kinds wait for the creatures that drop them.
  Porous stone hides crystals, native clusters and gems, and some zombies still have a brain.
- **Thaumium and void metal:** tools and armor of both. Void metal mends itself and weakens whoever it hits, but it
  warps whoever carries it in the hand or wears it.
- **Elemental tools:** the axe draws in the items around, the pickaxe burns who it hits, the sword lifts you on a
  whirlwind, the shovel lays 3x3 blocks and the hoe tills them or makes plants grow. Sneak with the shovel to see where
  the blocks go; G turns them. The primal crusher is a pickaxe and a shovel in one, and digs up even the taint.
- **Infusion enchantments:** the altar puts them on tools and weapons. Collector brings the drops to you, Destructive
  digs 3x3, Burrowing fells a trunk or a vein from its far end, Sounding shows the ores behind the wall, Refining turns
  ores into native clusters, Arcing hits those nearby as well, Essence Harvester leaves crystals and Lamplighter lights
  the dark. The more of them on one item, the likelier it warps. Ores hide a rare earth now and then.
- **Robes and goggles:** they take a part off the vis that arcane recipes cost. The robes can be dyed, and a cauldron
  washes the dye out. Goggles of Revealing show the essentia in a container, the stability of an infusion, the note of
  a note block or an arcane ear, and flux rifts through walls.
- **Fortress armor and void robes:** both take their share of a blow before armor is counted, as special armor did in
  1.12. The fortress helmet can be infused with goggles and with one of three masks: the grinning devil eases warp, the
  angry ghost may wither who hits you, the sipping fiend may heal you when you hit. The void robes mend themselves, take
  a part off the vis that recipes cost, have goggles in the hood, and bring warp.
- **Baubles:** the seven slots of the mod Baubles are built in: press `B`, or the ring next to the player in the inventory.
  The vis amulet charges what is carried, the verdant charm cures, heals or feeds, the cloudstepper ring jumps in the air,
  the headband turns half of each orb into knowledge, the charm of undying works like a totem and the voidseer's pearl
  trades warp for vis. Goggles fit there too, over a helmet.
- **Runic shielding:** an infusion puts shield points on armor and baubles. They absorb damage and come back for vis from
  the aura; a broken shield waits longer first.
- **Casting:** a gauntlet with a focus in it casts for vis from the aura, less with vis discount. Hold `F` for the ring of
  all foci in the pack, the pouch and on the belt, sneak and press it to take the focus out. The dial shows the vis
  around, and sneaking the numbers. Foci touch, strike as a bolt or fly as a ball that may bounce or seek, linger as a
  cloud, wait as a mine, hunt as a spellbat, scatter or split, and burn, freeze, blow, break, curse or heal; the mages
  of the pechs throw them too. The plan covers many blocks at once: `G` sets how many, `Ctrl` + `G` along which axis.
  A rift opens a tunnel that closes again, and exchange swaps blocks for the one you sneak-click with the gauntlet.
- **Focal manipulator:** put a focus in and build its plan from the caster down: pick a place, then one of the elements
  you know that fits there, and set its numbers on the right. A right click empties a place. It takes crystals, levels
  and a lot of vis from the aura, which a workbench charger on top draws from nine chunks. The more complex the
  plan, the dearer every cast; each focus has its limit, and an element used again costs half as much more.
- **Nitor and alumentum:** nitor in 16 colours heats a crucible; alumentum is a strong fuel and explodes when thrown.
- **Tooltips:** hold shift over an item to see its aspects.
- **Config:** `config/thaumcraft-common.toml` has the original options, among them wuss mode, the density of ores and
  crystals, and switches for the shaders and each kind of world generation. They can be changed in the mod list as well.
- **Command:** operators give, revoke and reset research and set warp with `/thaumcraft` (also `/thaum` and `/tc`);
  `/thaumcraft help` lists it all. `/thaumcraft reload` reads the research files of the data packs again.
- **Just Enough Items:** with [JEI](https://github.com/mezz/JustEnoughItems) installed, its lookup also has the arcane
  workbench, the crucible, infusion and what Salis Mundus transforms, but only what you have researched. Its `+` button
  fills the workbench, crystals included. Point at a structure to see its layers. JEI is optional.
- **For other mods and data packs:** `ResearchEvent` tells of research and knowledge before a player gets it. Tags and data
  maps took the place of the messages between mods: `standard_crops` and `stacked_crops` (what golems harvest),
  `lamp_blacklist`, `portable_hole_blacklist`, `special_mining_result`, `champions`,
  `crafting_warp` (how much warp the making of an item gives).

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

The bauble slots, their inventory screen and its texts are ported from [Baubles](https://github.com/Azanor/Baubles) 1.5.2,
also by Azanor, under [CC BY-NC-SA 3.0](https://creativecommons.org/licenses/by-nc-sa/3.0/). Those parts stay under that license.

The NeoForge project template is provided by the [NeoForged](https://neoforged.net) team.
