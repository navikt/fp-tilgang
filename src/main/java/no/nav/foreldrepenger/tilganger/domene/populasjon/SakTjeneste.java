package no.nav.foreldrepenger.tilganger.domene.populasjon;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import no.nav.foreldrepenger.tilganger.integrasjoner.pip.FpsakPipKlient;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.SakMedPersonerDto;
import no.nav.vedtak.util.LRUCache;

/**
 * Brukes av applikasjoner som skal gjøre tilgangskontroll for internbruker eller eksternbruker
 */
@ApplicationScoped
public class SakTjeneste {

    private static final Logger LOG = LoggerFactory.getLogger(SakTjeneste.class);

    private static final int CACHE_SIZE = 10_000;
    // Personene på saken kan endre seg, f.eks. ved fødsel
    private static final long IDENTER_CACHE_DURATION_MS = Duration.ofHours(1).toMillis();
    // Stabile koblinger: eier av saken og behandlingens sak endres ikke
    private static final long STABIL_CACHE_DURATION_MS = Duration.ofDays(30).toMillis();

    private LRUCache<String, Set<String>> saksnummerTilIdenter;
    private LRUCache<String, String> saksnummerTilSaksident;
    private LRUCache<UUID, String> behandlingTilSaksnummer;
    private FpsakPipKlient fpsakPipKlient;

    SakTjeneste() {
        // CDI proxy
    }

    @Inject
    public SakTjeneste(FpsakPipKlient fpsakPipKlient) {
        this.fpsakPipKlient = fpsakPipKlient;
        this.saksnummerTilIdenter = new LRUCache<>(CACHE_SIZE, IDENTER_CACHE_DURATION_MS);
        this.saksnummerTilSaksident = new LRUCache<>(CACHE_SIZE, STABIL_CACHE_DURATION_MS);
        this.behandlingTilSaksnummer = new LRUCache<>(CACHE_SIZE, STABIL_CACHE_DURATION_MS);
    }

    public Collection<String> identerForSak(String saksnummer) {
        var cachede = cachedeIdenter(saksnummer);
        if (cachede.isPresent()) {
            return cachede.get();
        }
        var før = System.currentTimeMillis();
        var sakFullInfo = fpsakPipKlient.personerForSak(saksnummer);
        Set<String> identer = new HashSet<>(sakFullInfo.map(SakMedPersonerDto::identer).orElseGet(Set::of));
        sakFullInfo.filter(SakTjeneste::skalCacheSak).ifPresent(sak -> cacheSak(saksnummer, sak));
        LOG.info("[{} ms] Hent sakIdenter.", System.currentTimeMillis() - før);
        return identer;
    }

    public Optional<String> saksidentForSak(String saksnummer) {
        var saksident = Optional.ofNullable(saksnummerTilSaksident.get(saksnummer));
        if (saksident.isEmpty()) {
            var før = System.currentTimeMillis();
            saksident = fpsakPipKlient.sakIdentForSak(saksnummer);
            saksident.ifPresent(si -> saksnummerTilSaksident.put(saksnummer, si));
            LOG.info("[{} ms] Hent saksident.", System.currentTimeMillis() - før);
        }
        return saksident;
    }

    public Optional<String> saksnummerForBehandling(UUID behandling) {
        var saksnummer = Optional.ofNullable(behandlingTilSaksnummer.get(behandling));
        if (saksnummer.isEmpty()) {
            var før = System.currentTimeMillis();
            saksnummer = fpsakPipKlient.saksnummerForBehandling(behandling);
            saksnummer.ifPresent(s -> behandlingTilSaksnummer.put(behandling, s));
            LOG.info("[{} ms] Hent saksnummer.", System.currentTimeMillis() - før);
        }
        return saksnummer;
    }

    public Set<String> prefetchSaker(Collection<String> saksnummer) {
        var resultat = new HashSet<String>();
        var manglende = new HashSet<String>();
        for (var sak : saksnummer) {
            cachedeIdenter(sak).ifPresentOrElse(resultat::addAll, () -> manglende.add(sak));
        }
        if (!manglende.isEmpty()) {
            var før = System.currentTimeMillis();
            var hentet = fpsakPipKlient.personerForSaker(manglende);
            for (var sak : hentet) {
                Optional.ofNullable(sak.identer()).ifPresent(resultat::addAll);
                if (skalCacheSak(sak)) {
                    cacheSak(sak.saksnummer(), sak);
                }
            }
            LOG.info("[{} ms] Hent prefetch saker manglet {} hentet {}.", System.currentTimeMillis() - før, manglende.size(), hentet.size());
        }
        return resultat;
    }

    public void invaliderSak(String saksnummer) {
        LOG.info("Invalider sak {}", saksnummer);
        saksnummerTilIdenter.remove(saksnummer);
    }

    // Tomt sett regnes som ikke cachet, slik at saken hentes på nytt fra fp-sak
    private Optional<Set<String>> cachedeIdenter(String saksnummer) {
        return Optional.ofNullable(saksnummerTilIdenter.get(saksnummer)).filter(identer -> !identer.isEmpty());
    }

    private void cacheSak(String saksnummer, SakMedPersonerDto sak) {
        Optional.ofNullable(sak.identer())
            .filter(identer -> !identer.isEmpty())
            .ifPresent(identer -> saksnummerTilIdenter.put(saksnummer, Collections.unmodifiableSet(new HashSet<>(identer))));
        Optional.ofNullable(sak.saksident()).ifPresent(si -> saksnummerTilSaksident.put(saksnummer, si));
    }

    private static boolean skalCacheSak(SakMedPersonerDto sak) {
        return sak.registerdataStatus() == SakMedPersonerDto.RegisterdataStatus.REGISTERDATA_INNHENTET;
    }
}
