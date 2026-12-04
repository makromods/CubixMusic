package com.makrondx.cubixmusic.gui.screens;

import com.makrondx.cubixmusic.equalizer.Equalizer;
import com.makrondx.cubixmusic.library.Track;
import com.makrondx.cubixmusic.lyrics.LyricsManager;
import com.makrondx.cubixmusic.player.MusicPlayer;
import com.makrondx.cubixmusic.visualizer.Visualizer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class NowPlayingScreen extends Screen {
    private static final int BG = 0xFF0B0B10;
    private static final int ACCENT = 0xFFB36BFF;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_DIM = 0xFFB3B3B3;
    private static final int BAR_BG = 0xFF302D38;
    private static final int BAR_FG = 0xFFB36BFF;

    private final Screen parent;
    private final MusicPlayer player = MusicPlayer.get();
    private final Visualizer visualizer = Visualizer.get();
    private final LyricsManager lyrics = LyricsManager.get();

    public NowPlayingScreen(Screen parent) {
        super(Component.literal("Now Playing"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int cy = height - 70;

        addRenderableWidget(Button.builder(Component.literal("⏮"), b -> player.previous())
                .bounds(cx - 100, cy, 36, 24).build());
        addRenderableWidget(Button.builder(Component.literal(player.isPlaying() ? "⏸" : "▶"), b -> {
            player.togglePlayPause();
            rebuildWidgets();
        }).bounds(cx - 50, cy, 36, 24).build());
        addRenderableWidget(Button.builder(Component.literal("⏭"), b -> player.next())
                .bounds(cx, cy, 36, 24).build());
        addRenderableWidget(Button.builder(Component.literal("🔀"), b -> player.setShuffle(!player.isShuffle()))
                .bounds(cx + 50, cy, 36, 24).build());
        addRenderableWidget(Button.builder(Component.literal("🔁"), b -> player.cycleRepeatMode())
                .bounds(cx + 100, cy, 36, 24).build());

        addRenderableWidget(Button.builder(Component.literal("← Back"), b -> minecraft.setScreen(parent))
                .bounds(10, 10, 60, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, BG);

        Track track = player.getCurrentTrack();
        visualizer.update(player.isPlaying());

        // Title
        g.drawCenteredString(font, "CUBIX MUSIC  /  NOW PLAYING", width / 2, 20, ACCENT);

        if (track != null) {
            int cardLeft = width / 4;
            int cardRight = width * 3 / 4;
            g.fill(cardLeft, 44, cardRight, 101, 0xFF17171F);
            g.fill(cardLeft, 44, cardLeft + 3, 101, ACCENT);
            g.drawCenteredString(font, track.getTitle(), width / 2, 50, TEXT);
            g.drawCenteredString(font, track.getArtist(), width / 2, 65, TEXT_DIM);
            g.drawCenteredString(font, track.getAlbum().isEmpty() ? track.getSource().name() : track.getAlbum(),
                    width / 2, 80, TEXT_DIM);

            // Progress bar
            int barX = width / 4;
            int barW = width / 2;
            int barY = height - 100;
            g.fill(barX, barY, barX + barW, barY + 4, BAR_BG);
            float progress = player.getDurationMs() > 0
                    ? Math.max(0, Math.min(1,
                    (float) player.getPositionMs() / player.getDurationMs())) : 0;
            g.fill(barX, barY, barX + (int) (barW * progress), barY + 4, BAR_FG);

            String time = formatTime(player.getPositionMs()) + " / " + formatTime(player.getDurationMs());
            g.drawCenteredString(font, time, width / 2, barY + 10, TEXT_DIM);
        } else {
            g.drawCenteredString(font, "No track playing", width / 2, 80, TEXT_DIM);
        }

        // Visualizer
        if (visualizer.isEnabled() && player.isPlaying()) {
            g.fill(width / 6 - 8, height / 2 - 74, width * 5 / 6 + 8, height / 2 + 32, 0xFF12121A);
            renderVisualizer(g);
        }

        // Lyrics
        if (lyrics.isEnabled() && track != null) {
            lyrics.loadForTrack(track);
            var line = lyrics.getCurrentLine(player.getPositionMs());
            line.ifPresent(lyricLine -> {
                g.fill(width / 4, height - 146, width * 3 / 4, height - 116, 0xFF17171F);
                g.drawCenteredString(font, lyricLine.text, width / 2, height - 135, ACCENT);
            });
        }

        // Status icons
        String status = (player.isShuffle() ? "SHUFFLE  " : "") + player.getRepeatMode().name();
        g.drawString(font, status, 10, height - 20, TEXT_DIM, false);

        super.render(g, mouseX, mouseY, delta);
    }

    private void renderVisualizer(GuiGraphics g) {
        float[] spectrum = visualizer.getSpectrum();
        int bands = visualizer.getBandCount();
        int startX = width / 6;
        int totalW = width * 2 / 3;
        int barMaxH = 80;
        int baseY = height / 2 + 20;
        int barW = Math.max(2, totalW / bands - 2);

        if (visualizer.getMode() == Visualizer.Mode.CIRCULAR) {
            int centerX = width / 2;
            int centerY = height / 2 - 20;
            for (int i = 0; i < bands; i++) {
                double angle = Math.PI * 2 * i / bands;
                int radius = 20 + (int) (spectrum[i] * 44);
                int x = centerX + (int) (Math.cos(angle) * radius);
                int y = centerY + (int) (Math.sin(angle) * radius);
                g.fill(x - 2, y - 2, x + 2, y + 2, BAR_FG);
            }
            return;
        }

        if (visualizer.getMode() == Visualizer.Mode.MINIMAL) {
            float average = 0;
            for (int i = 0; i < bands; i++) average += spectrum[i];
            int pulse = (int) (average / bands * 30);
            g.fill(width / 3, baseY - pulse, width * 2 / 3, baseY + pulse, BAR_FG);
            return;
        }

        for (int i = 0; i < bands; i++) {
            int h = Math.max(2, (int) (spectrum[i] * barMaxH));
            int x = startX + i * (barW + 2);
            if (visualizer.getMode() == Visualizer.Mode.WAVEFORM) {
                g.fill(x, baseY - h / 2, x + barW, baseY + h / 2, BAR_FG);
            } else {
                g.fill(x, baseY - h, x + barW, baseY, BAR_FG);
            }
        }
    }

    private String formatTime(long ms) {
        long s = ms / 1000;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
