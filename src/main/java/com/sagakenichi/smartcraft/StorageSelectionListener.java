package com.sagakenichi.smartcraft;

import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class StorageSelectionListener implements Listener {

    private final StorageManager storageManager;

    public StorageSelectionListener(StorageManager storageManager) {
        this.storageManager = storageManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        StorageManager.PendingSelection pending = storageManager.getPendingSelection(player);
        if (pending == null) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null || !StorageManager.isSupportedChest(block.getType())) {
            player.sendMessage(ChatColor.YELLOW + "素材倉庫に使うチェストを左クリックしてください。");
            return;
        }

        event.setCancelled(true);
        storageManager.cancelSelection(player);
        storageManager.handleSelectedChest(player, block, pending.mode());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        storageManager.cancelSelection(event.getPlayer());
    }
}
