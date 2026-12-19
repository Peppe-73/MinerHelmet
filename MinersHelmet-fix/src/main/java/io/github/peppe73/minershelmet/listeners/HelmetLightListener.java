package io.github.peppe73.minershelmet.listeners;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import io.github.peppe73.minershelmet.managers.HelmetManager;
import io.github.peppe73.minershelmet.utils.ItemUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

public class HelmetLightListener implements Listener {

    private final MinersHelmetPlugin plugin;
    private final HelmetManager helmetManager;

    public HelmetLightListener(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
        this.helmetManager = plugin.getHelmetManager();
    }

    /**
     * When a player joins, check if they are already wearing the helmet.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("minershelmet.wear")) return;
        if (helmetManager.isWearingHelmet(player)) {
            helmetManager.activateHelmet(player);
        }
    }

    /**
     * When a player quits, deactivate their helmet light.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (helmetManager.isActive(player)) {
            helmetManager.deactivateHelmet(player);
        }
    }

    /**
     * When a player respawns, re-check if they wear the helmet.
     * (Might keep it on depending on keep-inventory settings.)
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (!player.hasPermission("minershelmet.wear")) return;
            if (helmetManager.isWearingHelmet(player)) {
                helmetManager.activateHelmet(player);
            } else {
                helmetManager.deactivateHelmet(player);
            }
        }, 2L);
    }

    /**
     * When a player dies, deactivate the helmet light.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (helmetManager.isActive(player)) {
            helmetManager.deactivateHelmet(player);
        }
    }

    /**
     * Detect when a player equips or unequips the helmet via inventory click.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!player.hasPermission("minershelmet.wear")) return;

        // We only care about clicks that might affect the head slot
        // Use a delayed task so the inventory state is updated before we check
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            refreshHelmetState(player);
        }, 1L);
    }

    /**
     * Catch shift-click armor equip/unequip from hotbar changes too.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerSwapHandItems(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("minershelmet.wear")) return;

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            refreshHelmetState(player);
        }, 1L);
    }

    /**
     * Right-clicking the helmet in hand equips it directly, without any inventory click.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (!ItemUtils.isMinersHelmet(plugin, event.getItem())) return;
        Player player = event.getPlayer();
        if (!player.hasPermission("minershelmet.wear")) return;

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            refreshHelmetState(player);
        }, 1L);
    }

    /**
     * Re-evaluates the helmet state for the given player and notifies them on change.
     */
    private void refreshHelmetState(Player player) {
        boolean wearing = helmetManager.isWearingHelmet(player);
        boolean active = helmetManager.isActive(player);

        if (wearing && !active) {
            helmetManager.activateHelmet(player);
            player.sendMessage(plugin.getPluginConfig_().getMessage("helmet-equipped"));
        } else if (!wearing && active) {
            helmetManager.deactivateHelmet(player);
            if (plugin.getPluginConfig_().isRemoveOnUnequip()) {
                player.sendMessage(plugin.getPluginConfig_().getMessage("helmet-unequipped"));
            }
        }
    }
}