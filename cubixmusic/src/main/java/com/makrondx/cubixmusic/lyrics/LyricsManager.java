package com.makrondx.cubixmusic.lyrics;

import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.library.Track;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LyricsManager {
    private static LyricsManager INSTANCE;

    public static class LyricLine {
        public final long timeMs;
        public final String text;

        public LyricLine(long timeMs, String text) {
            this.timeMs = timeMs;
            this.text = text;
        }
    }

    private List<LyricLine> currentLyrics = new ArrayList<>();
    private String currentTrackId = null;
    private boolean enabled = true;

    private static final Pattern LRC_PATTERN = Pattern.compile("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\](.*)");

    private LyricsManager() {
        enabled = CubixConfig.INSTANCE.lyricsEnabled;
    }

    public static LyricsManager get() {
        if (INSTANCE == null) INSTANCE = new LyricsManager();
        return INSTANCE;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        CubixConfig.INSTANCE.lyricsEnabled = enabled;
        CubixConfig.save();
    }

    public boolean isEnabled() { return enabled; }

    public List<LyricLine> getCurrentLyrics() {
        return currentLyrics;
    }

    public void clear() {
        currentLyrics = new ArrayList<>();
        currentTrackId = null;
    }

    /**
     * Try to load LRC file next to the local track or from lyrics folder.
     */
    public boolean loadForTrack(Track track) {
        if (track == null) {
            clear();
            return false;
        }
        if (track.getId().equals(currentTrackId) && !currentLyrics.isEmpty()) {
            return true;
        }

        clear();
        currentTrackId = track.getId();

        // Try local LRC next to the file
        if (track.isLocal() && track.getLocalPath() != null) {
            Path audioPath = Path.of(track.getLocalPath());
            Path lrcPath = audioPath.resolveSibling(
                    audioPath.getFileName().toString().replaceAll("\\.[^.]+$", ".lrc"));
            if (Files.exists(lrcPath)) {
                return loadLrcFile(lrcPath);
            }
        }

        // Try lyrics directory
        Path lyricsDir = CubixConfig.INSTANCE.getMusicLibraryPath().resolve("lyrics");
        Path candidate = lyricsDir.resolve(track.getId() + ".lrc");
        if (Files.exists(candidate)) {
            return loadLrcFile(candidate);
        }

        // Try by title
        String safeTitle = track.getTitle().replaceAll("[^a-zA-Z0-9._\\- ]", "_");
        candidate = lyricsDir.resolve(safeTitle + ".lrc");
        if (Files.exists(candidate)) {
            return loadLrcFile(candidate);
        }

        return false;
    }

    public boolean loadLrcFile(Path path) {
        try {
            List<String> lines = Files.readAllLines(path);
            List<LyricLine> parsed = new ArrayList<>();

            for (String line : lines) {
                Matcher m = LRC_PATTERN.matcher(line.trim());
                if (m.find()) {
                    int min = Integer.parseInt(m.group(1));
                    int sec = Integer.parseInt(m.group(2));
                    String frac = m.group(3);
                    int ms = Integer.parseInt(frac) * (frac.length() == 2 ? 10 : 1);
                    long time = min * 60000L + sec * 1000L + ms;
                    String text = m.group(4).trim();
                    if (!text.isEmpty()) {
                        parsed.add(new LyricLine(time, text));
                    }
                }
            }

            parsed.sort((a, b) -> Long.compare(a.timeMs, b.timeMs));
            currentLyrics = parsed;
            CubixMusic.LOGGER.info("Loaded " + parsed.size() + " lyric lines from " + path.getFileName());
            return !parsed.isEmpty();
        } catch (IOException e) {
            CubixMusic.LOGGER.error("Failed to load LRC: " + path, e);
            return false;
        }
    }

    public Optional<LyricLine> getCurrentLine(long positionMs) {
        if (currentLyrics.isEmpty()) return Optional.empty();
        LyricLine current = null;
        for (LyricLine line : currentLyrics) {
            if (line.timeMs <= positionMs) {
                current = line;
            } else {
                break;
            }
        }
        return Optional.ofNullable(current);
    }

    public int getCurrentLineIndex(long positionMs) {
        int idx = -1;
        for (int i = 0; i < currentLyrics.size(); i++) {
            if (currentLyrics.get(i).timeMs <= positionMs) {
                idx = i;
            } else break;
        }
        return idx;
    }

    public void importLyrics(Track track, String lrcContent) {
        try {
            Path lyricsDir = CubixConfig.INSTANCE.getMusicLibraryPath().resolve("lyrics");
            Files.createDirectories(lyricsDir);
            Path out = lyricsDir.resolve(track.getId() + ".lrc");
            Files.writeString(out, lrcContent);
            loadLrcFile(out);
        } catch (IOException e) {
            CubixMusic.LOGGER.error("Failed to import lyrics", e);
        }
    }
}
