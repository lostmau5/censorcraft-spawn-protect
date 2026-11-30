package com.censorcraft.paper;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;

/** Receives every microphone packet the voice chat server gets. */
public final class VoicechatHook implements VoicechatPlugin {

    private final CensorCraftPlugin plugin;
    private volatile VoicechatServerApi serverApi;

    public VoicechatHook(CensorCraftPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getPluginId() {
        return "censorcraft";
    }

    @Override
    public void initialize(VoicechatApi api) {
        if (api instanceof VoicechatServerApi s) serverApi = s;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
    }

    private void onMicrophone(MicrophonePacketEvent event) {
        VoicechatServerApi api = serverApi;
        VoicechatConnection sender = event.getSenderConnection();
        if (api == null || sender == null || sender.getPlayer() == null) return;
        plugin.audio().onPacket(sender.getPlayer().getUuid(), event.getPacket().getOpusEncodedData(), api);
    }
}
