package io.github.peppe73.minershelmet.utils;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class ItemUtils {

    public static final String HELMET_KEY = "miners_helmet";

    /**
     * Creates a new Miner's Helmet ItemStack with the proper NBT tag.
     */
    public static ItemStack createMinersHelmet(MinersHelmetPlugin plugin) {
        ItemStack helmet = new ItemStack(Material.LEATHER_HELMET);
        ItemMeta meta = helmet.getItemMeta();

        if (meta != null) {
            PluginConfig cfg = plugin.getPluginConfig_();

            meta.setDisplayName(cfg.getItemDisplayName());

            List<String> lore = cfg.getItemLore();
            meta.setLore(lore);

            int cmd = cfg.getCustomModelData();
            if (cmd > 0) {
                meta.setCustomModelData(cmd);
            }

            // Mark this item as a Miner's Helmet via PersistentDataContainer
            NamespacedKey key = new NamespacedKey(plugin, HELMET_KEY);
            meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);

            helmet.setItemMeta(meta);
        }

        return helmet;
    }

    /**
     * Checks whether the given ItemStack is a Miner's Helmet.
     */
    public static boolean isMinersHelmet(MinersHelmetPlugin plugin, ItemStack item) {
        if (item == null || item.getType() != Material.LEATHER_HELMET) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        NamespacedKey key = new NamespacedKey(plugin, HELMET_KEY);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        return pdc.has(key, PersistentDataType.BYTE);
    }
}