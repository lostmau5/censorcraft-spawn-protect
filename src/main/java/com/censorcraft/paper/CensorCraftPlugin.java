package com.censorcraft.paper;

import com.censorcraft.paper.punish.JobRunner;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;

/**
 * Paper port of CensorCraft. Voice is captured through Simple Voice Chat's server API and transcribed
 * on the server, so players only need the voice chat mod, not CensorCraft.
 */
public final class CensorCraftPlugin extends JavaPlugin implements Listener {

    private volatile WhisperService whisper;
    private volatile boolean active;
    private AudioIngest audio;
    private TabooEngine engine;
    private JobRunner jobs;
    private VoicechatHook voicechatHook;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        active = getConfig().getBoolean("enabled", true);

        jobs = new JobRunner(getLogger());
        jobs.runTaskTimer(this, 1L, 1L);

        engine = new TabooEngine(this);
        engine.reload();

        audio = new AudioIngest(this);
        audio.start();

        BukkitVoicechatService service = getServer().getServicesManager().load(BukkitVoicechatService.class);
        if (service == null) {
            getLogger().severe("Simple Voice Chat isn't available, so spoken words can't be monitored. "
                    + "Typed chat will still be monitored.");
        } else {
            voicechatHook = new VoicechatHook(this);
            service.registerPlugin(voicechatHook);
        }

        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(this, this);

        CensorCommand command = new CensorCommand(this);
        var pluginCommand = getCommand("censorcraft");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        startWhisperAsync();
    }

    private void startWhisperAsync() {
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            try {
                ConfigurationSection t = getConfig().getConfigurationSection("transcription");
                if (t == null) throw new IllegalStateException("Missing 'transcription' section in config.yml");

                String model = t.getString("model", "base.en");
                Path modelPath = ModelDownloader.ensure(this, model);

                ConfigurationSection v = t.getConfigurationSection("vad");
                boolean vad = v == null || v.getBoolean("enabled", true);
                WhisperService.Settings settings = new WhisperService.Settings(
                        t.getString("language", "en"),
                        Math.max(1, t.getInt("whisper_threads", 2)),
                        vad,
                        v == null ? 0.5f : (float) v.getDouble("threshold", 0.5),
                        v == null ? 250 : v.getInt("min_speech_duration_ms", 250),
                        v == null ? 100 : v.getInt("min_silence_duration_ms", 100),
                        v == null ? 30f : (float) v.getDouble("max_speech_duration_s", 30.0),
                        v == null ? 30 : v.getInt("speech_pad_ms", 30),
                        v == null ? 0.1f : (float) v.getDouble("samples_overlap", 0.1));

                WhisperService service = new WhisperService(getSLF4JLogger(), settings);
                service.start(modelPath, Math.max(1, t.getInt("workers", 2)));
                whisper = service;
                getLogger().info("Whisper model '" + model + "' loaded. Voice monitoring is live.");
            } catch (Throwable e) {
                getLogger().severe("Failed to start transcription, voice monitoring is OFF: " + e);
                getSLF4JLogger().error("Transcription start-up failure", e);
            }
        });
    }

    @Override
    public void onDisable() {
        WhisperService w = whisper;
        whisper = null;
        if (w != null) w.close();
        if (audio != null) audio.shutdown();
        if (jobs != null) jobs.cancel();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        audio.remove(e.getPlayer().getUniqueId());
        engine.forget(e.getPlayer().getUniqueId());
    }

    public void reloadAll() {
        reloadConfig();
        active = getConfig().getBoolean("enabled", true);
        engine.reload();
    }

    public boolean isActive() { return active; }

    public void setActive(boolean value) {
        active = value;
        getConfig().set("enabled", value);
        saveConfig();
    }

    public WhisperService whisper() { return whisper; }
    public AudioIngest audio() { return audio; }
    public TabooEngine engine() { return engine; }
    public JobRunner jobs() { return jobs; }
}
