package com.sagakenichi.smartcraft;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

public final class CraftGuiHolder implements InventoryHolder {

    private final int page;
    private final boolean favoritesOnly;
    private final CraftCategory category;
    private final String searchQuery;
    private final Map<Integer, Material> materialsBySlot = new HashMap<>();
    private Inventory inventory;

    public CraftGuiHolder(int page, boolean favoritesOnly, CraftCategory category, String searchQuery) {
        this.page = page;
        this.favoritesOnly = favoritesOnly;
        this.category = category;
        this.searchQuery = searchQuery == null ? "" : searchQuery;
    }

    public CraftGuiHolder(int page, boolean favoritesOnly, CraftCategory category) {
        this(page, favoritesOnly, category, "");
    }

    public CraftGuiHolder(int page, boolean favoritesOnly) {
        this(page, favoritesOnly, null, "");
    }

    public int page() {
        return page;
    }

    public boolean favoritesOnly() {
        return favoritesOnly;
    }

    public CraftCategory category() {
        return category;
    }

    public String searchQuery() {
        return searchQuery;
    }

    public boolean searching() {
        return !searchQuery.isBlank();
    }

    public void setMaterial(int slot, Material material) {
        materialsBySlot.put(slot, material);
    }

    public Material getMaterial(int slot) {
        return materialsBySlot.get(slot);
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
