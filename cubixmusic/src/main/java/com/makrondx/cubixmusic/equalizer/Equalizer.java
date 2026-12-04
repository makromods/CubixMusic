package com.makrondx.cubixmusic.equalizer;

import com.makrondx.cubixmusic.config.CubixConfig;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 10-band equalizer.
 * Bands (Hz): 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k
 * Gain range: -12 dB to +12 dB
 */
public class Equalizer {
    private static Equalizer INSTANCE;

    public static final int BANDS = 10;
    public static final String[] BAND_LABELS = {
            "31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k"
    };

    private final float[] gains = new float[BANDS];
    private boolean enabled = false;
    private String currentPreset = "FLAT";

    public static final Map<String, float[]> PRESETS = new LinkedHashMap<>();

    static {
        PRESETS.put("FLAT",      new float[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0});
        PRESETS.put("ROCK",      new float[]{4, 3, 1, 0, -1, -1, 1, 3, 4, 4});
        PRESETS.put("POP",       new float[]{-2, -1, 0, 2, 4, 4, 2, 0, -1, -2});
        PRESETS.put("CLASSICAL", new float[]{3, 2, 0, 0, 0, 0, -1, -2, -2, -3});
        PRESETS.put("BASS",      new float[]{6, 5, 4, 2, 0, -1, -2, -3, -3, -3});
        PRESETS.put("TREBLE",    new float[]{-3, -3, -2, -1, 0, 1, 2, 4, 5, 6});
        PRESETS.put("JAZZ",      new float[]{3, 2, 1, 2, -1, -1, 0, 1, 2, 3});
        PRESETS.put("ELECTRONIC",new float[]{4, 3, 1, 0, -2, 2, 1, 2, 4, 5});
    }

    private Equalizer() {
        enabled = CubixConfig.INSTANCE.equalizerEnabled;
        currentPreset = CubixConfig.INSTANCE.equalizerPreset;
        float[] saved = CubixConfig.INSTANCE.equalizerBands;
        if (saved != null && saved.length == BANDS) {
            System.arraycopy(saved, 0, gains, 0, BANDS);
        }
    }

    public static Equalizer get() {
        if (INSTANCE == null) INSTANCE = new Equalizer();
        return INSTANCE;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        CubixConfig.INSTANCE.equalizerEnabled = enabled;
        CubixConfig.save();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setGain(int band, float gainDb) {
        if (band < 0 || band >= BANDS) return;
        gains[band] = Math.max(-12f, Math.min(12f, gainDb));
        currentPreset = "CUSTOM";
        save();
    }

    public float getGain(int band) {
        return (band >= 0 && band < BANDS) ? gains[band] : 0f;
    }

    public float[] getGains() {
        return gains.clone();
    }

    public void applyPreset(String name) {
        float[] preset = PRESETS.get(name.toUpperCase());
        if (preset != null) {
            System.arraycopy(preset, 0, gains, 0, BANDS);
            currentPreset = name.toUpperCase();
            save();
        }
    }

    public String getCurrentPreset() {
        return currentPreset;
    }

    public void setBass(float gainDb) {
        // Affect first 3 bands
        setGain(0, gainDb);
        setGain(1, gainDb * 0.8f);
        setGain(2, gainDb * 0.5f);
    }

    public void setTreble(float gainDb) {
        // Affect last 3 bands
        setGain(7, gainDb * 0.5f);
        setGain(8, gainDb * 0.8f);
        setGain(9, gainDb);
    }

    private void save() {
        CubixConfig.INSTANCE.equalizerBands = gains.clone();
        CubixConfig.INSTANCE.equalizerPreset = currentPreset;
        CubixConfig.save();
    }
}
