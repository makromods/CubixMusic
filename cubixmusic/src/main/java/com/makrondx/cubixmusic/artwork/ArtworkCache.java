package com.makrondx.cubixmusic.artwork;

import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.network.HttpClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class ArtworkCache {
    private static ArtworkCache INSTANCE;

    private final Map<String, Path> cache = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Map<String, Boolean> loading = new ConcurrentHashMap<>();

    private ArtworkCache() {
        try {
            Files.createDirectories(CubixConfig.INSTANCE.getArtworkCachePath());
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to create artwork cache dir", e);
        }
    }

    public static ArtworkCache get() {
        if (INSTANCE == null) INSTANCE = new ArtworkCache();
        return INSTANCE;
    }

    public Path getCached(String url) {
        if (url == null || url.isEmpty()) return null;
        return cache.computeIfAbsent(url, this::findOnDisk);
    }

    private Path findOnDisk(String url) {
        try {
            String hash = md5(url);
            Path file = CubixConfig.INSTANCE.getArtworkCachePath().resolve(hash + ".png");
            if (Files.exists(file)) return file;
            file = CubixConfig.INSTANCE.getArtworkCachePath().resolve(hash + ".jpg");
            if (Files.exists(file)) return file;
        } catch (Exception ignored) {}
        return null;
    }

    public void loadAsync(String url, Consumer<Path> callback) {
        if (url == null || url.isEmpty()) {
            if (callback != null) callback.accept(null);
            return;
        }

        Path existing = getCached(url);
        if (existing != null) {
            if (callback != null) callback.accept(existing);
            return;
        }

        if (loading.putIfAbsent(url, true) != null) {
            return; // already loading
        }

        executor.submit(() -> {
            try {
                byte[] data = HttpClient.downloadBytes(url);
                String hash = md5(url);
                String ext = url.toLowerCase().contains(".png") ? ".png" : ".jpg";
                Path out = CubixConfig.INSTANCE.getArtworkCachePath().resolve(hash + ext);
                Files.write(out, data);
                cache.put(url, out);
                if (callback != null) callback.accept(out);
            } catch (Exception e) {
                CubixMusic.LOGGER.warn("Artwork download failed: " + url);
                if (callback != null) callback.accept(null);
            } finally {
                loading.remove(url);
            }
        });
    }

    public void clearCache() {
        cache.clear();
        try {
            Path dir = CubixConfig.INSTANCE.getArtworkCachePath();
            if (Files.exists(dir)) {
                Files.list(dir).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                });
            }
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to clear artwork cache", e);
        }
    }

    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] dig = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(input.hashCode());
        }
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
