package no.nav.foreldrepenger.tilganger.domene.ansatt;


import java.time.Duration;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import no.nav.foreldrepenger.tilganger.integrasjoner.azure.AzureGraph;
import no.nav.foreldrepenger.tilganger.integrasjoner.azure.Group;
import no.nav.vedtak.sikkerhet.kontekst.AnsattGruppe;
import no.nav.vedtak.sikkerhet.kontekst.AnsattGruppeProvider;
import no.nav.vedtak.util.LRUCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ApplicationScoped
public class GrupperTjeneste {

    private static final Logger LOG = LoggerFactory.getLogger(GrupperTjeneste.class);

    private static final AnsattGruppeProvider PROVIDER = AnsattGruppeProvider.instance();
    private static final Set<UUID> ALLE_ANSATTGRUPPE_OIDS = Arrays.stream(AnsattGruppe.values())
        .map(PROVIDER::getAnsattGruppeOid)
        .collect(Collectors.toSet());
    private static final int GRUPPER_CACHE_SIZE = 5000;
    private static final long GRUPPER_CACHE_DURATION_MS = Duration.ofHours(3).toMillis();

    private AzureGraph azureGraph;
    private LRUCache<UUID, List<UUID>> ansattOidTilGrupper;

    public GrupperTjeneste() {
        // CDI proxy
    }

    @Inject
    public GrupperTjeneste(AzureGraph azureGraph) {
        this.azureGraph = azureGraph;
        this.ansattOidTilGrupper = new LRUCache<>(GRUPPER_CACHE_SIZE, GRUPPER_CACHE_DURATION_MS);
    }

    public Set<AnsattGruppe> filtrertGrupperforAnsatt(UUID ansattOid, Set<AnsattGruppe> ansattGrupper) {
        var grupperForAnsatt = alleGrupperForAnsatt(ansattOid);
        return grupperForAnsatt.stream().filter(ansattGrupper::contains).collect(Collectors.toSet());
    }

    // Dersom man gjeninnfører OBO til fptilgang, så bruk azureGraph.memberOf i stedet for azureGraph.hentGrupper
    public Set<AnsattGruppe> alleGrupperForAnsatt(UUID ansattOid) {
        var gruppeOidsForAnsatt = hentGrupper(ansattOid,
                () -> azureGraph.hentGrupper(ansattOid, new HashSet<>(GrupperTjeneste.ALLE_ANSATTGRUPPE_OIDS)));
        return PROVIDER.getAnsattGrupperFra(gruppeOidsForAnsatt);
    }

    private List<UUID> hentGrupper(UUID ansattOid, Supplier<Set<Group>> grupperSupplier) {
        var grupper = ansattOidTilGrupper.get(ansattOid);
        if (grupper == null) {
            var før = System.currentTimeMillis();
            grupper = grupperSupplier.get().stream().map(Group::id).toList();
            if (!grupper.isEmpty()) {
                ansattOidTilGrupper.put(ansattOid, grupper);
            }
            LOG.info("[{} ms] Hent grupper.", System.currentTimeMillis() - før);
        }
        return grupper;
    }
}
