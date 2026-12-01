package no.nav.foreldrepenger.tilganger.domene.ansatt;

import no.nav.foreldrepenger.tilganger.integrasjoner.azure.AzureGraph;
import no.nav.foreldrepenger.tilganger.integrasjoner.azure.Group;
import no.nav.vedtak.sikkerhet.kontekst.AnsattGruppe;
import no.nav.vedtak.sikkerhet.kontekst.AnsattGruppeProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class GrupperTjenesteTest {

    private static final UUID ANSATT = UUID.randomUUID();

    private static final AnsattGruppeProvider PROVIDER = AnsattGruppeProvider.instance();
    private static final List<UUID> ALLE_ANSATTGRUPPE_OIDS = Arrays.stream(AnsattGruppe.values())
        .map(PROVIDER::getAnsattGruppeOid)
        .toList();

    @Mock
    private AzureGraph azureGraph;

    private GrupperTjeneste grupperTjeneste;

    @BeforeEach
    void setUp() {
        grupperTjeneste = new GrupperTjeneste(azureGraph);
    }

    @Test
    void testGrupperForAnsatt() {
        mockAlleGrupper();
        var alle = new HashSet<>(Arrays.stream(AnsattGruppe.values()).toList());
        assertThat(grupperTjeneste.alleGrupperForAnsatt(ANSATT)).containsExactlyInAnyOrderElementsOf(alle);
    }

    @Test
    void testAlleGrupper() {
        mockAlleGrupper();
        var alle = new HashSet<>(Arrays.stream(AnsattGruppe.values()).toList());
        assertThat(grupperTjeneste.filtrertGrupperforAnsatt(ANSATT, alle)).containsExactlyInAnyOrderElementsOf(alle);
    }

    @Test
    void testNoenGrupper() {
        mockAlleGrupper();
        var oppgitt = Set.of(AnsattGruppe.SAKSBEHANDLER, AnsattGruppe.OVERSTYRER);
        assertThat(grupperTjeneste.filtrertGrupperforAnsatt(ANSATT, oppgitt)).containsExactlyInAnyOrderElementsOf(oppgitt);
    }

    @Test
    void testHistoriskGrupper() {
        mockAlleGrupper();
        var oppgitt = Set.of(AnsattGruppe.HISTORISK);
        assertThat(grupperTjeneste.filtrertGrupperforAnsatt(ANSATT, oppgitt)).containsExactlyInAnyOrderElementsOf(oppgitt);
    }

    @Test
    void testTomListeUtenGrupper() {
        mockAlleGrupper();
        assertThat(grupperTjeneste.filtrertGrupperforAnsatt(ANSATT, Set.of())).isEmpty();
    }

    @Test
    void brukerCacheForAndreOppslagAvSammeAnsatt() {
        mockAlleGrupper();

        grupperTjeneste.alleGrupperForAnsatt(ANSATT);
        grupperTjeneste.alleGrupperForAnsatt(ANSATT);

        Mockito.verify(azureGraph, Mockito.times(1)).hentGrupper(ArgumentMatchers.eq(ANSATT), ArgumentMatchers.any());
    }

    @Test
    void slarOppPaNyttNarAnsattIkkeHarGrupper() {
        Mockito.when(azureGraph.hentGrupper(ArgumentMatchers.eq(ANSATT), ArgumentMatchers.any())).thenReturn(Set.of());

        grupperTjeneste.alleGrupperForAnsatt(ANSATT);
        grupperTjeneste.alleGrupperForAnsatt(ANSATT);

        Mockito.verify(azureGraph, Mockito.times(2)).hentGrupper(ArgumentMatchers.eq(ANSATT), ArgumentMatchers.any());
    }

    private void mockAlleGrupper() {
        var gruppeGroups = ALLE_ANSATTGRUPPE_OIDS.stream().map(Group::new).collect(Collectors.toSet());
        Mockito.when(azureGraph.hentGrupper(ArgumentMatchers.any(), ArgumentMatchers.any())).thenReturn(gruppeGroups);
    }
}
