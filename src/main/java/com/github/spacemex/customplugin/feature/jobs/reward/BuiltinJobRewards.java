package com.github.spacemex.customplugin.feature.jobs.reward;

import com.github.spacemex.customplugin.CustomPlugin;
import com.github.spacemex.customplugin.api.jobs.registration.*;
import com.github.spacemex.customplugin.api.jobs.reward.JobRewards;

import java.util.Objects;

public final class BuiltinJobRewards {

    private final CustomPlugin plugin;

    public BuiltinJobRewards(CustomPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin);
    }

    @RegisterComponent(RegistrationPhase.REWARD)
    public void registerMoney(JobRegistrar registrar) {
        var vault = plugin.getVault();
        if (vault != null && vault.economyHook() != null) {
            registrar.reward(JobRewards.MONEY, new VaultMoneyReward(plugin), BuiltinRewardDeserializers::money);
        } else {
            registrar.reward(JobRewards.MONEY, (context, amount) -> {}, BuiltinRewardDeserializers::money);
        }
    }

    @RegisterComponent(RegistrationPhase.REWARD)
    public void registerItems(JobRegistrar registrar) {
        registrar.reward(JobRewards.ITEMS, new ItemReward(), BuiltinRewardDeserializers::items);
    }

    @RegisterComponent(RegistrationPhase.REWARD)
    public void registerCommands(JobRegistrar registrar) {
        registrar.reward(JobRewards.COMMANDS, new CommandReward(plugin), BuiltinRewardDeserializers::commands);
    }

    @RegisterComponent(RegistrationPhase.REWARD)
    public void registerMessages(JobRegistrar registrar) {
        registrar.reward(JobRewards.MESSAGES, new MessageReward(plugin.getPapi()), BuiltinRewardDeserializers::messages);
    }

    @RegisterComponent(RegistrationPhase.REWARD)
    public void registerPermissions(JobRegistrar registrar) {
        registrar.reward(JobRewards.PERMISSIONS, new VaultPermissionReward(plugin), BuiltinRewardDeserializers::permissions);
    }
}