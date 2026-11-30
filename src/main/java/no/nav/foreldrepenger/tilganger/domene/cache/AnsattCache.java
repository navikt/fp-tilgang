package no.nav.foreldrepenger.tilganger.domene.cache;

import java.time.Duration;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import no.nav.foreldrepenger.tilganger.domene.ansatt.Ansatt;
import no.nav.vedtak.util.LRUCache;

@ApplicationScoped
public class AnsattCache {

    static final String CACHE_KEY_PREFIX = "ansatt_";

    private final LRUCache<String, Ansatt> lokalCache;

    AnsattCache(LRUCache<String, Ansatt> lokalCache) {
        this.lokalCache = lokalCache;
    }

    @Inject
    public AnsattCache() {
        this.lokalCache = new LRUCache<>(5000, Duration.ofDays(3).toMillis());
    }

    public void store(String key, Ansatt value) {
        lokalCache.put(hentCacheKey(key), value);
    }

    public Optional<Ansatt> read(String key) {
        return Optional.ofNullable(lokalCache.get(hentCacheKey(key)));
    }

    static String hentCacheKey(String key) {
        return CACHE_KEY_PREFIX + key;
    }
}
