package com.github.spacemex.customplugin.feature.jobs.definition;

import com.github.spacemex.customplugin.api.jobs.JobsService;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Level;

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
    private final JobsService jobs;
    private final YamlJobCompiler compiler;

    private final Map<String, Permission> ownedPermissions = new LinkedHashMap<>();
    private boolean loaded;

    public YamlJobLoader(JavaPlugin plugin, JobsService jobs) {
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
            NamespacedKey id = new NamespacedKey("customplugin", name);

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
                logFailure(file, e);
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

    private record JobSource(Path file, NamespacedKey id, boolean enabled, YamlConfiguration configuration) {
    }
}