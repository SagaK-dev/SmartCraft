package com.sagakenichi.smartcraft;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;

import java.util.List;

public record RecipeDefinition(String key, ItemStack result, List<RecipeChoice> ingredients) {

    public RecipeDefinition {
        result = result.clone();
        ingredients = List.copyOf(ingredients);
    }
}
