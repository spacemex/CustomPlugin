# CustomPlugin

An extensible Minecraft server plugin by Space_Mex. The initial feature is a configurable Jobs framework for server administrators and plugin developers.

## Requirements

- Java 25.
- Spigot API 26.1 target; Paper is supported by the Bukkit-based implementation. Development has been manually exercised on Paper; verify compatibility with your exact server build.
- Optional Vault and a compatible economy or permission provider for money and permission rewards.
- Optional PlaceholderAPI for external placeholders in reward messages.

HikariCP, SQLite JDBC and MariaDB JDBC are declared as server-loaded libraries in `plugin.yml`.

## Build and install

Clone the repository and run `./gradlew shadowJar` (Windows: `gradlew.bat shadowJar`). The current Gradle properties produce `build/libs/CustomPlugin-1.0-Release+26.1.jar`. Copy the plugin JAR to your server's `plugins/` directory and start the server. Back up existing plugin data before upgrades.

The default database is SQLite. Seven bundled jobs are installed once; subsequent edits are preserved. Money rewards are disabled by default.

## Jobs documentation

- [Getting started, player commands and administration](docs/jobs/README.md)
- [Configuration, permissions, item metadata and experience curves](docs/jobs/CONFIGURATION.md)
- [All actions and conditions](docs/jobs/ACTIONS.md)
- [Rewards, placeholders and level milestones](docs/jobs/REWARDS.md)
- [Java developer API and registration modules](docs/jobs/API.md)

## Release scope

The Jobs framework includes YAML jobs, membership limits, persistent progression, five reward types, lifetime level milestones, GUI management, safe YAML reloads, and extensible typed registries. Leaderboards, brewing attribution and comprehensive inventory transaction tracking are outside this initial release. No automated test suite is required by this release plan; manually verify your own server configuration before deployment.

Documentation baseline: [commit 2315300](https://github.com/spacemex/CustomPlugin/tree/2315300d67c1165e084dcbe3e224a7eabae89e2b).
