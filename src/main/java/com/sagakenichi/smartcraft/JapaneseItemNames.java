package com.sagakenichi.smartcraft;

import org.bukkit.Material;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lightweight Japanese item-name index for GUI search.
 *
 * <p>The implementation intentionally avoids NMS and client language files.
 * Exact names cover commonly crafted items, while compositional prefix/suffix
 * rules cover colored blocks, wood families, tools, armor and building parts.
 * English material IDs remain searchable as a fallback.</p>
 */
public final class JapaneseItemNames {

    private static final Map<String, String> EXACT = new LinkedHashMap<>();
    private static final Map<String, String> PREFIX = new LinkedHashMap<>();
    private static final Map<String, String> TOKEN = new LinkedHashMap<>();
    private static final List<Map.Entry<String, String>> SUFFIXES = new ArrayList<>();

    static {
        // Common exact item names and useful Japanese aliases.
        exact("CRAFTING_TABLE", "作業台");
        exact("CHEST", "チェスト");
        exact("TRAPPED_CHEST", "トラップチェスト");
        exact("ENDER_CHEST", "エンダーチェスト");
        exact("BARREL", "樽");
        exact("FURNACE", "かまど");
        exact("BLAST_FURNACE", "溶鉱炉");
        exact("SMOKER", "燻製器");
        exact("STONECUTTER", "石切台");
        exact("SMITHING_TABLE", "鍛冶台");
        exact("CARTOGRAPHY_TABLE", "製図台");
        exact("FLETCHING_TABLE", "矢細工台");
        exact("LOOM", "機織り機");
        exact("GRINDSTONE", "砥石");
        exact("LECTERN", "書見台");
        exact("ENCHANTING_TABLE", "エンチャントテーブル");
        exact("BREWING_STAND", "醸造台");
        exact("CAULDRON", "大釜");
        exact("COMPOSTER", "コンポスター");
        exact("ANVIL", "金床");
        exact("CHIPPED_ANVIL", "欠けた金床");
        exact("DAMAGED_ANVIL", "壊れかけの金床");
        exact("BOOKSHELF", "本棚");
        exact("CHISELED_BOOKSHELF", "模様入りの本棚");
        exact("LADDER", "はしご");
        exact("SCAFFOLDING", "足場");
        exact("TORCH", "松明");
        exact("SOUL_TORCH", "魂の松明");
        exact("LANTERN", "ランタン");
        exact("SOUL_LANTERN", "魂のランタン");
        exact("CAMPFIRE", "焚き火");
        exact("SOUL_CAMPFIRE", "魂の焚き火");
        exact("GLASS", "ガラス");
        exact("GLASS_PANE", "板ガラス");
        exact("TINTED_GLASS", "遮光ガラス");
        exact("BRICKS", "レンガブロック");
        exact("BRICK", "レンガ");
        exact("STONE", "石");
        exact("COBBLESTONE", "丸石");
        exact("MOSSY_COBBLESTONE", "苔むした丸石");
        exact("STONE_BRICKS", "石レンガ");
        exact("MOSSY_STONE_BRICKS", "苔むした石レンガ");
        exact("DEEPSLATE", "深層岩");
        exact("COBBLED_DEEPSLATE", "深層岩の丸石");
        exact("DIRT", "土");
        exact("GRASS_BLOCK", "草ブロック");
        exact("SAND", "砂");
        exact("RED_SAND", "赤い砂");
        exact("GRAVEL", "砂利");
        exact("CLAY", "粘土");
        exact("MUD", "泥");
        exact("SNOW_BLOCK", "雪ブロック");
        exact("ICE", "氷");
        exact("PACKED_ICE", "氷塊");
        exact("BLUE_ICE", "青氷");
        exact("OBSIDIAN", "黒曜石");
        exact("CRYING_OBSIDIAN", "泣く黒曜石");
        exact("NETHERRACK", "ネザーラック");
        exact("END_STONE", "エンドストーン");
        exact("GLOWSTONE", "グロウストーン");
        exact("SEA_LANTERN", "シーランタン");
        exact("PRISMARINE", "プリズマリン");
        exact("DARK_PRISMARINE", "ダークプリズマリン");
        exact("QUARTZ_BLOCK", "クォーツブロック");
        exact("AMETHYST_BLOCK", "アメジストブロック");
        exact("REDSTONE", "レッドストーン");
        exact("REDSTONE_BLOCK", "レッドストーンブロック");
        exact("REDSTONE_TORCH", "レッドストーントーチ");
        exact("REDSTONE_LAMP", "レッドストーンランプ");
        exact("REPEATER", "レッドストーンリピーター");
        exact("COMPARATOR", "レッドストーンコンパレーター");
        exact("PISTON", "ピストン");
        exact("STICKY_PISTON", "粘着ピストン");
        exact("OBSERVER", "オブザーバー");
        exact("LEVER", "レバー");
        exact("HOPPER", "ホッパー");
        exact("DROPPER", "ドロッパー");
        exact("DISPENSER", "ディスペンサー");
        exact("TARGET", "的");
        exact("DAYLIGHT_DETECTOR", "日照センサー");
        exact("NOTE_BLOCK", "音符ブロック");
        exact("TNT", "TNT");
        exact("CRAFTER", "自動作業台");
        exact("RAIL", "レール");
        exact("POWERED_RAIL", "パワードレール");
        exact("DETECTOR_RAIL", "ディテクターレール");
        exact("ACTIVATOR_RAIL", "アクティベーターレール");
        exact("MINECART", "トロッコ");
        exact("CHEST_MINECART", "チェスト付きトロッコ");
        exact("HOPPER_MINECART", "ホッパー付きトロッコ");
        exact("FURNACE_MINECART", "かまど付きトロッコ");
        exact("TNT_MINECART", "TNT付きトロッコ");
        exact("SHEARS", "ハサミ");
        exact("FLINT_AND_STEEL", "火打石と打ち金");
        exact("FISHING_ROD", "釣竿");
        exact("CLOCK", "時計");
        exact("COMPASS", "コンパス");
        exact("RECOVERY_COMPASS", "リカバリーコンパス");
        exact("SPYGLASS", "望遠鏡");
        exact("BRUSH", "ブラシ");
        exact("BUCKET", "バケツ");
        exact("WATER_BUCKET", "水入りバケツ");
        exact("LAVA_BUCKET", "溶岩入りバケツ");
        exact("MILK_BUCKET", "ミルク入りバケツ");
        exact("BOW", "弓");
        exact("CROSSBOW", "クロスボウ");
        exact("TRIDENT", "トライデント");
        exact("MACE", "メイス");
        exact("SHIELD", "盾");
        exact("ARROW", "矢");
        exact("SPECTRAL_ARROW", "光の矢");
        exact("APPLE", "リンゴ");
        exact("GOLDEN_APPLE", "金のリンゴ");
        exact("ENCHANTED_GOLDEN_APPLE", "エンチャントされた金のリンゴ");
        exact("BREAD", "パン");
        exact("CAKE", "ケーキ");
        exact("COOKIE", "クッキー");
        exact("PUMPKIN_PIE", "パンプキンパイ");
        exact("MUSHROOM_STEW", "キノコシチュー");
        exact("RABBIT_STEW", "ウサギシチュー");
        exact("BEETROOT_SOUP", "ビートルートスープ");
        exact("POTION", "ポーション");
        exact("SPLASH_POTION", "スプラッシュポーション");
        exact("LINGERING_POTION", "残留ポーション");
        exact("HONEY_BOTTLE", "ハチミツ入りの瓶");
        exact("IRON_INGOT", "鉄インゴット");
        exact("GOLD_INGOT", "金インゴット");
        exact("COPPER_INGOT", "銅インゴット");
        exact("NETHERITE_INGOT", "ネザライトインゴット");
        exact("IRON_NUGGET", "鉄塊");
        exact("GOLD_NUGGET", "金塊");
        exact("DIAMOND", "ダイヤモンド");
        exact("EMERALD", "エメラルド");
        exact("LAPIS_LAZULI", "ラピスラズリ");
        exact("COAL", "石炭");
        exact("CHARCOAL", "木炭");
        exact("QUARTZ", "ネザークォーツ");
        exact("AMETHYST_SHARD", "アメジストの欠片");
        exact("STICK", "棒");
        exact("STRING", "糸");
        exact("PAPER", "紙");
        exact("BOOK", "本");
        exact("LEATHER", "革");
        exact("FEATHER", "羽根");
        exact("BONE", "骨");
        exact("BONE_MEAL", "骨粉");
        exact("GUNPOWDER", "火薬");
        exact("ROTTEN_FLESH", "腐った肉");
        exact("ENDER_PEARL", "エンダーパール");
        exact("BLAZE_ROD", "ブレイズロッド");
        exact("SLIME_BALL", "スライムボール");
        exact("HONEYCOMB", "ハニカム");

        // Survival-only, exploration, loot, mob-drop and utility items.
        exact("ELYTRA", "エリトラ");
        exact("TOTEM_OF_UNDYING", "不死のトーテム");
        exact("DRAGON_EGG", "ドラゴンの卵");
        exact("DRAGON_BREATH", "ドラゴンブレス");
        exact("HEART_OF_THE_SEA", "海洋の心");
        exact("NAUTILUS_SHELL", "オウムガイの殻");
        exact("NETHER_STAR", "ネザースター");
        exact("SHULKER_SHELL", "シュルカーの殻");
        exact("GHAST_TEAR", "ガストの涙");
        exact("MAGMA_CREAM", "マグマクリーム");
        exact("PHANTOM_MEMBRANE", "ファントムの皮膜");
        exact("RABBIT_FOOT", "ウサギの足");
        exact("RABBIT_HIDE", "ウサギの皮");
        exact("SPIDER_EYE", "クモの目");
        exact("FERMENTED_SPIDER_EYE", "発酵したクモの目");
        exact("BREEZE_ROD", "ブリーズロッド");
        exact("WIND_CHARGE", "ウィンドチャージ");
        exact("HEAVY_CORE", "ヘビーコア");
        exact("TRIAL_KEY", "試練の鍵");
        exact("OMINOUS_TRIAL_KEY", "不吉な試練の鍵");
        exact("OMINOUS_BOTTLE", "不吉な瓶");
        exact("ARMADILLO_SCUTE", "アルマジロのウロコ");
        exact("SCUTE", "カメのウロコ");
        exact("TURTLE_HELMET", "カメの甲羅");
        exact("SADDLE", "鞍");
        exact("NAME_TAG", "名札");
        exact("LEAD", "リード");
        exact("EXPERIENCE_BOTTLE", "エンチャントの瓶");
        exact("ENCHANTED_BOOK", "エンチャントの本");
        exact("FIREWORK_ROCKET", "ロケット花火");
        exact("FIREWORK_STAR", "花火の星");
        exact("ECHO_SHARD", "残響の欠片");
        exact("DISC_FRAGMENT_5", "レコードの破片");
        exact("GOAT_HORN", "ヤギの角");
        exact("PRISMARINE_SHARD", "プリズマリンの欠片");
        exact("PRISMARINE_CRYSTALS", "プリズマリンクリスタル");
        exact("BLAZE_POWDER", "ブレイズパウダー");
        exact("ENDER_EYE", "エンダーアイ");
        exact("GLOW_INK_SAC", "輝くイカスミ");
        exact("INK_SAC", "イカスミ");
        exact("FLINT", "火打石");
        exact("CLAY_BALL", "粘土玉");
        exact("SNOWBALL", "雪玉");
        exact("EGG", "卵");
        exact("COBWEB", "クモの巣");
        exact("WITHER_SKELETON_SKULL", "ウィザースケルトンの頭蓋骨");
        exact("ZOMBIE_HEAD", "ゾンビの頭");
        exact("SKELETON_SKULL", "スケルトンの頭蓋骨");
        exact("CREEPER_HEAD", "クリーパーの頭");
        exact("PIGLIN_HEAD", "ピグリンの頭");
        exact("DRAGON_HEAD", "ドラゴンの頭");

        // Prefixes used by compositional names.
        prefix("WHITE", "白色"); prefix("ORANGE", "橙色"); prefix("MAGENTA", "赤紫色");
        prefix("LIGHT_BLUE", "空色"); prefix("YELLOW", "黄色"); prefix("LIME", "黄緑色");
        prefix("PINK", "桃色"); prefix("GRAY", "灰色"); prefix("LIGHT_GRAY", "薄灰色");
        prefix("CYAN", "青緑色"); prefix("PURPLE", "紫色"); prefix("BLUE", "青色");
        prefix("BROWN", "茶色"); prefix("GREEN", "緑色"); prefix("RED", "赤色");
        prefix("BLACK", "黒色");
        prefix("OAK", "オーク"); prefix("SPRUCE", "トウヒ"); prefix("BIRCH", "シラカバ");
        prefix("JUNGLE", "ジャングル"); prefix("ACACIA", "アカシア"); prefix("DARK_OAK", "ダークオーク");
        prefix("MANGROVE", "マングローブ"); prefix("CHERRY", "サクラ"); prefix("BAMBOO", "竹");
        prefix("PALE_OAK", "ペールオーク"); prefix("CRIMSON", "真紅"); prefix("WARPED", "歪んだ");
        prefix("WOODEN", "木"); prefix("STONE", "石"); prefix("GOLDEN", "金");
        prefix("IRON", "鉄"); prefix("DIAMOND", "ダイヤモンド"); prefix("NETHERITE", "ネザライト");
        prefix("LEATHER", "革"); prefix("CHAINMAIL", "チェーン");
        prefix("COPPER", "銅"); prefix("EXPOSED_COPPER", "風化した銅");
        prefix("WEATHERED_COPPER", "錆びた銅"); prefix("OXIDIZED_COPPER", "酸化した銅");
        prefix("WAXED_COPPER", "錆止めされた銅");
        prefix("WAXED_EXPOSED_COPPER", "錆止めされた風化した銅");
        prefix("WAXED_WEATHERED_COPPER", "錆止めされた錆びた銅");
        prefix("WAXED_OXIDIZED_COPPER", "錆止めされた酸化した銅");
        prefix("STONE_BRICK", "石レンガ"); prefix("MOSSY_STONE_BRICK", "苔むした石レンガ");
        prefix("COBBLESTONE", "丸石"); prefix("MOSSY_COBBLESTONE", "苔むした丸石");
        prefix("BRICK", "レンガ"); prefix("NETHER_BRICK", "ネザーレンガ");
        prefix("RED_NETHER_BRICK", "赤いネザーレンガ"); prefix("QUARTZ", "クォーツ");
        prefix("SANDSTONE", "砂岩"); prefix("RED_SANDSTONE", "赤い砂岩");
        prefix("PRISMARINE", "プリズマリン"); prefix("DARK_PRISMARINE", "ダークプリズマリン");
        prefix("PURPUR", "プルプァ"); prefix("END_STONE_BRICK", "エンドストーンレンガ");
        prefix("DEEPSLATE_BRICK", "深層岩レンガ"); prefix("DEEPSLATE_TILE", "深層岩タイル");
        prefix("COBBLED_DEEPSLATE", "深層岩の丸石"); prefix("POLISHED_DEEPSLATE", "磨かれた深層岩");
        prefix("TUFF", "凝灰岩"); prefix("POLISHED_TUFF", "磨かれた凝灰岩");
        prefix("TUFF_BRICK", "凝灰岩レンガ"); prefix("BLACKSTONE", "ブラックストーン");
        prefix("POLISHED_BLACKSTONE", "磨かれたブラックストーン");

        // Longest suffixes are checked first.
        suffix("STAINED_GLASS_PANE", "色付き板ガラス");
        suffix("GLAZED_TERRACOTTA", "彩釉テラコッタ");
        suffix("CONCRETE_POWDER", "コンクリートパウダー");
        suffix("HANGING_SIGN", "吊り看板");
        suffix("PRESSURE_PLATE", "感圧板");
        suffix("CHEST_BOAT", "チェスト付きボート");
        suffix("CHEST_RAFT", "チェスト付きいかだ");
        suffix("SHULKER_BOX", "シュルカーボックス");
        suffix("STAINED_GLASS", "色付きガラス");
        suffix("TERRACOTTA", "テラコッタ");
        suffix("CONCRETE", "コンクリート");
        suffix("FENCE_GATE", "フェンスゲート");
        suffix("TRAPDOOR", "トラップドア");
        suffix("HORIZONTAL_BANNER", "旗");
        suffix("WALL_BANNER", "壁付きの旗");
        suffix("CHESTPLATE", "チェストプレート");
        suffix("LEGGINGS", "レギンス");
        suffix("PICKAXE", "ツルハシ");
        suffix("SHOVEL", "シャベル");
        suffix("HELMET", "ヘルメット");
        suffix("BOOTS", "ブーツ");
        suffix("SWORD", "剣");
        suffix("AXE", "斧");
        suffix("HOE", "クワ");
        suffix("PLANKS", "板材");
        suffix("STAIRS", "階段");
        suffix("SLAB", "ハーフブロック");
        suffix("WALL", "塀");
        suffix("FENCE", "フェンス");
        suffix("DOOR", "ドア");
        suffix("BUTTON", "ボタン");
        suffix("SIGN", "看板");
        suffix("BANNER", "旗");
        suffix("CARPET", "カーペット");
        suffix("WOOL", "羊毛");
        suffix("BED", "ベッド");
        suffix("CANDLE", "ろうそく");
        suffix("LOG", "原木");
        suffix("WOOD", "木");
        suffix("STEM", "幹");
        suffix("HYPHAE", "菌糸");
        suffix("LEAVES", "葉");
        suffix("SAPLING", "苗木");
        suffix("BOAT", "ボート");
        suffix("RAFT", "いかだ");
        suffix("DYE", "染料");
        suffix("BLOCK", "ブロック");

        // Individual tokens improve partial Japanese searches even when display
        // name generation falls back to English.
        token("PLANKS", "板材"); token("STAIRS", "階段"); token("SLAB", "ハーフブロック");
        token("FENCE", "フェンス"); token("GATE", "ゲート"); token("DOOR", "ドア");
        token("TRAPDOOR", "トラップドア"); token("BUTTON", "ボタン"); token("PRESSURE", "感圧");
        token("PLATE", "板"); token("WOOL", "羊毛"); token("CARPET", "カーペット");
        token("CONCRETE", "コンクリート"); token("POWDER", "パウダー"); token("TERRACOTTA", "テラコッタ");
        token("GLASS", "ガラス"); token("PANE", "板ガラス"); token("LOG", "原木");
        token("WOOD", "木材"); token("LEAVES", "葉"); token("SAPLING", "苗木");
        token("ORE", "鉱石"); token("INGOT", "インゴット"); token("NUGGET", "塊");
        token("SWORD", "剣"); token("PICKAXE", "ツルハシ"); token("AXE", "斧");
        token("SHOVEL", "シャベル"); token("HOE", "クワ"); token("HELMET", "ヘルメット");
        token("CHESTPLATE", "チェストプレート"); token("LEGGINGS", "レギンス"); token("BOOTS", "ブーツ");
        token("BOAT", "ボート"); token("MINECART", "トロッコ"); token("RAIL", "レール");
        token("SIGN", "看板"); token("BED", "ベッド"); token("BANNER", "旗");
        token("DYE", "染料"); token("BRICKS", "レンガ"); token("BRICK", "レンガ");
        token("POLISHED", "磨かれた"); token("CHISELED", "模様入り"); token("CRACKED", "ひび割れた");
        token("MOSSY", "苔むした"); token("CUT", "切り込み入り"); token("WAXED", "錆止め");
        token("EXPOSED", "風化"); token("WEATHERED", "錆びた"); token("OXIDIZED", "酸化");
        token("MUSIC", "レコード"); token("DISC", "レコード"); token("TEMPLATE", "鍛冶型");
        token("POTTERY", "壺"); token("SHERD", "壺の欠片"); token("CORAL", "サンゴ");
        token("FLOWER", "花"); token("SEEDS", "種"); token("RAW", "生"); token("COOKED", "焼いた");
        token("PORKCHOP", "豚肉"); token("BEEF", "牛肉"); token("CHICKEN", "鶏肉");
        token("MUTTON", "羊肉"); token("RABBIT", "ウサギ"); token("COD", "タラ"); token("SALMON", "サケ");
        token("HEAD", "頭"); token("SKULL", "頭蓋骨"); token("SHELL", "殻"); token("SHARD", "欠片");
    }

    private JapaneseItemNames() {
    }

    public static String displayName(Material material) {
        String name = material.name();
        String exact = EXACT.get(name);
        if (exact != null) {
            return exact;
        }

        for (Map.Entry<String, String> suffix : SUFFIXES) {
            String key = suffix.getKey();
            if (name.equals(key)) {
                return suffix.getValue();
            }
            String marker = "_" + key;
            if (name.endsWith(marker)) {
                String prefixKey = name.substring(0, name.length() - marker.length());
                String prefixName = translatePrefix(prefixKey);
                if (!prefixName.isBlank()) {
                    return prefixName + "の" + suffix.getValue();
                }
            }
        }

        return CraftService.humanize(material);
    }

    public static boolean matches(Material material, String query) {
        String normalizedQuery = normalize(query);
        if (normalizedQuery.isBlank()) {
            return true;
        }

        StringBuilder index = new StringBuilder();
        index.append(displayName(material)).append(' ')
                .append(material.name()).append(' ')
                .append(CraftService.humanize(material)).append(' ')
                .append(CraftCategory.classify(material).displayName()).append(' ');

        String exact = EXACT.get(material.name());
        if (exact != null) {
            index.append(exact).append(' ');
        }
        for (String part : material.name().split("_")) {
            String translated = TOKEN.get(part);
            if (translated != null) {
                index.append(translated).append(' ');
            }
        }
        for (Map.Entry<String, String> prefix : PREFIX.entrySet()) {
            if (material.name().startsWith(prefix.getKey() + "_") || material.name().equals(prefix.getKey())) {
                index.append(prefix.getValue()).append(' ');
            }
        }

        return normalize(index.toString()).contains(normalizedQuery);
    }

    private static String translatePrefix(String key) {
        String exact = PREFIX.get(key);
        if (exact != null) {
            return exact;
        }

        List<String> translated = new ArrayList<>();
        for (String token : key.split("_")) {
            String value = TOKEN.get(token);
            if (value != null) {
                translated.add(value);
            }
        }
        return String.join("", translated);
    }

    private static String normalize(String input) {
        if (input == null) {
            return "";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT);
        return normalized
                .replace("minecraft:", "")
                .replace("_", "")
                .replace("-", "")
                .replace(" ", "")
                .replace("　", "")
                .replace("・", "")
                .replace("の", "");
    }

    private static void exact(String key, String value) {
        EXACT.put(key, value);
    }

    private static void prefix(String key, String value) {
        PREFIX.put(key, value);
    }

    private static void suffix(String key, String value) {
        SUFFIXES.add(Map.entry(key, value));
    }

    private static void token(String key, String value) {
        TOKEN.put(key, value);
    }
}
