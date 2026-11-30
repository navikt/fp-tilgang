package no.nav.foreldrepenger.tilganger.domene.cache;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import no.nav.vedtak.util.LRUCache;

class SakCacheTest {

    private SakCache sakCache;

    @BeforeEach
    void setUp() {
        sakCache = new SakCache();
    }

    @Test
    void skalLagreOgLeseIdenter() {
        sakCache.storeIdenter("12345", Set.of("11111111111", "22222222222"));

        assertThat(sakCache.readIdenter("12345")).containsExactlyInAnyOrder("11111111111", "22222222222");
    }

    @Test
    void skalReturnereTomtSettVedCacheBomEllerTommeIdenter() {
        assertThat(sakCache.readIdenter("ukjent")).isEmpty();

        sakCache.storeIdenter("tom", Set.of());
        assertThat(sakCache.readIdenter("tom")).isEmpty();
    }

    @Test
    void skalFjerneIdenter() {
        sakCache.storeIdenter("12345", Set.of("11111111111"));
        sakCache.removeIdenter("12345");

        assertThat(sakCache.readIdenter("12345")).isEmpty();
    }

    @Test
    void skalLagreLeseOgFjerneSaksident() {
        sakCache.storeSaksident("12345", "11111111111");
        assertThat(sakCache.readSaksident("12345")).isEqualTo("11111111111");

        sakCache.removeSaksident("12345");
        assertThat(sakCache.readSaksident("12345")).isNull();
    }

    @Test
    void skalLagreLeseOgFjerneBehandlingTilSaksnummer() {
        var behandlingUuid = UUID.randomUUID();
        sakCache.storeBehandlingSaksnummer(behandlingUuid, "12345");
        assertThat(sakCache.readBehandlingSaksnummer(behandlingUuid)).isEqualTo("12345");

        sakCache.removeBehandlingSaksnummer(behandlingUuid);
        assertThat(sakCache.readBehandlingSaksnummer(behandlingUuid)).isNull();
    }

    @Test
    void skalBrukeSeparateCacherForSakOgBehandling() {
        var sakLru = new LRUCache<String, String>(10, 60_000);
        var behandlingLru = new LRUCache<String, String>(10, 60_000);
        var cache = new SakCache(sakLru, behandlingLru);

        cache.storeIdenter("12345", Set.of("11111111111"));
        cache.storeBehandlingSaksnummer(UUID.randomUUID(), "12345");

        assertThat(sakLru.size()).isEqualTo(1);
        assertThat(behandlingLru.size()).isEqualTo(1);
    }

    @Test
    void skalHaEnTimesLevetidForSakOg30DagerForBehandling() {
        assertThat(SakCache.SAK_CACHE_DURATION_MS).isEqualTo(Duration.ofHours(1).toMillis());
        assertThat(SakCache.BEHANDLING_CACHE_DURATION_MS).isEqualTo(Duration.ofDays(30).toMillis());
    }
}
