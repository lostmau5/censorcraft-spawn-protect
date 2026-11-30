package com.censorcraft.paper;

import com.censorcraft.paper.punish.Punishment;
import com.censorcraft.paper.punish.PunishmentEntry;
import com.censorcraft.paper.punish.Punishments;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Checks what players say (or type) against the configured taboos and fires punishments. */
public final class TabooEngine {

    private final CensorCraftPlugin plugin;
    private volatile List<PunishmentEntry> entries = List.of();
    private final Map<UUID, Participant> participants = new ConcurrentHashMap<>();

    public TabooEngine(CensorCraftPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        ConfigurationSection global = plugin.getConfig().getConfigurationSection("global");
        List<PunishmentEntry> list = new ArrayList<>();
        int index = 0;
        for (Map<?, ?> raw : plugin.getConfig().getMapList("punishments")) {
            index++;
            MemoryConfiguration section = new MemoryConfiguration();
            raw.forEach((k, v) -> section.set(String.valueOf(k), v));
            String type = section.getString("type");
            Punishment impl = Punishments.get(type);
            if (impl == null) {
                plugin.getLogger().warning("punishments #" + index + ": unknown type '" + type + "' (valid: "
                        + String.join(", ", Punishments.ids()) + ")");
                continue;
            }
            list.add(new PunishmentEntry(impl, section, global));
        }
        entries = List.copyOf(list);
        participants.values().forEach(Participant::clear);
        long enabled = list.stream().filter(PunishmentEntry::enabled).count();
        plugin.getLogger().info("Loaded " + list.size() + " punishment entries (" + enabled + " enabled)");
    }

    public int entryCount() { return entries.size(); }

    public void forget(UUID id) {
        participants.remove(id);
    }

    /** Safe to call from any thread. */
    public boolean process(UUID id, String text, boolean fromChat) {
        if (!plugin.isActive() || text == null || text.isBlank()) return false;

        Player player = Bukkit.getPlayer(id);
        if (player == null || player.isDead() || player.hasPermission("censorcraft.exempt")) return false;

        Participant participant = participants.computeIfAbsent(id, k -> new Participant(player.getName()));
        String recent = participant.appendWord(text);

        long sinceLast = System.currentTimeMillis() - participant.lastPunishment();
        Map<PunishmentEntry, Set<String>> toFire = new LinkedHashMap<>();
        for (PunishmentEntry entry : entries) {
            if (!entry.enabled()) continue;
            if (fromChat && !entry.bool("monitor_chat")) continue;
            if (sinceLast < entry.cooldownSeconds() * 1000) continue;
            Set<String> hit = entry.match(recent);
            if (hit != null) {
                plugin.getLogger().info(player.getName() + " said taboo(s) " + hit + " (" + entry.impl().id() + ")");
                toFire.put(entry, hit);
            }
        }
        if (toFire.isEmpty()) return false;

        Bukkit.getScheduler().runTask(plugin, () -> participant.punish(plugin, id, toFire));
        return true;
    }

    public List<String> enabledTypes() {
        return entries.stream().filter(PunishmentEntry::enabled).map(e -> e.impl().id()).toList();
    }
}
