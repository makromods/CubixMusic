package com.makrondx.cubixmusic.online.providers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.library.Track;
import com.makrondx.cubixmusic.online.MusicProvider;
import com.makrondx.cubixmusic.network.HttpClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class JamendoProvider implements MusicProvider {
    private static final String BASE_URL = "https://api.jamendo.com/v3.0/";
    private boolean enabled = true;

    @Override
    public String getName() {
        return "Jamendo";
    }

    @Override
    public String getId() {
        return "jamendo";
    }

    @Override
    public boolean isEnabled() {
        return enabled && CubixConfig.INSTANCE.jamendoEnabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        CubixConfig.INSTANCE.jamendoEnabled = enabled;
        CubixConfig.save();
    }

    @Override
    public CompletableFuture<List<Track>> search(String query, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String clientId = CubixConfig.INSTANCE.jamendoClientId;
                String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
                String url = BASE_URL + "tracks/?client_id=" + clientId
                        + "&format=json"
                        + "&limit=" + Math.min(limit, 50)
                        + "&search=" + encoded
                        + "&include=musicinfo"
                        + "&audioformat=mp32";

                String response = HttpClient.get(url);
                return parseTracks(response);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Jamendo search failed: " + e.getMessage());
                return new ArrayList<>();
            }
        });
    }

    @Override
    public CompletableFuture<Track> getTrack(String providerTrackId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String clientId = CubixConfig.INSTANCE.jamendoClientId;
                String url = BASE_URL + "tracks/?client_id=" + clientId
                        + "&format=json"
                        + "&id=" + providerTrackId
                        + "&include=musicinfo"
                        + "&audioformat=mp32";

                String response = HttpClient.get(url);
                List<Track> tracks = parseTracks(response);
                return tracks.isEmpty() ? null : tracks.get(0);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Jamendo getTrack failed: " + e.getMessage());
                return null;
            }
        });
    }

    @Override
    public CompletableFuture<List<Track>> getTrending(int limit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String clientId = CubixConfig.INSTANCE.jamendoClientId;
                String url = BASE_URL + "tracks/?client_id=" + clientId
                        + "&format=json"
                        + "&limit=" + Math.min(limit, 50)
                        + "&orderby=popularity_total"
                        + "&include=musicinfo"
                        + "&audioformat=mp32";

                String response = HttpClient.get(url);
                return parseTracks(response);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Jamendo trending failed: " + e.getMessage());
                return new ArrayList<>();
            }
        });
    }

    private List<Track> parseTracks(String json) {
        List<Track> tracks = new ArrayList<>();
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("results")) return tracks;

            JsonArray results = root.getAsJsonArray("results");
            for (JsonElement el : results) {
                JsonObject obj = el.getAsJsonObject();
                Track track = new Track("jamendo_" + getString(obj, "id"));
                track.setProviderTrackId(getString(obj, "id"));
                track.setTitle(getString(obj, "name"));
                track.setArtist(getString(obj, "artist_name"));
                track.setAlbum(getString(obj, "album_name"));
                track.setDurationMs(getLong(obj, "duration") * 1000);
                track.setArtworkUrl(getString(obj, "album_image"));
                track.setStreamUrl(getString(obj, "audio"));
                track.setDownloadUrl(getString(obj, "audiodownload"));
                track.setDownloadable(obj.has("audiodownload") && !getString(obj, "audiodownload").isEmpty());
                track.setLicense(getString(obj, "license_ccurl"));
                track.setSource(Track.Source.JAMENDO);
                tracks.add(track);
            }
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to parse Jamendo response", e);
        }
        return tracks;
    }

    private String getString(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : "";
    }

    private long getLong(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsLong() : 0;
    }

    @Override
    public boolean supportsDownload() {
        return true;
    }

    @Override
    public boolean supportsStreaming() {
        return true;
    }
}
