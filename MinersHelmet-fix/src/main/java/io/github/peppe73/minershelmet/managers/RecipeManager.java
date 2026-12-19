package io.github.peppe73.minershelmet.managers;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import io.github.peppe73.minershelmet.utils.ItemUtils;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;

public class RecipeManager {

    private final MinersHelmetPlugin plugin;
    private NamespacedKey recipeKey;

    public RecipeManager(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Registers the Miner's Helmet crafting recipe as a SHAPELESS recipe.
     * The player can place a Leather Helmet and a Redstone Torch
     * anywhere on the crafting grid (2x2 or 3x3) to craft the helmet.
     */
    public void registerRecipe() {
        if (!plugin.getPluginConfig_().isRecipeEnabled()) {
            plugin.getLogger().info("Miner's Helmet recipe is disabled in config.");
            return;
        }

        recipeKey = new NamespacedKey(plugin, "miners_helmet");
        ItemStack result = ItemUtils.createMinersHelmet(plugin);

        // ShapelessRecipe: ingredients can be placed in any slot/order
        ShapelessRecipe recipe = new ShapelessRecipe(recipeKey, result);
        recipe.addIngredient(Material.LEATHER_HELMET);
        recipe.addIngredient(Material.REDSTONE_TORCH);

        // Remove any previously registered recipe with this key before re-registering.
        try {
            plugin.getServer().removeRecipe(recipeKey);
        } catch (Exception ignored) {
            // Older server builds may not support removal; safe to ignore.
        }
        plugin.getServer().addRecipe(recipe);

        plugin.getLogger().info("Miner's Helmet shapeless recipe registered: Leather Helmet + Redstone Torch anywhere on the grid.");
    }

    public NamespacedKey getRecipeKey() {
        return recipeKey;
    }
}