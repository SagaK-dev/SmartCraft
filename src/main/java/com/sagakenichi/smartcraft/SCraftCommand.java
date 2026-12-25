package com.sagakenichi.smartcraft;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SCraftCommand implements CommandExecutor, TabCompleter {

    private final SmartCraftPlugin plugin;
    private final RecipeRegistry recipeRegistry;
    private final StorageManager storageManager;
    private final DataStore dataStore;
    private final CraftService craftService;
    private final CraftGui craftGui;

    public SCraftCommand(
            SmartCraftPlugin plugin,
            RecipeRegistry recipeRegistry,
            StorageManager storageManager,
            DataStore dataStore,
            CraftService craftService,
            CraftGui craftGui
    ) {
        this.plugin = plugin;
        this.recipeRegistry = recipeRegistry;
        this.storageManager = storageManager;
        this.dataStore = dataStore;
        this.craftService = craftService;
        this.craftGui = craftGui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("smartcraft.use")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use SmartCraft.");
            return true;
        }

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("smartcraft.admin")) {
                sender.sendMessage(ChatColor.RED + "You do not have permission to reload SmartCraft.");
                return true;
            }
            plugin.reloadConfig();
            dataStore.load();
            recipeRegistry.reload();
            sender.sendMessage(ChatColor.GREEN + "SmartCraftWarehouse reloaded.");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("[SmartCraft] Player-only command. Console may use /scraft reload.");
            return true;
        }

        if (args.length == 0) {
            try {
                craftGui.openSearchMenu(player);
            } catch (Throwable error) {
                plugin.getLogger().log(java.util.logging.Level.SEVERE, "Could not open the /scraft GUI", error);
                player.sendMessage(ChatColor.RED + "SmartCraft GUIを開けませんでした。エラーはサーバーログへ記録されました。");
            }
            return true;
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);
        switch (subcommand) {
            case "help" -> {
                sendHelp(player);
                return true;
            }
            case "storage", "chest" -> {
                handleStorage(player, args);
                return true;
            }
            case "favorites", "favourites", "fav" -> {
                craftGui.openFavorites(player, 0);
                return true;
            }
            case "favorite", "favourite", "bookmark" -> {
                if (args.length != 2) {
                    player.sendMessage(ChatColor.YELLOW + "Usage: /scraft favorite <item>");
                    return true;
                }
                Material material = parseMaterial(args[1]);
                if (material == null || !recipeRegistry.isSupported(material)) {
                    player.sendMessage(ChatColor.RED + "Unknown or non-survival item: " + args[1]);
                    return true;
                }
                boolean added = dataStore.toggleFavorite(player.getUniqueId(), material);
                player.sendMessage(
                        (added ? ChatColor.GOLD + "Added favorite: " : ChatColor.YELLOW + "Removed favorite: ")
                                + CraftService.humanize(material)
                );
                return true;
            }
            default -> {
                Material material = parseMaterial(args[0]);
                if (material == null || !recipeRegistry.isSupported(material)) {
                    player.sendMessage(ChatColor.RED + "Unknown or non-survival item: " + args[0]);
                    player.sendMessage(ChatColor.GRAY + "Use /scraft and search by Japanese name or item ID.");
                    return true;
                }

                int amount = 1;
                if (args.length >= 2) {
                    try {
                        amount = Integer.parseInt(args[1]);
                    } catch (NumberFormatException exception) {
                        player.sendMessage(ChatColor.RED + "Amount must be a whole number.");
                        return true;
                    }
                }

                CraftService.CraftOutcome outcome = craftService.craft(player, material, amount);
                player.sendMessage(outcome.message());
                return true;
            }
        }
    }

    private void handleStorage(Player player, String[] args) {
        if (!player.hasPermission("smartcraft.storage")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to manage storage chests.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "/scraft storage add|remove|list|clear");
            return;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "add" -> storageManager.beginSelection(player, StorageManager.SelectionMode.ADD);
            case "remove", "delete" -> storageManager.beginSelection(player, StorageManager.SelectionMode.REMOVE);
            case "list" -> {
                List<StorageRef> storages = storageManager.getStorages(player);
                if (storages.isEmpty()) {
                    player.sendMessage(ChatColor.YELLOW + "No storage chests are linked.");
                    return;
                }
                player.sendMessage(ChatColor.AQUA + "Linked storage chests (" + storages.size() + "):");
                for (int index = 0; index < storages.size(); index++) {
                    player.sendMessage(ChatColor.GRAY + " " + (index + 1) + ". " + storages.get(index).display());
                }
            }
            case "clear" -> {
                if (args.length < 3 || !args[2].equalsIgnoreCase("confirm")) {
                    player.sendMessage(ChatColor.RED + "Use /scraft storage clear confirm to unlink every chest.");
                    return;
                }
                storageManager.clearStorages(player);
                player.sendMessage(ChatColor.GREEN + "All storage chest links were removed.");
            }
            default -> player.sendMessage(ChatColor.YELLOW + "/scraft storage add|remove|list|clear");
        }
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.DARK_AQUA + "SmartCraftWarehouse commands");
        player.sendMessage(ChatColor.AQUA + "/scraft" + ChatColor.GRAY + " - open the search GUI");
        player.sendMessage(ChatColor.AQUA + "/scraft <item> [amount]" + ChatColor.GRAY + " - craft or retrieve and deliver an item");
        player.sendMessage(ChatColor.AQUA + "/scraft storage add" + ChatColor.GRAY + " - then left-click a chest");
        player.sendMessage(ChatColor.AQUA + "/scraft storage remove" + ChatColor.GRAY + " - then left-click a chest");
        player.sendMessage(ChatColor.AQUA + "/scraft storage list" + ChatColor.GRAY + " - list linked chests");
        player.sendMessage(ChatColor.AQUA + "/scraft favorites" + ChatColor.GRAY + " - open favorite recipes");
        player.sendMessage(ChatColor.AQUA + "/scraft favorite <item>" + ChatColor.GRAY + " - toggle a favorite");
    }

    private Material parseMaterial(String raw) {
        Material direct = Material.matchMaterial(raw, true);
        if (direct != null) {
            return direct;
        }
        String normalized = raw.toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return Material.matchMaterial(normalized);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("smartcraft.use")) {
            return List.of();
        }

        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> suggestions = new ArrayList<>(List.of(
                    "help", "storage", "favorites", "favorite", "reload"
            ));
            for (Material material : recipeRegistry.getAvailableMaterials()) {
                suggestions.add(material.name().toLowerCase(Locale.ROOT));
            }
            return suggestions.stream().filter(value -> value.startsWith(prefix)).limit(100).toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("storage")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return List.of("add", "remove", "list", "clear").stream()
                    .filter(value -> value.startsWith(prefix))
                    .toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("favorite")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return recipeRegistry.getAvailableMaterials().stream()
                    .map(material -> material.name().toLowerCase(Locale.ROOT))
                    .filter(value -> value.startsWith(prefix))
                    .limit(100)
                    .toList();
        }

        if (args.length == 2 && recipeRegistry.isSupported(parseMaterial(args[0]))) {
            return List.of("1", "8", "16", "32", "64");
        }

        if (args.length == 3
                && args[0].equalsIgnoreCase("storage")
                && args[1].equalsIgnoreCase("clear")) {
            return "confirm".startsWith(args[2].toLowerCase(Locale.ROOT))
                    ? List.of("confirm")
                    : List.of();
        }

        return List.of();
    }
}
