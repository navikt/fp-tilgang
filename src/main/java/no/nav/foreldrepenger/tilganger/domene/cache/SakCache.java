package no.nav.foreldrepenger.tilganger.domene.cache;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import no.nav.vedtak.util.LRUCache;

@ApplicationScoped
public class SakCache {

    static final int SAK_CACHE_SIZE = 10_000;
    static final long SAK_CACHE_DURATION_MS = Duration.ofHours(1).toMillis();
    static final int BEHANDLING_CACHE_SIZE = 10_000;
    static final long BEHANDLING_CACHE_DURATION_MS = Duration.ofDays(30).toMillis();

    static final String CACHE_KEY_IDENTER_PREFIX = "sak_";
    static final String CACHE_KEY_SAKSIDENT_PREFIX = "ident_";
    static final String CACHE_KEY_BEHANDLING_PREFIX = "behandling_";
    private static final String IDENT_INFIX = ":";

    private final LRUCache<String, String> sakCache;
    private final LRUCache<String, String> behandlingCache;

    // Til testing
    SakCache(LRUCache<String, String> sakCache, LRUCache<String, String> behandlingCache) {
        this.sakCache = sakCache;
        this.behandlingCache = behandlingCache;
    }

    @Inject
    public SakCache() {
        this(new LRUCache<>(SAK_CACHE_SIZE, SAK_CACHE_DURATION_MS),
            new LRUCache<>(BEHANDLING_CACHE_SIZE, BEHANDLING_CACHE_DURATION_MS));
    }

    public void storeIdenter(String key, Set<String> value) {
        var cacheKey = hentCacheKey(key);
        var joined = value != null ? String.join(IDENT_INFIX, value).trim() : "";
        sakCache.put(cacheKey, joined);
    }

    public Set<String> readIdenter(String key) {
        var cacheKey = hentCacheKey(key);
        return Optional.ofNullable(sakCache.get(cacheKey))
            .map(SakCache::splitStrings)
            .orElseGet(Set::of);
    }

    private static Set<String> splitStrings(String joined) {
        return Arrays.stream(joined.split(IDENT_INFIX))
            .filter(s -> !s.isBlank())
            .collect(Collectors.toSet());
    }

    public void removeIdenter(String key) {
        sakCache.remove(hentCacheKey(key));
    }

    public void storeSaksident(String key, String value) {
        sakCache.put(hentSaksidentCacheKey(key), value);
    }

    public String readSaksident(String key) {
        return sakCache.get(hentSaksidentCacheKey(key));
    }

    public void removeSaksident(String key) {
        sakCache.remove(hentSaksidentCacheKey(key));
    }

    public void storeBehandlingSaksnummer(UUID key, String value) {
        behandlingCache.put(hentBehandlingCacheKey(key), value);
    }

    public String readBehandlingSaksnummer(UUID key) {
        return behandlingCache.get(hentBehandlingCacheKey(key));
    }

    public void removeBehandlingSaksnummer(UUID key) {
        behandlingCache.remove(hentBehandlingCacheKey(key));
    }

    static String hentCacheKey(String key) {
        return CACHE_KEY_IDENTER_PREFIX + key;
    }

    static String hentSaksidentCacheKey(String key) {
        return CACHE_KEY_SAKSIDENT_PREFIX + key;
    }

    static String hentBehandlingCacheKey(UUID key) {
        return CACHE_KEY_BEHANDLING_PREFIX + key.toString();
    }
}
