package io.github.peppe73.minershelmet.managers;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import io.github.peppe73.minershelmet.utils.ItemUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class HelmetManager {

    private final MinersHelmetPlugin plugin;

    // Set of players currently wearing the Miner's Helmet
    private final Set<UUID> activeWearers = new HashSet<>();

    public HelmetManager(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Checks whether the given player is wearing the Miner's Helmet.
     */
    public boolean isWearingHelmet(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack helmet = inv.getHelmet();
        return ItemUtils.isMinersHelmet(plugin, helmet);
    }

    /**
     * Marks a player as an active wearer and starts the light update task.
     */
    public void activateHelmet(Player player) {
        if (activeWearers.contains(player.getUniqueId())) return;
        activeWearers.add(player.getUniqueId());
        plugin.getLightManager().startTracking(player);
    }

    /**
     * Removes a player from active wearers and cleans up their light.
     */
    public void deactivateHelmet(Player player) {
        if (!activeWearers.contains(player.getUniqueId())) return;
        activeWearers.remove(player.getUniqueId());
        plugin.getLightManager().stopTracking(player);
    }

    /**
     * Returns whether a player is currently tracked as an active wearer.
     */
    public boolean isActive(Player player) {
        return activeWearers.contains(player.getUniqueId());
    }

    /**
     * Cleans up all active wearers (called on plugin disable).
     */
    public void deactivateAll() {
        activeWearers.clear();
    }

    /**
     * Gives the Miner's Helmet to a player.
     * Drops it at their feet if inventory is full.
     */
    public void giveHelmet(Player player) {
        ItemStack helmet = ItemUtils.createMinersHelmet(plugin);
        if (player.getInventory().firstEmpty() == -1) {
            player.getWorld().dropItemNaturally(player.getLocation(), helmet);
            player.sendMessage(plugin.getPluginConfig_().getMessage("inventory-full"));
        } else {
            player.getInventory().addItem(helmet);
        }
    }
}