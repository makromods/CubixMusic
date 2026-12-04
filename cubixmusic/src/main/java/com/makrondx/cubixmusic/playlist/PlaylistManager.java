package com.makrondx.cubixmusic.playlist;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PlaylistManager {
    private static PlaylistManager INSTANCE;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final List<Playlist> playlists = new ArrayList<>();

    private PlaylistManager() {
        load();
        ensureFavorites();
    }

    public static PlaylistManager get() {
        if (INSTANCE == null) {
            INSTANCE = new PlaylistManager();
        }
        return INSTANCE;
    }

    private Path getFile() {
        return CubixConfig.INSTANCE.getPlaylistPath().resolve("playlists.json");
    }

    public void load() {
        Path file = getFile();
        try {
            Files.createDirectories(file.getParent());
            if (Files.exists(file)) {
                String json = Files.readString(file);
                Type type = new TypeToken<List<Playlist>>(){}.getType();
                List<Playlist> loaded = GSON.fromJson(json, type);
                if (loaded != null) {
                    playlists.clear();
                    playlists.addAll(loaded);
                }
            }
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to load playlists", e);
        }
    }

    public void save() {
        try {
            Path file = getFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(playlists));
        } catch (IOException e) {
            CubixMusic.LOGGER.error("Failed to save playlists", e);
        }
    }

    private void ensureFavorites() {
        boolean hasFav = playlists.stream().anyMatch(Playlist::isFavoriteList);
        if (!hasFav) {
            Playlist fav = new Playlist("Favorites");
            fav.setFavoriteList(true);
            playlists.add(0, fav);
            save();
        }
    }

    public List<Playlist> getAll() {
        return new ArrayList<>(playlists);
    }

    public Optional<Playlist> getById(String id) {
        return playlists.stream().filter(p -> p.getId().equals(id)).findFirst();
    }

    public Optional<Playlist> getFavorites() {
        return playlists.stream().filter(Playlist::isFavoriteList).findFirst();
    }

    public Playlist create(String name) {
        Playlist p = new Playlist(name);
        playlists.add(p);
        save();
        return p;
    }

    public void delete(String id) {
        playlists.removeIf(p -> p.getId().equals(id) && !p.isFavoriteList());
        save();
    }

    public void rename(String id, String newName) {
        getById(id).ifPresent(p -> {
            p.setName(newName);
            save();
        });
    }

    public void addTrackToPlaylist(String playlistId, String trackId) {
        getById(playlistId).ifPresent(p -> {
            p.addTrack(trackId);
            save();
        });
    }

    public void removeTrackFromPlaylist(String playlistId, String trackId) {
        getById(playlistId).ifPresent(p -> {
            p.removeTrack(trackId);
            save();
        });
    }
}
