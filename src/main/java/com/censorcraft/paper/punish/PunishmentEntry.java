package com.censorcraft.paper.punish;

import com.censorcraft.paper.Trie;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** One entry of the {@code punishments:} list, resolved against the {@code global:} defaults. */
public final class PunishmentEntry {

    private static final Map<String, Boolean> BOOL_DEFAULTS = Map.of(
            "chat_taboos", true, "isolate_words", true, "monitor_chat", true, "punish_everyone", false);

    private final Punishment impl;
    private final ConfigurationSection cfg;
    private final ConfigurationSection global;
    private final Trie trie;

    public PunishmentEntry(Punishment impl, ConfigurationSection cfg, ConfigurationSection global) {
        this.impl = impl;
        this.cfg = cfg;
        this.global = global == null ? new MemoryConfiguration() : global;
        List<String> custom = impl.customTaboos(this);
        List<String> list = custom != null ? custom
                : cfg.contains("taboos") ? cfg.getStringList("taboos")
                : this.global.getStringList("taboos");
        this.trie = new Trie(list);
    }

    public Punishment impl() { return impl; }

    /** Punishment-specific settings (radius, strikes, ...). */
    public ConfigurationSection cfg() { return cfg; }

    public boolean enabled() { return cfg.getBoolean("enabled", false); }

    /** Looks in the entry first, then {@code global:}. */
    public boolean bool(String key) {
        if (cfg.contains(key)) return cfg.getBoolean(key);
        return global.getBoolean(key, BOOL_DEFAULTS.getOrDefault(key, false));
    }

    public double cooldownSeconds() {
        if (cfg.contains("punishment_cooldown")) return cfg.getDouble("punishment_cooldown");
        return global.getDouble("punishment_cooldown", 0.0);
    }

    /** @return the taboos found in the text, or null */
    public Set<String> match(String text) {
        return trie.find(text, bool("isolate_words"));
    }
}
