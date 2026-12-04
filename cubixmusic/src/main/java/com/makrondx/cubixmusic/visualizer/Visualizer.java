package com.makrondx.cubixmusic.visualizer;

import com.makrondx.cubixmusic.config.CubixConfig;

import java.util.Random;

/**
 * Audio-reactive visualizer data provider.
 * Modes: SPECTRUM, WAVEFORM, CIRCULAR, MINIMAL
 * Performance: LOW (16 bands), MEDIUM (32), HIGH (64)
 */
public class Visualizer {
    private static Visualizer INSTANCE;

    public enum Mode {
        SPECTRUM, WAVEFORM, CIRCULAR, MINIMAL
    }

    public enum Performance {
        LOW(16), MEDIUM(32), HIGH(64);

        public final int bands;
        Performance(int bands) { this.bands = bands; }
    }

    private Mode mode = Mode.SPECTRUM;
    private Performance performance = Performance.MEDIUM;
    private boolean enabled = true;
    private final float[] spectrum;
    private final float[] smoothed;
    private final Random random = new Random();
    private long lastUpdate = 0;

    private Visualizer() {
        enabled = CubixConfig.INSTANCE.visualizerEnabled;
        try {
            mode = Mode.valueOf(CubixConfig.INSTANCE.visualizerMode);
        } catch (Exception ignored) {}
        try {
            performance = Performance.valueOf(CubixConfig.INSTANCE.visualizerPerformance);
        } catch (Exception ignored) {}
        spectrum = new float[64];
        smoothed = new float[64];
    }

    public static Visualizer get() {
        if (INSTANCE == null) INSTANCE = new Visualizer();
        return INSTANCE;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        CubixConfig.INSTANCE.visualizerEnabled = enabled;
        CubixConfig.save();
    }

    public boolean isEnabled() { return enabled; }

    public void setMode(Mode mode) {
        this.mode = mode;
        CubixConfig.INSTANCE.visualizerMode = mode.name();
        CubixConfig.save();
    }

    public Mode getMode() { return mode; }

    public void setPerformance(Performance p) {
        this.performance = p;
        CubixConfig.INSTANCE.visualizerPerformance = p.name();
        CubixConfig.save();
    }

    public Performance getPerformance() { return performance; }

    /**
     * Update spectrum data. In a full implementation this would come from FFT of the audio buffer.
     * Currently provides smooth animated placeholder data when playing.
     */
    public void update(boolean isPlaying) {
        if (!enabled) return;
        long now = System.currentTimeMillis();
        if (now - lastUpdate < 16) return; // ~60fps
        lastUpdate = now;

        int bands = performance.bands;
        for (int i = 0; i < bands; i++) {
            float target;
            if (isPlaying) {
                // Simulated reactive spectrum
                float base = (float) (Math.sin(now * 0.005 + i * 0.4) * 0.5 + 0.5);
                float noise = random.nextFloat() * 0.3f;
                target = Math.min(1f, base * 0.7f + noise);
                // Bass emphasis
                if (i < bands / 4) target *= 1.2f;
            } else {
                target = 0.05f;
            }
            // Smooth
            smoothed[i] = smoothed[i] * 0.7f + target * 0.3f;
            spectrum[i] = smoothed[i];
        }
    }

    public float[] getSpectrum() {
        return spectrum;
    }

    public int getBandCount() {
        return performance.bands;
    }
}
