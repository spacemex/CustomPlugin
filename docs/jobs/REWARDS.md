# Rewards and milestones

[Jobs guide](README.md) · [Configuration](CONFIGURATION.md) · [Actions](ACTIONS.md) · [API](API.md)

## Built-in reward types

```yaml
rewards:
  money: "5.00"
  items:
    - material: GOLD_NUGGET
      amount: 2
      meta:
        name: "&6Mining Token"
        lore: ["&7Earned through mining"]
        glint: true
  commands:
    - "minecraft:experience add {player} 5 points"
  messages:
    - "&aYou earned a reward!"
    - "&7Your {job} level is {level}."
  permissions:
    - "customplugin.unlocks.advanced_mining"
```

All reward IDs use namespace `customplugin` unless explicitly supplied. Additional registered reward types can be used when they have a YAML deserializer. A rule may grant rewards without XP.

| Reward | YAML value | Java payload |
|---|---|---|
| `money` | Nonnegative decimal, preferably quoted | BigDecimal |
| `items` | Nonempty list of item materials or mappings | ItemRewardData |
| `commands` | Single string or list | TextRewardData |
| `messages` | Single string or list | TextRewardData |
| `permissions` | Single node or list | PermissionRewardData |

### Money

Requires `jobs.rewards.economy.enabled: true`, Vault and a compatible economy provider. Ordinary action XP is floored after applying the global/override multiplier and highest matching permission multiplier. Action money is `(base money + level-up bonus × levels gained) × effective money multiplier`. The legacy Java XP-only rule uses base XP × `money-per-xp`; explicit YAML plans do not automatically receive money-per-XP. Provider fractional digits may cause rounding down. Zero or invalid/nonfinite deposit amounts are skipped. At maximum level, non-XP action rewards remain eligible.

### Items

A reward contains 1–64 stack definitions, each with a quantity up to its maximum stack size. See [item definitions](CONFIGURATION.md#item-definitions) for metadata. Templates are cloned before delivery. Inventory insertion stacks compatible items; excess is dropped at the player's location with the receiving player set as owner and a pickup delay. Dropped items may despawn, be destroyed or be affected by other plugins. This is not persistent mail or guaranteed delivery.

### Commands

Commands run sequentially as server console, not as the player. An optional leading slash is removed. Root command names are validated; unavailable commands or execution failures remain runtime errors. Each text payload allows up to 32 lines of at most 1024 characters and rejects control characters; commands cannot be blank. Immediate nested command-reward execution is suppressed, but delayed loops are not prevented. Treat YAML editing and reload access as privileged: command rewards can execute arbitrary administrator commands.

Only controlled built-in substitutions are used for commands. `{job}` is rejected; use `{job_id}`. PlaceholderAPI substitutions and color processing are not used in commands.

### Messages

Messages use legacy `&` color codes, built-in substitutions, and optional PlaceholderAPI processing. Blank lines are accepted. The same line and length limits apply. A reward message is not proof that another reward succeeded.

### Permissions

Requires Vault and a compatible permissions provider for persistent grants. Up to 32 input nodes are allowed; duplicates are removed, nodes normalized to lowercase, and nodes must be 1–255 characters using alphanumeric, underscore, hyphen and dot-separated segments. Wildcards are rejected. The handler requests a global grant (null world) and skips permissions the player effectively already possesses. Inherited access is not the same as a directly assigned permanent node. Persistence and context behavior depend on the provider. Grants are not revoked on leaving, resetting or removing a job. If revoked externally, ordinary action rewards may grant the permission again.

## Placeholders

| Placeholder | Value |
|---|---|
| `{player}` | Username |
| `{uuid}` | UUID |
| `{job}` | Display name (messages only) |
| `{job_id}` | Namespaced job identifier |
| `{level}` | Current level after award |
| `{previous_level}` | Level before award |
| `{xp}` | Current-level XP after award |
| `{xp_gained}` | Actual XP accepted by progression, zero without an XP award |
| `{levels_gained}` | Total levels gained by this award |
| `{action}` | Action ID, empty when absent; `customplugin:level_milestone` for milestones |
| `{highest_level}` | Highest attained level |
| `{milestone_level}` | Specific milestone level; left unchanged outside milestone context |

Unknown placeholders are preserved. Placeholder substitution is single-pass for built-in values. External placeholders are supported only in messages, when PlaceholderAPI is installed and available; no built-in `%customplugin_...%` expansion is documented by this release.

## Lifetime level milestones

```yaml
level-rewards:
  "10":
    money: "100.00"
  "25":
    items:
      - material: DIAMOND_PICKAXE
        meta:
          name: "&6Milestone Pickaxe"
  "50":
    permissions: "customplugin.jobs.master_miner"
    messages: "&6Unlocked at level {milestone_level}!"
```

`level-rewards` maps levels 2 through the job's max level to nonempty reward mappings. Do not include `xp` as a milestone reward. All crossed milestones are processed in ascending order when normal XP increases the lifetime highest level. `{level}` is the final level after the XP gain, whereas `{milestone_level}` identifies each particular milestone. Milestone money bypasses action multipliers and does not add an extra automatic level-up bonus, but still uses the money handler and requires economy enablement.

Rejoining, resets, administrative level increases, and curve normalization do not cause past milestones to be paid. Administrative increases and normalization also advance highest level, consuming eligibility without payouts. New or modified milestones at or below the player's recorded highest level are not granted retroactively. Direct normal API XP awards can trigger milestones.

Highest level is stored in Jobs schema version 2. This is lifetime-level eligibility, not a ledger of successfully delivered rewards. A failed grant is not automatically retried. The profile is updated in memory before delivery, with asynchronous saves; crashes or external provider failures can lead to missed or repeated rewards. Reward dispatch is not transactional across items, money, commands and permissions.
