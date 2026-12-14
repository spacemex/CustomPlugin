package com.github.spacemex.customplugin.feature.items.command;

import com.github.spacemex.customplugin.api.items.CustomItemsService;
import com.github.spacemex.customplugin.feature.items.definition.ItemReloadResult;
import com.github.spacemex.customplugin.feature.items.definition.YamlItemLoader;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class CustomItemCommand implements TabExecutor {

    private static final String PERMISSION = "customplugin.command.items";

    private final CustomItemsService items;
    private final YamlItemLoader loader;

    public CustomItemCommand(CustomItemsService items, YamlItemLoader loader) {
        this.items = Objects.requireNonNull(items);
        this.loader = Objects.requireNonNull(loader);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            error(sender, "You do not have permission.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list" -> handleList(sender);
            case "give" -> handleGive(sender, args);
            case "inspect" -> handleInspect(sender);
            case "validate" -> handleReload(sender, args, false);
            case "reload" -> handleReload(sender, args, true);
            default -> sendHelp(sender);
        }

        return true;
    }

    private void handleList(CommandSender sender) {
        var registered = items.getItems();

        sender.sendMessage(ChatColor.GOLD + "Registered Custom Items (" + registered.size() + ")");

        for (var item : registered) {
            sender.sendMessage(ChatColor.GRAY + "- " + ChatColor.YELLOW + item.id() + ChatColor.GRAY + " (" + item.material().name() + ")");
        }
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3 || args.length > 4) {
            error(sender, "Usage: /customitems give <player> <item> [amount]");
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);

        if (target == null) {
            error(sender, "Player is not online.");
            return;
        }

        NamespacedKey id = parseId(args[2]);

        if (id == null) {
            error(sender, "Invalid item identifier.");
            return;
        }

        int amount = 1;

        if (args.length == 4) {
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                error(sender, "Invalid item amount.");
                return;
            }
        }

        ItemStack stack;

        try {
            stack = items.createItem(id, amount);
        } catch (IllegalArgumentException e) {
            error(sender, e.getMessage());
            return;
        }

        var leftovers = target.getInventory().addItem(stack);
        int remaining = leftovers.values().stream().mapToInt(ItemStack::getAmount).sum();
        int delivered = amount - remaining;

        sender.sendMessage(ChatColor.GREEN + "Gave " + delivered + "x " + id + " to " + target.getName());

        if (remaining > 0) {
            String why_you_like_this = Integer.toString(remaining);
            sender.sendMessage(ChatColor.YELLOW + why_you_like_this + " item(s) could not fit " + "in the player's inventory.");
        }
    }

    private void handleInspect(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            error(sender, "Only players can inspect items.");
            return;
        }

        ItemStack stack = player.getInventory().getItemInMainHand();
        NamespacedKey id = items.getItemId(stack).orElse(null);

        // TODO: Also Inspect Vanilla Items, For Upcoming Features

        if (id == null) {
            error(sender, "This is not an identified custom item.");
            return;
        }

        var definition = items.identify(stack);

        sender.sendMessage(ChatColor.GOLD + "Custom Item Information");
        sender.sendMessage(ChatColor.GRAY + "ID: " + ChatColor.WHITE + id);
        sender.sendMessage(ChatColor.GRAY + "Material: " + ChatColor.WHITE + stack.getType().name());
        sender.sendMessage(ChatColor.GRAY + "Amount: " + ChatColor.WHITE + stack.getAmount());
        sender.sendMessage(ChatColor.GRAY + "Resolved: " + (definition.isPresent() ? ChatColor.GREEN + "Yes" : ChatColor.RED + "No"));

        definition.ifPresent(item -> {
            sender.sendMessage(ChatColor.GRAY + "Rarity: " + ChatColor.WHITE + item.rarity());
            sender.sendMessage(ChatColor.GRAY + "Category: " + ChatColor.WHITE + item.category());
            sender.sendMessage(ChatColor.GRAY + "Stack Limit: " + ChatColor.WHITE + stack.getMaxStackSize());
            sender.sendMessage(ChatColor.GOLD + "Properties:");

            if (item.properties().isEmpty()) {
                sender.sendMessage(ChatColor.GRAY + "  No explicit properties");
                return;
            }

            for (var property : item.properties().values().values()) {
                sender.sendMessage(ChatColor.GRAY + "  " + property.type().id() + ": " + ChatColor.WHITE + property.value());
            }
        });
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "Custom Items Commands");
        sender.sendMessage("/customitems list");
        sender.sendMessage("/customitems give <player> <item> [amount]");
        sender.sendMessage("/customitems inspect");
        sender.sendMessage("/customitems validate");
        sender.sendMessage("/customitems reload");
    }

    private void handleReload(CommandSender sender, String[] args, boolean apply) {
        if (args.length != 1) {
            error(sender, "Usage: /customitems " + (apply ? "reload" : "validate"));
            return;
        }

        ItemReloadResult result = apply ? loader.reload() : loader.validate();

        if (!result.isSuccessful()) {
            error(sender, "Item configuration " + (apply ? "reload" : "validation") + " failed.");

            for (String message : result.errors()) {
                error(sender, "- " + message);
            }

            sender.sendMessage(ChatColor.YELLOW + "Existing definitions remain unchanged.");

            return;
        }

        if (result.applied()) {
            sender.sendMessage(ChatColor.GREEN + "Custom items reloaded: " + result.previousCount() + " -> " + result.candidateCount());
        } else {
            sender.sendMessage(ChatColor.GREEN + "Validation successful. " + result.candidateCount() + " enabled item definition(s) are valid.");
            sender.sendMessage(ChatColor.GRAY + "No changes were applied.");
        }
    }

    private static void error(CommandSender sender, String message) {
        sender.sendMessage(ChatColor.RED + message);
    }

    private static NamespacedKey parseId(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);

        if (!normalized.contains(":")) {
            normalized = "customplugin:" + normalized;
        }

        return NamespacedKey.fromString(normalized);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            return List.of();
        }

        if (args.length == 1) {
            return filter(List.of(
                    "list",
                    "give",
                    "inspect",
                    "validate",
                    "reload"
            ), args[0]);
        }

        if (args[0].equalsIgnoreCase("give")) {
            if (args.length == 2) {
                return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
            }

            if (args.length == 3) {
                return filter(items.getItems().stream().map(item -> item.id().toString()).toList(), args[2]);
            }

            if (args.length == 4) {
                return filter(List.of("1", "8", "16", "32", "64"), args[3]);
            }
        }

        return List.of();
    }

    private static List<String> filter(List<String> values, String prefix) {
        String normalized = prefix.toLowerCase(Locale.ROOT);
        return values.stream().filter(value -> value.toLowerCase(Locale.ROOT).startsWith(normalized)).sorted().toList();
    }
}