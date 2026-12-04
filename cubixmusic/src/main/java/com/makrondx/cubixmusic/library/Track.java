package com.makrondx.cubixmusic.library;

import java.util.Objects;
import java.util.UUID;

public class Track {
    public enum Source {
        LOCAL, JAMENDO, AUDIUS, ARCHIVE
    }

    private final String id;
    private String title;
    private String artist;
    private String album;
    private String artworkUrl;
    private String streamUrl;
    private String downloadUrl;
    private long durationMs;
    private Source source;
    private String localPath;
    private boolean downloadable;
    private String license;
    private String providerTrackId;
    private long lastPlayed;
    private boolean favorite;

    public Track() {
        this.id = UUID.randomUUID().toString();
    }

    public Track(String id) {
        this.id = id != null ? id : UUID.randomUUID().toString();
    }

    // Getters & Setters
    public String getId() { return id; }
    public String getTitle() { return title != null ? title : "Unknown Title"; }
    public void setTitle(String title) { this.title = title; }
    public String getArtist() { return artist != null ? artist : "Unknown Artist"; }
    public void setArtist(String artist) { this.artist = artist; }
    public String getAlbum() { return album != null ? album : ""; }
    public void setAlbum(String album) { this.album = album; }
    public String getArtworkUrl() { return artworkUrl; }
    public void setArtworkUrl(String artworkUrl) { this.artworkUrl = artworkUrl; }
    public String getStreamUrl() { return streamUrl; }
    public void setStreamUrl(String streamUrl) { this.streamUrl = streamUrl; }
    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }
    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }
    public Source getSource() { return source; }
    public void setSource(Source source) { this.source = source; }
    public String getLocalPath() { return localPath; }
    public void setLocalPath(String localPath) { this.localPath = localPath; }
    public boolean isDownloadable() { return downloadable; }
    public void setDownloadable(boolean downloadable) { this.downloadable = downloadable; }
    public String getLicense() { return license; }
    public void setLicense(String license) { this.license = license; }
    public String getProviderTrackId() { return providerTrackId; }
    public void setProviderTrackId(String providerTrackId) { this.providerTrackId = providerTrackId; }
    public long getLastPlayed() { return lastPlayed; }
    public void setLastPlayed(long lastPlayed) { this.lastPlayed = lastPlayed; }
    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }

    public String getFormattedDuration() {
        long totalSeconds = durationMs / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%d:%02d", minutes, seconds);
    }

    public boolean isLocal() {
        return source == Source.LOCAL || (localPath != null && !localPath.isEmpty());
    }

    public boolean canStream() {
        return (streamUrl != null && !streamUrl.isEmpty()) || isLocal();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Track track = (Track) o;
        return Objects.equals(id, track.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Track{" + title + " - " + artist + " [" + source + "]}";
    }
}
