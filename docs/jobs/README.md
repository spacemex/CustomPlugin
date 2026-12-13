# Jobs — getting started

[Home](../../README.md) · [Configuration](CONFIGURATION.md) · [Actions](ACTIONS.md) · [Rewards](REWARDS.md) · [Developer API](API.md)

## Installation and first use

1. Install CustomPlugin and start the server. Install Vault and suitable providers if you need economy or permanent permission rewards. PlaceholderAPI is optional.
2. Check `plugins/CustomPlugin/config.yml`. SQLite is the default; monetary rewards are off by default.
3. Open `/jobs` as a player. Choose an available job, join it, and perform qualifying actions in survival mode.
4. Edit job files in `plugins/CustomPlugin/jobs/`, run `/jobs admin validate`, then `/jobs admin reload`.

Bundled jobs: Excavator, Farmer, Fisherman, Hunter, Lumberjack, Miner, Rancher. Defaults are installed once using `.defaults-v1-installed`; editing existing files is supported. Disabling default installation does not disable existing definitions. Both `.yml` and `.yaml` files are recognized. Keep each identifier unique.

## Player commands

All commands use `customplugin.command.jobs` (default true); `/job` is an alias. The following commands are player-only.

| Command | Description |
|---|---|
| `/jobs` or `/jobs gui` | Open the jobs inventory GUI |
| `/jobs help` | Show commands |
| `/jobs list` | List accessible jobs |
| `/jobs join <job>` | Activate a job if permitted and a slot is available |
| `/jobs leave <job>` | Deactivate a job; retain progression |
| `/jobs info <job>` | Show job information and personal progression |
| `/jobs profile` | Show all recorded job progression and active membership |

Use `miner` for `customplugin:miner`, or a complete namespaced identifier for external jobs. XP is current-level XP, not lifetime total. Maximum-level players can still receive action rewards other than XP. A player who loses access to a job cannot earn ordinary action rewards for it, but membership is preserved until they leave. Removing a definition also preserves the stored progression and active membership.

## Administration

Admin commands can be used from console or by permitted players. The root `customplugin.jobs.admin` defaults to operators and grants the following child permissions; individual nodes default to false.

| Command (after `/jobs admin`) | Permission suffix | Purpose |
|---|---|---|
| `info <player>` | `info` | Inspect a profile |
| `xp add <player> <job> <amount>` | `xp` | Add XP through administrative progression |
| `xp remove <player> <job> <amount>` | `xp` | Remove current-level XP (no level loss) |
| `xp set <player> <job> <amount>` | `xp` | Set current-level XP, below the next threshold |
| `level set <player> <job> <level>` | `level` | Set level and clear current XP |
| `join <player> <job>` | `membership` | Force membership, bypass normal limit and access checks |
| `leave <player> <job>` | `membership` | Force leave |
| `reset <player> <job>` | `reset` | Reset current level to 1 and XP to 0; preserve active status and highest level |
| `save` | `save` | Request asynchronous saving |
| `validate` | `validate` | Compile all candidate YAML definitions without applying them |
| `reload` | `reload` | Validate and replace YAML definitions if successful |

Permission prefix: `customplugin.jobs.admin.`. Targets are exact online player names or canonical UUIDs, not arbitrary offline usernames. If a profile has not loaded, retry the command after loading completes. Administrative progression changes do not grant normal rewards or level milestones. `save` requests a save, not a synchronous confirmation of durable storage.

## Reload behavior

Validation and reload are for YAML job definitions, not a full plugin or `config.yml` reload. Restart for changes to startup settings such as database, default job limit and autosave interval. Startup loads valid job files individually; reload rejects the candidate set if a file is invalid or IDs conflict. Programmatic jobs are not replaced by YAML reload. Disabled jobs are skipped; duplicate IDs are rejected even when disabled. Removing a job definition does not delete player data. Removed YAML permission registrations are retained until shutdown.

## Manual release verification

- Start with a backup and inspect startup logs (25 actions, 43 conditions, five reward types, five curves).
- Verify job list, join/leave, permission limits and progression using a non-operator account.
- Verify all configured reward providers, milestone behavior across restarts, database saves and rejected invalid YAML reloads.
- Check representative station and exploration actions and anti-exploit behavior. Verify economy balance before enabling rewards on a public server.

See [configuration](CONFIGURATION.md) and [actions](ACTIONS.md) for limitations and supported syntax.
