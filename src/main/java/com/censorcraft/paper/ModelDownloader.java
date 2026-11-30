package com.censorcraft.paper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;

/** Fetches ggml Whisper models from Hugging Face the first time they're needed. */
final class ModelDownloader {

    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9._-]+");

    private ModelDownloader() {}

    static Path ensure(CensorCraftPlugin plugin, String model) throws IOException, InterruptedException {
        if (!SAFE_NAME.matcher(model).matches()) {
            throw new IOException("Invalid model name '" + model + "'");
        }
        Path dir = plugin.getDataFolder().toPath().resolve("models");
        Files.createDirectories(dir);
        Path file = dir.resolve(model + ".bin");
        if (Files.isRegularFile(file) && Files.size(file) > 0) return file;

        String url = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-" + model + ".bin";
        plugin.getLogger().info("Downloading Whisper model '" + model + "' from " + url + " (first start only)...");

        Path tmp = dir.resolve(model + ".bin.part");
        try (HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()) {
            HttpResponse<InputStream> response = client.send(
                    HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                throw new IOException("Model download failed with HTTP " + response.statusCode()
                        + ". Check the model name, or place a ggml model at " + file);
            }
            try (InputStream in = response.body()) {
                Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        plugin.getLogger().info("Model downloaded.");
        return file;
    }
}
