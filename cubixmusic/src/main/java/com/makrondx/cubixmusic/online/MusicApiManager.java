package com.makrondx.cubixmusic.online;

import com.makrondx.cubixmusic.CubixMusic;
import com.makrondx.cubixmusic.library.Track;
import com.makrondx.cubixmusic.online.providers.ArchiveProvider;
import com.makrondx.cubixmusic.online.providers.AudiusProvider;
import com.makrondx.cubixmusic.online.providers.JamendoProvider;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class MusicApiManager {
    private static MusicApiManager INSTANCE;

    private final Map<String, MusicProvider> providers = new LinkedHashMap<>();

    private MusicApiManager() {
        register(new JamendoProvider());
        register(new AudiusProvider());
        register(new ArchiveProvider());
    }

    public static MusicApiManager get() {
        if (INSTANCE == null) {
            INSTANCE = new MusicApiManager();
        }
        return INSTANCE;
    }

    private void register(MusicProvider provider) {
        providers.put(provider.getId(), provider);
        CubixMusic.LOGGER.info("Registered music provider: " + provider.getName());
    }

    public Collection<MusicProvider> getAllProviders() {
        return providers.values();
    }

    public List<MusicProvider> getEnabledProviders() {
        return providers.values().stream()
                .filter(MusicProvider::isEnabled)
                .collect(Collectors.toList());
    }

    public MusicProvider getProvider(String id) {
        return providers.get(id);
    }

    /**
     * Search across selected providers.
     * @param query search term
     * @param providerIds list of provider ids, or contains "ALL"
     * @param limit max results per provider
     */
    public CompletableFuture<List<Track>> search(String query, List<String> providerIds, int limit) {
        List<MusicProvider> toSearch = new ArrayList<>();

        if (providerIds == null || providerIds.isEmpty() || providerIds.contains("ALL")) {
            toSearch.addAll(getEnabledProviders());
        } else {
            for (String id : providerIds) {
                MusicProvider p = providers.get(id);
                if (p != null && p.isEnabled()) {
                    toSearch.add(p);
                }
            }
        }

        if (toSearch.isEmpty()) {
            return CompletableFuture.completedFuture(new ArrayList<>());
        }

        List<CompletableFuture<List<Track>>> futures = toSearch.stream()
                .map(p -> p.search(query, limit)
                        .exceptionally(ex -> {
                            CubixMusic.LOGGER.warn("Provider " + p.getName() + " search error: " + ex.getMessage());
                            return new ArrayList<>();
                        }))
                .toList();

        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(v -> {
                    List<Track> merged = new ArrayList<>();
                    Set<String> seen = new HashSet<>();
                    for (CompletableFuture<List<Track>> f : futures) {
                        for (Track t : f.join()) {
                            String key = t.getTitle().toLowerCase() + "|" + t.getArtist().toLowerCase();
                            if (!seen.contains(key)) {
                                seen.add(key);
                                merged.add(t);
                            }
                        }
                    }
                    return merged;
                });
    }

    public CompletableFuture<List<Track>> searchAll(String query, int limit) {
        return search(query, List.of("ALL"), limit);
    }
}
