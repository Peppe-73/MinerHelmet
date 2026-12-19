package eu.codexe.minershelmet;

import eu.codexe.minershelmet.commands.MinersHelmetCommand;
import eu.codexe.minershelmet.listeners.CraftListener;
import eu.codexe.minershelmet.listeners.HelmetLightListener;
import eu.codexe.minershelmet.managers.HelmetManager;
import eu.codexe.minershelmet.managers.LanguageManager;
import eu.codexe.minershelmet.managers.LightManager;
import eu.codexe.minershelmet.managers.RecipeManager;
import eu.codexe.minershelmet.utils.PluginConfig;
import org.bukkit.plugin.java.JavaPlugin;

public class MinersHelmetPlugin extends JavaPlugin {

    private static MinersHelmetPlugin instance;

    private PluginConfig pluginConfig;
    private LanguageManager languageManager;
    private HelmetManager helmetManager;
    private LightManager lightManager;
    private RecipeManager recipeManager;

    @Override
    public void onEnable() {
        instance = this;

        // Save default config
        saveDefaultConfig();

        // Initialize config wrapper
        pluginConfig = new PluginConfig(this);

        // Initialize language manager (must come before other managers that use messages)
        languageManager = new LanguageManager(this);

        // Initialize managers
        helmetManager = new HelmetManager(this);
        lightManager = new LightManager(this);
        recipeManager = new RecipeManager(this);

        // Register recipe
        recipeManager.registerRecipe();

        // Register listeners
        getServer().getPluginManager().registerEvents(new HelmetLightListener(this), this);
        getServer().getPluginManager().registerEvents(new CraftListener(this), this);

        // Register commands
        MinersHelmetCommand cmd = new MinersHelmetCommand(this);
        getCommand("minershelmet").setExecutor(cmd);
        getCommand("minershelmet").setTabCompleter(cmd);

        getLogger().info("Miner's Helmet plugin has been enabled!");
        getLogger().info("Recipe registered. Use workbench: [empty][TORCH][empty] / [empty][LEATHER_HELMET][empty] / [empty][empty][empty]");
    }

    @Override
    public void onDisable() {
        // Clean up all light blocks placed by active helmets
        if (lightManager != null) {
            lightManager.removeAllLights();
        }
        getLogger().info("Miner's Helmet plugin has been disabled.");
    }

    public static MinersHelmetPlugin getInstance() {
        return instance;
    }

    public PluginConfig getPluginConfig_() {
        return pluginConfig;
    }

    public HelmetManager getHelmetManager() {
        return helmetManager;
    }

    public LightManager getLightManager() {
        return lightManager;
    }

    public RecipeManager getRecipeManager() {
        return recipeManager;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public void reloadPlugin() {
        // 1. Reload config.yml from disk
        reloadConfig();

        // 2. Rebuild the config wrapper so all getters read fresh values
        pluginConfig = new PluginConfig(this);

        // 3. Reload the correct language file (language: key may have changed)
        languageManager.load();

        // 4. Push new light parameters to the running LightManager
        lightManager.setLightLevel(pluginConfig.getLightLevel());
        lightManager.setUpdateInterval(pluginConfig.getLightUpdateInterval());
        lightManager.setMaxDistance(pluginConfig.getLightMaxDistance());
        lightManager.setSmoothingThreshold(pluginConfig.getSmoothingThreshold());
        lightManager.setFadeTicks(pluginConfig.getFadeTicks());
        // Running tasks keep their old period unless restarted
        lightManager.restartAll();

        // 5. Re-register the crafting recipe so changes to recipe.enabled take effect
        recipeManager.registerRecipe();

        getLogger().info("Miner's Helmet configuration reloaded.");
    }
}