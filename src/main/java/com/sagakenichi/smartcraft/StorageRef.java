package com.sagakenichi.smartcraft;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Objects;
import java.util.UUID;

public record StorageRef(UUID worldId, String worldName, int x, int y, int z) {

    public static StorageRef from(Location location) {
        World world = Objects.requireNonNull(location.getWorld(), "location world");
        return new StorageRef(world.getUID(), world.getName(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    public World resolveWorld() {
        World world = Bukkit.getWorld(worldId);
        return world != null ? world : Bukkit.getWorld(worldName);
    }

    public String serialize() {
        return worldId + "|" + escape(worldName) + "|" + x + "|" + y + "|" + z;
    }

    public static StorageRef deserialize(String value) {
        String[] parts = value.split("\\|", -1);
        if (parts.length != 5) {
            throw new IllegalArgumentException("Invalid storage value: " + value);
        }
        return new StorageRef(
                UUID.fromString(parts[0]),
                unescape(parts[1]),
                Integer.parseInt(parts[2]),
                Integer.parseInt(parts[3]),
                Integer.parseInt(parts[4])
        );
    }

    public String display() {
        return worldName + " (" + x + ", " + y + ", " + z + ")";
    }

    private static String escape(String text) {
        return text.replace("%", "%25").replace("|", "%7C");
    }

    private static String unescape(String text) {
        return text.replace("%7C", "|").replace("%25", "%");
    }
}
