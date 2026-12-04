package com.makrondx.cubixmusic.library;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class MusicLibrary {
    private static MusicLibrary INSTANCE;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> SUPPORTED = Set.of(".mp3", ".ogg", ".wav");

    private final Map<String, Track> tracks = new ConcurrentHashMap<>();

    private MusicLibrary() {
        loadIndex();
    }

    public static MusicLibrary get() {
        if (INSTANCE == null) {
            INSTANCE = new MusicLibrary();
        }
        return INSTANCE;
    }

    private Path getIndexFile() {
        return CubixConfig.INSTANCE.getMusicLibraryPath().resolve("library_index.json");
    }

    public void loadIndex() {
        Path file = getIndexFile();
        try {
            if (Files.exists(file)) {
                String json = Files.readString(file);
                Type type = new TypeToken<List<Track>>(){}.getType();
                List<Track> loaded = GSON.fromJson(json, type);
                if (loaded != null) {
                    tracks.clear();
                    for (Track t : loaded) {
                        tracks.put(t.getId(), t);
                    }
                }
            }
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to load library index", e);
        }
    }

    public void saveIndex() {
        try {
            Path file = getIndexFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(new ArrayList<>(tracks.values())));
        } catch (IOException e) {
            CubixMusic.LOGGER.error("Failed to save library index", e);
        }
    }

    public void scanLibrary() {
        Path dir = CubixConfig.INSTANCE.getMusicLibraryPath();
        try {
            Files.createDirectories(dir);
            Set<String> foundPaths = new HashSet<>();

            try (Stream<Path> walk = Files.walk(dir)) {
                walk.filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        return SUPPORTED.stream().anyMatch(name::endsWith);
                    })
                    .forEach(p -> {
                        String pathStr = p.toAbsolutePath().toString();
                        foundPaths.add(pathStr);

                        boolean exists = tracks.values().stream()
                                .anyMatch(t -> pathStr.equals(t.getLocalPath()));

                        if (!exists) {
                            Track track = createFromFile(p);
                            tracks.put(track.getId(), track);
                        }
                    });
            }

            // Remove missing files
            tracks.entrySet().removeIf(e -> {
                Track t = e.getValue();
                return t.isLocal() && t.getLocalPath() != null && !foundPaths.contains(t.getLocalPath());
            });

            saveIndex();
            CubixMusic.LOGGER.info("Library scan complete. Tracks: " + tracks.size());
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Library scan failed", e);
        }
    }

    private Track createFromFile(Path path) {
        String fileName = path.getFileName().toString();
        String nameWithoutExt = fileName.contains(".")
                ? fileName.substring(0, fileName.lastIndexOf('.'))
                : fileName;

        Track track = new Track();
        track.setTitle(nameWithoutExt);
        track.setArtist("Unknown Artist");
        track.setLocalPath(path.toAbsolutePath().toString());
        track.setSource(Track.Source.LOCAL);
        track.setStreamUrl("file://" + path.toAbsolutePath());
        track.setDownloadable(false);
        return track;
    }

    public void addTrack(Track track) {
        if (track != null) {
            tracks.put(track.getId(), track);
            saveIndex();
        }
    }

    public void removeTrack(String id) {
        tracks.remove(id);
        saveIndex();
    }

    public Optional<Track> getTrack(String id) {
        return Optional.ofNullable(tracks.get(id));
    }

    public List<Track> getAllTracks() {
        return new ArrayList<>(tracks.values());
    }

    public List<Track> searchLocal(String query) {
        String q = query.toLowerCase();
        return tracks.values().stream()
                .filter(t -> t.getTitle().toLowerCase().contains(q)
                        || t.getArtist().toLowerCase().contains(q)
                        || t.getAlbum().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    public List<Track> getFavorites() {
        return tracks.values().stream()
                .filter(Track::isFavorite)
                .collect(Collectors.toList());
    }

    public List<Track> getRecentlyPlayed(int limit) {
        return tracks.values().stream()
                .filter(t -> t.getLastPlayed() > 0)
                .sorted(Comparator.comparingLong(Track::getLastPlayed).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    public void toggleFavorite(String trackId) {
        Track t = tracks.get(trackId);
        if (t != null) {
            t.setFavorite(!t.isFavorite());
            saveIndex();
        }
    }
}
