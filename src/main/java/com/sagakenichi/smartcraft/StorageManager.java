package com.sagakenichi.smartcraft;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class StorageManager {

    public enum SelectionMode {
        ADD,
        REMOVE
    }

    public record PendingSelection(SelectionMode mode, long expiresAtMillis) {
    }

    public record ResolvedStorage(List<Inventory> inventories, int unavailableCount) {
    }

    private final SmartCraftPlugin plugin;
    private final DataStore dataStore;
    private final Map<UUID, PendingSelection> pendingSelections = new LinkedHashMap<>();

    public StorageManager(SmartCraftPlugin plugin, DataStore dataStore) {
        this.plugin = plugin;
        this.dataStore = dataStore;
    }

    public void beginSelection(Player player, SelectionMode mode) {
        int timeoutSeconds = Math.max(
                10,
                plugin.getConfig().getInt("storage.selection-timeout-seconds", 60)
        );
        pendingSelections.put(
                player.getUniqueId(),
                new PendingSelection(mode, System.currentTimeMillis() + timeoutSeconds * 1000L)
        );
        player.sendMessage(
                ChatColor.AQUA + (mode == SelectionMode.ADD ? "登録する" : "解除する")
                        + "チェストを左クリックしてください。"
        );
        player.sendMessage(ChatColor.GRAY.toString() + timeoutSeconds + "秒後に選択モードは解除されます。");
    }

    public PendingSelection getPendingSelection(Player player) {
        PendingSelection pending = pendingSelections.get(player.getUniqueId());
        if (pending == null) {
            return null;
        }
        if (pending.expiresAtMillis() < System.currentTimeMillis()) {
            pendingSelections.remove(player.getUniqueId());
            player.sendMessage(ChatColor.YELLOW + "チェスト選択モードの時間切れです。");
            return null;
        }
        return pending;
    }

    public void cancelSelection(Player player) {
        pendingSelections.remove(player.getUniqueId());
    }

    public void handleSelectedChest(Player player, Block block, SelectionMode mode) {
        StorageRef storage = canonicalStorageRef(block);

        if (mode == SelectionMode.ADD) {
            int max = Math.max(1, plugin.getConfig().getInt("storage.max-linked-chests", 32));
            List<StorageRef> current = dataStore.getStorages(player.getUniqueId());
            if (current.size() >= max && !player.hasPermission("smartcraft.admin")) {
                player.sendMessage(ChatColor.RED + "登録できるチェストは最大" + max + "個です。");
                return;
            }

            UUID owner = dataStore.getStorageOwner(storage);
            if (owner != null && !owner.equals(player.getUniqueId())) {
                player.sendMessage(ChatColor.RED + "このチェストは別のプレイヤーの素材倉庫として登録されています。");
                return;
            }

            if (dataStore.addStorage(player.getUniqueId(), storage)) {
                player.sendMessage(ChatColor.GREEN + "素材倉庫に登録しました: " + storage.display());
            } else {
                player.sendMessage(ChatColor.YELLOW + "このチェストはすでに登録されています。");
            }
            return;
        }

        if (dataStore.removeStorage(player.getUniqueId(), storage)) {
            player.sendMessage(ChatColor.GREEN + "素材倉庫から解除しました: " + storage.display());
        } else {
            player.sendMessage(ChatColor.YELLOW + "このチェストは自分の素材倉庫に登録されていません。");
        }
    }


    private StorageRef canonicalStorageRef(Block block) {
        if (!(block.getState() instanceof Chest chest)) {
            return StorageRef.from(block.getLocation());
        }
        Inventory inventory = chest.getInventory();
        if (!(inventory.getHolder() instanceof DoubleChest doubleChest)) {
            return StorageRef.from(block.getLocation());
        }

        Location best = block.getLocation();
        InventoryHolder left = doubleChest.getLeftSide();
        InventoryHolder right = doubleChest.getRightSide();
        if (left instanceof Chest leftChest) {
            best = smaller(best, leftChest.getBlock().getLocation());
        }
        if (right instanceof Chest rightChest) {
            best = smaller(best, rightChest.getBlock().getLocation());
        }
        return StorageRef.from(best);
    }

    private Location smaller(Location first, Location second) {
        if (second.getBlockX() != first.getBlockX()) {
            return second.getBlockX() < first.getBlockX() ? second : first;
        }
        if (second.getBlockY() != first.getBlockY()) {
            return second.getBlockY() < first.getBlockY() ? second : first;
        }
        return second.getBlockZ() < first.getBlockZ() ? second : first;
    }

    public ResolvedStorage resolveInventories(Player player) {
        List<StorageRef> refs = dataStore.getStorages(player.getUniqueId());
        Map<String, Inventory> uniqueInventories = new LinkedHashMap<>();
        Set<StorageRef> stale = new HashSet<>();
        int unavailable = 0;

        for (StorageRef ref : refs) {
            World world = ref.resolveWorld();
            if (world == null) {
                unavailable++;
                continue;
            }

            world.getChunkAt(ref.x() >> 4, ref.z() >> 4);
            Block block = world.getBlockAt(ref.x(), ref.y(), ref.z());
            if (!isSupportedChest(block.getType()) || !(block.getState() instanceof Chest chest)) {
                stale.add(ref);
                unavailable++;
                continue;
            }

            if (plugin.getConfig().getBoolean("storage.skip-locked-chests", true) && chest.isLocked()) {
                unavailable++;
                continue;
            }

            Inventory inventory = chest.getInventory();
            uniqueInventories.putIfAbsent(inventoryKey(inventory, ref), inventory);
        }

        if (!stale.isEmpty()) {
            dataStore.removeStorages(player.getUniqueId(), stale);
        }

        return new ResolvedStorage(new ArrayList<>(uniqueInventories.values()), unavailable);
    }

    public List<StorageRef> getStorages(Player player) {
        return dataStore.getStorages(player.getUniqueId());
    }

    public void clearStorages(Player player) {
        dataStore.clearStorages(player.getUniqueId());
    }

    public static boolean isSupportedChest(Material material) {
        return material == Material.CHEST || material == Material.TRAPPED_CHEST;
    }

    private String inventoryKey(Inventory inventory, StorageRef fallback) {
        InventoryHolder holder = inventory.getHolder();
        if (holder instanceof DoubleChest doubleChest) {
            Location location = doubleChest.getLocation();
            World world = location.getWorld();
            if (world != null) {
                return "double:" + world.getUID() + ":" + location.getX() + ":" + location.getY() + ":" + location.getZ();
            }
        }

        Location location = inventory.getLocation();
        if (location != null && location.getWorld() != null) {
            return "inventory:" + location.getWorld().getUID() + ":"
                    + location.getX() + ":" + location.getY() + ":" + location.getZ();
        }

        return "fallback:" + fallback.serialize();
    }
}
