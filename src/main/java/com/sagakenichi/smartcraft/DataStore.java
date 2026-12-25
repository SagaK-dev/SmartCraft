package com.sagakenichi.smartcraft;

import org.bukkit.Material;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class DataStore {

    private final SmartCraftPlugin plugin;
    private final Path file;
    private final Properties properties = new Properties();

    public DataStore(SmartCraftPlugin plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("data.properties");
        load();
    }

    public synchronized void load() {
        properties.clear();
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                try (InputStream input = Files.newInputStream(file)) {
                    properties.load(input);
                }
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not load data.properties", exception);
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (OutputStream output = Files.newOutputStream(temp)) {
                properties.store(output, "SmartCraftWarehouse player data");
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailure) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not save data.properties", exception);
        }
    }

    public synchronized List<StorageRef> getStorages(UUID playerId) {
        int count = parsePositiveInt(properties.getProperty(storageCountKey(playerId)), 0);
        List<StorageRef> result = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            String raw = properties.getProperty(storageKey(playerId, index));
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                result.add(StorageRef.deserialize(raw));
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Ignoring invalid storage entry for " + playerId + ": " + raw);
            }
        }
        return result;
    }

    public synchronized boolean addStorage(UUID playerId, StorageRef storage) {
        List<StorageRef> storages = getStorages(playerId);
        if (storages.contains(storage)) {
            return false;
        }
        storages.add(storage);
        setStorages(playerId, storages);
        save();
        return true;
    }

    public synchronized boolean removeStorage(UUID playerId, StorageRef storage) {
        List<StorageRef> storages = getStorages(playerId);
        boolean removed = storages.remove(storage);
        if (removed) {
            setStorages(playerId, storages);
            save();
        }
        return removed;
    }

    public synchronized void removeStorages(UUID playerId, Set<StorageRef> storagesToRemove) {
        if (storagesToRemove.isEmpty()) {
            return;
        }
        List<StorageRef> storages = getStorages(playerId);
        if (storages.removeIf(storagesToRemove::contains)) {
            setStorages(playerId, storages);
            save();
        }
    }

    public synchronized void clearStorages(UUID playerId) {
        setStorages(playerId, Collections.emptyList());
        save();
    }

    public synchronized UUID getStorageOwner(StorageRef storage) {
        String serialized = storage.serialize();
        for (String key : properties.stringPropertyNames()) {
            if (!key.startsWith("player.") || !key.contains(".storage.") || key.endsWith(".count")) {
                continue;
            }
            if (serialized.equals(properties.getProperty(key))) {
                String[] parts = key.split("\\.");
                if (parts.length >= 4) {
                    try {
                        return UUID.fromString(parts[1]);
                    } catch (IllegalArgumentException ignored) {
                        // Ignore malformed legacy keys.
                    }
                }
            }
        }
        return null;
    }

    public synchronized Set<Material> getFavorites(UUID playerId) {
        String raw = properties.getProperty(favoritesKey(playerId), "");
        Set<Material> favorites = new LinkedHashSet<>();
        if (raw.isBlank()) {
            return favorites;
        }
        for (String value : raw.split(",")) {
            Material material = Material.matchMaterial(value.trim());
            if (material != null && material.isItem()) {
                favorites.add(material);
            }
        }
        return favorites;
    }

    public synchronized boolean toggleFavorite(UUID playerId, Material material) {
        Set<Material> favorites = getFavorites(playerId);
        boolean added;
        if (favorites.remove(material)) {
            added = false;
        } else {
            favorites.add(material);
            added = true;
        }
        properties.setProperty(
                favoritesKey(playerId),
                favorites.stream().map(Material::name).reduce((a, b) -> a + "," + b).orElse("")
        );
        save();
        return added;
    }

    private void setStorages(UUID playerId, List<StorageRef> storages) {
        int oldCount = parsePositiveInt(properties.getProperty(storageCountKey(playerId)), 0);
        for (int index = 0; index < oldCount; index++) {
            properties.remove(storageKey(playerId, index));
        }
        properties.setProperty(storageCountKey(playerId), Integer.toString(storages.size()));
        for (int index = 0; index < storages.size(); index++) {
            properties.setProperty(storageKey(playerId, index), storages.get(index).serialize());
        }
    }

    private String storageCountKey(UUID playerId) {
        return "player." + playerId + ".storage.count";
    }

    private String storageKey(UUID playerId, int index) {
        return "player." + playerId + ".storage." + index;
    }

    private String favoritesKey(UUID playerId) {
        return "player." + playerId + ".favorites";
    }

    private int parsePositiveInt(String raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Math.max(0, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
