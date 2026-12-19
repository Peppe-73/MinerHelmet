package io.github.peppe73.minershelmet.commands;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import io.github.peppe73.minershelmet.utils.PluginConfig;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class MinersHelmetCommand implements CommandExecutor, TabCompleter {

    private final MinersHelmetPlugin plugin;

    public MinersHelmetCommand(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        PluginConfig cfg = plugin.getPluginConfig_();

        if (!sender.hasPermission("minershelmet.admin")) {
            sender.sendMessage(cfg.getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(cfg.getMessage("usage-main"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give" -> handleGive(sender, args, cfg);
            case "reload" -> handleReload(sender, cfg);
            default -> sender.sendMessage(cfg.getMessage("usage-main"));
        }

        return true;
    }

    private void handleGive(CommandSender sender, String[] args, PluginConfig cfg) {
        if (args.length < 2) {
            // Give to self if sender is a player
            if (sender instanceof Player player) {
                plugin.getHelmetManager().giveHelmet(player);
                player.sendMessage(cfg.getMessage("helmet-given"));
            } else {
                sender.sendMessage(cfg.getMessage("usage-give"));
            }
            return;
        }

        // Give to a specific player
        String targetName = args[1];
        Player target = Bukkit.getPlayer(targetName);

        if (target == null) {
            String msg = cfg.getMessage("player-not-found")
                    .replace("%player%", targetName);
            sender.sendMessage(msg);
            return;
        }

        plugin.getHelmetManager().giveHelmet(target);
        target.sendMessage(cfg.getMessage("helmet-given"));
        sender.sendMessage(cfg.getMessage("helmet-given-target")
                .replace("%player%", target.getName()));
    }

    private void handleReload(CommandSender sender, PluginConfig cfg) {
        plugin.reloadPlugin();
        sender.sendMessage(plugin.getPluginConfig_().getMessage("config-reloaded"));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {

        if (!sender.hasPermission("minershelmet.admin")) return new ArrayList<>();

        if (args.length == 1) {
            return Arrays.asList("give", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return new ArrayList<>();
    }
}