package com.makrondx.cubixmusic.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.makrondx.cubixmusic.CubixMusic;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CubixConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("cubixmusic.json");

    // General
    public boolean autoStart = false;
    public String startupTrackId = "";
    public String startupPlaylistId = "";
    public float volume = 0.7f;
    public boolean mute = false;
    public boolean shuffle = false;
    public String repeatMode = "NONE"; // NONE, ONE, ALL
    public boolean rememberLastPlayed = true;
    public String lastPlayedTrackId = "";
    public boolean stopOnGameExit = true;

    // Providers
    public boolean jamendoEnabled = true;
    public boolean audiusEnabled = true;
    public boolean archiveEnabled = true;
    public boolean localEnabled = true;
    public String jamendoClientId = "d3c053ca";
    public String audiusAppName = "CubixMusic";
    public List<String> selectedProviders = new ArrayList<>(List.of("ALL"));

    // GUI & Visual
    public boolean showMiniPlayer = true;
    public boolean visualizerEnabled = true;
    public String visualizerMode = "SPECTRUM"; // SPECTRUM, WAVEFORM, CIRCULAR, MINIMAL
    public String visualizerPerformance = "MEDIUM"; // LOW, MEDIUM, HIGH
    public boolean lyricsEnabled = true;
    public boolean equalizerEnabled = false;

    // Equalizer (10 bands)
    public float[] equalizerBands = new float[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    public String equalizerPreset = "FLAT";

    // Paths
    public String downloadDirectory = "cubixmusic/downloads";
    public String musicLibraryDirectory = "cubixmusic/music";
    public String artworkCacheDirectory = "cubixmusic/artwork";
    public String playlistDirectory = "cubixmusic/playlists";

    // Network
    public int networkTimeoutMs = 15000;
    public int maxSearchResults = 50;

    public static CubixConfig INSTANCE = new CubixConfig();

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                CubixConfig loaded = GSON.fromJson(json, CubixConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                    CubixMusic.LOGGER.info("Cubix Music config loaded");
                }
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Failed to load config, using defaults", e);
                INSTANCE = new CubixConfig();
                save();
            }
        } else {
            save();
            CubixMusic.LOGGER.info("Created default Cubix Music config");
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(INSTANCE));
        } catch (IOException e) {
            CubixMusic.LOGGER.error("Failed to save config", e);
        }
    }

    public Path getDownloadPath() {
        return FabricLoader.getInstance().getGameDir().resolve(downloadDirectory);
    }

    public Path getMusicLibraryPath() {
        return FabricLoader.getInstance().getGameDir().resolve(musicLibraryDirectory);
    }

    public Path getArtworkCachePath() {
        return FabricLoader.getInstance().getGameDir().resolve(artworkCacheDirectory);
    }

    public Path getPlaylistPath() {
        return FabricLoader.getInstance().getGameDir().resolve(playlistDirectory);
    }
}
