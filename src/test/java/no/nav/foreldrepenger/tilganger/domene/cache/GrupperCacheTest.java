package no.nav.foreldrepenger.tilganger.domene.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import no.nav.vedtak.util.LRUCache;

class GrupperCacheTest {

    private GrupperCache cache;

    @BeforeEach
    void setUp() {
        cache = new GrupperCache(new LRUCache<>(5000, Duration.ofHours(3).toMillis()));
    }

    @Test
    @DisplayName("Lagrer og leser grupper fra lokal cache")
    void storeAndRead() {
        var key = "x000000";
        var grupper = lagAnsattGrupper();

        cache.store(key, grupper);

        assertThat(cache.read(key)).containsExactlyElementsOf(grupper);
    }

    @Test
    @DisplayName("Leser tom liste når grupper ikke finnes i lokal cache")
    void readMiss() {
        assertThat(cache.read("x000000")).isEmpty();
    }

    @Test
    @DisplayName("Fjerner grupper fra lokal cache")
    void remove() {
        var key = "x000000";
        cache.store(key, lagAnsattGrupper());

        cache.remove(key);

        assertThat(cache.read(key)).isEmpty();
    }

    @Test
    @DisplayName("Verifiser at cache key har riktig format")
    void verifyCacheKey() {
        var key = "x000000";
        var cacheKey = GrupperCache.hentCacheKey(key);

        assertThat(cacheKey).isNotEmpty().isEqualTo(GrupperCache.CACHE_KEY_PREFIX + key);
    }

    private static List<UUID> lagAnsattGrupper() {
        return List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    }
}
