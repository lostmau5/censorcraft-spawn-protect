package com.censorcraft.paper;

import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.scheduler.BukkitTask;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player audio pipeline: Opus -> PCM (48 kHz) -> 16 kHz floats -> speech chunks -> WhisperService.
 * A chunk is cut when it reaches chunk_seconds, or when the player goes quiet.
 */
public final class AudioIngest {

    private static final int SAMPLE_RATE = 16000;
    /** Don't bother transcribing less than 0.2 s of new audio. */
    private static final int MIN_FRESH_SAMPLES = SAMPLE_RATE / 5;

    private final CensorCraftPlugin plugin;
    private final Map<UUID, Speaker> speakers = new ConcurrentHashMap<>();
    private BukkitTask silenceTask;

    public AudioIngest(CensorCraftPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        silenceTask = plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            long now = System.currentTimeMillis();
            long silenceMs = silenceMs();
            for (Speaker s : speakers.values()) s.checkSilence(now, silenceMs);
        }, 5L, 5L);
    }

    public void shutdown() {
        if (silenceTask != null) silenceTask.cancel();
        speakers.values().forEach(Speaker::close);
        speakers.clear();
    }

    public void remove(UUID id) {
        Speaker s = speakers.remove(id);
        if (s != null) s.close();
    }

    /** Throws away buffered audio and ignores transcriptions still in flight (used after a punishment). */
    public void clear(UUID id) {
        Speaker s = speakers.get(id);
        if (s != null) s.clear();
    }

    /** Called from the voice chat server thread for every microphone packet. */
    public void onPacket(UUID id, byte[] opus, VoicechatServerApi api) {
        if (!plugin.isActive() || plugin.whisper() == null) return;
        Speaker s = speakers.computeIfAbsent(id, k -> new Speaker(k, api.createDecoder()));
        if (opus == null || opus.length == 0) {
            // voice chat sends an empty packet when the player stops talking
            s.flush(true);
            return;
        }
        s.addPacket(opus);
    }

    private ConfigurationSection cfg() {
        return plugin.getConfig().getConfigurationSection("transcription");
    }

    private long silenceMs() {
        ConfigurationSection c = cfg();
        return c == null ? 600 : c.getLong("silence_flush_ms", 600);
    }

    private int chunkSamples() {
        ConfigurationSection c = cfg();
        double s = c == null ? 3.0 : Math.max(1.0, c.getDouble("chunk_seconds", 3.0));
        return (int) (s * SAMPLE_RATE);
    }

    private int overlapSamples() {
        ConfigurationSection c = cfg();
        double s = c == null ? 0.5 : Math.max(0.0, c.getDouble("overlap_seconds", 0.5));
        return (int) (s * SAMPLE_RATE);
    }

    private boolean logTranscriptions() {
        ConfigurationSection c = cfg();
        return c == null || c.getBoolean("log_transcriptions", true);
    }

    private final class Speaker {
        private final UUID id;
        private final OpusDecoder decoder;
        private final Resampler resampler = new Resampler();
        private float[] buf = new float[SAMPLE_RATE * 8];
        private int len;
        private int fresh;
        private long lastPacket;
        private int generation;
        private boolean closed;

        Speaker(UUID id, OpusDecoder decoder) {
            this.id = id;
            this.decoder = decoder;
        }

        synchronized void addPacket(byte[] opus) {
            if (closed) return;
            short[] pcm;
            try {
                pcm = decoder.decode(opus);
            } catch (Exception e) {
                return; // a corrupt packet isn't worth crashing for
            }
            float[] samples = resampler.process(pcm);
            if (len + samples.length > buf.length) buf = Arrays.copyOf(buf, Math.max(buf.length * 2, len + samples.length));
            System.arraycopy(samples, 0, buf, len, samples.length);
            len += samples.length;
            fresh += samples.length;
            lastPacket = System.currentTimeMillis();
            if (len >= chunkSamples()) emit(false);
        }

        synchronized void checkSilence(long now, long silenceMs) {
            if (closed || len == 0 || now - lastPacket < silenceMs) return;
            if (fresh > 0) emit(true);
            else len = 0; // only overlap left over
        }

        synchronized void flush(boolean full) {
            if (!closed && fresh > 0) emit(full);
        }

        synchronized void clear() {
            len = 0;
            fresh = 0;
            generation++;
        }

        synchronized void close() {
            closed = true;
            try {
                decoder.close();
            } catch (Exception ignored) {
            }
        }

        private void emit(boolean full) {
            WhisperService whisper = plugin.whisper();
            if (whisper != null && fresh >= MIN_FRESH_SAMPLES) {
                float[] chunk = Arrays.copyOf(buf, len);
                final int gen = generation;
                whisper.submit(chunk, text -> {
                    if (gen != currentGeneration()) return; // punished in the meantime
                    if (logTranscriptions()) {
                        plugin.getLogger().info("[" + id + "] heard: " + text);
                    }
                    plugin.engine().process(id, text, false);
                });
            }
            if (full) {
                len = 0;
            } else {
                int keep = Math.min(overlapSamples(), len);
                System.arraycopy(buf, len - keep, buf, 0, keep);
                len = keep;
            }
            fresh = 0;
        }

        private synchronized int currentGeneration() {
            return generation;
        }
    }
}
