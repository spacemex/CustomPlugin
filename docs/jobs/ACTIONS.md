# Actions and conditions

[Jobs guide](README.md) · [Configuration](CONFIGURATION.md) · [Rewards](REWARDS.md) · [API](API.md)

## Rule syntax and evaluation

```yaml
actions:
  - type: block_break
    conditions:
      material: [DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE]
      player-placed: false
      minimum-job-level: 25
    xp: 50
    rewards:
      money: "5.00"
  - type: block_break
    conditions:
      material: [DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE]
    xp: 0
```

Each rule requires `type` and at least one of `xp` or `rewards`. `conditions` is optional; all configured conditions must pass (AND). A list of accepted materials/IDs in a single condition usually means any listed value. XP is a nonnegative whole number; omitted XP is zero. Rules are grouped by action ID; **only the first matching rule per job and action runs**. An unconditional rule is a fallback and belongs last. A matching rule with zero XP and no rewards stops further matching, allowing explicit exclusions. A player can earn separate rewards in multiple active jobs. Conditions inspect progression before the current award. Unqualified identifiers resolve to `customplugin:`. Unknown or event-incompatible conditions fail compilation.

Built-in dispatch ignores asynchronous events, cancelled events, offline players, non-survival players and unloaded profiles. It requires active membership and job access. Rewards are per event, not automatically multiplied by stack size, damage or output count. The following lists include all 25 actions and 43 conditions at the documented commit.

## Action reference (25)

All short IDs have namespace `customplugin`.

| Action | Event / trigger | Action-specific conditions |
|---|---|---|
| `block_break` | `BlockBreakEvent` | material, material-tag, player-placed, mature-crop, minimum-crop-age |
| `block_place` | `BlockPlaceEvent`, canBuild | placed-material |
| `block_harvest` | `PlayerHarvestBlockEvent` | harvest-material, harvest-minimum-crop-age, harvested-item |
| `block_fertilize` | `BlockFertilizeEvent`, nonempty changed-block list and player | fertilized-material |
| `entity_kill` | `EntityDeathEvent`, credited killer | entity-type, hostile, mob-reward-eligible |
| `entity_damage` | `EntityDamageByEntityEvent`, positive final damage to living entity by player or player projectile | entity-type, minimum-damage, damage-mob-eligible |
| `entity_breed` | `EntityBreedEvent`, player breeder | entity-type, bred-animal |
| `entity_tame` | `EntityTameEvent`, player owner | entity-type |
| `entity_shear` | `PlayerShearEntityEvent` | sheared-sheep |
| `fish_catch` | `PlayerFishEvent`, CAUGHT_FISH state | caught-item, caught-item-present |
| `furnace_extract` | `FurnaceExtractEvent` | smelted-item, minimum-extracted-amount |
| `item_enchant` | `EnchantItemEvent` | enchanted-item, added-enchantment |
| `item_craft` | `CraftItemEvent` (legacy click-based action) | crafted-item |
| `entity_consume` | `PlayerItemConsumeEvent` | consumed-item |
| `item_break` | `PlayerItemBreakEvent` | broken-item |
| `bucket_fill` | `PlayerBucketFillEvent` | bucket-material, bucket-result |
| `bucket_empty` | `PlayerBucketEmptyEvent` | bucket-material, bucket-result |
| `advancement_complete` | `PlayerAdvancementDoneEvent` | advancement |
| `world_change` | `PlayerChangedWorldEvent` | from-world |
| `smith_item` | Verified station result, SMITHING | station-result, minimum-result-amount |
| `anvil_use` | Verified station result, ANVIL | station-result, minimum-result-amount |
| `villager_trade` | Verified merchant result, villager/wandering trader | station-result, minimum-result-amount |
| `craft_take` | Verified station result, CRAFTING | station-result, minimum-result-amount |
| `biome_enter` | Sampled biome change from known previous biome | biome, from-biome, first-discovery |
| `biome_discover` | First sampled discovery | biome, from-biome, first-discovery |

All actions also accept the eight generic conditions below. `entity-type` is compatible with EntityEvent subclasses, not every event referencing an entity. `customplugin:level_milestone` is a reward context ID, not a registered action; use `level-rewards` instead.

## Generic conditions (8)

| Condition | Value | Meaning |
|---|---|---|
| `permission` | String | Player has effective permission |
| `missing-permission` | String | Player lacks effective permission |
| `world` | String/list | Current world name matches |
| `minimum-job-level` | Integer ≥1 | Level at least threshold |
| `maximum-job-level` | Integer ≥1 | Level at most threshold |
| `exact-job-level` | Integer ≥1 | Level equals threshold |
| `main-hand-material` | Item material/list | Current main-hand item matches |
| `main-hand-enchantment` | Enchantment ID/list | Current main-hand item has any listed enchantment |

## Action-specific conditions (35)

### Blocks and buckets (12)

| Condition | Value | Meaning |
|---|---|---|
| `material` | Block material/list | Broken block type |
| `material-tag` | Block tag ID/list | Broken block in any tag; optional `#` prefix (quote in YAML) |
| `player-placed` | Boolean | Match tracked placement status |
| `mature-crop` | Boolean | Ageable crop at maximum age, or not mature when false |
| `minimum-crop-age` | Integer ≥0 | Ageable broken crop age |
| `placed-material` | Block material/list | Placed block type |
| `harvest-material` | Block material/list | Harvested block type |
| `harvest-minimum-crop-age` | Integer ≥0 | Ageable harvested block age |
| `harvested-item` | Item material/list | Any harvested item with positive amount |
| `fertilized-material` | Block material/list | Fertilized source block type |
| `bucket-material` | Item material/list | Bucket material exposed by event |
| `bucket-result` | Item material/list | Event result stack type, if present |

### Entities and fishing (9)

| Condition | Value | Meaning |
|---|---|---|
| `entity-type` | Entity ID/list | Event entity type (registry validated) |
| `hostile` | Boolean | Killed entity implements Enemy |
| `mob-reward-eligible` | Boolean | Killed entity passes configured spawn eligibility |
| `minimum-damage` | Finite decimal ≥0 | Final damage at least threshold |
| `damage-mob-eligible` | Boolean | Living target passes spawn eligibility |
| `bred-animal` | Boolean | Bred entity implements Animals |
| `sheared-sheep` | Boolean | Sheared entity is a Sheep |
| `caught-item` | Item material/list | Caught item stack type |
| `caught-item-present` | Boolean | Caught entity is an item |

### Item and station results (9)

| Condition | Value | Meaning |
|---|---|---|
| `broken-item` | Item material/list | Broken item type |
| `crafted-item` | Item material/list | Recipe result type (legacy crafting event) |
| `consumed-item` | Item material/list | Consumed item type |
| `smelted-item` | Item material/list | Extracted furnace item type |
| `minimum-extracted-amount` | Integer ≥1 | Furnace extraction amount at least threshold |
| `enchanted-item` | Item material/list | Item being enchanted |
| `added-enchantment` | Enchantment ID/list | Any enchantment being added by the event |
| `station-result` | Item material/list | Verified station result type |
| `minimum-result-amount` | Integer ≥1 | Verified result stack size at least threshold |

### Exploration (5)

| Condition | Value | Meaning |
|---|---|---|
| `advancement` | Namespaced ID/list | Completed advancement ID |
| `from-world` | String/list | Previous world name |
| `biome` | Namespaced ID/list | Observed biome ID |
| `from-biome` | Namespaced ID/list | Previous observed biome, if known |
| `first-discovery` | Boolean | Match first recorded discovery |

Material filters use Bukkit material names, e.g. `HAY_BLOCK`, not `HAY_BALE`. Item filters reject air and non-item materials. Entity and enchantment keys resolve via Bukkit registries; biome and advancement keys are syntax-checked, not checked for existence. Tags resolve to a snapshot during compilation. Generic main-hand conditions do not track the original projectile weapon or off-hand item.

## Example patterns

```yaml
- type: entity_kill
  conditions:
    entity-type: ["minecraft:zombie", "minecraft:skeleton"]
    mob-reward-eligible: true
  xp: 15
  rewards:
    money: "1.50"
```

```yaml
- type: smith_item
  conditions:
    station-result: NETHERITE_PICKAXE
  xp: 100
```

```yaml
- type: biome_discover
  conditions:
    biome: "minecraft:cherry_grove"
  xp: 150
  rewards:
    messages: "&aRare biome discovered!"
```

## Operational and anti-exploit limitations

- The placed-block tracker is not a complete block history. Existing untracked blocks, direct world edits and transformations can affect classification. Use `player-placed: false` for naturally mined resources; avoid lucrative place/break loops.
- Spawn eligibility only applies when the associated condition is used. Unknown spawn reasons are allowed by default. Damage and player kills can be farmed; configure rewards conservatively.
- Legacy `item_craft` is click-based and may not represent a completed transfer. Prefer `craft_take` for conservative verification. Do not reward both unless intentional.
- Station actions only verify ordinary left-click pickup onto an empty cursor, with a matching output and changed/consumed input on the next tick. Shift-click, hotbar swaps, rapid transactions and closed inventories are skipped. Other plugins' inventory changes can interfere; this is not an authoritative transaction log.
- Biome tracking samples every 20 ticks. Quick visits can be missed. Discovery data is global per player across jobs and persists in player PDC; initial observations of new biomes count even without an active exploration job. Discovery rewards are not retroactive. Biome entry can be repeated, and first entry can also trigger discovery.
- Brewing attribution is not implemented. Milking has no separate action; verify whether `bucket_fill` with `bucket-result: MILK_BUCKET` works on your server.
- World changes, bucket use, repeated anvil operations, crafting loops, revocable advancements and consumption may be exploitable if configured to pay excessive rewards. No built-in general cooldown or anti-farming guarantee is provided.
