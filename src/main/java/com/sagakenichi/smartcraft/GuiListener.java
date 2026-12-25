package com.sagakenichi.smartcraft;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GuiListener implements Listener {

    private record SearchContext(boolean favoritesOnly) {
    }

    private final SmartCraftPlugin plugin;
    private final CraftGui craftGui;
    private final CraftService craftService;
    private final DataStore dataStore;
    private final StorageManager storageManager;
    private final Map<UUID, SearchContext> pendingSearches = new ConcurrentHashMap<>();

    public GuiListener(
            SmartCraftPlugin plugin,
            CraftGui craftGui,
            CraftService craftService,
            DataStore dataStore,
            StorageManager storageManager
    ) {
        this.plugin = plugin;
        this.craftGui = craftGui;
        this.craftService = craftService;
        this.dataStore = dataStore;
        this.storageManager = storageManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        Object holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof CategoryGuiHolder
                || (event.getWhoClicked() instanceof Player player
                && craftGui.isHomeInventory(player, event.getView().getTopInventory()))) {
            handleHomeClick(event);
            return;
        }
        if (holder instanceof StorageGuiHolder storageHolder) {
            handleStorageClick(event, storageHolder);
            return;
        }
        if (holder instanceof CraftGuiHolder craftHolder) {
            handleResultClick(event, craftHolder);
        }
    }

    private void handleHomeClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= CraftGui.SIZE) {
            return;
        }
        if (slot == CraftGui.HOME_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == CraftGui.HOME_FAVORITES_SLOT) {
            craftGui.openFavorites(player, 0);
        } else if (slot == CraftGui.HOME_SEARCH_SLOT) {
            beginSearch(player, false);
        } else if (slot == CraftGui.HOME_STORAGE_INFO_SLOT
                || slot == CraftGui.HOME_STORAGE_MANAGE_SLOT) {
            craftGui.openStorageMenu(player);
        }
    }

    private void handleStorageClick(InventoryClickEvent event, StorageGuiHolder holder) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= CraftGui.SIZE) {
            return;
        }

        if (slot == CraftGui.STORAGE_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == CraftGui.STORAGE_BACK_SLOT) {
            craftGui.openSearchMenu(player);
            return;
        }
        if (slot == CraftGui.STORAGE_ADD_SLOT) {
            beginStorageSelection(player, StorageManager.SelectionMode.ADD);
            return;
        }
        if (slot == CraftGui.STORAGE_REMOVE_MODE_SLOT) {
            beginStorageSelection(player, StorageManager.SelectionMode.REMOVE);
            return;
        }

        StorageRef storage = holder.getStorage(slot);
        if (storage == null) {
            return;
        }
        if (event.isRightClick()) {
            if (!player.hasPermission("smartcraft.storage")) {
                player.sendMessage(ChatColor.RED + "素材倉庫を管理する権限がありません。");
                return;
            }
            if (dataStore.removeStorage(player.getUniqueId(), storage)) {
                player.sendMessage(ChatColor.GREEN + "素材倉庫から解除しました: " + storage.display());
            } else {
                player.sendMessage(ChatColor.YELLOW + "この素材倉庫はすでに解除されています。");
            }
            craftGui.openStorageMenu(player);
            return;
        }

        player.sendMessage(ChatColor.AQUA + "素材倉庫 #" + (slot + 1));
        player.sendMessage(ChatColor.GRAY + storage.display());
    }

    private void beginStorageSelection(Player player, StorageManager.SelectionMode mode) {
        if (!player.hasPermission("smartcraft.storage")) {
            player.sendMessage(ChatColor.RED + "素材倉庫を管理する権限がありません。");
            return;
        }
        player.closeInventory();
        storageManager.beginSelection(player, mode);
    }

    private void handleResultClick(InventoryClickEvent event, CraftGuiHolder holder) {
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= CraftGui.SIZE) {
            return;
        }

        if (slot == CraftGui.CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == CraftGui.MAIN_SLOT) {
            craftGui.openSearchMenu(player);
            return;
        }
        if (slot == CraftGui.PREVIOUS_SLOT && holder.page() > 0) {
            reopenResultPage(player, holder, holder.page() - 1);
            return;
        }
        if (slot == CraftGui.NEXT_SLOT) {
            reopenResultPage(player, holder, holder.page() + 1);
            return;
        }
        if (slot == CraftGui.SEARCH_SLOT) {
            beginSearch(player, holder.favoritesOnly());
            return;
        }
        if (slot == CraftGui.MODE_SLOT) {
            if (holder.favoritesOnly()) {
                craftGui.openSearchMenu(player);
            } else {
                craftGui.openFavorites(player, 0);
            }
            return;
        }
        if (slot == CraftGui.STORAGE_SLOT) {
            craftGui.openStorageMenu(player);
            return;
        }

        Material material = holder.getMaterial(slot);
        if (material == null) {
            return;
        }
        if (event.isRightClick()) {
            boolean added = dataStore.toggleFavorite(player.getUniqueId(), material);
            player.sendMessage(
                    (added ? ChatColor.GOLD + "お気に入りに追加: " : ChatColor.YELLOW + "お気に入りから削除: ")
                            + JapaneseItemNames.displayName(material)
            );
            reopenResultPage(player, holder, holder.page());
            return;
        }

        int amount = event.isShiftClick()
                ? Math.max(1, plugin.getConfig().getInt("gui.shift-click-amount", 64))
                : 1;
        CraftService.CraftOutcome outcome = craftService.craft(player, material, amount);
        player.sendMessage(outcome.message());
    }

    private void beginSearch(Player player, boolean favoritesOnly) {
        pendingSearches.put(player.getUniqueId(), new SearchContext(favoritesOnly));
        player.closeInventory();
        player.sendMessage(ChatColor.AQUA + "検索するアイテム名をチャットに入力してください。");
        player.sendMessage(ChatColor.GRAY + "例: ダイヤモンド / エリトラ / オークの板材 / iron_pickaxe");
        player.sendMessage(ChatColor.YELLOW + "中止する場合は「キャンセル」と入力してください。");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSearchChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        SearchContext context = pendingSearches.remove(player.getUniqueId());
        if (context == null) {
            return;
        }
        event.setCancelled(true);
        String query = event.getMessage() == null ? "" : event.getMessage().trim();
        if (query.length() > 40) {
            query = query.substring(0, 40);
        }
        String finalQuery = query;

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (finalQuery.equalsIgnoreCase("cancel")
                    || finalQuery.equals("キャンセル")
                    || finalQuery.equals("やめる")) {
                player.sendMessage(ChatColor.YELLOW + "検索をキャンセルしました。");
                if (context.favoritesOnly()) {
                    craftGui.openFavorites(player, 0);
                } else {
                    craftGui.openSearchMenu(player);
                }
                return;
            }
            if (finalQuery.isBlank()) {
                player.sendMessage(ChatColor.RED + "検索語が空です。");
                if (context.favoritesOnly()) {
                    craftGui.openFavorites(player, 0);
                } else {
                    craftGui.openSearchMenu(player);
                }
                return;
            }
            craftGui.openSearchResults(player, finalQuery, context.favoritesOnly(), 0);
        });
    }

    private void reopenResultPage(Player player, CraftGuiHolder holder, int page) {
        if (holder.searching()) {
            craftGui.openSearchResults(player, holder.searchQuery(), holder.favoritesOnly(), page);
        } else if (holder.favoritesOnly()) {
            craftGui.openFavorites(player, page);
        } else {
            craftGui.openSearchMenu(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        Object holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof CraftGuiHolder)
                && !(holder instanceof CategoryGuiHolder)
                && !(holder instanceof StorageGuiHolder)) {
            return;
        }
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < event.getView().getTopInventory().getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingSearches.remove(event.getPlayer().getUniqueId());
        craftGui.forgetHomeInventory(event.getPlayer());
    }
}
