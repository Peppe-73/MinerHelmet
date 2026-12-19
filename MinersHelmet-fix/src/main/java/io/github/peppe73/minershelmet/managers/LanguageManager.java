package io.github.peppe73.minershelmet.managers;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

public class LanguageManager {

    private final MinersHelmetPlugin plugin;
    private FileConfiguration langConfig;
    private String currentLanguage;

    public LanguageManager(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    /**
     * Loads (or reloads) the language file based on config.yml setting.
     */
    public void load() {
        currentLanguage = plugin.getConfig().getString("language", "en").toLowerCase();

        // Validate: only allow known languages, fall back to en
        if (!currentLanguage.equals("en") && !currentLanguage.equals("it")) {
            plugin.getLogger().warning("Unknown language '" + currentLanguage + "' in config.yml. Falling back to 'en'.");
            currentLanguage = "en";
        }

        // Save the lang file from resources if it doesn't exist on disk yet
        String resourcePath = "lang/" + currentLanguage + ".yml";
        File langFile = new File(plugin.getDataFolder(), resourcePath);

        if (!langFile.exists()) {
            plugin.saveResource(resourcePath, false);
        }

        // Load from disk
        langConfig = YamlConfiguration.loadConfiguration(langFile);

        // Merge defaults from the bundled resource (ensures new keys are present after update)
        InputStream defaultStream = plugin.getResource(resourcePath);
        if (defaultStream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
            langConfig.setDefaults(defaults);
        }

        plugin.getLogger().info("Language loaded: " + currentLanguage.toUpperCase());
    }

    // ------------------------------------------------------------------ //
    //  Message helpers
    // ------------------------------------------------------------------ //

    private String colorize(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    /**
     * Returns the prefix from the language file.
     */
    public String getPrefix() {
        return colorize(langConfig.getString("messages.prefix", "&8[&6Miner's Helmet&8] &r"));
    }

    /**
     * Returns a message from the language file, with prefix prepended.
     */
    public String getMessage(String key) {
        String raw = langConfig.getString("messages." + key, "");
        return getPrefix() + colorize(raw);
    }

    /**
     * Returns a message without prefix.
     */
    public String getMessageRaw(String key) {
        return colorize(langConfig.getString("messages." + key, ""));
    }

    /**
     * Returns a message with a single placeholder replaced.
     */
    public String getMessage(String key, String placeholder, String value) {
        return getMessage(key).replace(placeholder, value);
    }

    // ------------------------------------------------------------------ //
    //  Item helpers
    // ------------------------------------------------------------------ //

    /**
     * Returns the item display name. Config overrides lang file if non-empty.
     */
    public String getItemDisplayName() {
        String configOverride = plugin.getConfig().getString("item.display-name", "");
        if (configOverride != null && !configOverride.isBlank()) {
            return colorize(configOverride);
        }
        return colorize(langConfig.getString("item.display-name", "&6⛏ Miner's Helmet"));
    }

    /**
     * Returns the item lore lines. Config overrides lang file if non-empty list.
     */
    public List<String> getItemLore() {
        List<String> configOverride = plugin.getConfig().getStringList("item.lore");
        if (configOverride != null && !configOverride.isEmpty()) {
            return configOverride.stream().map(this::colorize).collect(Collectors.toList());
        }
        return langConfig.getStringList("item.lore")
                .stream().map(this::colorize).collect(Collectors.toList());
    }

    /**
     * Returns the currently loaded language code.
     */
    public String getCurrentLanguage() {
        return currentLanguage;
    }
}