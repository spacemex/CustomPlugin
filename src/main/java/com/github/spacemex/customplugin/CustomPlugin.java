package com.github.spacemex.customplugin;

import com.github.spacemex.customplugin.api.items.CustomItemsService;
import com.github.spacemex.customplugin.api.jobs.JobsService;
import com.github.spacemex.customplugin.api.jobs.registration.JobRegistrar;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewards;
import com.github.spacemex.customplugin.core.database.DatabaseService;
import com.github.spacemex.customplugin.core.gui.GuiManager;
import com.github.spacemex.customplugin.feature.items.behavior.BuiltinAbilityBehaviors;
import com.github.spacemex.customplugin.feature.items.behavior.BuiltinItemBehaviors;
import com.github.spacemex.customplugin.feature.items.command.CustomItemCommand;
import com.github.spacemex.customplugin.feature.items.condition.BuiltinItemConditions;
import com.github.spacemex.customplugin.feature.items.definition.YamlItemLoader;
import com.github.spacemex.customplugin.feature.items.listener.ItemBehaviorListener;
import com.github.spacemex.customplugin.feature.items.listener.ItemRestrictionListener;
import com.github.spacemex.customplugin.feature.items.property.BuiltinItemProperties;
import com.github.spacemex.customplugin.feature.items.runtime.DefaultCustomItemsService;
import com.github.spacemex.customplugin.feature.jobs.command.JobCommand;
import com.github.spacemex.customplugin.feature.jobs.condition.BuiltinJobConditions;
import com.github.spacemex.customplugin.feature.jobs.curve.BuiltinExperienceCurves;
import com.github.spacemex.customplugin.feature.jobs.definition.YamlJobLoader;
import com.github.spacemex.customplugin.feature.jobs.listener.JobBiomeTracker;
import com.github.spacemex.customplugin.feature.jobs.listener.JobNotificationListener;
import com.github.spacemex.customplugin.feature.jobs.listener.JobStationListener;
import com.github.spacemex.customplugin.feature.jobs.protection.MobSpawnTracker;
import com.github.spacemex.customplugin.feature.jobs.protection.PlacedBlockTracker;
import com.github.spacemex.customplugin.feature.jobs.reward.*;
import com.github.spacemex.customplugin.feature.jobs.runtime.BuiltinJobActions;
import com.github.spacemex.customplugin.feature.jobs.runtime.DefaultJobsService;
import com.github.spacemex.customplugin.feature.jobs.storage.JobRepository;
import com.github.spacemex.customplugin.integration.placeholder_api.PapiIntegration;
import com.github.spacemex.customplugin.integration.vault.ChatHook;
import com.github.spacemex.customplugin.integration.vault.EconomyHook;
import com.github.spacemex.customplugin.integration.vault.PermissionHook;
import com.github.spacemex.customplugin.integration.vault.VaultIntegration;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;
import java.util.Objects;
import java.util.logging.Level;

public final class CustomPlugin extends JavaPlugin {

    public static final String PLUGIN_ID = "customplugin";

    private VaultIntegration vault;
    private PapiIntegration papi;

    private DefaultJobsService jobsService;
    private DefaultCustomItemsService customItemsService;

    private PlacedBlockTracker placedBlockTracker;
    private MobSpawnTracker mobSpawnTracker;
    private JobBiomeTracker biomeTracker;

    private DatabaseService databaseService;

    private BukkitTask profilePollingTask;
    private BukkitTask profileAutosaveTask;
    private BukkitTask biomeTrackingTask;
    private BukkitTask itemEquipmentTask;

    private GuiManager guiManager;

    private YamlJobLoader yamlJobLoader;
    private YamlItemLoader yamlItemLoader;

    private ItemRestrictionListener itemRestrictionListener;
    private ItemBehaviorListener itemBehaviorListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!getServer().getPluginManager().isPluginEnabled("Vault")) {
            getLogger().info("Vault unavailable. Vault integrations disabled.");
        } else {
            vault = new VaultIntegration(new EconomyHook(this), new PermissionHook(this), new ChatHook(this));
            getLogger().info("Vault integration initialized.");
        }

        if (!getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            getLogger().info("PlaceholderAPI unavailable. PlaceholderAPI integrations disabled.");
        } else {
            papi = new PapiIntegration(this);
            getLogger().info("PlaceholderAPI integration initialized.");
        }

        try {
            initializeDatabase();
            initializeItems();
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
                    shutdownItems();
                } finally {
                    try {
                        shutdownDatabase();
                    } catch (Exception e) {
                        getLogger().log(Level.SEVERE, "Failed to close database connection", e);
                    }

                    vault = null;
                    papi = null;
                }
            }
        }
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
                getConfig().getStringList("anti-exploit.mobs.blocked-spawn-reasons"),
                getConfig().getBoolean("anti-exploit.mobs.allow-unknown", true)
        );

        jobsService = new DefaultJobsService(this, defaultLimit, repository);

        repository.initialize();

        var pluginManager = getServer().getPluginManager();

        pluginManager.registerEvents(placedBlockTracker, this);
        pluginManager.registerEvents(mobSpawnTracker, this);
        pluginManager.registerEvents(jobsService, this);

        int registeredComponents = JobRegistrar.register(this, jobsService,
                new BuiltinJobActions(placedBlockTracker),
                new BuiltinJobConditions(placedBlockTracker, mobSpawnTracker),
                new BuiltinExperienceCurves(),
                new BuiltinJobRewards(this));

        pluginManager.registerEvents(new JobStationListener(this), this);
        biomeTracker = new JobBiomeTracker(this, jobsService);
        pluginManager.registerEvents(biomeTracker, this);

        getServer().getOnlinePlayers().forEach(player -> jobsService.requestProfileLoad(player.getUniqueId()));

        var scheduler = getServer().getScheduler();

        profilePollingTask = scheduler.runTaskTimer(this, jobsService::pollProfiles, 1L, 1L);

        long autosaveInterval = Math.max(1L, getConfig().getLong("database.autosave-interval", 30L) * 20L);

        profileAutosaveTask = scheduler.runTaskTimer(this, jobsService::saveProfiles, autosaveInterval, autosaveInterval);

        getServer().getServicesManager().register(JobsService.class, jobsService, this, ServicePriority.Normal);

        yamlJobLoader = new YamlJobLoader(this, jobsService);

        getServer().getScheduler().runTask(this, yamlJobLoader::loadAll);

        biomeTrackingTask = scheduler.runTaskTimer(this, biomeTracker::sample, 20L, 20L);

        getLogger().info("Registered " + registeredComponents + " built-in job components.");
        getLogger().info("Registered " + jobsService.getJobs().size() + " job(s).");
        getLogger().info("Registered " + jobsService.actions().getActions().size() + " job action(s).");
        getLogger().info("Registered " + jobsService.rewards().getTypes().size() + " job reward type(s).");
        getLogger().info("Registered " + jobsService.conditions().getTypes().size() + " job condition type(s).");
        getLogger().info("Registered " + jobsService.curves().getTypes().size() + " experience curve type(s).");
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

        if (biomeTrackingTask != null) {
            biomeTrackingTask.cancel();
            biomeTrackingTask = null;
        }

        if (biomeTracker != null) {
            org.bukkit.event.HandlerList.unregisterAll(biomeTracker);
            biomeTracker.shutdown();
            biomeTracker = null;
        }

        if (jobsService != null) {
            getServer().getServicesManager().unregister(JobsService.class, jobsService);
            jobsService.shutdown();
            jobsService = null;
        }

        if (yamlJobLoader != null) {
            yamlJobLoader.shutdown();
            yamlJobLoader = null;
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

    private void shutdownItems() {
        if (itemEquipmentTask != null) {
            itemEquipmentTask.cancel();
            itemEquipmentTask = null;
        }

        if (itemRestrictionListener != null) {
            org.bukkit.event.HandlerList.unregisterAll(itemRestrictionListener);
            itemRestrictionListener = null;
        }

        if (itemBehaviorListener != null) {
            org.bukkit.event.HandlerList.unregisterAll(itemBehaviorListener);
            itemBehaviorListener.shutdown();
            itemBehaviorListener = null;
        }

        if (customItemsService == null) {
            return;
        }

        getServer().getServicesManager().unregister(CustomItemsService.class, customItemsService);

        org.bukkit.event.HandlerList.unregisterAll(customItemsService);

        customItemsService.shutdown();
        customItemsService = null;
        yamlItemLoader = null;
    }

    private void registerCommands() {
        JobCommand jobCommands = new JobCommand(jobsService, guiManager, getLogger(), yamlJobLoader);
        CustomItemCommand itemCommands = new CustomItemCommand(customItemsService, yamlItemLoader);
        var command = Objects.requireNonNull(getCommand("jobs"));
        var itemsCommand = Objects.requireNonNull(getCommand("customitems"));


        command.setExecutor(jobCommands);
        command.setTabCompleter(jobCommands);
        itemsCommand.setExecutor(itemCommands);
        itemsCommand.setTabCompleter(itemCommands);
    }

    private void registerJobListeners() {
        getServer().getPluginManager().registerEvents(
                new JobNotificationListener(this, jobsService),
                this
        );
    }

    private void registerBuiltinRewards() {
        if (vault != null && vault.economyHook() != null) {
            jobsService.rewards().register(this, JobRewards.MONEY, new VaultMoneyReward(this),
                    BuiltinRewardDeserializers::money);
        } else {
            jobsService.rewards().register(this, JobRewards.MONEY, (context, amount) -> {
                    },
                    BuiltinRewardDeserializers::money);
        }

        jobsService.rewards().register(this, JobRewards.ITEMS, new ItemReward(), BuiltinRewardDeserializers::items);
        jobsService.rewards().register(this, JobRewards.COMMANDS, new CommandReward(this), BuiltinRewardDeserializers::commands);
        jobsService.rewards().register(this, JobRewards.MESSAGES, new MessageReward(papi), BuiltinRewardDeserializers::messages);
        jobsService.rewards().register(this, JobRewards.PERMISSIONS, new VaultPermissionReward(this), BuiltinRewardDeserializers::permissions);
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

    private void initializeItems() {
        customItemsService = new DefaultCustomItemsService();

        BuiltinItemProperties.register(this, customItemsService.properties());
        BuiltinItemBehaviors.register(this, papi, customItemsService.behaviors());
        BuiltinAbilityBehaviors.register(this, customItemsService.behaviors());
        BuiltinItemConditions.register(this, customItemsService.conditions());

        yamlItemLoader = new YamlItemLoader(this, customItemsService);
        yamlItemLoader.loadAll();

        var pluginManager = getServer().getPluginManager();

        pluginManager.registerEvents(customItemsService, this);

        itemRestrictionListener = new ItemRestrictionListener(customItemsService);
        itemBehaviorListener = new ItemBehaviorListener(this, customItemsService);
        itemEquipmentTask = getServer().getScheduler().runTaskTimer(this, itemBehaviorListener::sampleEquipment, 20L, 20L);

        pluginManager.registerEvents(itemRestrictionListener, this);
        pluginManager.registerEvents(itemBehaviorListener, this);

        getServer().getServicesManager().register(CustomItemsService.class, customItemsService, this, ServicePriority.Normal);

        getLogger().info("Registered " + customItemsService.conditions().getTypes().size() + " custom item condition type(s).");
        getLogger().info("Registered " + customItemsService.properties().getTypes().size() + " custom item property type(s).");
        getLogger().info("Registered " + customItemsService.behaviors().getTypes().size() + " custom item behavior type(s).");
        getLogger().info("Custom Items service initialized with " + customItemsService.getItems().size() + " registered item(s).");
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public JobsService getJobsService() {
        return jobsService;
    }

    public VaultIntegration getVault() {
        return vault;
    }

    public PapiIntegration getPapi() {
        return papi;
    }

    public CustomItemsService getCustomItemsService() {
        return customItemsService;
    }

}