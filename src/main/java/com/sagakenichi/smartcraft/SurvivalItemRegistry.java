package com.sagakenichi.smartcraft;

import org.bukkit.Material;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Public-API-only catalogue of items obtainable during normal survival play.
 *
 * <p>Bukkit does not expose a direct "survival obtainable" flag, so the
 * catalogue starts with every item Material and removes operator-only,
 * technical, creative-only and unobtainable block items.</p>
 */
public final class SurvivalItemRegistry {

    private static final Set<String> EXCLUDED_EXACT = Set.of(
            "AIR", "CAVE_AIR", "VOID_AIR",
            "BARRIER", "LIGHT", "STRUCTURE_VOID",
            "DEBUG_STICK", "KNOWLEDGE_BOOK",
            "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK",
            "COMMAND_BLOCK_MINECART", "STRUCTURE_BLOCK", "JIGSAW",
            "SPAWNER", "TRIAL_SPAWNER", "VAULT",
            "BEDROCK", "END_PORTAL_FRAME", "REINFORCED_DEEPSLATE",
            "BUDDING_AMETHYST", "FROSTED_ICE",
            "SUSPICIOUS_SAND", "SUSPICIOUS_GRAVEL",
            "PLAYER_HEAD", "PLAYER_WALL_HEAD",
            "PETRIFIED_OAK_SLAB"
    );

    private static final List<Material> ITEMS = Arrays.stream(Material.values())
            .filter(SurvivalItemRegistry::isSurvivalObtainable)
            .sorted(Comparator.comparing(Material::name))
            .toList();

    private SurvivalItemRegistry() {
    }

    public static List<Material> items() {
        return ITEMS;
    }

    public static boolean isSurvivalObtainable(Material material) {
        if (material == null || material.isAir() || !material.isItem()) {
            return false;
        }
        String name = material.name();
        if (name.startsWith("LEGACY_") || name.endsWith("_SPAWN_EGG")) {
            return false;
        }
        if (name.startsWith("INFESTED_")) {
            return false;
        }
        return !EXCLUDED_EXACT.contains(name);
    }
}
