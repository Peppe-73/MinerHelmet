package io.github.peppe73.minershelmet.utils;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public class PluginConfig {

    private final MinersHelmetPlugin plugin;
    private FileConfiguration config;

    public PluginConfig(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
    }

    // ---- Light settings ----

    public int getLightLevel() {
        int level = config.getInt("light.level", 15);
        return Math.min(15, Math.max(1, level));
    }

    public int getBeamLevel() {
        int level = config.getInt("light.beam-level", 11);
        return Math.min(15, Math.max(0, level));
    }

    public int getLightUpdateInterval() {
        int interval = config.getInt("light.update-interval", 2);
        return Math.max(1, interval);
    }

    public int getLightMaxDistance() {
        int dist = config.getInt("light.max-distance", 6);
        return Math.max(1, dist);
    }

    public boolean isRemoveOnUnequip() {
        return config.getBoolean("light.remove-on-unequip", true);
    }

    public double getSmoothingThreshold() {
        double t = config.getDouble("light.smoothing-threshold", 0.6);
        return Math.max(0.0, t);
    }

    public int getFadeTicks() {
        int t = config.getInt("light.fade-ticks", 0);
        return Math.max(0, Math.min(20, t));
    }

    // ---- Item settings (raw, LanguageManager applies overrides) ----

    public int getCustomModelData() {
        return config.getInt("item.custom-model-data", 0);
    }

    // ---- Recipe settings ----

    public boolean isRecipeEnabled() {
        return config.getBoolean("recipe.enabled", true);
    }

    // ---- Language ----

    public String getLanguage() {
        return config.getString("language", "en").toLowerCase();
    }

    // ---- Messages – delegate to LanguageManager ----

    public String getMessage(String key) {
        return plugin.getLanguageManager().getMessage(key);
    }

    public String getMessage(String key, String placeholder, String value) {
        return plugin.getLanguageManager().getMessage(key, placeholder, value);
    }

    public String getMessageRaw(String key) {
        return plugin.getLanguageManager().getMessageRaw(key);
    }

    // Item display helpers now delegated to LanguageManager
    public String getItemDisplayName() {
        return plugin.getLanguageManager().getItemDisplayName();
    }

    public List<String> getItemLore() {
        return plugin.getLanguageManager().getItemLore();
    }
}