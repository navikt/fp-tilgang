package no.nav.foreldrepenger.tilganger.domene.populasjon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.tilganger.domene.cache.SakCache;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.FpsakPipKlient;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.SakMedPersonerDto;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.SakMedPersonerDto.RegisterdataStatus;

class SakTjenesteTest {

    private FpsakPipKlient fpsakPipKlient;
    private SakCache sakCache;
    private SakTjeneste sakTjeneste;

    @BeforeEach
    void setUp() {
        fpsakPipKlient = mock(FpsakPipKlient.class);
        sakCache = new SakCache();
        sakTjeneste = new SakTjeneste(sakCache, fpsakPipKlient);
    }

    @Test
    void skalCacheSakNårRegisterdataStatusErREGISTERDATA_INNHENTET() {
        var dto = new SakMedPersonerDto("100", "111", Set.of("111", "222"), RegisterdataStatus.REGISTERDATA_INNHENTET);
        when(fpsakPipKlient.personerForSak("100")).thenReturn(Optional.of(dto));

        var første = sakTjeneste.identerForSak("100");
        var andre = sakTjeneste.identerForSak("100");

        assertThat(første).containsExactlyInAnyOrder("111", "222");
        assertThat(andre).containsExactlyInAnyOrder("111", "222");
        assertThat(sakCache.readSaksident("100")).isEqualTo("111");
        verify(fpsakPipKlient, times(1)).personerForSak("100");
    }

    @Test
    void skalIkkeCacheSakNårRegisterdataStatusErREGISTERDATA_IKKE_INNHENTET() {
        var dto = new SakMedPersonerDto("200", "111", Set.of("111"), RegisterdataStatus.REGISTERDATA_IKKE_INNHENTET);
        when(fpsakPipKlient.personerForSak("200")).thenReturn(Optional.of(dto));

        var første = sakTjeneste.identerForSak("200");
        var andre = sakTjeneste.identerForSak("200");

        assertThat(første).containsExactly("111");
        assertThat(andre).containsExactly("111");
        assertThat(sakCache.readIdenter("200")).isEmpty();
        assertThat(sakCache.readSaksident("200")).isNull();
        verify(fpsakPipKlient, times(2)).personerForSak("200");
    }

    @Test
    void skalIkkeCacheSakNårRegisterdataStatusErNull() {
        var dto = new SakMedPersonerDto("300", "111", Set.of("111"), null);
        when(fpsakPipKlient.personerForSak("300")).thenReturn(Optional.of(dto));

        var resultat = sakTjeneste.identerForSak("300");

        assertThat(resultat).containsExactly("111");
        assertThat(sakCache.readIdenter("300")).isEmpty();
        assertThat(sakCache.readSaksident("300")).isNull();
    }

    @Test
    void prefetchSkalKunCacheSakerMedRegisterdataStatusREGISTERDATA_INNHENTETMenReturnereAlleIdenter() {
        var innhentet = new SakMedPersonerDto("100", "111", Set.of("111", "222"), RegisterdataStatus.REGISTERDATA_INNHENTET);
        var ikkeInnhentet = new SakMedPersonerDto("200", "333", Set.of("333"), RegisterdataStatus.REGISTERDATA_IKKE_INNHENTET);
        when(fpsakPipKlient.personerForSaker(any())).thenReturn(List.of(innhentet, ikkeInnhentet));

        var identer = sakTjeneste.prefetchSaker(List.of("100", "200"));

        assertThat(identer).containsExactlyInAnyOrder("111", "222", "333");
        assertThat(sakCache.readIdenter("100")).containsExactlyInAnyOrder("111", "222");
        assertThat(sakCache.readSaksident("100")).isEqualTo("111");
        assertThat(sakCache.readIdenter("200")).isEmpty();
        assertThat(sakCache.readSaksident("200")).isNull();
    }
}
