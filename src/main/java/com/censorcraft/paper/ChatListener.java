package com.censorcraft.paper;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/** Typed chat is checked against the same taboos (per-punishment {@code monitor_chat} setting). */
public final class ChatListener implements Listener {

    private final CensorCraftPlugin plugin;

    public ChatListener(CensorCraftPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        plugin.engine().process(event.getPlayer().getUniqueId(), text, true);
    }
}
