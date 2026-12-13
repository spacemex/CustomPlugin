# Developer API

[Jobs guide](README.md) · [Configuration](CONFIGURATION.md) · [Actions](ACTIONS.md) · [Rewards](REWARDS.md)

Public API root: `com.github.spacemex.customplugin.api.jobs`. Implementation packages under `feature.jobs` are not the public extension contract.

## Dependency and service lookup

Compile against CustomPlugin's plugin JAR without bundling or shading it into your plugin. For a local Gradle build:

```kotlin
dependencies {
    compileOnly(files("libs/CustomPlugin-1.0-Release+26.1.jar"))
    // Also add the matching Spigot/Paper API to your own build.
}
```

Declare `depend: [CustomPlugin]` in `plugin.yml` for a required integration. A published Maven artifact is not configured in the reviewed build. For optional integrations, use softdepend and isolate classes that link to the API.

```java
import com.github.spacemex.customplugin.api.jobs.JobsService;

JobsService jobs = getServer().getServicesManager().load(JobsService.class);
if (jobs == null) {
    throw new IllegalStateException("CustomPlugin Jobs API unavailable");
}
```

Use all service and registry operations on the server thread. YAML jobs load on the next server tick, so do not assume they exist immediately at startup. Third-party types should be registered during plugin enable, before YAML loading, or followed by a YAML reload. The service is unregistered on shutdown.

## JobsService reference

| Method | Purpose |
|---|---|
| `actions()` | Action type and rule registry |
| `conditions()` | Condition registry |
| `curves()` | Experience curve registry |
| `rewards()` | Reward registry |
| `administration()` | Administrative operations |
| `registerJob(Plugin, Job)` | Register a unique owned job |
| `unregisterJob(Plugin, NamespacedKey)` | Remove owned job and associated rules |
| `unregisterJobs(Plugin)` | Remove owner's jobs |
| `getJob(NamespacedKey)`, `getJobs()`, `isRegistered(NamespacedKey)` | Query registered definitions |
| `getJobLimit(Player)`, `hasUnlimitedJobs(Player)`, `canJoinMoreJobs(Player)` | Membership limit helpers |
| `canAccessJob(Player, Job)`, `getAccessibleJobs(Player)` | Access checks |
| `isProfileLoaded(UUID/Player)`, `requestProfileLoad(UUID)` | Profile availability and async load request |
| `getProfile(UUID/Player)`, `getProgress(UUID, NamespacedKey)` | Immutable profile/progress snapshots; unloaded profile access throws |
| `joinJob(Player, NamespacedKey)` | Returns JoinJobResult |
| `leaveJob(UUID/Player, NamespacedKey)` | Deactivate membership |
| `hasActiveJob(Player, NamespacedKey)`, `getActiveJobCount(Player)` | Membership helpers |
| `awardExperience(Player, NamespacedKey, long)` | Normal XP grant, returns Optional<ExperienceGain> |

`UNLIMITED_JOBS` equals Integer.MAX_VALUE. `JobProgress` contains level, current experience, active flag and lifetime highest level. Profiles contain a player UUID and immutable map of progress by job ID. Use `isProfileLoaded` before reading; `requestProfileLoad` does not block. Reacquire snapshots after changes.

Normal `awardExperience` requires a loaded profile, active membership, job access and positive XP; it does not use the normal gameplay action multiplier/money pipeline. It fires XP and level-up events and can trigger milestones. The built-in action dispatcher separately enforces survival mode. Do not assume arbitrary direct API calls enforce all gameplay restrictions.

## Programmatic job and typed action rule

```java
import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.action.JobActions;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardPlan;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewards;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import java.util.List;
import java.util.Map;

NamespacedKey id = new NamespacedKey(this, "ore_miner");
Job job = new Job(id, "Ore Miner", "Mine diamond ores.",
        Material.DIAMOND_PICKAXE, "myplugin.jobs.ore_miner", 100,
        level -> Math.multiplyExact(150L, level),
        Map.of(10, List.of(JobRewards.money("100.00"))));

jobs.registerJob(this, job);
jobs.actions().registerRewardRule(this, id, JobActions.BLOCK_BREAK,
        (player, event) -> {
            if (event.getBlock().getType() != Material.DIAMOND_ORE) {
                return JobRewardPlan.none();
            }
            return JobRewardPlan.of(50L, JobRewards.money("1.00"));
        });
```

Declare the job permission in your own plugin.yml. This simple illustration does not use placed-block tracking; do not deploy it unchanged as an economy-bearing rule. For data-driven anti-exploit conditions, use a YAML definition or implement your own trustworthy tracking.

`Job` supports Material or ItemStack constructors, optional `Map<Integer,List<JobReward<?>>>` milestones, and an `iconStack()` defensive copy. A legacy `icon()` returns Material. The registry supports one rule per job/action; registration rejects duplicates. A legacy `registerRule` returns XP and applies legacy money policy. Use `registerRewardRule` for explicit rewards.

## Extending registries

Register a custom action using `JobActionType<E>(NamespacedKey, Class<E>)` and `actions().registerAction(owner, type, Function<E, Player>)`. Return null for ineligible events. The optional four-argument overload accepts a post-dispatch Consumer for cleanup. Only synchronous Bukkit events are processed.

Conditions use `JobConditionType<E>` and `JobConditionFactory<E>`: a factory compiles raw YAML values into a `JobCondition<E>` predicate taking a `JobConditionContext` and typed event. The registry checks event class compatibility, including superclasses. Factories should validate configuration and capture immutable state; condition execution is synchronous.

```java
import com.github.spacemex.customplugin.api.jobs.condition.JobConditionType;
import org.bukkit.event.Event;

jobs.conditions().register(this,
        new JobConditionType<>(new NamespacedKey(this, "sneaking"), Event.class),
        value -> {
            if (!(value instanceof Boolean expected)) {
                throw new IllegalArgumentException("Expected boolean");
            }
            return (context, event) -> context.player().isSneaking() == expected;
        });
```

YAML can refer to that condition by its full plugin namespace, e.g. `"myplugin:sneaking": true`.

Curves use `ExperienceCurveFactory` with `(maxLevel, parameters)` returning an `ExperienceCurve`. Register through `curves().register(owner, id, factory)` and compile via `curves().compile(id, maxLevel, parameters)`. Compiled curves validate requirements and precompute the supported range. Avoid side effects in factories.

Reward types use `JobRewardType<T>(id, Class<T>)`, `JobRewardHandler<T>` and `JobRewardDeserializer<T>`. Use immutable payloads or defensively copy mutable data. Example:

```java
import com.github.spacemex.customplugin.api.jobs.reward.JobRewardType;

var notice = new JobRewardType<>(new NamespacedKey(this, "notice"), String.class);
jobs.rewards().register(this, notice,
        (context, message) -> context.player().sendMessage(message),
        raw -> {
            if (!(raw instanceof String text) || text.isBlank()) {
                throw new IllegalArgumentException("Expected a message");
            }
            return text;
        });
```

Use `JobReward.of(notice, "Hello")` in Java, or `"myplugin:notice": "Hello"` in a YAML rewards mapping. Built-in helpers: `JobRewards.money`, `items`, `commands`, `messages`, `permissions`. Reward context exposes previous/current progress, optional ExperienceGain, action ID and optional milestone semantics (`isLevelMilestone`, `milestoneLevel`). Never assume `actionId` is nonnull for an arbitrary context.

## Central annotation registration

All modules are explicitly supplied objects. Use public instance methods returning void and accepting exactly one JobRegistrar. The module class must be public; inherited methods are not discovered. No automatic classpath scan is performed.

```java
import com.github.spacemex.customplugin.api.jobs.registration.*;
import com.github.spacemex.customplugin.api.jobs.curve.ExperienceCurve;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

public final class MyCurves {
    private final Plugin owner;
    public MyCurves(Plugin owner) { this.owner = owner; }

    @RegisterComponent(RegistrationPhase.CURVE)
    public void registerCurve(JobRegistrar registrar) {
        registrar.curve(new NamespacedKey(owner, "fast"),
                (maxLevel, parameters) -> {
                    if (!parameters.isEmpty()) {
                        throw new IllegalArgumentException("No parameters supported");
                    }
                    return level -> Math.multiplyExact(50L, level);
                });
    }
}
```

From your plugin enable method: `JobRegistrar.register(this, jobs, new MyCurves(this));`

The global phase order is ACTION → CONDITION → CURVE → REWARD → JOB → RULE. Within a phase, modules follow supplied order, then method name. Registration methods use `registrar.action`, `condition`, `curve`, `reward`, `job`, `rule`, or `rewardRule` in the appropriate phase. The return value counts successful component registrations, not modules. On failure the registrar attempts reverse-order rollback of successful registrations. External side effects are not rolled back. The original typed APIs remain supported.

## Events

Listen with normal Bukkit event listeners. These are synchronous notifications or custom gameplay events, not cancellable reward transactions.

| Event | Meaning |
|---|---|
| `JobProfileLoadedEvent` | Profile becomes available |
| `JobJoinEvent` | Membership activated |
| `JobLeaveEvent` | Membership deactivated |
| `JobExperienceGainEvent` | Normal XP award committed in memory |
| `JobLevelUpEvent` | One or more levels gained in one award |
| `JobAdministrationEvent` | Administrative progression/membership change |
| `JobStationResultEvent` | Conservatively verified station output |
| `JobBiomeVisitEvent` | Sampled biome visit/discovery |

Normal XP and level events carry ExperienceGain snapshots; level-up events aggregate multiple gained levels. Admin changes emit a separate event, not ordinary reward events. Event notification does not imply SQL persistence. Do not create recursive XP loops in event listeners or reward handlers.

## Administration and lifecycle

`jobs.administration()` exposes `apply(UUID, NamespacedKey, JobAdminOperation, long)`, convenience operations for add/remove/set XP, set level, force join/leave and reset, plus `requestSave()`. Check the JobAdminResult status; PROFILE_LOADING requires retry. Administrative changes do not grant ordinary action or milestone rewards. Highest level is preserved on resets.

Register components with the owning plugin; ownership checks and plugin-disable cleanup remove that owner's components. Existing YAML definitions using a removed provider can become unusable until a valid reload. Do not retain the service or compiled callbacks after plugin disable. Use one authoritative server writer for a player's profile; the database implementation is not a distributed transaction system.

## Source references

For exact signatures, see the [public API source](https://github.com/spacemex/CustomPlugin/tree/2315300d67c1165e084dcbe3e224a7eabae89e2b/src/main/java/com/github/spacemex/customplugin/api/jobs) at the documented commit. The examples above are integration snippets, not a separately compiled sample plugin.
