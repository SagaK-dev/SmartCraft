package com.sagakenichi.smartcraft;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class SmartCraftPlugin extends JavaPlugin {

    private DataStore dataStore;
    private RecipeRegistry recipeRegistry;
    private StorageManager storageManager;
    private CraftService craftService;
    private CraftGui craftGui;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        dataStore = new DataStore(this);
        recipeRegistry = new RecipeRegistry(this);
        storageManager = new StorageManager(this, dataStore);
        craftService = new CraftService(this, recipeRegistry, storageManager);
        craftGui = new CraftGui(this, recipeRegistry, dataStore);

        SCraftCommand executor = new SCraftCommand(
                this,
                recipeRegistry,
                storageManager,
                dataStore,
                craftService,
                craftGui
        );
        PluginCommand command = getCommand("scraft");
        if (command == null) {
            throw new IllegalStateException("Command 'scraft' is missing from plugin.yml");
        }
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(new StorageSelectionListener(storageManager), this);
        pluginManager.registerEvents(new GuiListener(this, craftGui, craftService, dataStore, storageManager), this);

        getLogger().info("SmartCraftWarehouse 1.4.1 enabled for Spigot 1.21.1.");
    }

    @Override
    public void onDisable() {
        if (dataStore != null) {
            dataStore.save();
        }
    }
}
