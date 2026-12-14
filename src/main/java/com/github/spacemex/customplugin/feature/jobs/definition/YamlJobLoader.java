package com.github.spacemex.customplugin.feature.jobs.definition;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.feature.jobs.runtime.DefaultJobsService;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Level;

import static com.github.spacemex.customplugin.CustomPlugin.PLUGIN_ID;

public final class YamlJobLoader {

    private static final List<String> DEFAULT_JOBS = List.of(
            "excavator",
            "farmer",
            "fisherman",
            "hunter",
            "lumberjack",
            "miner",
            "rancher"
    );

    private final JavaPlugin plugin;
    private final DefaultJobsService jobs;
    private final YamlJobCompiler compiler;

    private final Map<String, Permission> ownedPermissions = new LinkedHashMap<>();
    private final Map<NamespacedKey, Job> activeJobs = new LinkedHashMap<>();

    private boolean reloading;
    private boolean loaded;

    public YamlJobLoader(JavaPlugin plugin, DefaultJobsService jobs) {
        this.plugin = Objects.requireNonNull(plugin);
        this.jobs = Objects.requireNonNull(jobs);
        this.compiler = new YamlJobCompiler(jobs);
    }

    public void loadAll() {
        requireMainThread();

        if (loaded) {
            throw new IllegalStateException("YAML jobs have already been loaded");
        }

        loaded = true;

        Path directory = plugin.getDataFolder().toPath().resolve("jobs");

        try {
            initializeDirectory(directory);

            List<Path> files = discoverFiles(directory);
            Map<NamespacedKey, List<JobSource>> sources = readSources(files);

            int registered = 0;

            for (var entry : sources.entrySet()) {
                NamespacedKey id = entry.getKey();
                List<JobSource> candidates = entry.getValue();

                if (candidates.size() > 1) {
                    String names = String.join(", ", candidates.stream()
                            .map(source -> source.file().getFileName().toString()).toList());
                    plugin.getLogger().warning("Duplicate job ID " + id + " in files: " + names
                            + ". Skipping all duplicates.");
                    continue;
                }

                JobSource source = candidates.getFirst();

                if (!source.enabled()) {
                    continue;
                }

                if (loadJob(source)) {
                    registered++;
                }
            }

            plugin.getLogger().info("Loaded " + registered + " YAML job(s) from " + files.size() + " definition file(s).");
            plugin.getLogger().info("Total registered jobs: " + jobs.getJobs().size());

        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load YAML job directory", e);
        }
    }

    private void initializeDirectory(Path directory) throws IOException {
        Files.createDirectories(directory);

        boolean installDefaults = plugin.getConfig()
                .getBoolean("jobs.install-defaults", plugin.getConfig().getBoolean("jobs.enable-builtin", true));

        if (!installDefaults) {
            return;
        }

        Path marker = directory.resolve(".defaults-v1-installed");

        if (Files.exists(marker)) {
            return;
        }

        var existing = readSources(discoverFiles(directory));

        int installed = 0;

        for (String name : DEFAULT_JOBS) {
            NamespacedKey id = new NamespacedKey(PLUGIN_ID, name);

            if (existing.containsKey(id)) {
                continue;
            }

            Path target = directory.resolve(name + ".yml");

            if (Files.exists(target)) {
                plugin.getLogger().warning("Skipping default job " + id + ": file already exists: " + target.getFileName());
                continue;
            }

            plugin.saveResource("jobs/" + name + ".yml", false);

            installed++;
        }

        Files.createFile(marker);
        plugin.getLogger().info("Installed " + installed + " default job definition(s).");
    }

    private List<Path> discoverFiles(Path directory) throws IOException {
        try (var stream = Files.list(directory)) {
            return stream.filter(Files::isRegularFile).filter(this::isYamlFile).sorted().toList();
        }
    }

    private boolean isYamlFile(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".yml") || name.endsWith(".yaml");
    }

    private Map<NamespacedKey, List<JobSource>> readSources(List<Path> files) {
        return readSources(files, null);
    }

    private Map<NamespacedKey, List<JobSource>> readSources(List<Path> files, List<String> errors) {
        Map<NamespacedKey, List<JobSource>> sources = new LinkedHashMap<>();

        for (Path file : files) {
            try {
                YamlConfiguration config = new YamlConfiguration();

                config.load(file.toFile());

                NamespacedKey id = YamlJobCompiler.readId(config);
                boolean enabled = YamlJobCompiler.isEnabled(config);
                JobSource source = new JobSource(file, id, enabled, config);

                sources.computeIfAbsent(id, ignored -> new ArrayList<>()).add(source);

            } catch (IOException | InvalidConfigurationException | RuntimeException e) {
                if (errors == null) {
                    logFailure(file, e);
                } else {
                    errors.add(file.getFileName() + ": " + e.getMessage());
                }
            }
        }

        return sources;
    }

    private boolean loadJob(JobSource source) {
        try {
            if (jobs.isRegistered(source.id())) {
                throw new IllegalArgumentException("Job identifier is already registered: " + source.id());
            }

            CompiledJobDefinition definition = compiler.compile(source.configuration());
            definition.register(plugin, jobs);

            try {
                registerPermission(definition);
            } catch (RuntimeException e) {
                jobs.unregisterJob(plugin, definition.job().id());
                throw e;
            }

            activeJobs.put(definition.job().id(), definition.job());

            plugin.getLogger().info("Loaded YAML job " + source.id() + " from " + source.file().getFileName());

            return true;

        } catch (RuntimeException e) {
            logFailure(source.file(), e);
            return false;
        }
    }

    private void registerPermission(CompiledJobDefinition definition) {
        var job = definition.job();
        var pluginManager = plugin.getServer().getPluginManager();

        Permission existing = pluginManager.getPermission(job.permission());

        if (existing != null) {
            return;
        }

        Permission permission = new Permission(job.permission(),
                "Allows access to " + job.displayName(), definition.permissionDefault());

        pluginManager.addPermission(permission);

        ownedPermissions.put(permission.getName(), permission);
    }

    public void shutdown() {
        requireMainThread();

        var pluginManager = plugin.getServer().getPluginManager();

        for (Permission permission : ownedPermissions.values()) {
            if (pluginManager.getPermission(permission.getName()) == permission) {
                pluginManager.removePermission(permission);
            }
        }

        activeJobs.clear();
        ownedPermissions.clear();

        plugin.getServer().getOnlinePlayers().forEach(Player::recalculatePermissions);
    }

    private void logFailure(Path file, Exception exception) {
        plugin.getLogger().log(Level.WARNING, "Failed to load job file " + file.getFileName() + ": "
                + exception.getMessage(), exception);
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("YAML jobs must be loaded on the server thread");
        }
    }

    public JobReloadResult validate() {
        return executeReload(false);
    }

    public JobReloadResult reload() {
        return executeReload(true);
    }

    private JobReloadResult executeReload(boolean apply) {

        requireMainThread();

        int previousCount = activeJobs.size();

        if (!loaded || reloading) {
            return new JobReloadResult(
                    false,
                    previousCount,
                    0,
                    List.of("Job loader is not ready.")
            );
        }

        reloading = true;

        int candidateCount = 0;

        try {
            PreparedReload prepared = prepareReload();
            candidateCount = prepared.definitions().size();

            if (!prepared.errors().isEmpty()) {
                return new JobReloadResult(false, previousCount, candidateCount, prepared.errors());
            }

            if (!apply) {
                return new JobReloadResult(false, previousCount, candidateCount, List.of());
            }

            commitReload(prepared);

            plugin.getLogger().info("Reloaded YAML jobs: " + previousCount + " -> " + candidateCount);

            return new JobReloadResult(true, previousCount, candidateCount, List.of());

        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to process YAML job reload", e);
            return new JobReloadResult(false, previousCount, candidateCount, List.of("Reload failed: " + e.getMessage()));

        } finally {
            reloading = false;
        }
    }

    private PreparedReload prepareReload() throws IOException {
        Path directory = plugin.getDataFolder().toPath().resolve("jobs");

        if (!Files.isDirectory(directory)) {
            throw new IOException("Jobs directory does not exist");
        }

        List<String> errors = new ArrayList<>();
        List<CompiledJobDefinition> definitions = new ArrayList<>();
        List<Path> files = discoverFiles(directory);

        var sources = readSources(files, errors);

        for (var entry : activeJobs.entrySet()) {
            Job registered = jobs.getJob(entry.getKey()).orElse(null);

            if (registered != entry.getValue()) {
                errors.add("Existing registration changed: " + entry.getKey());
            }
        }

        for (var entry : sources.entrySet()) {
            NamespacedKey id = entry.getKey();
            List<JobSource> candidates = entry.getValue();

            if (candidates.size() > 1) {
                String names = String.join(", ", candidates.stream()
                        .map(source -> source.file().getFileName().toString()).toList());

                errors.add("Duplicate job ID " + id + " in files: " + names);

                continue;
            }

            JobSource source = candidates.getFirst();

            if (!source.enabled()) {
                continue;
            }

            try {
                if (jobs.isRegistered(id) && !activeJobs.containsKey(id)) {
                    throw new IllegalArgumentException("Job identifier already registered: " + id);
                }

                CompiledJobDefinition definition = compiler.compile(source.configuration());

                definitions.add(definition);

            } catch (RuntimeException e) {
                errors.add(source.file().getFileName() + ": " + e.getMessage());
            }
        }

        Map<String, PermissionDefault> permissions = preparePermissions(definitions, errors);

        return new PreparedReload(definitions, permissions, errors);
    }

    private Map<String, PermissionDefault> preparePermissions(List<CompiledJobDefinition> definitions, List<String> errors) {
        Map<String, PermissionDefault> requested = new LinkedHashMap<>();

        for (var definition : definitions) {
            String name = definition.job().permission();
            PermissionDefault desired = definition.permissionDefault();
            PermissionDefault previous = requested.putIfAbsent(name, desired);

            if (previous != null && previous != desired) {
                errors.add("Conflicting permission defaults for " + name);
            }
        }

        Set<String> externalJobPermissions = new HashSet<>();

        for (Job job : jobs.getJobs()) {
            if (!activeJobs.containsKey(job.id())) {
                externalJobPermissions.add(job.permission());
            }
        }

        var manager = plugin.getServer().getPluginManager();

        for (var entry : requested.entrySet()) {
            String name = entry.getKey();
            PermissionDefault desired = entry.getValue();
            Permission registered = manager.getPermission(name);

            boolean owned = registered != null && ownedPermissions.get(name) == registered;

            if (registered != null && !owned) {
                if (registered.getDefault() != desired) {
                    errors.add("Permission " + name + " is externally registered with default "
                            + registered.getDefault() + ", but YAML requests " + desired);
                }
            }

            if (externalJobPermissions.contains(name)) {
                if (registered == null || registered.getDefault() != desired) {
                    errors.add("Cannot modify permission used by " + "a programmatic job: " + name);
                }
            }
        }

        return requested;
    }

    private void commitReload(PreparedReload prepared) {
        var manager = plugin.getServer().getPluginManager();
        Map<Permission, PermissionDefault> oldDefaults = new IdentityHashMap<>();
        Map<String, Permission> addedPermissions = new LinkedHashMap<>();
        Map<NamespacedKey, Job> nextJobs = new LinkedHashMap<>();

        for (var definition : prepared.definitions()) {
            nextJobs.put(definition.job().id(), definition.job());
        }

        try {
            for (var entry : prepared.permissions().entrySet()) {
                String name = entry.getKey();
                PermissionDefault desired = entry.getValue();
                Permission registered = manager.getPermission(name);

                if (registered == null) {
                    Permission permission = new Permission(name, "Allows access to a configured job", desired);

                    addedPermissions.put(name, permission);
                    manager.addPermission(permission);

                    continue;
                }

                if (ownedPermissions.get(name) == registered) {
                    if (registered.getDefault() != desired) {
                        oldDefaults.put(registered, registered.getDefault());
                        registered.setDefault(desired);
                    }

                } else if (registered.getDefault() != desired) {
                    throw new IllegalStateException("Permission changed during reload: " + name);
                }
            }

            jobs.replaceYamlJobs(plugin, activeJobs, prepared.definitions());

        } catch (RuntimeException e) {
            rollbackPermissions(oldDefaults, addedPermissions, e);
            throw e;
        }

        ownedPermissions.putAll(addedPermissions);

        activeJobs.clear();
        activeJobs.putAll(nextJobs);
    }

    private void rollbackPermissions(Map<Permission, PermissionDefault> oldDefaults, Map<String, Permission> addedPermissions,
                                     RuntimeException cause) {
        var manager = plugin.getServer().getPluginManager();

        for (var entry : oldDefaults.entrySet()) {
            try {
                Permission permission = entry.getKey();
                if (manager.getPermission(permission.getName()) == permission) {
                    permission.setDefault(entry.getValue());
                }

            } catch (RuntimeException e) {
                cause.addSuppressed(e);
            }
        }

        for (Permission permission : addedPermissions.values()) {
            try {
                if (manager.getPermission(permission.getName()) == permission) {
                    manager.removePermission(permission);
                }

            } catch (RuntimeException e) {
                cause.addSuppressed(e);
            }
        }

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            try {
                player.recalculatePermissions();

            } catch (RuntimeException e) {
                cause.addSuppressed(e);
            }
        }

        if (cause.getSuppressed().length > 0) {
            plugin.getLogger().severe(
                    "Permission rollback encountered errors. " + "Inspect the reload exception " + "and restart if necessary.");
        }
    }

    private record PreparedReload(List<CompiledJobDefinition> definitions, Map<String, PermissionDefault> permissions,
                                  List<String> errors) {
        private PreparedReload {
            definitions = List.copyOf(definitions);
            permissions = Map.copyOf(permissions);
            errors = List.copyOf(errors);
        }
    }

    private record JobSource(Path file, NamespacedKey id, boolean enabled, YamlConfiguration configuration) {
    }
}