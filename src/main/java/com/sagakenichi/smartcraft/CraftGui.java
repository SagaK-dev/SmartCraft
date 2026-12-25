package com.sagakenichi.smartcraft;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Search-only SmartCraft GUI with favorite and personal-storage management screens. */
public final class CraftGui {

    public static final int SIZE = 54;
    public static final int PAGE_SIZE = 45;

    public static final int PREVIOUS_SLOT = 45;
    public static final int MAIN_SLOT = 46;
    public static final int STORAGE_SLOT = 47;
    public static final int SEARCH_SLOT = 48;
    public static final int MODE_SLOT = 49;
    public static final int CLOSE_SLOT = 51;
    public static final int NEXT_SLOT = 53;

    public static final int HOME_SEARCH_SLOT = 19;
    public static final int HOME_FAVORITES_SLOT = 21;
    public static final int HOME_STORAGE_INFO_SLOT = 23;
    public static final int HOME_STORAGE_MANAGE_SLOT = 25;
    public static final int HOME_CLOSE_SLOT = 49;

    public static final int STORAGE_ADD_SLOT = 45;
    public static final int STORAGE_REMOVE_MODE_SLOT = 47;
    public static final int STORAGE_BACK_SLOT = 49;
    public static final int STORAGE_CLOSE_SLOT = 53;

    private static final int EMPTY_RESULT_SLOT = 22;
    private static final int STORAGE_EMPTY_SLOT = 22;
    private static final int HOME_COORDINATE_PREVIEW_LIMIT = 8;

    private final SmartCraftPlugin plugin;
    private final RecipeRegistry recipeRegistry;
    private final DataStore dataStore;
    private final Map<UUID, Inventory> homeInventories = new ConcurrentHashMap<>();

    public CraftGui(SmartCraftPlugin plugin, RecipeRegistry recipeRegistry, DataStore dataStore) {
        this.plugin = plugin;
        this.recipeRegistry = recipeRegistry;
        this.dataStore = dataStore;
    }

    public void open(Player player, int requestedPage, boolean favoritesOnly) {
        if (favoritesOnly) {
            openFavorites(player, requestedPage);
        } else {
            openSearchMenu(player);
        }
    }

    public void openCategoryMenu(Player player) {
        openSearchMenu(player);
    }

    /** Opens the /scraft landing menu. */
    public void openSearchMenu(Player player) {
        String title = plugin.getConfig().getString("gui.home-title", "SmartCraft");
        Inventory inventory = Bukkit.createInventory(null, SIZE, ChatColor.DARK_AQUA + title);
        homeInventories.put(player.getUniqueId(), inventory);

        inventory.setItem(
                HOME_SEARCH_SLOT,
                searchButton("サバイバルで入手できる全アイテムから検索")
        );
        inventory.setItem(
                HOME_FAVORITES_SLOT,
                namedItem(
                        Material.NETHER_STAR,
                        ChatColor.GOLD + "お気に入り",
                        List.of(
                                ChatColor.GRAY + "登録済みアイテムを表示",
                                ChatColor.YELLOW + "クリックして開く"
                        )
                )
        );
        inventory.setItem(
                HOME_STORAGE_INFO_SLOT,
                namedItem(
                        Material.CHEST,
                        ChatColor.AQUA + "素材倉庫の案内",
                        storageCoordinateLore(player)
                )
        );
        inventory.setItem(
                HOME_STORAGE_MANAGE_SLOT,
                namedItem(
                        Material.TRAPPED_CHEST,
                        ChatColor.GOLD + "素材倉庫を追加・削除",
                        List.of(
                                ChatColor.GRAY + "登録チェストの座標一覧を表示",
                                ChatColor.GREEN + "追加モードと削除モードを選択",
                                ChatColor.YELLOW + "クリックして管理GUIを開く"
                        )
                )
        );
        inventory.setItem(
                HOME_CLOSE_SLOT,
                namedItem(Material.BARRIER, ChatColor.RED + "閉じる", List.of())
        );
        player.openInventory(inventory);
    }

    public boolean isHomeInventory(Player player, Inventory inventory) {
        return player != null && inventory != null && homeInventories.get(player.getUniqueId()) == inventory;
    }

    public void forgetHomeInventory(Player player) {
        if (player != null) {
            homeInventories.remove(player.getUniqueId());
        }
    }

    /** Opens the storage management GUI and lists every linked chest coordinate. */
    public void openStorageMenu(Player player) {
        StorageGuiHolder holder = new StorageGuiHolder();
        List<StorageRef> storages = dataStore.getStorages(player.getUniqueId());
        int maximum = Math.max(1, plugin.getConfig().getInt("storage.max-linked-chests", 32));

        Inventory inventory = Bukkit.createInventory(
                holder,
                SIZE,
                ChatColor.DARK_AQUA + "素材倉庫 " + ChatColor.GRAY + storages.size() + "/" + maximum
        );
        holder.setInventory(inventory);

        for (int index = 0; index < storages.size() && index < 45; index++) {
            StorageRef storage = storages.get(index);
            holder.setStorage(index, storage);
            inventory.setItem(index, storageIcon(index, storage));
        }

        if (storages.isEmpty()) {
            inventory.setItem(
                    STORAGE_EMPTY_SLOT,
                    namedItem(
                            Material.CHEST,
                            ChatColor.YELLOW + "登録済み素材倉庫はありません",
                            List.of(
                                    ChatColor.GRAY + "下の「素材倉庫を追加」を押し、",
                                    ChatColor.GRAY + "登録したいチェストを左クリックしてください。"
                            )
                    )
            );
        }

        inventory.setItem(
                STORAGE_ADD_SLOT,
                namedItem(
                        Material.CHEST,
                        ChatColor.GREEN + "素材倉庫を追加",
                        List.of(
                                ChatColor.GRAY + "クリック後、登録するチェストを",
                                ChatColor.GRAY + "左クリックしてください。"
                        )
                )
        );
        inventory.setItem(
                STORAGE_REMOVE_MODE_SLOT,
                namedItem(
                        Material.TRAPPED_CHEST,
                        ChatColor.RED + "素材倉庫を削除",
                        List.of(
                                ChatColor.GRAY + "クリック後、解除するチェストを",
                                ChatColor.GRAY + "左クリックしてください。",
                                ChatColor.DARK_GRAY + "一覧のチェストを右クリックでも解除できます。"
                        )
                )
        );
        inventory.setItem(
                STORAGE_BACK_SLOT,
                namedItem(Material.COMPASS, ChatColor.AQUA + "メインメニューへ戻る", List.of())
        );
        inventory.setItem(
                STORAGE_CLOSE_SLOT,
                namedItem(Material.BARRIER, ChatColor.RED + "閉じる", List.of())
        );

        player.openInventory(inventory);
    }

    /** Retained compatibility method: categories are no longer browsable. */
    public void openCategory(Player player, CraftCategory category, int requestedPage) {
        openSearchMenu(player);
    }

    public void openFavorites(Player player, int requestedPage) {
        openResultList(player, requestedPage, true, "");
    }

    public void openSearchResults(Player player, String query, boolean favoritesOnly, int requestedPage) {
        openResultList(player, requestedPage, favoritesOnly, query);
    }

    /** Retained source compatibility with the 1.2.0 signature. */
    public void openSearchResults(
            Player player,
            String query,
            CraftCategory ignoredCategory,
            boolean favoritesOnly,
            int requestedPage
    ) {
        openSearchResults(player, query, favoritesOnly, requestedPage);
    }

    private void openResultList(Player player, int requestedPage, boolean favoritesOnly, String searchQuery) {
        String query = searchQuery == null ? "" : searchQuery.trim();
        List<Material> materials = getVisibleMaterials(player, favoritesOnly, query);
        List<ResultPage> pages = buildCategoryPages(materials);
        int maxPage = Math.max(0, pages.size() - 1);
        int page = Math.max(0, Math.min(requestedPage, maxPage));
        ResultPage resultPage = pages.get(page);

        CraftGuiHolder holder = new CraftGuiHolder(page, favoritesOnly, resultPage.category(), query);
        Inventory inventory = Bukkit.createInventory(
                holder,
                SIZE,
                buildTitle(favoritesOnly, query, resultPage.category(), page, maxPage)
        );
        holder.setInventory(inventory);

        Set<Material> favorites = dataStore.getFavorites(player.getUniqueId());
        for (int index = 0; index < resultPage.materials().size(); index++) {
            Material material = resultPage.materials().get(index);
            holder.setMaterial(index, material);
            inventory.setItem(index, itemIcon(material, favorites.contains(material)));
        }

        if (materials.isEmpty()) {
            inventory.setItem(
                    EMPTY_RESULT_SLOT,
                    namedItem(
                            Material.BARRIER,
                            query.isBlank() ? ChatColor.YELLOW + "お気に入りがありません" : ChatColor.RED + "検索結果がありません",
                            query.isBlank()
                                    ? List.of(ChatColor.GRAY + "検索結果から右クリックで登録できます。")
                                    : List.of(ChatColor.GRAY + "検索語: " + query)
                    )
            );
        }

        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, namedItem(Material.ARROW, ChatColor.YELLOW + "前のカテゴリー／ページ", List.of()));
        }
        inventory.setItem(MAIN_SLOT, namedItem(Material.COMPASS, ChatColor.AQUA + "メインメニュー", List.of()));
        inventory.setItem(
                STORAGE_SLOT,
                namedItem(
                        Material.CHEST,
                        ChatColor.GOLD + "素材倉庫",
                        List.of(
                                ChatColor.GRAY + "登録座標と追加・削除を管理",
                                ChatColor.YELLOW + "クリックして開く"
                        )
                )
        );
        inventory.setItem(SEARCH_SLOT, searchButton(favoritesOnly ? "お気に入りから検索" : "全アイテムから再検索"));
        inventory.setItem(
                MODE_SLOT,
                namedItem(
                        favoritesOnly ? Material.COMPASS : Material.NETHER_STAR,
                        favoritesOnly ? ChatColor.AQUA + "メインメニュー" : ChatColor.GOLD + "お気に入り",
                        List.of(ChatColor.GRAY + "クリックして切り替え")
                )
        );
        inventory.setItem(CLOSE_SLOT, namedItem(Material.BARRIER, ChatColor.RED + "閉じる", List.of()));
        if (page < maxPage) {
            inventory.setItem(NEXT_SLOT, namedItem(Material.ARROW, ChatColor.YELLOW + "次のカテゴリー／ページ", List.of()));
        }

        player.openInventory(inventory);
    }

    private List<Material> getVisibleMaterials(Player player, boolean favoritesOnly, String query) {
        Stream<Material> stream = recipeRegistry.getAvailableMaterials().stream();
        if (favoritesOnly) {
            Set<Material> favorites = dataStore.getFavorites(player.getUniqueId());
            stream = stream.filter(favorites::contains);
        }
        if (!query.isBlank()) {
            stream = stream.filter(material -> JapaneseItemNames.matches(material, query));
        }
        return stream.sorted(
                Comparator
                        .comparingInt((Material material) -> CraftCategory.classify(material).ordinal())
                        .thenComparing(JapaneseItemNames::displayName)
                        .thenComparing(Material::name)
        ).toList();
    }

    private List<ResultPage> buildCategoryPages(List<Material> materials) {
        List<ResultPage> pages = new ArrayList<>();
        for (CraftCategory category : CraftCategory.values()) {
            List<Material> categoryItems = materials.stream()
                    .filter(material -> CraftCategory.classify(material) == category)
                    .toList();
            for (int start = 0; start < categoryItems.size(); start += PAGE_SIZE) {
                int end = Math.min(categoryItems.size(), start + PAGE_SIZE);
                pages.add(new ResultPage(category, List.copyOf(categoryItems.subList(start, end))));
            }
        }
        if (pages.isEmpty()) {
            pages.add(new ResultPage(null, List.of()));
        }
        return pages;
    }

    private String buildTitle(
            boolean favoritesOnly,
            String query,
            CraftCategory category,
            int page,
            int maxPage
    ) {
        String base;
        if (!query.isBlank()) {
            String shortQuery = query.length() > 10 ? query.substring(0, 10) + "…" : query;
            base = "検索: " + shortQuery;
        } else {
            base = plugin.getConfig().getString("gui.favorites-title", "SmartCraft お気に入り");
        }
        String categoryName = category == null ? "" : " | " + category.shortName();
        return ChatColor.DARK_AQUA + base + categoryName
                + ChatColor.GRAY + " " + (page + 1) + "/" + (maxPage + 1);
    }

    private List<String> storageCoordinateLore(Player player) {
        List<StorageRef> storages = dataStore.getStorages(player.getUniqueId());
        int maximum = Math.max(1, plugin.getConfig().getInt("storage.max-linked-chests", 32));
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "登録数: " + storages.size() + "/" + maximum);
        if (storages.isEmpty()) {
            lore.add(ChatColor.YELLOW + "素材倉庫は未登録です。 ");
        } else {
            int shown = Math.min(HOME_COORDINATE_PREVIEW_LIMIT, storages.size());
            for (int index = 0; index < shown; index++) {
                StorageRef storage = storages.get(index);
                lore.add(ChatColor.GRAY + "#" + (index + 1) + " " + storage.display());
            }
            if (storages.size() > shown) {
                lore.add(ChatColor.DARK_GRAY + "ほか " + (storages.size() - shown) + " 件");
            }
        }
        lore.add(ChatColor.YELLOW + "クリックして全座標を表示");
        return lore;
    }

    private ItemStack storageIcon(int index, StorageRef storage) {
        return namedItem(
                Material.CHEST,
                ChatColor.AQUA + "素材倉庫 #" + (index + 1),
                List.of(
                        ChatColor.GRAY + "ワールド: " + storage.worldName(),
                        ChatColor.GRAY + "X: " + storage.x() + "  Y: " + storage.y() + "  Z: " + storage.z(),
                        ChatColor.YELLOW + "左クリック: 座標をチャット表示",
                        ChatColor.RED + "右クリック: この登録を解除"
                )
        );
    }

    private ItemStack itemIcon(Material material, boolean favorite) {
        ItemStack icon = new ItemStack(material, 1);
        ItemMeta meta = icon.getItemMeta();
        if (meta == null) {
            return icon;
        }

        boolean craftable = recipeRegistry.isCraftable(material);
        meta.setDisplayName(
                (favorite ? ChatColor.GOLD + "★ " : ChatColor.AQUA)
                        + JapaneseItemNames.displayName(material)
        );
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + material.name().toLowerCase());
        lore.add(ChatColor.GRAY + "カテゴリー: " + CraftCategory.classify(material).displayName());
        if (craftable) {
            lore.add(ChatColor.GRAY + "通常クラフトレシピ: " + recipeRegistry.getRecipes(material).size());
            lore.add(ChatColor.GREEN + "左クリック: 自動クラフト");
        } else {
            lore.add(ChatColor.GRAY + "通常クラフトレシピなし");
            lore.add(ChatColor.GREEN + "左クリック: 倉庫から取り出す");
        }
        lore.add(ChatColor.GREEN + "Shift + 左クリック: 64個");
        lore.add(ChatColor.YELLOW + "右クリック: お気に入り切替");
        meta.setLore(lore);
        icon.setItemMeta(meta);
        return icon;
    }

    private ItemStack searchButton(String scope) {
        return namedItem(
                Material.NAME_TAG,
                ChatColor.AQUA + "アイテムを検索",
                List.of(
                        ChatColor.GRAY + scope,
                        ChatColor.GRAY + "日本語名または英語IDに対応",
                        ChatColor.YELLOW + "クリック後、チャットへ検索語を入力"
                )
        );
    }

    private ItemStack namedItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private record ResultPage(CraftCategory category, List<Material> materials) {
    }
}
