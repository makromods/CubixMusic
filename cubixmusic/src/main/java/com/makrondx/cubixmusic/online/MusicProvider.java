package com.makrondx.cubixmusic.online;

import com.makrondx.cubixmusic.library.Track;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface MusicProvider {
    String getName();
    String getId();
    boolean isEnabled();
    void setEnabled(boolean enabled);

    CompletableFuture<List<Track>> search(String query, int limit);
    CompletableFuture<Track> getTrack(String providerTrackId);
    CompletableFuture<List<Track>> getTrending(int limit);

    boolean supportsDownload();
    boolean supportsStreaming();
}
