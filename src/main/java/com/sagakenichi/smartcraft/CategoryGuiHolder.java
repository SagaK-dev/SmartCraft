package com.sagakenichi.smartcraft;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

public final class CategoryGuiHolder implements InventoryHolder {

    private final Map<Integer, CraftCategory> categoriesBySlot = new HashMap<>();
    private Inventory inventory;

    public void setCategory(int slot, CraftCategory category) {
        categoriesBySlot.put(slot, category);
    }

    public CraftCategory getCategory(int slot) {
        return categoriesBySlot.get(slot);
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
