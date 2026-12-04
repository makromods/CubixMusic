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

public class AudiusProvider implements MusicProvider {
    private static final String BASE_URL = "https://api.audius.co/v1/";
    private boolean enabled = true;

    @Override
    public String getName() {
        return "Audius";
    }

    @Override
    public String getId() {
        return "audius";
    }

    @Override
    public boolean isEnabled() {
        return enabled && CubixConfig.INSTANCE.audiusEnabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        CubixConfig.INSTANCE.audiusEnabled = enabled;
        CubixConfig.save();
    }

    private String appNameParam() {
        return "app_name=" + URLEncoder.encode(CubixConfig.INSTANCE.audiusAppName, StandardCharsets.UTF_8);
    }

    @Override
    public CompletableFuture<List<Track>> search(String query, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
                String url = BASE_URL + "tracks/search?query=" + encoded
                        + "&limit=" + Math.min(limit, 50)
                        + "&" + appNameParam();

                String response = HttpClient.get(url);
                return parseTracks(response);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Audius search failed: " + e.getMessage());
                return new ArrayList<>();
            }
        });
    }

    @Override
    public CompletableFuture<Track> getTrack(String providerTrackId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String url = BASE_URL + "tracks/" + providerTrackId + "?" + appNameParam();
                String response = HttpClient.get(url);
                JsonObject root = JsonParser.parseString(response).getAsJsonObject();
                if (root.has("data")) {
                    return parseSingleTrack(root.getAsJsonObject("data"));
                }
                return null;
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Audius getTrack failed: " + e.getMessage());
                return null;
            }
        });
    }

    @Override
    public CompletableFuture<List<Track>> getTrending(int limit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String url = BASE_URL + "tracks/trending?limit=" + Math.min(limit, 50)
                        + "&" + appNameParam();
                String response = HttpClient.get(url);
                return parseTracks(response);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Audius trending failed: " + e.getMessage());
                return new ArrayList<>();
            }
        });
    }

    private List<Track> parseTracks(String json) {
        List<Track> tracks = new ArrayList<>();
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("data")) return tracks;

            JsonArray data = root.getAsJsonArray("data");
            for (JsonElement el : data) {
                Track t = parseSingleTrack(el.getAsJsonObject());
                if (t != null) tracks.add(t);
            }
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to parse Audius response", e);
        }
        return tracks;
    }

    private Track parseSingleTrack(JsonObject obj) {
        try {
            String id = getString(obj, "id");
            Track track = new Track("audius_" + id);
            track.setProviderTrackId(id);
            track.setTitle(getString(obj, "title"));

            if (obj.has("user") && obj.get("user").isJsonObject()) {
                track.setArtist(getString(obj.getAsJsonObject("user"), "name"));
            }

            track.setDurationMs(getLong(obj, "duration") * 1000);

            // Artwork
            if (obj.has("artwork") && obj.get("artwork").isJsonObject()) {
                JsonObject art = obj.getAsJsonObject("artwork");
                if (art.has("480x480")) track.setArtworkUrl(art.get("480x480").getAsString());
                else if (art.has("150x150")) track.setArtworkUrl(art.get("150x150").getAsString());
            }

            // Stream URL - Audius uses stream endpoint
            track.setStreamUrl("https://api.audius.co/v1/tracks/" + id + "/stream?" + appNameParam());
            track.setDownloadable(false); // Audius streaming is primary
            track.setSource(Track.Source.AUDIUS);
            return track;
        } catch (Exception e) {
            return null;
        }
    }

    private String getString(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsString() : "";
    }

    private long getLong(JsonObject obj, String key) {
        return obj.has(key) && !obj.get(key).isJsonNull() ? obj.get(key).getAsLong() : 0;
    }

    @Override
    public boolean supportsDownload() {
        return false;
    }

    @Override
    public boolean supportsStreaming() {
        return true;
    }
}
