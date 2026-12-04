package com.makrondx.cubixmusic.gui.screens;

import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.equalizer.Equalizer;
import com.makrondx.cubixmusic.lyrics.LyricsManager;
import com.makrondx.cubixmusic.online.MusicApiManager;
import com.makrondx.cubixmusic.online.MusicProvider;
import com.makrondx.cubixmusic.player.MusicPlayer;
import com.makrondx.cubixmusic.visualizer.Visualizer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    private static final int BG = 0xFF0B0B10;
    private static final int PANEL = 0xFF14141C;
    private static final int ACCENT = 0xFFB36BFF;
    private static final int TEXT_DIM = 0xFFAAA7B5;

    private final Screen parent;
    private final MusicPlayer player = MusicPlayer.get();
    private final CubixConfig cfg = CubixConfig.INSTANCE;

    public SettingsScreen(Screen parent) {
        super(Component.literal("Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int gap = 16;
        int columnWidth = Math.min(280, (width - 56 - gap) / 2);
        int left = (width - columnWidth * 2 - gap) / 2;
        int right = left + columnWidth + gap;
        int buttonWidth = (columnWidth - 28) / 2;
        int buttonY = 76;
        int rowGap = 28;

        addRenderableWidget(Button.builder(
                Component.literal("Volume  " + (int) (player.getVolume() * 100) + "%"),
                b -> {
                    float volume = player.getVolume() + 0.1f;
                    player.setVolume(volume > 1.01f ? 0f : volume);
                    rebuildWidgets();
                }).bounds(left + 12, buttonY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(
                Component.literal("Mute  " + (player.isMuted() ? "ON" : "OFF")),
                b -> { player.toggleMute(); rebuildWidgets(); })
                .bounds(left + 16 + buttonWidth, buttonY, buttonWidth, 20).build());
        buttonY += rowGap;

        addRenderableWidget(Button.builder(
                Component.literal("Shuffle  " + (player.isShuffle() ? "ON" : "OFF")),
                b -> { player.setShuffle(!player.isShuffle()); rebuildWidgets(); })
                .bounds(left + 12, buttonY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(
                Component.literal("Repeat  " + player.getRepeatMode()),
                b -> { player.cycleRepeatMode(); rebuildWidgets(); })
                .bounds(left + 16 + buttonWidth, buttonY, buttonWidth, 20).build());
        buttonY += rowGap + 12;

        addRenderableWidget(Button.builder(
                Component.literal("Mini-player  " + (cfg.showMiniPlayer ? "ON" : "OFF")),
                b -> { cfg.showMiniPlayer = !cfg.showMiniPlayer; rebuildWidgets(); })
                .bounds(left + 12, buttonY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(
                Component.literal("Lyrics  " + (LyricsManager.get().isEnabled() ? "ON" : "OFF")),
                b -> { LyricsManager.get().setEnabled(!LyricsManager.get().isEnabled()); rebuildWidgets(); })
                .bounds(left + 16 + buttonWidth, buttonY, buttonWidth, 20).build());
        buttonY += rowGap;

        addRenderableWidget(Button.builder(
                Component.literal("Visualizer  " + (Visualizer.get().isEnabled() ? "ON" : "OFF")),
                b -> { Visualizer.get().setEnabled(!Visualizer.get().isEnabled()); rebuildWidgets(); })
                .bounds(left + 12, buttonY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(
                Component.literal("Equalizer  " + (Equalizer.get().isEnabled() ? "ON" : "OFF")),
                b -> { Equalizer.get().setEnabled(!Equalizer.get().isEnabled()); rebuildWidgets(); })
                .bounds(left + 16 + buttonWidth, buttonY, buttonWidth, 20).build());
        buttonY += rowGap;

        addRenderableWidget(Button.builder(
                Component.literal("Style  " + Visualizer.get().getMode().name()),
                b -> {
                    Visualizer.Mode[] modes = Visualizer.Mode.values();
                    Visualizer.get().setMode(modes[(Visualizer.get().getMode().ordinal() + 1) % modes.length]);
                    rebuildWidgets();
                }).bounds(left + 12, buttonY, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(
                Component.literal("Quality  " + Visualizer.get().getPerformance().name()),
                b -> {
                    Visualizer.Performance[] levels = Visualizer.Performance.values();
                    Visualizer.get().setPerformance(
                            levels[(Visualizer.get().getPerformance().ordinal() + 1) % levels.length]);
                    rebuildWidgets();
                }).bounds(left + 16 + buttonWidth, buttonY, buttonWidth, 20).build());

        int providerY = 76;
        for (MusicProvider provider : MusicApiManager.get().getAllProviders()) {
            addRenderableWidget(Button.builder(
                    Component.literal(provider.getName() + "  " + (provider.isEnabled() ? "ON" : "OFF")),
                    b -> { provider.setEnabled(!provider.isEnabled()); rebuildWidgets(); })
                    .bounds(right + 12, providerY, columnWidth - 24, 20).build());
            providerY += rowGap;
        }

        addRenderableWidget(Button.builder(Component.literal("← Back"), b -> minecraft.setScreen(parent))
                .bounds(12, height - 34, 76, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Save settings"), b -> CubixConfig.save())
                .bounds(width - 112, height - 34, 100, 22).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, BG);
        g.drawCenteredString(font, "CUBIX MUSIC", width / 2, 17, ACCENT);
        g.drawCenteredString(font, "SETTINGS", width / 2, 31, 0xFFFFFFFF);

        int gap = 16;
        int columnWidth = Math.min(280, (width - 56 - gap) / 2);
        int left = (width - columnWidth * 2 - gap) / 2;
        int right = left + columnWidth + gap;
        int panelTop = 55;
        int panelBottom = height - 46;

        g.fill(left, panelTop, left + columnWidth, panelBottom, PANEL);
        g.fill(right, panelTop, right + columnWidth, panelBottom, PANEL);
        g.drawString(font, "PLAYER & DISPLAY", left + 12, 63, ACCENT, false);
        g.drawString(font, "AUDIO PROVIDERS", right + 12, 63, ACCENT, false);
        g.drawString(font, "Volume, playback, visualizer and lyrics", left + 12, 273, TEXT_DIM, false);
        g.drawString(font, "Enable the sources used in search", right + 12, 163, TEXT_DIM, false);

        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
