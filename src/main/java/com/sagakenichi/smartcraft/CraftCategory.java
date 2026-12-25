package com.sagakenichi.smartcraft;

import org.bukkit.Material;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Top-level recipe categories shown by the SmartCraft GUI.
 *
 * <p>Classification is intentionally based on stable Bukkit Material names so
 * the plugin does not depend on internal Minecraft registries or NMS classes.</p>
 */
public enum CraftCategory {

    BUILDING(
            "建築ブロック",
            "建築",
            Material.BRICKS,
            List.of("木材、石、レンガ、階段、ハーフブロックなど")
    ),
    COLORED(
            "色付きブロック",
            "色付き",
            Material.CYAN_CONCRETE,
            List.of("羊毛、コンクリート、テラコッタ、ガラスなど")
    ),
    NATURAL(
            "自然ブロック",
            "自然",
            Material.OAK_LEAVES,
            List.of("土、鉱石、花、木の葉、氷、植物など")
    ),
    FUNCTIONAL(
            "機能的ブロック",
            "機能",
            Material.CRAFTING_TABLE,
            List.of("作業台、チェスト、ベッド、看板、設備など")
    ),
    REDSTONE(
            "レッドストーン",
            "赤石",
            Material.REDSTONE,
            List.of("ピストン、レバー、回路部品など")
    ),
    TRANSPORT(
            "運送",
            "運送",
            Material.MINECART,
            List.of("トロッコ、レール、ボートなど")
    ),
    TOOLS(
            "道具とユーティリティ",
            "道具",
            Material.IRON_PICKAXE,
            List.of("ツルハシ、シャベル、バケツ、時計など")
    ),
    COMBAT(
            "戦闘",
            "戦闘",
            Material.DIAMOND_SWORD,
            List.of("剣、弓、矢、防具、盾など")
    ),
    FOOD_DRINK(
            "食べ物と飲み物",
            "食料",
            Material.APPLE,
            List.of("食料、飲み物、ポーションなど")
    ),
    MATERIALS(
            "材料",
            "材料",
            Material.DIAMOND,
            List.of("インゴット、宝石、染料、ドロップ品など")
    );

    private static final Set<String> REDSTONE_EXACT = Set.of(
            "REDSTONE", "REDSTONE_BLOCK", "REDSTONE_TORCH", "REDSTONE_WALL_TORCH",
            "REDSTONE_LAMP", "REPEATER", "COMPARATOR", "PISTON", "STICKY_PISTON",
            "OBSERVER", "LEVER", "TRIPWIRE_HOOK", "TARGET", "DAYLIGHT_DETECTOR",
            "HOPPER", "DROPPER", "DISPENSER", "NOTE_BLOCK", "TNT", "CRAFTER",
            "LIGHTNING_ROD", "SCULK_SENSOR", "CALIBRATED_SCULK_SENSOR"
    );

    private static final Set<String> TOOL_EXACT = Set.of(
            "SHEARS", "FLINT_AND_STEEL", "FISHING_ROD", "CLOCK", "COMPASS",
            "RECOVERY_COMPASS", "SPYGLASS", "BRUSH", "LEAD", "NAME_TAG",
            "MAP", "FILLED_MAP", "ELYTRA", "BUNDLE", "FIREWORK_ROCKET"
    );

    private static final Set<String> FUNCTIONAL_EXACT = Set.of(
            "CRAFTING_TABLE", "CHEST", "TRAPPED_CHEST", "ENDER_CHEST", "BARREL",
            "FURNACE", "BLAST_FURNACE", "SMOKER", "CARTOGRAPHY_TABLE",
            "FLETCHING_TABLE", "SMITHING_TABLE", "LOOM", "STONECUTTER",
            "GRINDSTONE", "LECTERN", "ENCHANTING_TABLE", "BREWING_STAND",
            "CAULDRON", "COMPOSTER", "BEEHIVE", "BEE_NEST", "RESPAWN_ANCHOR",
            "LODESTONE", "BEACON", "CONDUIT", "DECORATED_POT", "FLOWER_POT",
            "ARMOR_STAND", "ITEM_FRAME", "GLOW_ITEM_FRAME", "PAINTING",
            "LADDER", "SCAFFOLDING", "BELL", "CAMPFIRE", "SOUL_CAMPFIRE",
            "TORCH", "SOUL_TORCH", "LANTERN", "SOUL_LANTERN", "END_ROD",
            "BOOKSHELF", "CHISELED_BOOKSHELF", "JUKEBOX"
    );

    private static final Set<String> NATURAL_EXACT = Set.of(
            "DIRT", "COARSE_DIRT", "ROOTED_DIRT", "GRASS_BLOCK", "PODZOL",
            "MYCELIUM", "MUD", "MUDDY_MANGROVE_ROOTS", "CLAY", "SAND",
            "RED_SAND", "GRAVEL", "SOUL_SAND", "SOUL_SOIL", "SNOW", "SNOW_BLOCK",
            "ICE", "PACKED_ICE", "BLUE_ICE", "FROSTED_ICE", "ANCIENT_DEBRIS",
            "NETHERRACK", "END_STONE", "MOSS_BLOCK", "MOSS_CARPET", "SCULK",
            "SCULK_VEIN", "AMETHYST_BLOCK", "BUDDING_AMETHYST", "DRIPSTONE_BLOCK",
            "POINTED_DRIPSTONE", "CALCITE", "TUFF"
    );

    private final String displayName;
    private final String shortName;
    private final Material icon;
    private final List<String> description;

    CraftCategory(String displayName, String shortName, Material icon, List<String> description) {
        this.displayName = displayName;
        this.shortName = shortName;
        this.icon = icon;
        this.description = List.copyOf(description);
    }

    public String displayName() {
        return displayName;
    }

    public String shortName() {
        return shortName;
    }

    public Material icon() {
        return icon;
    }

    public List<String> description() {
        return description;
    }

    /**
     * Returns exactly one category for every Material.
     */
    public static CraftCategory classify(Material material) {
        String name = material.name().toUpperCase(Locale.ROOT);

        if (isColoredBlock(name)) {
            return COLORED;
        }
        if (isRedstone(name)) {
            return REDSTONE;
        }
        if (isTransport(name)) {
            return TRANSPORT;
        }
        if (isCombat(name)) {
            return COMBAT;
        }
        if (isTool(name)) {
            return TOOLS;
        }
        if (isFoodOrDrink(material, name)) {
            return FOOD_DRINK;
        }
        if (isFunctional(name)) {
            return FUNCTIONAL;
        }
        if (isNatural(name)) {
            return NATURAL;
        }
        if (material.isBlock()) {
            return BUILDING;
        }
        return MATERIALS;
    }

    private static boolean isColoredBlock(String name) {
        return name.equals("GLASS")
                || name.equals("GLASS_PANE")
                || name.equals("TINTED_GLASS")
                || name.equals("TERRACOTTA")
                || name.endsWith("_WOOL")
                || name.endsWith("_CARPET")
                || name.endsWith("_CONCRETE")
                || name.endsWith("_CONCRETE_POWDER")
                || name.endsWith("_TERRACOTTA")
                || name.endsWith("_GLAZED_TERRACOTTA")
                || name.endsWith("_STAINED_GLASS")
                || name.endsWith("_STAINED_GLASS_PANE");
    }

    private static boolean isRedstone(String name) {
        return REDSTONE_EXACT.contains(name)
                || name.endsWith("_BUTTON")
                || name.endsWith("_PRESSURE_PLATE");
    }

    private static boolean isTransport(String name) {
        return name.equals("RAIL")
                || name.endsWith("_RAIL")
                || name.contains("MINECART")
                || name.endsWith("_BOAT")
                || name.endsWith("_CHEST_BOAT")
                || name.endsWith("_RAFT")
                || name.endsWith("_CHEST_RAFT")
                || name.equals("SADDLE")
                || name.equals("CARROT_ON_A_STICK")
                || name.equals("WARPED_FUNGUS_ON_A_STICK");
    }

    private static boolean isCombat(String name) {
        return name.endsWith("_SWORD")
                || name.equals("BOW")
                || name.equals("CROSSBOW")
                || name.equals("TRIDENT")
                || name.equals("MACE")
                || name.equals("SHIELD")
                || name.equals("ARROW")
                || name.equals("SPECTRAL_ARROW")
                || name.equals("TIPPED_ARROW")
                || name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS")
                || name.endsWith("_HORSE_ARMOR")
                || name.equals("WOLF_ARMOR")
                || name.equals("TOTEM_OF_UNDYING");
    }

    private static boolean isTool(String name) {
        return TOOL_EXACT.contains(name)
                || name.endsWith("_PICKAXE")
                || name.endsWith("_AXE")
                || name.endsWith("_SHOVEL")
                || name.endsWith("_HOE")
                || name.equals("BUCKET")
                || name.endsWith("_BUCKET");
    }

    private static boolean isFoodOrDrink(Material material, String name) {
        return material.isEdible()
                || name.equals("POTION")
                || name.equals("SPLASH_POTION")
                || name.equals("LINGERING_POTION")
                || name.equals("MILK_BUCKET")
                || name.equals("HONEY_BOTTLE")
                || name.equals("OMINOUS_BOTTLE");
    }

    private static boolean isFunctional(String name) {
        return FUNCTIONAL_EXACT.contains(name)
                || name.endsWith("_BED")
                || name.endsWith("_SIGN")
                || name.endsWith("_HANGING_SIGN")
                || name.endsWith("_BANNER")
                || name.endsWith("_SHULKER_BOX")
                || name.endsWith("_ANVIL");
    }

    private static boolean isNatural(String name) {
        return NATURAL_EXACT.contains(name)
                || name.endsWith("_ORE")
                || name.endsWith("_LEAVES")
                || name.endsWith("_SAPLING")
                || name.endsWith("_FLOWER")
                || name.endsWith("_TULIP")
                || name.endsWith("_MUSHROOM")
                || name.endsWith("_CORAL")
                || name.endsWith("_CORAL_BLOCK")
                || name.endsWith("_CORAL_FAN")
                || name.endsWith("_LOG")
                || name.endsWith("_WOOD")
                || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE")
                || name.contains("VINE")
                || name.contains("ROOTS")
                || name.contains("AZALEA")
                || name.contains("MOSS")
                || name.contains("KELP")
                || name.contains("SEAGRASS")
                || name.contains("BAMBOO")
                || name.contains("CACTUS")
                || name.contains("LILY")
                || name.contains("DRIPLEAF")
                || name.contains("SCULK");
    }
}
