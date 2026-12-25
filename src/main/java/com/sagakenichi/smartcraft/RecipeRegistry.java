package com.sagakenichi.smartcraft;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class RecipeRegistry {

    private final SmartCraftPlugin plugin;
    private final Map<Material, List<RecipeDefinition>> recipesByResult = new EnumMap<>(Material.class);
    private final Map<CraftCategory, List<Material>> materialsByCategory = new EnumMap<>(CraftCategory.class);
    private List<Material> availableMaterials = List.of();

    public RecipeRegistry(SmartCraftPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        recipesByResult.clear();
        materialsByCategory.clear();
        Iterator<Recipe> iterator = Bukkit.recipeIterator();
        int loaded = 0;

        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();
            RecipeDefinition definition = convert(recipe);
            if (definition == null) {
                continue;
            }
            recipesByResult
                    .computeIfAbsent(definition.result().getType(), ignored -> new ArrayList<>())
                    .add(definition);
            loaded++;
        }

        for (List<RecipeDefinition> definitions : recipesByResult.values()) {
            definitions.sort(Comparator.comparing(RecipeDefinition::key));
        }

        availableMaterials = SurvivalItemRegistry.items();

        for (CraftCategory category : CraftCategory.values()) {
            materialsByCategory.put(category, new ArrayList<>());
        }
        for (Material material : availableMaterials) {
            materialsByCategory.get(CraftCategory.classify(material)).add(material);
        }
        for (Map.Entry<CraftCategory, List<Material>> entry : materialsByCategory.entrySet()) {
            entry.setValue(List.copyOf(entry.getValue()));
        }

        plugin.getLogger().info(
                "Loaded " + loaded + " shaped/shapeless recipes. Search catalogue contains "
                        + availableMaterials.size() + " survival-obtainable item materials."
        );
    }

    public List<RecipeDefinition> getRecipes(Material material) {
        return recipesByResult.getOrDefault(material, List.of());
    }

    public List<Material> getAvailableMaterials() {
        return availableMaterials;
    }

    /** Retained for compatibility with previous source and extensions. */
    public List<Material> getCraftableMaterials() {
        return availableMaterials;
    }

    public List<Material> getCraftableMaterials(CraftCategory category) {
        return materialsByCategory.getOrDefault(category, List.of());
    }

    public boolean isSupported(Material material) {
        return SurvivalItemRegistry.isSurvivalObtainable(material);
    }

    public boolean isCraftable(Material material) {
        return recipesByResult.containsKey(material);
    }

    private RecipeDefinition convert(Recipe recipe) {
        ItemStack result = recipe.getResult();
        if (result == null || result.getType().isAir() || !result.getType().isItem() || result.getAmount() <= 0) {
            return null;
        }

        String key = recipe instanceof Keyed keyed
                ? keyed.getKey().toString()
                : recipe.getClass().getName() + ":" + result.getType().name();

        if (recipe instanceof ShapedRecipe shaped) {
            Map<Character, RecipeChoice> choiceMap = shaped.getChoiceMap();
            List<RecipeChoice> ingredients = new ArrayList<>();
            for (String row : shaped.getShape()) {
                for (char symbol : row.toCharArray()) {
                    if (symbol == ' ') {
                        continue;
                    }
                    RecipeChoice choice = choiceMap.get(symbol);
                    if (choice == null) {
                        return null;
                    }
                    ingredients.add(choice.clone());
                }
            }
            return new RecipeDefinition(key, result, ingredients);
        }

        if (recipe instanceof ShapelessRecipe shapeless) {
            List<RecipeChoice> ingredients = new ArrayList<>();
            for (RecipeChoice choice : shapeless.getChoiceList()) {
                if (choice == null) {
                    return null;
                }
                ingredients.add(choice.clone());
            }
            return new RecipeDefinition(key, result, ingredients);
        }

        return null;
    }
}
