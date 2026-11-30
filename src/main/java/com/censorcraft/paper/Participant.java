package com.censorcraft.paper;

import com.censorcraft.paper.punish.PunishmentEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Rolling record of what one player recently said, plus their punishment state. */
public final class Participant {

    private static final int BUFFER_SIZE = 200;

    private final String name;
    private final StringBuilder buffer = new StringBuilder(BUFFER_SIZE);
    private volatile long lastPunishment; // 0 on purpose: no cooldown at start
    private int punishmentCount;

    public Participant(String name) {
        this.name = name;
    }

    /** Appends words (space separated) to the last-said buffer and returns the whole buffer. */
    public synchronized String appendWord(String word) {
        String s = word + " ";
        if (s.length() >= BUFFER_SIZE) {
            buffer.setLength(0);
            buffer.append(s, s.length() - BUFFER_SIZE, s.length());
        } else {
            int overflow = buffer.length() + s.length() - BUFFER_SIZE;
            if (overflow > 0) buffer.delete(0, overflow);
            buffer.append(s);
        }
        return buffer.toString();
    }

    public synchronized void clear() {
        buffer.setLength(0);
    }

    public long lastPunishment() { return lastPunishment; }
    public int punishmentCount() { return punishmentCount; }

    /** Runs on the main thread. */
    public void punish(CensorCraftPlugin plugin, UUID id, Map<PunishmentEntry, Set<String>> toFire) {
        Player player = Bukkit.getPlayer(id);
        if (player == null || player.isDead()) return;

        lastPunishment = System.currentTimeMillis();
        punishmentCount++;

        Map<PunishmentEntry, Set<String>> announce = new LinkedHashMap<>();
        for (Map.Entry<PunishmentEntry, Set<String>> en : toFire.entrySet()) {
            if (run(plugin, player, en.getKey(), en.getValue()) && en.getKey().bool("chat_taboos")) {
                announce.put(en.getKey(), en.getValue());
            }
        }
        announce(player, announce);

        clear();
        plugin.audio().clear(id);
    }

    private boolean run(CensorCraftPlugin plugin, Player speaker, PunishmentEntry entry, Set<String> taboos) {
        List<Player> victims;
        if (entry.bool("punish_everyone")) {
            victims = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (!p.isDead() && !p.hasPermission("censorcraft.exempt")) victims.add(p);
            }
        } else {
            victims = List.of(speaker);
        }

        boolean any = false;
        for (Player victim : victims) {
            try {
                entry.impl().apply(victim, taboos, entry, plugin);
                any = true;
            } catch (Throwable t) {
                plugin.getLogger().warning("Punishment '" + entry.impl().id() + "' failed on " + victim.getName() + ": " + t);
            }
        }
        return any;
    }

    private void announce(Player player, Map<PunishmentEntry, Set<String>> announce) {
        if (announce.isEmpty()) return;
        Set<String> all = new LinkedHashSet<>();
        announce.values().forEach(all::addAll);
        List<String> words = new ArrayList<>(all);

        Component message = Component.text(name).decorate(TextDecoration.BOLD).append(Component.text(" said "));
        for (int i = 0; i < words.size(); i++) {
            if (i > 0) message = message.append(Component.text(i == words.size() - 1 ? (words.size() > 2 ? ", and " : " and ") : ", "));
            message = message.append(Component.text("\"" + words.get(i) + "\"").decorate(TextDecoration.BOLD));
        }
        final Component finalMessage = message;
        player.getWorld().getPlayers().forEach(p -> p.sendMessage(finalMessage));
    }
}
