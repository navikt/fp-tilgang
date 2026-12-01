package no.nav.foreldrepenger.tilganger.domene.populasjon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.tilganger.integrasjoner.pip.FpsakPipKlient;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.SakMedPersonerDto;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.SakMedPersonerDto.RegisterdataStatus;

class SakTjenesteTest {

    private FpsakPipKlient fpsakPipKlient;
    private SakTjeneste sakTjeneste;

    @BeforeEach
    void setUp() {
        fpsakPipKlient = mock(FpsakPipKlient.class);
        sakTjeneste = new SakTjeneste(fpsakPipKlient);
    }

    @Test
    void skalCacheSakNårRegisterdataStatusErREGISTERDATA_INNHENTET() {
        var dto = new SakMedPersonerDto("100", "111", Set.of("111", "222"), RegisterdataStatus.REGISTERDATA_INNHENTET);
        when(fpsakPipKlient.personerForSak("100")).thenReturn(Optional.of(dto));

        var første = sakTjeneste.identerForSak("100");
        var andre = sakTjeneste.identerForSak("100");

        assertThat(første).containsExactlyInAnyOrder("111", "222");
        assertThat(andre).containsExactlyInAnyOrder("111", "222");
        assertThat(sakTjeneste.saksidentForSak("100")).contains("111");
        verify(fpsakPipKlient, times(1)).personerForSak("100");
        verify(fpsakPipKlient, never()).sakIdentForSak(any());
    }

    @Test
    void skalIkkeCacheSakNårRegisterdataStatusErREGISTERDATA_IKKE_INNHENTET() {
        var dto = new SakMedPersonerDto("200", "111", Set.of("111"), RegisterdataStatus.REGISTERDATA_IKKE_INNHENTET);
        when(fpsakPipKlient.personerForSak("200")).thenReturn(Optional.of(dto));
        when(fpsakPipKlient.sakIdentForSak("200")).thenReturn(Optional.of("111"));

        var første = sakTjeneste.identerForSak("200");
        var andre = sakTjeneste.identerForSak("200");

        assertThat(første).containsExactly("111");
        assertThat(andre).containsExactly("111");
        assertThat(sakTjeneste.saksidentForSak("200")).contains("111");
        verify(fpsakPipKlient, times(2)).personerForSak("200");
        verify(fpsakPipKlient, times(1)).sakIdentForSak("200");
    }

    @Test
    void skalIkkeCacheSakNårRegisterdataStatusErNull() {
        var dto = new SakMedPersonerDto("300", "111", Set.of("111"), null);
        when(fpsakPipKlient.personerForSak("300")).thenReturn(Optional.of(dto));

        assertThat(sakTjeneste.identerForSak("300")).containsExactly("111");
        assertThat(sakTjeneste.identerForSak("300")).containsExactly("111");
        verify(fpsakPipKlient, times(2)).personerForSak("300");
    }

    @Test
    void skalHenteSakPåNyttEtterInvalidering() {
        var dto = new SakMedPersonerDto("400", "111", Set.of("111"), RegisterdataStatus.REGISTERDATA_INNHENTET);
        when(fpsakPipKlient.personerForSak("400")).thenReturn(Optional.of(dto));

        sakTjeneste.identerForSak("400");
        sakTjeneste.invaliderSak("400");
        sakTjeneste.identerForSak("400");

        verify(fpsakPipKlient, times(2)).personerForSak("400");
    }

    @Test
    void prefetchSkalKunCacheSakerMedRegisterdataStatusREGISTERDATA_INNHENTETMenReturnereAlleIdenter() {
        var innhentet = new SakMedPersonerDto("100", "111", Set.of("111", "222"), RegisterdataStatus.REGISTERDATA_INNHENTET);
        var ikkeInnhentet = new SakMedPersonerDto("200", "333", Set.of("333"), RegisterdataStatus.REGISTERDATA_IKKE_INNHENTET);
        when(fpsakPipKlient.personerForSaker(any())).thenReturn(List.of(innhentet, ikkeInnhentet));
        when(fpsakPipKlient.personerForSak("200")).thenReturn(Optional.of(ikkeInnhentet));

        var identer = sakTjeneste.prefetchSaker(List.of("100", "200"));

        assertThat(identer).containsExactlyInAnyOrder("111", "222", "333");
        assertThat(sakTjeneste.identerForSak("100")).containsExactlyInAnyOrder("111", "222");
        assertThat(sakTjeneste.identerForSak("200")).containsExactly("333");
        assertThat(sakTjeneste.saksidentForSak("100")).contains("111");
        verify(fpsakPipKlient, never()).personerForSak("100");
        verify(fpsakPipKlient, times(1)).personerForSak("200");
        verify(fpsakPipKlient, never()).sakIdentForSak(any());
    }

    @Test
    void prefetchSkalBareHenteSakerSomIkkeErCachet() {
        var innhentet = new SakMedPersonerDto("100", "111", Set.of("111", "222"), RegisterdataStatus.REGISTERDATA_INNHENTET);
        var annen = new SakMedPersonerDto("500", "555", Set.of("555"), RegisterdataStatus.REGISTERDATA_INNHENTET);
        when(fpsakPipKlient.personerForSaker(Set.of("100"))).thenReturn(List.of(innhentet));
        when(fpsakPipKlient.personerForSaker(Set.of("500"))).thenReturn(List.of(annen));

        sakTjeneste.prefetchSaker(List.of("100"));
        var identer = sakTjeneste.prefetchSaker(List.of("100", "500"));

        assertThat(identer).containsExactlyInAnyOrder("111", "222", "555");
        verify(fpsakPipKlient, times(1)).personerForSaker(Set.of("100"));
        verify(fpsakPipKlient, times(1)).personerForSaker(Set.of("500"));
    }

    @Test
    void skalCacheSaksnummerForBehandling() {
        var behandling = UUID.randomUUID();
        when(fpsakPipKlient.saksnummerForBehandling(behandling)).thenReturn(Optional.of("100"));

        assertThat(sakTjeneste.saksnummerForBehandling(behandling)).contains("100");
        assertThat(sakTjeneste.saksnummerForBehandling(behandling)).contains("100");
        verify(fpsakPipKlient, times(1)).saksnummerForBehandling(behandling);
    }
}
