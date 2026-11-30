package com.censorcraft.paper;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;

public final class CensorCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBS = List.of("enable", "disable", "reload", "status", "simulate", "stop");
    private final CensorCraftPlugin plugin;

    public CensorCommand(CensorCraftPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) return false;
        switch (args[0].toLowerCase()) {
            case "enable" -> {
                plugin.setActive(true);
                sender.sendMessage("CensorCraft enabled.");
            }
            case "disable" -> {
                plugin.setActive(false);
                sender.sendMessage("CensorCraft disabled.");
            }
            case "stop" -> {
                int stopped = plugin.jobs().cancelAll();
                sender.sendMessage("Stopped " + stopped + " running deletion job(s). Blocks already deleted stay deleted.");
            }
            case "reload" -> {
                plugin.reloadAll();
                sender.sendMessage("Config reloaded. (Changing the Whisper model needs a server restart.)");
            }
            case "status" -> {
                WhisperService w = plugin.whisper();
                sender.sendMessage("Active: " + plugin.isActive()
                        + " | Voice transcription: " + (w == null ? "NOT running" : "running (" + w.backlog() + " queued)")
                        + " | Punishment entries: " + plugin.engine().entryCount()
                        + " | Enabled: " + plugin.engine().enabledTypes());
            }
            case "simulate" -> {
                if (args.length < 3) {
                    sender.sendMessage("Usage: /censorcraft simulate <player> <words...>  (acts as if they said it)");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage("Player not found.");
                    return true;
                }
                String text = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                boolean fired = plugin.engine().process(target.getUniqueId(), text, false);
                sender.sendMessage(fired
                        ? "Matched a punishment, running it now."
                        : "NOTHING matched '" + text + "'. Enabled punishments: " + plugin.engine().enabledTypes()
                        + ". Check the word, the entry's exact_match setting, its cooldown, and that you saved config.yml and ran /censorcraft reload.");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) return SUBS.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("simulate")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        return List.of();
    }
}
