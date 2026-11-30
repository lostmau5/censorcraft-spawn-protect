package com.censorcraft.paper.punish;

import com.censorcraft.paper.CensorCraftPlugin;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Set;

public interface Punishment {

    /** The {@code type:} value used in config.yml. */
    String id();

    /** Runs on the main server thread. */
    void apply(Player victim, Set<String> taboos, PunishmentEntry entry, CensorCraftPlugin plugin);

    /** Some punishments (delete) ignore the configured taboos and supply their own. null = use config. */
    default List<String> customTaboos(PunishmentEntry entry) {
        return null;
    }
}
