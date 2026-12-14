# Jobs configuration

[Jobs guide](README.md) · [Actions and conditions](ACTIONS.md) · [Rewards](REWARDS.md)

## Complete example

Save as `plugins/CustomPlugin/jobs/master_miner.yml`:

```yaml
id: "customplugin:master_miner"
enabled: true
display-name: "Master Miner"
description: "Earn rewards by mining natural ores."
icon:
  material: DIAMOND_PICKAXE
  meta:
    name: "&6Master Miner"
    lore:
      - "&7An advanced mining profession."
    glint: true
permission: customplugin.jobs.master_miner
permission-default: false
progression:
  max-level: 100
  experience-curve:
    type: LINEAR
    base: 150
level-rewards:
  "10":
    money: "100.00"
    messages: "&aReached level {milestone_level}!"
actions:
  - type: block_break
    conditions:
      player-placed: false
      material: [DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE]
    xp: 50
    rewards:
      money: "5.00"
  - type: block_break
    conditions:
      player-placed: false
      material: STONE
    xp: 1
```

| Root field | Required? | Meaning |
|---|---|---|
| `id` | Yes | Unique namespaced ID, at most 255 characters |
| `enabled` | No | Boolean, default true |
| `display-name` | Yes | Nonblank display name |
| `description` | Yes | Nonblank description |
| `icon` | Yes | Item material or item mapping |
| `permission` | Yes | Lowercase permission node (`a-z`, digits, `_`, `.`, `-`) |
| `permission-default` | No | Boolean, default false |
| `progression` | Yes | Maximum level and curve |
| `level-rewards` | No | Mapping of levels 2 through max to nonempty rewards |
| `actions` | Yes | Nonempty list of rules |

Unknown properties are rejected. Use lowercase namespaced IDs, and use `customplugin:` or omit the namespace for built-ins. Quote namespaced mapping keys and monetary decimals. Disabled definitions are checked for identifying fields rather than fully compiled.

## Item definitions

Simple: `icon: HAY_BLOCK` (the Bukkit material for hay bales). A material must be a valid non-air item; many block materials are valid inventory items too.

Advanced:

```yaml
icon:
  material: DIAMOND_PICKAXE
  amount: 1
  meta:
    name: "&6&lMiner"
    lore: ["&7Special edition"]
    unbreakable: true
    glint: true
    damage: 0
    item-model: "customplugin:miner_icon"
    custom-model-data: 1001
    enchantments:
      "minecraft:efficiency": 5
    flags: [HIDE_ATTRIBUTES]
```

| Field | Accepted value |
|---|---|
| `material` | Bukkit material name |
| `amount` | Whole number 1 to the item's maximum stack size; default 1; icons are normalized to one item |
| `meta.name` | Nonblank string, legacy `&` color codes |
| `meta.lore` | List of strings, including empty lines |
| `meta.unbreakable`, `meta.glint` | Boolean |
| `meta.damage` | Nonnegative integer for damageable items |
| `meta.item-model` | Namespaced model key |
| `meta.custom-model-data` | Integer exactly representable as a float; stored in the modern float component |
| `meta.enchantments` | Mapping of registered enchantment IDs to levels 1 through standard max |
| `meta.flags` | List of Bukkit ItemFlag names |

Custom models need a matching client resource pack. Specialized metadata (potions, skull textures, etc.) is not exposed by this parser. Custom names override the dynamic GUI name; configured lore is preserved and progression lore appended. The same item syntax applies to item rewards.

## Progression

`max-level` is a positive integer, up to 10,000 for YAML jobs. `experience-curve` requires a `type` and its parameters. Short curve names are case-insensitive; full IDs must be valid namespaced keys.

| Type | Parameters | XP needed at current level L |
|---|---|---|
| `CONSTANT` | `base` | base |
| `LINEAR` | `base` | base × L |
| `QUADRATIC` | `base` | base × L² |
| `EXPONENTIAL` | `base`, `growth` (≥1) | ceil(base × growth^(L−1)) |
| `CUSTOM_TABLE` | `requirements` list | Entry at index L−1 |

Base and table values must be positive whole numbers; the table length must equal `max-level - 1`. Curves are precomputed and checked for overflow. At maximum level the requirement is zero. Excess XP carries across levels; ordinary XP gains stop at the cap. Reloading a curve can normalize stored XP when a profile is loaded/accessed; earned levels are preserved even if the new cap is lower. Normalization is not a reward event. Back up progression before changing curves.

## Global config.yml

| Key | Default | Purpose |
|---|---|---|
| `jobs.default-limit` | 1 | Active membership slots for ordinary players |
| `jobs.install-defaults` | true | One-time installation of seven bundled jobs |
| `jobs.notifications.experience` | true | Action-bar experience notification |
| `jobs.notifications.level-up` | true | Level-up chat notification |
| `jobs.notifications.level-up-sound` | true | Level-up sound |
| `jobs.rewards.experience-multiplier` | 1.0 | Base action XP multiplier |
| `jobs.rewards.economy.enabled` | false | Enable Vault monetary rewards |
| `jobs.rewards.economy.money-per-xp` | 0.10 | Legacy Java XP-rule money only |
| `jobs.rewards.economy.multiplier` | 1.0 | Action money multiplier |
| `jobs.rewards.economy.level-up-bonus` | 5.0 | Per-level bonus in action pipeline |
| `jobs.rewards.permission-bonuses` | VIP/Premium/Elite entries | Highest matching multiplier independently for XP and money |
| `jobs.rewards.overrides` | [] | Ordered job/action overrides |
| `anti-exploit.mobs.allow-unknown` | true | Permit untracked mob spawn reasons |
| `anti-exploit.mobs.blocked-spawn-reasons` | See below | Reasons rejected by eligibility conditions |
| `database.type` | SQLITE | SQLITE, MYSQL or MARIADB |
| `database.mysql.url` | server-specific | JDBC URL |
| `database.mysql.username` / `password` | server-specific | Credentials |
| `database.mysql.pool-size` | 4 | Remote connection pool size |
| `database.autosave-interval` | 30 | Save interval in seconds |

Default blocked spawn reasons: `SPAWNER`, `SPAWNER_EGG`, `TRIAL_SPAWNER`, `CUSTOM`, `COMMAND`, `SLIME_SPLIT`, `NETHER_PORTAL`. Eligibility is applied when a matching condition is configured, not to every possible entity action automatically.

Default permission bonus nodes: `customplugin.jobs.bonus.vip` (1.25 XP / 1.5 money), `customplugin.jobs.bonus.premium` (1.5 / 2), `customplugin.jobs.bonus.elite` (2 / 3). The highest applicable multiplier for each category is used, not the sum or product of tiers. Explicitly manage these nodes in the permission provider.

```yaml
jobs:
  rewards:
    overrides:
      - job: "customplugin:miner"
        experience-multiplier: 1.25
      - action: "customplugin:block_break"
        money-multiplier: 0.5
```

Overrides may match a job, an action, both, or neither; later matching values replace earlier values field by field. Supported fields: `experience-multiplier`, `money-multiplier`, `money-per-xp`, `level-up-bonus`.

## Permissions and job limits

- `customplugin.command.jobs`: default true.
- Each YAML job uses its own declared permission; `permission-default` controls its registered default.
- `customplugin.jobs.limit.<nonnegative integer>`: highest granted numeric limit replaces the configured default.
- `customplugin.jobs.limit.unlimited`: unlimited jobs.
- Operators and holders of `customplugin.*` explicitly bypass job access and job limits in `JobPermissions`. This wildcard is not a general automatic grant of every admin child node; admin checks use the actual admin permissions.
- Administration: see [commands](README.md#administration).

## Storage and backups

SQLite uses `plugins/CustomPlugin/database.db`. Remote storage uses the configured MariaDB JDBC driver and JDBC URL. Keep credentials private. The schema uses `customplugin_schema_versions` and `customplugin_player_jobs`; version 2 adds `highest_level`. Existing version 1 rows initialize highest level from current level. Back up the database and player data before upgrades. Do not run an older schema-1 plugin on the upgraded database without a compatible backup. The database is saved asynchronously; a crash can lose unsaved progress. Multiple servers sharing storage are not guaranteed safe concurrent writers. Biome discoveries are in Minecraft player PDC, not SQL.
