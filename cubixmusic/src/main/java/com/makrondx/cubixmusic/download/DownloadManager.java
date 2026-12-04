package com.makrondx.cubixmusic.download;

import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.library.MusicLibrary;
import com.makrondx.cubixmusic.library.Track;
import com.makrondx.cubixmusic.network.HttpClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class DownloadManager {
    private static DownloadManager INSTANCE;

    public enum Status {
        QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED
    }

    public static class DownloadTask {
        public final String id;
        public final Track track;
        public Status status = Status.QUEUED;
        public float progress = 0f;
        public String error;
        public Path outputPath;
        public long bytesDownloaded;
        public long totalBytes;

        public DownloadTask(Track track) {
            this.id = track.getId() + "_" + System.currentTimeMillis();
            this.track = track;
        }
    }

    private final Map<String, DownloadTask> tasks = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final List<Consumer<DownloadTask>> listeners = new ArrayList<>();

    private DownloadManager() {}

    public static DownloadManager get() {
        if (INSTANCE == null) INSTANCE = new DownloadManager();
        return INSTANCE;
    }

    public void addListener(Consumer<DownloadTask> listener) {
        listeners.add(listener);
    }

    private void notify(DownloadTask task) {
        for (Consumer<DownloadTask> l : listeners) {
            try { l.accept(task); } catch (Exception ignored) {}
        }
    }

    public DownloadTask enqueue(Track track) {
        if (track == null || !track.isDownloadable() || track.getDownloadUrl() == null || track.getDownloadUrl().isEmpty()) {
            CubixMusic.LOGGER.warn("Track is not downloadable: " + (track != null ? track.getTitle() : "null"));
            return null;
        }

        // Permission check - never download protected streams
        if (track.getSource() == Track.Source.AUDIUS) {
            CubixMusic.LOGGER.warn("Audius tracks are stream-only, download blocked");
            return null;
        }

        DownloadTask task = new DownloadTask(track);
        tasks.put(task.id, task);
        notify(task);

        executor.submit(() -> executeDownload(task));
        return task;
    }

    private void executeDownload(DownloadTask task) {
        task.status = Status.DOWNLOADING;
        notify(task);

        try {
            Path dir = CubixConfig.INSTANCE.getDownloadPath();
            Files.createDirectories(dir);

            String safeName = task.track.getTitle().replaceAll("[^a-zA-Z0-9._\\- ]", "_");
            if (safeName.length() > 80) safeName = safeName.substring(0, 80);
            String ext = ".mp3";
            String url = task.track.getDownloadUrl().toLowerCase();
            if (url.contains(".ogg")) ext = ".ogg";
            else if (url.contains(".wav")) ext = ".wav";

            Path out = dir.resolve(safeName + ext);
            task.outputPath = out;

            byte[] data = HttpClient.downloadBytes(task.track.getDownloadUrl());
            Files.write(out, data);

            task.bytesDownloaded = data.length;
            task.totalBytes = data.length;
            task.progress = 1f;
            task.status = Status.COMPLETED;

            // Add to local library
            Track local = new Track();
            local.setTitle(task.track.getTitle());
            local.setArtist(task.track.getArtist());
            local.setAlbum(task.track.getAlbum());
            local.setLocalPath(out.toAbsolutePath().toString());
            local.setSource(Track.Source.LOCAL);
            local.setStreamUrl("file://" + out.toAbsolutePath());
            local.setDurationMs(task.track.getDurationMs());
            local.setArtworkUrl(task.track.getArtworkUrl());
            MusicLibrary.get().addTrack(local);

            CubixMusic.LOGGER.info("Download completed: " + out.getFileName());
        } catch (Exception e) {
            task.status = Status.FAILED;
            task.error = e.getMessage();
            CubixMusic.LOGGER.error("Download failed: " + task.track.getTitle(), e);
        }
        notify(task);
    }

    public void cancel(String taskId) {
        DownloadTask t = tasks.get(taskId);
        if (t != null && (t.status == Status.QUEUED || t.status == Status.DOWNLOADING)) {
            t.status = Status.CANCELLED;
            notify(t);
        }
    }

    public List<DownloadTask> getAllTasks() {
        return new ArrayList<>(tasks.values());
    }

    public List<DownloadTask> getActiveTasks() {
        return tasks.values().stream()
                .filter(t -> t.status == Status.DOWNLOADING || t.status == Status.QUEUED)
                .toList();
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
