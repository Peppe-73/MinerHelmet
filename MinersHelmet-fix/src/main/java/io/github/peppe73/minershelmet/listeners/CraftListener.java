package io.github.peppe73.minershelmet.listeners;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import io.github.peppe73.minershelmet.utils.ItemUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

public class CraftListener implements Listener {

    private final MinersHelmetPlugin plugin;

    public CraftListener(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Checks the permission when a player is about to craft the Miner's Helmet.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraftMinersHelmet(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        ItemStack result = event.getRecipe().getResult();
        if (!ItemUtils.isMinersHelmet(plugin, result)) return;

        if (!player.hasPermission("minershelmet.craft")) {
            event.setCancelled(true);
            player.sendMessage(plugin.getPluginConfig_().getMessage("no-permission"));
        }
    }

    /**
     * When the crafting grid is prepared, ensure the result shows the proper Miner's Helmet item
     * (with correct name/lore) to match current config.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPrepareItemCraft(PrepareItemCraftEvent event) {
        Recipe recipe = event.getRecipe();
        if (recipe == null) return;

        ItemStack result = recipe.getResult();
        if (!ItemUtils.isMinersHelmet(plugin, result)) return;

        // Update the result to reflect the current config (name, lore, etc.)
        ItemStack freshResult = ItemUtils.createMinersHelmet(plugin);
        event.getInventory().setResult(freshResult);
    }
}