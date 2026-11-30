package no.nav.foreldrepenger.tilganger.domene.cache;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import no.nav.vedtak.util.LRUCache;

@ApplicationScoped
public class GrupperCache {

    static final String CACHE_KEY_PREFIX = "grupper_";

    private final LRUCache<String, List<UUID>> lokalCache;

    GrupperCache(LRUCache<String, List<UUID>> lokalCache) {
        this.lokalCache = lokalCache;
    }

    @Inject
    public GrupperCache() {
        this.lokalCache = new LRUCache<>(5000, Duration.ofHours(3).toMillis());
    }

    public void store(String key, List<UUID> value) {
        lokalCache.put(hentCacheKey(key), value);
    }

    public List<UUID> read(String key) {
        return Optional.ofNullable(lokalCache.get(hentCacheKey(key))).orElseGet(List::of);
    }

    public void remove(String key) {
        lokalCache.remove(hentCacheKey(key));
    }

    static String hentCacheKey(String key) {
        return CACHE_KEY_PREFIX + key;
    }
}
