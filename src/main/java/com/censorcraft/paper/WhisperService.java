package com.censorcraft.paper;

import io.github.freshsupasulley.whisperjni.LibraryUtils;
import io.github.freshsupasulley.whisperjni.WhisperContext;
import io.github.freshsupasulley.whisperjni.WhisperFullParams;
import io.github.freshsupasulley.whisperjni.WhisperJNI;
import io.github.freshsupasulley.whisperjni.WhisperState;
import io.github.freshsupasulley.whisperjni.WhisperVADContextParams;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * One shared Whisper model, transcribing speech chunks for every player on a small worker pool.
 * Based on CensorCraft's Transcriber (MIT, (c) 2025 Erich Boschert), reworked so that many
 * players share a single loaded model.
 */
public final class WhisperService implements AutoCloseable {

    public record Settings(String language, int whisperThreads, boolean vad, float vadThreshold,
                           int vadMinSpeechMs, int vadMinSilenceMs, float vadMaxSpeechS,
                           int vadSpeechPadMs, float vadSamplesOverlap) {}

    /** Whisper needs a little over one second of audio. */
    private static final int MIN_SAMPLES = (int) (16000 * 1.05f);

    private final Logger log;
    private final Settings settings;
    private final WhisperJNI whisper = new WhisperJNI();
    private WhisperContext ctx;
    private Path vadModel;
    private ThreadPoolExecutor pool;
    private volatile boolean closed;
    private long lastDropWarn;

    public WhisperService(Logger log, Settings settings) {
        this.log = log;
        this.settings = settings;
    }

    public void start(Path modelPath, int workers) throws IOException {
        whisper.loadLibrary(log);
        ctx = whisper.init(modelPath);
        if (settings.vad()) {
            vadModel = Files.createTempFile("censorcraft-vad", ".bin");
            vadModel.toFile().deleteOnExit();
            LibraryUtils.exportVADModel(log, vadModel);
        }
        pool = new ThreadPoolExecutor(workers, workers, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(32), r -> {
            Thread t = new Thread(r, "CensorCraft-Whisper");
            t.setDaemon(true);
            return t;
        });
    }

    public int backlog() {
        return pool == null ? 0 : pool.getQueue().size();
    }

    /** Queues a chunk of 16 kHz mono samples; the result (never blank) is passed to {@code sink}. */
    public void submit(float[] samples, Consumer<String> sink) {
        if (closed || pool == null) return;
        try {
            pool.execute(() -> {
                try {
                    String text = transcribe(samples);
                    if (text != null && !text.isBlank()) sink.accept(text.trim());
                } catch (Throwable t) {
                    log.warn("Transcription failed", t);
                }
            });
        } catch (RejectedExecutionException e) {
            long now = System.currentTimeMillis();
            if (now - lastDropWarn > 10_000) {
                lastDropWarn = now;
                log.warn("Transcription queue is full, dropping audio. The server CPU can't keep up: "
                        + "use a smaller model or fewer simultaneous speakers.");
            }
        }
    }

    private String transcribe(float[] samples) throws IOException {
        float[] audio = samples;
        if (audio.length < MIN_SAMPLES) {
            audio = new float[MIN_SAMPLES];
            System.arraycopy(samples, 0, audio, 0, samples.length);
        }

        WhisperFullParams params = new WhisperFullParams();
        params.singleSegment = true;
        params.printProgress = false;
        params.printTimestamps = false;
        params.suppressNonSpeechTokens = true;
        params.suppressBlank = true;
        params.language = settings.language();
        params.nThreads = settings.whisperThreads();
        if (settings.vad()) {
            params.vad = true;
            params.vad_model_path = vadModel.toAbsolutePath().toString();
            params.vadParams.threshold = settings.vadThreshold();
            params.vadParams.min_speech_duration_ms = settings.vadMinSpeechMs();
            params.vadParams.min_silence_duration_ms = settings.vadMinSilenceMs();
            params.vadParams.max_speech_duration_s = settings.vadMaxSpeechS();
            params.vadParams.speech_pad_ms = settings.vadSpeechPadMs();
            params.vadParams.samples_overlap = settings.vadSamplesOverlap();
        }

        try (WhisperState state = whisper.initState(ctx)) {
            if (settings.vad()) {
                // returns null when no speech was detected
                return whisper.vadState(ctx, state, params, new WhisperVADContextParams(), audio, audio.length);
            }
            int rc = whisper.fullWithState(ctx, state, params, audio, audio.length);
            if (rc != 0) throw new IllegalStateException("Whisper failed with code " + rc);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < whisper.fullNSegmentsFromState(state); i++) {
                sb.append(whisper.fullGetSegmentTextFromState(state, i));
            }
            return sb.toString();
        }
    }

    @Override
    public void close() {
        closed = true;
        if (pool != null) pool.shutdownNow();
        if (ctx != null) {
            try {
                ctx.close();
            } catch (Exception ignored) {
            }
        }
    }
}
