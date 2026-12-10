package com.github.spacemex.customplugin;

import com.github.spacemex.customplugin.api.jobs.Job;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewards;
import com.github.spacemex.customplugin.command.job.JobCommands;
import com.github.spacemex.customplugin.compat.vault.ChatHook;
import com.github.spacemex.customplugin.compat.vault.EconomyHook;
import com.github.spacemex.customplugin.compat.vault.PermissionHook;
import com.github.spacemex.customplugin.feature.jobs.BuiltinJobActions;
import com.github.spacemex.customplugin.feature.jobs.DefaultJobsService;
import com.github.spacemex.customplugin.feature.jobs.builtin.BuiltinJobs;
import com.github.spacemex.customplugin.feature.jobs.condition.BuiltinJobConditions;
import com.github.spacemex.customplugin.feature.jobs.definition.JobActionCompiler;
import com.github.spacemex.customplugin.feature.jobs.listener.JobNotificationListener;
import com.github.spacemex.customplugin.feature.jobs.protection.MobSpawnTracker;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import com.github.spacemex.customplugin.feature.jobs.reward.BuiltinRewardDeserializers;
import com.github.spacemex.customplugin.feature.jobs.reward.VaultMoneyReward;
import com.github.spacemex.customplugin.feature.jobs.storage.JobRepository;
import com.github.spacemex.customplugin.gui.GuiManager;
import com.github.spacemex.customplugin.storage.DatabaseService;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.Objects;
import java.util.logging.Level;

public final class CustomPlugin extends JavaPlugin {

    private EconomyHook economyHook;
    private PermissionHook permissionHook;
    private ChatHook chatHook;

    private DefaultJobsService jobsService;

    private PlacedBlockTracker placedBlockTracker;
    private MobSpawnTracker mobSpawnTracker;

    private DatabaseService databaseService;

    private BukkitTask profilePollingTask;
    private BukkitTask profileAutosaveTask;

    private GuiManager guiManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        initializeHooks();

        try {
            initializeDatabase();
            initializeJobs();
            initializeGui();
            registerJobListeners();
            registerCommands();
        } catch (SQLException | RuntimeException e) {
            getLogger().log(Level.SEVERE, "Failed to initialize CustomPlugin", e);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        try {
            shutdownGui();
        } finally {
            try {
                shutdownJobs();
            } finally {
                try {
                    shutdownDatabase();
                } catch (Exception e) {
                    getLogger().log(Level.SEVERE, "Failed to close database connection", e);
                }
                economyHook = null;
                permissionHook = null;
                chatHook = null;
            }
        }
    }

    private void initializeHooks() {
        if (!getServer().getPluginManager().isPluginEnabled("Vault")) {
            getLogger().info("Vault unavailable. Vault integrations disabled.");
            return;
        }

        economyHook = new EconomyHook(this);
        permissionHook = new PermissionHook(this);
        chatHook = new ChatHook(this);

        getLogger().info("Vault integration initialized.");
    }

    private void initializeDatabase() throws SQLException {
        databaseService = new DatabaseService(this);

        getLogger().info("Initialized database: " + databaseService.getType());
    }

    private void initializeJobs() throws SQLException {
        JobRepository repository = new JobRepository(databaseService);

        int defaultLimit = getConfig().getInt("jobs.default-limit", 1);

        placedBlockTracker = new PlacedBlockTracker(this);
        mobSpawnTracker = new MobSpawnTracker(this,
                getConfig().getStringList("anti-cheese.mobs.blocked-spawn-reasons"),
                getConfig().getBoolean("anti-cheese.mobs.allow-unknown", true)
        );

        jobsService = new DefaultJobsService(this, defaultLimit, repository);

        registerBuiltinRewards();

        repository.initialize();

        var pluginManager = getServer().getPluginManager();

        pluginManager.registerEvents(placedBlockTracker, this);
        pluginManager.registerEvents(mobSpawnTracker, this);
        pluginManager.registerEvents(jobsService, this);

        BuiltinJobActions.register(this, jobsService.actions(), placedBlockTracker);
        BuiltinJobConditions.register(this, jobsService.conditions(), placedBlockTracker, mobSpawnTracker);
        BuiltinJobs.register(this, jobsService, placedBlockTracker, mobSpawnTracker);

        registerYamlTestJob();

        getServer().getOnlinePlayers().forEach(player -> jobsService.requestProfileLoad(player.getUniqueId()));

        var scheduler = getServer().getScheduler();

        profilePollingTask = scheduler.runTaskTimer(this, jobsService::pollProfiles, 1L, 1L);
        long autosaveInterval = Math.max(1L, getConfig().getLong("database.autosave-interval", 30L) * 20L);
        profileAutosaveTask = scheduler.runTaskTimer(this, jobsService::saveProfiles, autosaveInterval, autosaveInterval);

        getServer().getServicesManager().register(JobsService.class, jobsService, this, ServicePriority.Normal);

        getLogger().info("Registered " + jobsService.getJobs().size() + " job(s).");
        getLogger().info("Registered " + jobsService.actions().getActions().size() + " job action(s).");
        getLogger().info("Registered " + jobsService.rewards().getTypes().size() + " job reward type(s).");
        getLogger().info("Registered " + jobsService.conditions().getTypes().size() + " job condition type(s).");
    }

    private void shutdownJobs() {
        if (profilePollingTask != null) {
            profilePollingTask.cancel();
            profilePollingTask = null;
        }

        if (profileAutosaveTask != null) {
            profileAutosaveTask.cancel();
            profileAutosaveTask = null;
        }

        if (jobsService != null) {
            getServer().getServicesManager().unregister(JobsService.class, jobsService);
            jobsService.shutdown();
            jobsService = null;
        }

        placedBlockTracker = null;
        mobSpawnTracker = null;
    }

    private void shutdownDatabase() throws Exception {
        if (databaseService == null) return;

        databaseService.close();
        databaseService = null;

        getLogger().info("Database connection pool closed.");
    }

    private void registerCommands() {
        JobCommands jobCommands = new JobCommands(jobsService, guiManager);

        var command = Objects.requireNonNull(getCommand("jobs"));

        command.setExecutor(jobCommands);
        command.setTabCompleter(jobCommands);
    }

    private void registerJobListeners() {
        getServer().getPluginManager().registerEvents(
                new JobNotificationListener(this, jobsService),
                this
        );
    }

    private void registerBuiltinRewards() {
        if (getEconomyHook() != null) {

            jobsService.rewards().register(this, JobRewards.MONEY, new VaultMoneyReward(this),
                    BuiltinRewardDeserializers::money);
        } else {
            jobsService.rewards().register(this, JobRewards.MONEY, (context, amount) -> {
                    },
                    BuiltinRewardDeserializers::money);
        }
    }

    private void initializeGui() {
        guiManager = new GuiManager(this);
        getLogger().info("GUI framework initialized.");
    }

    private void shutdownGui() {
        if (guiManager == null) return;
        guiManager.shutdown();
        guiManager = null;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public JobsService getJobsService() {
        return jobsService;
    }

    public boolean hasEconomy() {
        return economyHook != null && economyHook.isAvailable();
    }

    public boolean hasPermissions() {
        return permissionHook != null && permissionHook.isAvailable();
    }

    public boolean hasChat() {
        return chatHook != null && chatHook.isAvailable();
    }

    public EconomyHook getEconomyHook() {
        return economyHook;
    }

    public PermissionHook getPermissionHook() {
        return permissionHook;
    }

    public ChatHook getChatHook() {
        return chatHook;
    }

    // Test's

    private void registerYamlTestJob() {
        NamespacedKey id = new NamespacedKey(this, "yaml_test");

        YamlConfiguration config = new YamlConfiguration();

        try {
            config.loadFromString("""
                    actions:
                      - type: block_break
                        conditions:
                          player-placed: false
                          material: [DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE]
                          minimum-job-level: 2
                        xp: 75
                        rewards:
                          money: "7.50"
                    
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
                          material: [STONE, DEEPSLATE]
                        xp: 1
                        rewards:
                          money: "0.10"
                    """);
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException("Invalid test job :(", e);
        }

        JobActionCompiler compiler = new JobActionCompiler(jobsService);

        var actions = compiler.compile(id, config.get("actions"));

        jobsService.registerJob(this, new Job(
                id,
                "YAML Test Job",
                "Testing Configurable actions",
                Material.COMMAND_BLOCK_MINECART,
                "customplugin.jobs.miner",
                100,
                level -> 100L * level
        ));

        for (var action : actions) {
            action.register(this, jobsService);
        }

        getLogger().info("Compiled " + actions.size() + " action(s) for YAML Test Job.");
    }
}
