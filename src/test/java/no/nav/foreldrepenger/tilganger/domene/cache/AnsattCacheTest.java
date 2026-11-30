package no.nav.foreldrepenger.tilganger.domene.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.tilganger.domene.ansatt.Ansatt;
import no.nav.vedtak.util.LRUCache;

class AnsattCacheTest {

    private AnsattCache cache;

    @BeforeEach
    void setUp() {
        cache = new AnsattCache(new LRUCache<>(5000, Duration.ofDays(3).toMillis()));
    }

    @Test
    @DisplayName("Lagrer og leser ansatt fra lokal cache")
    void storeAndRead() {
        var key = "x000000";
        var ansatt = lagTestAnsatt(key);

        cache.store(key, ansatt);

        assertThat(cache.read(key)).contains(ansatt);
    }

    @Test
    @DisplayName("Leser tomt resultat når ansatt ikke finnes i lokal cache")
    void readMiss() {
        assertThat(cache.read("x000000")).isEmpty();
    }

    @Test
    @DisplayName("Verifiser at cache key har riktig format")
    void verifyCacheKey() {
        var key = "x000000";
        var cacheKey = AnsattCache.hentCacheKey(key);

        assertThat(cacheKey).isNotEmpty().isEqualTo(AnsattCache.CACHE_KEY_PREFIX + key);
    }

    private static Ansatt lagTestAnsatt(String key) {
        return new Ansatt(UUID.randomUUID(), key, "Test Testersen", "1234");
    }
}
