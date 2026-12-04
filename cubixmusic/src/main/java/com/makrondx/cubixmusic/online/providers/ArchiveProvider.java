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

public class ArchiveProvider implements MusicProvider {
    private static final String SEARCH_URL = "https://archive.org/advancedsearch.php";
    private static final String META_URL = "https://archive.org/metadata/";
    private boolean enabled = true;

    @Override
    public String getName() {
        return "Internet Archive";
    }

    @Override
    public String getId() {
        return "archive";
    }

    @Override
    public boolean isEnabled() {
        return enabled && CubixConfig.INSTANCE.archiveEnabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        CubixConfig.INSTANCE.archiveEnabled = enabled;
        CubixConfig.save();
    }

    @Override
    public CompletableFuture<List<Track>> search(String query, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
                // Prefer audio items with creative commons or public domain
                String q = "mediatype:audio AND (" + encoded + ")";
                String url = SEARCH_URL + "?q=" + URLEncoder.encode(q, StandardCharsets.UTF_8)
                        + "&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=year&fl[]=licenseurl&fl[]=downloads"
                        + "&rows=" + Math.min(limit, 50)
                        + "&page=1&output=json"
                        + "&sort[]=downloads+desc";

                String response = HttpClient.get(url);
                return parseSearchResults(response);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Archive search failed: " + e.getMessage());
                return new ArrayList<>();
            }
        });
    }

    @Override
    public CompletableFuture<Track> getTrack(String providerTrackId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String url = META_URL + providerTrackId;
                String response = HttpClient.get(url);
                return parseMetadata(providerTrackId, response);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Archive getTrack failed: " + e.getMessage());
                return null;
            }
        });
    }

    @Override
    public CompletableFuture<List<Track>> getTrending(int limit) {
        return search("collection:opensource_audio", limit);
    }

    private List<Track> parseSearchResults(String json) {
        List<Track> tracks = new ArrayList<>();
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("response")) return tracks;
            JsonObject response = root.getAsJsonObject("response");
            if (!response.has("docs")) return tracks;

            JsonArray docs = response.getAsJsonArray("docs");
            for (JsonElement el : docs) {
                JsonObject doc = el.getAsJsonObject();
                String identifier = getString(doc, "identifier");
                if (identifier.isEmpty()) continue;

                Track track = new Track("archive_" + identifier);
                track.setProviderTrackId(identifier);
                track.setTitle(getString(doc, "title"));
                track.setArtist(getString(doc, "creator"));
                track.setLicense(getString(doc, "licenseurl"));
                track.setSource(Track.Source.ARCHIVE);

                // Stream URL will be resolved later via metadata if needed
                track.setStreamUrl("https://archive.org/download/" + identifier);
                track.setDownloadable(true);
                tracks.add(track);
            }
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to parse Archive search", e);
        }
        return tracks;
    }

    private Track parseMetadata(String identifier, String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            Track track = new Track("archive_" + identifier);
            track.setProviderTrackId(identifier);
            track.setSource(Track.Source.ARCHIVE);

            if (root.has("metadata")) {
                JsonObject meta = root.getAsJsonObject("metadata");
                track.setTitle(getString(meta, "title"));
                track.setArtist(getString(meta, "creator"));
                track.setAlbum(getString(meta, "album"));
                track.setLicense(getString(meta, "licenseurl"));
            }

            // Find best audio file
            if (root.has("files")) {
                JsonArray files = root.getAsJsonArray("files");
                String bestUrl = null;
                for (JsonElement el : files) {
                    JsonObject file = el.getAsJsonObject();
                    String name = getString(file, "name").toLowerCase();
                    String format = getString(file, "format").toLowerCase();

                    if (name.endsWith(".mp3") || format.contains("mp3") || name.endsWith(".ogg") || format.contains("vorbis")) {
                        bestUrl = "https://archive.org/download/" + identifier + "/" + getString(file, "name");
                        if (name.endsWith(".mp3")) break; // prefer mp3
                    }
                }
                if (bestUrl != null) {
                    track.setStreamUrl(bestUrl);
                    track.setDownloadUrl(bestUrl);
                    track.setDownloadable(true);
                }
            }

            // Artwork
            track.setArtworkUrl("https://archive.org/services/img/" + identifier);

            return track;
        } catch (Exception e) {
            CubixMusic.LOGGER.error("Failed to parse Archive metadata", e);
            return null;
        }
    }

    private String getString(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return "";
        JsonElement el = obj.get(key);
        if (el.isJsonArray() && !el.getAsJsonArray().isEmpty()) {
            return el.getAsJsonArray().get(0).getAsString();
        }
        return el.getAsString();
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
