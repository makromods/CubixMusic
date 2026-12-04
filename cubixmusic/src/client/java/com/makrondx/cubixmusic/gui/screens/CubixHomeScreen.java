package com.makrondx.cubixmusic.gui.screens;

import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.download.DownloadManager;
import com.makrondx.cubixmusic.library.MusicLibrary;
import com.makrondx.cubixmusic.library.Track;
import com.makrondx.cubixmusic.online.MusicApiManager;
import com.makrondx.cubixmusic.player.MusicPlayer;
import com.makrondx.cubixmusic.playlist.PlaylistManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class CubixHomeScreen extends Screen {

    private static final int BG = 0xFF0B0B10;
    private static final int SIDEBAR = 0xFF111119;
    private static final int ACCENT = 0xFFB36BFF;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB3B3B3;
    private static final int CARD = 0xFF17171F;
    private static final int MINI_BG = 0xFF14141C;

    private EditBox searchBox;
    private final List<Track> results = new ArrayList<>();
    private String status = "Welcome to Cubix Music • Press M anytime";
    private boolean searching = false;
    private int scrollOffset = 0;

    private final MusicPlayer player = MusicPlayer.get();

    public CubixHomeScreen() {
        super(Component.literal("Cubix Music"));
    }

    @Override
    protected void init() {
        int contentX = 170;

        searchBox = new EditBox(this.font, contentX, 26, width - contentX - 100, 22, Component.literal("Search"));
        searchBox.setMaxLength(120);
        searchBox.setHint(Component.literal("Search all platforms..."));
        addRenderableWidget(searchBox);

        addRenderableWidget(Button.builder(Component.literal("Search"), b -> doSearch())
                .bounds(width - 90, 25, 70, 24).build());

        // Sidebar
        int by = 55;
        addRenderableWidget(Button.builder(Component.literal("Home"), b -> {
            results.clear();
            status = "Home";
        }).bounds(15, by, 130, 22).build());
        by += 26;
        addRenderableWidget(Button.builder(Component.literal("Library"), b -> loadLibrary()).bounds(15, by, 130, 22).build());
        by += 26;
        addRenderableWidget(Button.builder(Component.literal("Playlists"), b -> {
            status = "Playlists: " + PlaylistManager.get().getAll().size();
            results.clear();
        }).bounds(15, by, 130, 22).build());
        by += 26;
        addRenderableWidget(Button.builder(Component.literal("Now Playing"), b ->
                minecraft.setScreen(new NowPlayingScreen(this))
        ).bounds(15, by, 130, 22).build());
        by += 26;
        addRenderableWidget(Button.builder(Component.literal("Downloads"), b -> {
            status = "Active downloads: " + DownloadManager.get().getActiveTasks().size();
        }).bounds(15, by, 130, 22).build());
        by += 26;
        addRenderableWidget(Button.builder(Component.literal("Settings"), b ->
                minecraft.setScreen(new SettingsScreen(this))
        ).bounds(15, by, 130, 22).build());

        // Bottom controls
        int cy = height - 48;
        int cx = width / 2;
        addRenderableWidget(Button.builder(Component.literal("⏮"), b -> player.previous()).bounds(cx - 80, cy, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal(player.isPlaying() ? "⏸" : "▶"), b -> {
            player.togglePlayPause();
            rebuildWidgets();
        }).bounds(cx - 40, cy, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("⏭"), b -> player.next()).bounds(cx, cy, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("⏹"), b -> player.stop()).bounds(cx + 40, cy, 28, 20).build());
    }

    private void doSearch() {
        String q = searchBox.getValue().trim();
        if (q.isEmpty()) {
            status = "Type something to search";
            return;
        }
        searching = true;
        status = "Searching all platforms...";
        results.clear();

        MusicApiManager.get().searchAll(q, CubixConfig.INSTANCE.maxSearchResults)
                .thenAccept(list -> {
                    minecraft.execute(() -> {
                        results.clear();
                        results.addAll(list);
                        scrollOffset = 0;
                        searching = false;
                        status = list.size() + " tracks found";
                    });
                })
                .exceptionally(ex -> {
                    minecraft.execute(() -> {
                        searching = false;
                        status = "Error: " + ex.getMessage();
                    });
                    return null;
                });
    }

    private void loadLibrary() {
        results.clear();
        results.addAll(MusicLibrary.get().getAllTracks());
        scrollOffset = 0;
        status = "Local Library • " + results.size() + " tracks";
        if (results.isEmpty()) {
            status = "Local library empty • Put MP3/OGG/WAV in .minecraft/cubixmusic/music/";
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, BG);
        g.fill(0, 0, 155, height, SIDEBAR);
        g.fill(154, 0, 155, height, 0xFF262331);
        g.fill(168, 17, 194, 43, 0xFF302044);
        g.fill(168, 17, 171, 43, ACCENT);

        g.drawString(font, "C", 177, 24, ACCENT, false);
        g.drawString(font, "CUBIX MUSIC", 201, 20, TEXT, false);
        g.drawString(font, "YOUR SOUNDSPACE", 201, 33, TEXT_DIM, false);

        g.fill(168, 57, width - 15, 77, 0xFF12121A);
        g.fill(168, 57, 171, 77, ACCENT);
        g.drawString(font, status, 181, 66, TEXT_DIM, false);

        // Results
        int y = 88;
        int lineH = 30;
        int maxVisible = Math.max(1, (height - 160) / lineH);

        for (int i = 0; i < Math.min(results.size() - scrollOffset, maxVisible); i++) {
            int idx = i + scrollOffset;
            Track t = results.get(idx);
            int cy = y + i * lineH;
            boolean hover = mouseX > 168 && mouseX < width - 15 && mouseY >= cy && mouseY < cy + lineH - 2;
            g.fill(168, cy, width - 15, cy + lineH - 2, hover ? 0xFF262331 : CARD);
            g.fill(177, cy + 8, 181, cy + 22, ACCENT);

            String label = t.getTitle() + "  •  " + t.getArtist();
            if (label.length() > 55) label = label.substring(0, 52) + "...";
            g.drawString(font, label, 190, cy + 5, TEXT, false);

            String src = t.getSource().name();
            g.drawString(font, src, width - 86, cy + 5, ACCENT, false);
        }

        if (results.isEmpty() && !searching) {
            g.fill(168, 88, width - 15, 148, CARD);
            g.drawString(font, "Find something to play", 182, 101, TEXT, false);
            g.drawString(font, "Search online or open your local library.", 182, 119, TEXT_DIM, false);
        }

        // Mini player
        Track cur = player.getCurrentTrack();
        if (CubixConfig.INSTANCE.showMiniPlayer) {
            g.fill(0, height - 58, width, height, MINI_BG);
            g.fill(0, height - 59, width, height - 58, 0xFF302044);
            if (cur != null) {
                g.drawString(font, cur.getTitle() + " — " + cur.getArtist(), 12, height - 42, TEXT, false);
                g.drawString(font, format(player.getPositionMs()) + " / " + format(player.getDurationMs()),
                        12, height - 28, TEXT_DIM, false);
                long duration = player.getDurationMs();
                if (duration > 0) {
                    int progressWidth = (int) (Math.max(0, Math.min(1,
                            (double) player.getPositionMs() / duration)) * width);
                    g.fill(0, height - 2, progressWidth, height, ACCENT);
                }
            } else {
                g.drawString(font, "Nothing playing", 12, height - 38, TEXT_DIM, false);
            }
            g.drawString(font, (int) (player.getVolume() * 100) + "%", width - 40, height - 38, TEXT_DIM, false);
        }

        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() == 0 && mx > 168 && my > 88 && my < height - 65) {
            int lineH = 30;
            int idx = scrollOffset + (int) ((my - 88) / lineH);
            if (idx >= 0 && idx < results.size()) {
                Track t = results.get(idx);
                if (minecraft.hasShiftDown() && t.isDownloadable()) {
                    DownloadManager.get().enqueue(t);
                    status = "Download started: " + t.getTitle();
                } else {
                    player.play(t);
                    status = "Playing: " + t.getTitle();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (my > 88 && my < height - 65) {
            int maxOffset = Math.max(0, results.size() - Math.max(1, (height - 160) / 30));
            scrollOffset = (int) Math.max(0, Math.min(maxOffset, scrollOffset - (int) v));
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    private String format(long ms) {
        long s = ms / 1000;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
