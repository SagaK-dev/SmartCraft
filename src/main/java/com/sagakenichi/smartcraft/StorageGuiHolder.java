package com.sagakenichi.smartcraft;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

/** Holder for the personal storage management screen. */
public final class StorageGuiHolder implements InventoryHolder {

    private final Map<Integer, StorageRef> storagesBySlot = new HashMap<>();
    private Inventory inventory;

    public void setStorage(int slot, StorageRef storage) {
        storagesBySlot.put(slot, storage);
    }

    public StorageRef getStorage(int slot) {
        return storagesBySlot.get(slot);
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
