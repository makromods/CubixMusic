package com.makrondx.cubixmusic.player;

import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.config.CubixConfig;
import com.makrondx.cubixmusic.library.Track;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Core music player state manager.
 * Actual audio decoding/playback is handled by AudioEngine (client-side).
 * This class manages queue, state, and notifies listeners.
 */
public class MusicPlayer {
    public enum State {
        STOPPED, PLAYING, PAUSED
    }

    public enum RepeatMode {
        NONE, ONE, ALL
    }

    private static MusicPlayer INSTANCE;

    private final List<Track> queue = new CopyOnWriteArrayList<>();
    private int currentIndex = -1;
    private State state = State.STOPPED;
    private boolean shuffle = false;
    private RepeatMode repeatMode = RepeatMode.NONE;
    private float volume = 0.7f;
    private boolean muted = false;
    private long positionMs = 0;
    private long durationMs = 0;

    private final List<Consumer<MusicPlayer>> listeners = new CopyOnWriteArrayList<>();

    private MusicPlayer() {
        volume = CubixConfig.INSTANCE.volume;
        muted = CubixConfig.INSTANCE.mute;
        shuffle = CubixConfig.INSTANCE.shuffle;
        try {
            repeatMode = RepeatMode.valueOf(CubixConfig.INSTANCE.repeatMode);
        } catch (Exception e) {
            repeatMode = RepeatMode.NONE;
        }
    }

    public static MusicPlayer get() {
        if (INSTANCE == null) {
            INSTANCE = new MusicPlayer();
        }
        return INSTANCE;
    }

    public void addListener(Consumer<MusicPlayer> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<MusicPlayer> listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (Consumer<MusicPlayer> l : listeners) {
            try {
                l.accept(this);
            } catch (Exception e) {
                CubixMusic.LOGGER.error("Player listener error", e);
            }
        }
    }

    public void setQueue(List<Track> tracks) {
        queue.clear();
        if (tracks != null) queue.addAll(tracks);
        currentIndex = queue.isEmpty() ? -1 : 0;
        notifyListeners();
    }

    public void addToQueue(Track track) {
        if (track != null) {
            queue.add(track);
            if (currentIndex < 0) currentIndex = 0;
            notifyListeners();
        }
    }

    public void clearQueue() {
        queue.clear();
        currentIndex = -1;
        stop();
    }

    public Track getCurrentTrack() {
        if (currentIndex >= 0 && currentIndex < queue.size()) {
            return queue.get(currentIndex);
        }
        return null;
    }

    public List<Track> getQueue() {
        return Collections.unmodifiableList(queue);
    }

    public void play(Track track) {
        if (track == null) return;
        queue.clear();
        queue.add(track);
        currentIndex = 0;
        state = State.PLAYING;
        positionMs = 0;
        durationMs = track.getDurationMs();
        CubixConfig.INSTANCE.lastPlayedTrackId = track.getId();
        CubixConfig.save();
        notifyListeners();
        CubixMusic.LOGGER.info("Playing: " + track.getTitle() + " - " + track.getArtist());
    }

    public void play() {
        if (getCurrentTrack() != null) {
            state = State.PLAYING;
            notifyListeners();
        }
    }

    public void pause() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
            notifyListeners();
        }
    }

    public void togglePlayPause() {
        if (state == State.PLAYING) pause();
        else play();
    }

    public void stop() {
        state = State.STOPPED;
        positionMs = 0;
        notifyListeners();
    }

    public void next() {
        if (queue.isEmpty()) return;

        if (repeatMode == RepeatMode.ONE) {
            positionMs = 0;
            state = State.PLAYING;
            notifyListeners();
            return;
        }

        if (shuffle) {
            currentIndex = (int) (Math.random() * queue.size());
        } else {
            currentIndex++;
            if (currentIndex >= queue.size()) {
                if (repeatMode == RepeatMode.ALL) {
                    currentIndex = 0;
                } else {
                    currentIndex = queue.size() - 1;
                    stop();
                    return;
                }
            }
        }
        positionMs = 0;
        state = State.PLAYING;
        Track t = getCurrentTrack();
        if (t != null) {
            durationMs = t.getDurationMs();
            CubixConfig.INSTANCE.lastPlayedTrackId = t.getId();
            CubixConfig.save();
        }
        notifyListeners();
    }

    public void previous() {
        if (queue.isEmpty()) return;
        if (positionMs > 3000) {
            positionMs = 0;
            notifyListeners();
            return;
        }
        currentIndex--;
        if (currentIndex < 0) {
            currentIndex = repeatMode == RepeatMode.ALL ? queue.size() - 1 : 0;
        }
        positionMs = 0;
        state = State.PLAYING;
        Track t = getCurrentTrack();
        if (t != null) durationMs = t.getDurationMs();
        notifyListeners();
    }

    public void seek(long ms) {
        positionMs = Math.max(0, Math.min(ms, durationMs));
        notifyListeners();
    }

    public void setVolume(float vol) {
        volume = Math.max(0f, Math.min(1f, vol));
        CubixConfig.INSTANCE.volume = volume;
        CubixConfig.save();
        notifyListeners();
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
        CubixConfig.INSTANCE.mute = muted;
        CubixConfig.save();
        notifyListeners();
    }

    public void toggleMute() {
        setMuted(!muted);
    }

    public void setShuffle(boolean shuffle) {
        this.shuffle = shuffle;
        CubixConfig.INSTANCE.shuffle = shuffle;
        CubixConfig.save();
        notifyListeners();
    }

    public void setRepeatMode(RepeatMode mode) {
        this.repeatMode = mode;
        CubixConfig.INSTANCE.repeatMode = mode.name();
        CubixConfig.save();
        notifyListeners();
    }

    public void cycleRepeatMode() {
        switch (repeatMode) {
            case NONE -> setRepeatMode(RepeatMode.ALL);
            case ALL -> setRepeatMode(RepeatMode.ONE);
            case ONE -> setRepeatMode(RepeatMode.NONE);
        }
    }

    // Called by audio engine
    public void updatePosition(long ms) {
        this.positionMs = ms;
    }

    public void onTrackEnded() {
        next();
    }

    // Getters
    public State getState() { return state; }
    public boolean isPlaying() { return state == State.PLAYING; }
    public boolean isPaused() { return state == State.PAUSED; }
    public boolean isStopped() { return state == State.STOPPED; }
    public float getVolume() { return volume; }
    public boolean isMuted() { return muted; }
    public boolean isShuffle() { return shuffle; }
    public RepeatMode getRepeatMode() { return repeatMode; }
    public long getPositionMs() { return positionMs; }
    public long getDurationMs() { return durationMs; }
    public int getCurrentIndex() { return currentIndex; }
}
