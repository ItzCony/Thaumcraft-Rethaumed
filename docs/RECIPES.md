# Recipe JSON reference

Every recipe of the mod is a file in [`data/thaumcraft/recipe/`](../src/main/resources/data/thaumcraft/recipe). A datapack
or KubeJS can change, remove or add them. The id of a recipe is its file name: `arcanebore.json` is `thaumcraft:arcanebore`.

| Type | Made in | Files |
|---|---|---|
| [`thaumcraft:arcane_shaped`](#arcane_shaped-and-arcane_shapeless) | arcane workbench | 80 |
| [`thaumcraft:arcane_shapeless`](#arcane_shaped-and-arcane_shapeless) | arcane workbench | 9 |
| [`thaumcraft:crucible`](#crucible) | crucible, Thaumatorium | 75 |
| [`thaumcraft:infusion`](#infusion) | infusion altar | 41 |
| [`thaumcraft:infusion_upgrade`](#infusion_upgrade) | infusion altar | 6 |
| [`thaumcraft:infusion_enchantment`](#infusion_enchantment) | infusion altar | 8 |
| [`thaumcraft:infusion_runic`](#infusion_runic) | infusion altar | 3 |
| [`thaumcraft:salis_mundus`, `thaumcraft:triple_meat_treat`](#recipes-without-fields) | crafting table | 2 |

The other files are vanilla types (`minecraft:crafting_shaped`, `crafting_shapeless`, `crafting_dye`, `smelting`).

## Values used by several types

**`research`** (text, optional): what the player must know. Without it anybody can make the recipe.

| Written as | Means |
|---|---|
| `"INFUSION"` | the entry is finished |
| `"INFUSION@2"` | the entry has reached stage 2 |
| `"SEALSTORE&&MINDBIOTHAUMIC"` | both |
| `"ALUMENTUM\|\|INFUSION"` | either |

The keys are in [`data/thaumcraft/thaumcraft/research/`](../src/main/resources/data/thaumcraft/thaumcraft/research).

**Aspects** (`aspects`, `crystals`): an object of aspect and amount, `{"ignis": 10, "terra": 5}`. Amounts are whole numbers from 1 up.

- Primal: `aer` `terra` `ignis` `aqua` `ordo` `perditio`
- Compound: `vacuos` `lux` `motus` `gelum` `vitreus` `metallum` `victus` `mortuus` `potentia` `permutatio` `praecantatio` `auram`
  `alkimia` `vitium` `tenebrae` `alienis` `volatus` `herba` `instrumentum` `fabrico` `machina` `vinculum` `spiritus` `cognitio`
  `sensus` `aversio` `praemunio` `desiderium` `exanimis` `bestia` `humanus`

**Ingredient** (`catalyst`, `central`, `components`, `key`, `ingredients`): an item `"minecraft:feather"`, a tag `"#c:gems/amber"`, a list
of items `["minecraft:flint", "minecraft:clay_ball"]`, or an item with certain data components, such as a vis crystal of one aspect:

```json
{
  "neoforge:ingredient_type": "neoforge:components",
  "items": "thaumcraft:crystal_essence",
  "components": {
    "thaumcraft:aspects": [{"key": "aer", "amount": 1}]
  }
}
```

**`result`**: `{"id": "minecraft:diamond", "count": 2, "components": {}}`. `count` and `components` are optional.

## `arcane_shaped` and `arcane_shapeless`

The vanilla `crafting_shaped` and `crafting_shapeless` (`pattern` and `key`, or `ingredients`; `result`, `group`) with four more fields:

| Field | Type | Default | |
|---|---|---|---|
| `research` | text | none | see above |
| `vis` | whole number, 0 or more | 0 | taken from the aura of the chunk |
| `crystals` | aspects | none | vis crystals in the six slots, so only primal aspects |
| `keep_components` | true/false | false | the result takes over the data components of the first item in the grid |

```json
{
  "type": "thaumcraft:arcane_shaped",
  "research": "ESSENTIASMELTERVOID@1",
  "vis": 200,
  "crystals": {"terra": 1, "ignis": 1},
  "pattern": [
    " A ",
    "VPV",
    " A "
  ],
  "key": {
    "A": "thaumcraft:metal_alchemical",
    "V": "#c:plates/void",
    "P": "thaumcraft:primordial_pearl"
  },
  "result": {"id": "thaumcraft:metal_alchemical_advanced"}
}
```

```json
{
  "type": "thaumcraft:arcane_shapeless",
  "research": "FIRSTSTEPS",
  "vis": 10,
  "ingredients": ["minecraft:activator_rail"],
  "result": {"id": "thaumcraft:activator_rail"}
}
```

## `crucible`

| Field | Type | Default | |
|---|---|---|---|
| `research` | text | none | see above |
| `catalyst` | ingredient | required | the item thrown in; one is used up |
| `aspects` | aspects | required | what the water must contain and loses |
| `result` | item | required | |
| `group` | text | none | |

If several recipes fit the same catalyst, the one that needs the most essentia wins.

```json
{
  "type": "thaumcraft:crucible",
  "research": "ALUMENTUM",
  "catalyst": "#minecraft:coals",
  "aspects": {"potentia": 10, "ignis": 10, "perditio": 5},
  "result": {"id": "thaumcraft:alumentum"}
}
```

## `infusion`

| Field | Type | Default | |
|---|---|---|---|
| `research` | text | none | see above |
| `instability` | whole number | 0 | the recipes of the mod use 0 to 8 |
| `aspects` | aspects | required | essentia drawn from jars |
| `central` | ingredient | required | on the pedestal under the matrix |
| `components` | list of ingredients, at least one | required | one per pedestal around it, in any order; name an item twice to need two |
| `result` | item | required | replaces the central item |

```json
{
  "type": "thaumcraft:infusion",
  "research": "ARCANEBORE",
  "instability": 4,
  "aspects": {"potentia": 25, "terra": 25, "machina": 100, "vacuos": 25, "motus": 25},
  "central": "thaumcraft:turret_basic",
  "components": [
    "thaumcraft:plank_greatwood",
    "thaumcraft:plank_greatwood",
    "thaumcraft:mechanism_complex",
    "#c:plates/brass",
    "minecraft:diamond_pickaxe",
    "minecraft:diamond_shovel",
    "thaumcraft:morphic_resonator",
    "thaumcraft:rare_earth"
  ],
  "result": {"id": "thaumcraft:turret_bore"}
}
```

## `infusion_upgrade`

Keeps the central item, with its enchantments and damage, and only changes its data components. The fields are those of `infusion`, with
`adds` in place of `result`: `"namespace:component": value` sets a component and `"!namespace:component": {}` removes one.

```json
{
  "type": "thaumcraft:infusion_upgrade",
  "research": "FORTRESSMASK",
  "instability": 5,
  "aspects": {"sensus": 40, "auram": 20, "praemunio": 20},
  "central": "thaumcraft:fortress_helm",
  "components": ["minecraft:slime_ball", "thaumcraft:goggles"],
  "adds": {"thaumcraft:goggles": {}}
}
```

## `infusion_enchantment`

Raises an infusion enchantment by one level.

| Field | Type | |
|---|---|---|
| `enchantment` | text | `collector`, `destructive`, `burrowing`, `sounding`, `refining`, `arcing`, `essence` or `lamplight` |
| `aspects` | aspects | the price of level I on an item without other infusion enchantments |
| `central` | ingredient | only what the Thaumonomicon shows; every tool or weapon that can carry the enchantment is accepted |
| `components` | list of ingredients | as in `infusion` |

Fixed in the code: the research (`INFUSIONENCHANTMENT`), an instability of 4, the highest level, which items fit, and the price:
the aspects times (new level + 0.33 for each other infusion enchantment on the item).

```json
{
  "type": "thaumcraft:infusion_enchantment",
  "enchantment": "arcing",
  "aspects": {"potentia": 40, "aer": 60},
  "central": "minecraft:wooden_sword",
  "components": ["minecraft:enchanted_book", "minecraft:redstone_block"]
}
```

## `infusion_runic`

Raises the runic shielding of any armor or bauble by one.

| Field | Type | Default | |
|---|---|---|---|
| `research` | text | none | see above |
| `central` | ingredient | required | only what the Thaumonomicon shows |
| `components` | list of ingredients | required | the last one is needed once more for each level the item already has |
| `charge` | whole number | 0 | leave it out. With 1 or more the recipe is only a picture for the book of what that level costs |

Fixed in the code, for an item with `n` levels: an instability of 5 + n/2, and 20 + 20 × 2ⁿ `praemunio` with half as much
`vitreus` and `potentia`.

```json
{
  "type": "thaumcraft:infusion_runic",
  "research": "RUNICSHIELDING",
  "central": "thaumcraft:ring_mundane",
  "components": ["thaumcraft:salis_mundus", "#c:gems/amber"]
}
```

## Recipes without fields

`{"type": "thaumcraft:salis_mundus"}` and `{"type": "thaumcraft:triple_meat_treat"}` only switch on a recipe whose rules are in the code
(three different vis crystals; three different meat nuggets). They can be removed and replaced by a recipe of another type.

What Salis Mundus does to blocks in the world (bookshelf, crafting table, cauldron, infusion altar, Thaumatorium, infernal furnace,
golem press) is not a recipe. It is in `ModDustTriggers.java`.

## KubeJS

`event.custom` takes the JSON of any type above. Put the script into `kubejs/server_scripts/` and run `/reload`.

```js
ServerEvents.recipes(event => {
  // remove
  event.remove({ id: 'thaumcraft:alumentum' })

  // change: remove the recipe and add it again under the same id, so that the Thaumonomicon still finds it
  event.remove({ id: 'thaumcraft:arcanebore' })
  event.custom({
    type: 'thaumcraft:infusion',
    research: 'ARCANEBORE',
    instability: 2,
    aspects: { terra: 50, machina: 50 },
    central: 'thaumcraft:turret_basic',
    components: ['thaumcraft:mechanism_complex', '#c:plates/brass', 'minecraft:diamond_pickaxe', 'minecraft:diamond_shovel'],
    result: { id: 'thaumcraft:turret_bore' }
  }).id('thaumcraft:arcanebore')

  // add
  event.custom({
    type: 'thaumcraft:crucible',
    research: 'UNLOCKALCHEMY@1',
    catalyst: 'minecraft:gravel',
    aspects: { terra: 5, perditio: 5 },
    result: { id: 'minecraft:flint', count: 2 }
  }).id('kubejs:flint_from_gravel')
})
```

In a datapack the same change is a file `data/thaumcraft/recipe/arcanebore.json`, which replaces the one of the mod.

## Good to know

- The Thaumonomicon shows a recipe only where a research entry names its id in `recipes`. Changed recipes with an old id appear by
  themselves. New ones work without it, but only JEI shows them, once the player has their research.
- Items without aspects of their own get them computed from their recipes, so a changed recipe can change the aspects of its result.
