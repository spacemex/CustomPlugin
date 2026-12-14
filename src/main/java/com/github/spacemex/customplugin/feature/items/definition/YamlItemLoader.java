package com.github.spacemex.customplugin.feature.items.definition;

import com.github.spacemex.customplugin.api.items.CustomItem;
import com.github.spacemex.customplugin.feature.items.runtime.DefaultCustomItemsService;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class YamlItemLoader {

    private static final List<String> DEFAULT_ITEMS = List.of(
            "mining_token",
            "miners_pickaxe",
            "healing_shard"
    );

    private final JavaPlugin plugin;
    private final DefaultCustomItemsService items;

    private final YamlItemCompiler compiler;
    private final Map<NamespacedKey, CustomItem> activeItems = new LinkedHashMap<>();

    private final Path directory;
    private boolean reloading;

    public YamlItemLoader(JavaPlugin plugin, DefaultCustomItemsService items) {
        this.plugin = Objects.requireNonNull(plugin);
        this.items = Objects.requireNonNull(items);
        this.directory = plugin.getDataFolder().toPath().resolve("items");
        this.compiler = new YamlItemCompiler(items.properties(), items.behaviors(), items.conditions());
    }

    public void loadAll() {
        requireMainThread();

        try {
            initializeDirectory();
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("Failed to initialize item directory: " + e.getMessage());
            return;
        }

        ItemReloadResult result = reload();

        if (!result.isSuccessful()) {
            plugin.getLogger().warning("YAML item loading failed. " + "No definitions were replaced.");
            return;
        }

        plugin.getLogger().info("Loaded " + result.candidateCount() + " YAML custom item(s).");
    }

    public ItemReloadResult validate() {
        return executeReload(false);
    }

    public ItemReloadResult reload() {
        return executeReload(true);
    }

    private ItemReloadResult executeReload(boolean apply) {
        requireMainThread();

        int previousCount = activeItems.size();

        if (reloading) {
            return new ItemReloadResult(false, previousCount, 0, List.of("An item reload is already in progress"));
        }

        reloading = true;

        List<String> errors = new ArrayList<>();
        Map<NamespacedKey, CustomItem> candidates = new LinkedHashMap<>();

        try {
            List<Path> files = discoverFiles();
            Map<NamespacedKey, Path> seen = new LinkedHashMap<>();

            for (Path file : files) {
                try {
                    YamlConfiguration config = new YamlConfiguration();

                    config.load(file.toFile());

                    NamespacedKey id = YamlItemCompiler.readId(config);
                    boolean enabled = YamlItemCompiler.isEnabled(config);
                    Path previous = seen.putIfAbsent(id, file);

                    if (previous != null) {
                        throw new IllegalArgumentException("Duplicate item identifier: " + id + " already defined in " + previous.getFileName());
                    }

                    if (!enabled) {
                        continue;
                    }

                    CustomItem definition = compiler.compile(config);

                    candidates.put(id, definition);
                } catch (IOException | InvalidConfigurationException | RuntimeException e) {
                    errors.add(file.getFileName() + ": " + e.getMessage());
                }
            }

            if (!errors.isEmpty()) {
                return failure(previousCount, candidates.size(), errors);
            }

            items.updateYamlItems(plugin, activeItems, candidates.values(), apply);

            if (apply) {
                activeItems.clear();
                activeItems.putAll(candidates);

                plugin.getLogger().info("Reloaded YAML items: " + previousCount + " -> " + candidates.size());
            }

            return new ItemReloadResult(apply, previousCount, candidates.size(), List.of());
        } catch (IOException | RuntimeException e) {
            errors.add("Item reload failed: " + e.getMessage());
            return failure(previousCount, candidates.size(), errors);
        } finally {
            reloading = false;
        }
    }

    private ItemReloadResult failure(int previousCount, int candidateCount, List<String> errors) {
        for (String error : errors) {
            plugin.getLogger().warning(error);
        }

        return new ItemReloadResult(false, previousCount, candidateCount, errors);
    }

    private void initializeDirectory() throws IOException {
        Files.createDirectories(directory);

        if (!plugin.getConfig().getBoolean("items.install-defaults", true)) {
            return;
        }

        Path marker = directory.resolve(".defaults-v1-installed");

        if (Files.exists(marker)) {
            return;
        }

        if (discoverFiles().isEmpty()) {
            for (String name : DEFAULT_ITEMS) {
                plugin.saveResource("items/" + name + ".yml", false);
            }

            plugin.getLogger().info("Installed " + DEFAULT_ITEMS.size() + " default custom item definition(s).");
        }

        Files.createFile(marker);
    }

    private List<Path> discoverFiles() throws IOException {
        if (!Files.isDirectory(directory)) {
            throw new IOException("Item configuration directory does not exist");
        }

        try (var stream = Files.list(directory)) {
            return stream.filter(Files::isRegularFile).filter(this::isYamlFile).sorted().toList();
        }
    }

    private boolean isYamlFile(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".yml") || name.endsWith(".yaml");
    }

    private void requireMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("YAML items must be loaded on the server thread");
        }
    }
}