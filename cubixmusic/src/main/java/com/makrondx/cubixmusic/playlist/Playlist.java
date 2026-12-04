package com.makrondx.cubixmusic.playlist;

import com.makrondx.cubixmusic.library.Track;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Playlist {
    private final String id;
    private String name;
    private String description;
    private final List<String> trackIds = new ArrayList<>();
    private long createdAt;
    private long updatedAt;
    private boolean isFavoriteList;

    public Playlist() {
        this.id = UUID.randomUUID().toString();
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = createdAt;
    }

    public Playlist(String name) {
        this();
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name != null ? name : "Untitled"; }
    public void setName(String name) {
        this.name = name;
        this.updatedAt = System.currentTimeMillis();
    }
    public String getDescription() { return description != null ? description : ""; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getTrackIds() { return trackIds; }
    public long getCreatedAt() { return createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public boolean isFavoriteList() { return isFavoriteList; }
    public void setFavoriteList(boolean favoriteList) { isFavoriteList = favoriteList; }

    public void addTrack(String trackId) {
        if (trackId != null && !trackIds.contains(trackId)) {
            trackIds.add(trackId);
            updatedAt = System.currentTimeMillis();
        }
    }

    public void removeTrack(String trackId) {
        if (trackIds.remove(trackId)) {
            updatedAt = System.currentTimeMillis();
        }
    }

    public void clear() {
        trackIds.clear();
        updatedAt = System.currentTimeMillis();
    }

    public int size() {
        return trackIds.size();
    }
}
