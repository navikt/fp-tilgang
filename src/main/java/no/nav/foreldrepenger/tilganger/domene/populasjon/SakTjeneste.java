package no.nav.foreldrepenger.tilganger.domene.populasjon;

import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import no.nav.foreldrepenger.tilganger.domene.cache.SakCache;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.FpsakPipKlient;
import no.nav.foreldrepenger.tilganger.integrasjoner.pip.SakMedPersonerDto;

/**
 * Brukes av applikasjoner som skal gjøre tilgangskontroll for internbruker eller eksternbruker
 */
@ApplicationScoped
public class SakTjeneste {

    private static final Logger LOG = LoggerFactory.getLogger(SakTjeneste.class);

    private SakCache sakCache;
    private FpsakPipKlient fpsakPipKlient;

    SakTjeneste() {
        // CDI proxy
    }

    @Inject
    public SakTjeneste(SakCache sakCache, FpsakPipKlient fpsakPipKlient) {
        this.sakCache = sakCache;
        this.fpsakPipKlient = fpsakPipKlient;
    }

    public Collection<String> identerForSak(String saksnummer) {
        var identer = sakCache.readIdenter(saksnummer);
        if (identer.isEmpty()) {
            var før = System.currentTimeMillis();
            var sakFullInfo = fpsakPipKlient.personerForSak(saksnummer);
            identer = new HashSet<>(sakFullInfo.map(SakMedPersonerDto::identer).orElseGet(Set::of));
            if (sakFullInfo.filter(SakTjeneste::skalCacheSak).isPresent()) {
                sakCache.storeIdenter(saksnummer, identer);
                sakFullInfo.map(SakMedPersonerDto::saksident).ifPresent(si -> sakCache.storeSaksident(saksnummer, si));
            }
            LOG.info("[{} ms] Hent sakIdenter.", System.currentTimeMillis() - før);
        }
        return identer;
    }

    public Optional<String> saksidentForSak(String saksnummer) {
        var saksident = Optional.ofNullable(sakCache.readSaksident(saksnummer));
        if (saksident.isEmpty()) {
            var før = System.currentTimeMillis();
            saksident = fpsakPipKlient.sakIdentForSak(saksnummer);
            saksident.ifPresent(si -> sakCache.storeSaksident(saksnummer, si));
            LOG.info("[{} ms] Hent saksident.", System.currentTimeMillis() - før);
        }
        return saksident;
    }

    public Optional<String> saksnummerForBehandling(UUID behandling) {
        var saksnummer = Optional.ofNullable(sakCache.readBehandlingSaksnummer(behandling));
        if (saksnummer.isEmpty()) {
            var før = System.currentTimeMillis();
            saksnummer = fpsakPipKlient.saksnummerForBehandling(behandling);
            saksnummer.ifPresent(si -> sakCache.storeBehandlingSaksnummer(behandling, si));
            LOG.info("[{} ms] Hent saksnummer.", System.currentTimeMillis() - før);
        }
        return saksnummer;
    }

    public Set<String> prefetchSaker(Collection<String> saksnummer) {
        var resultat = new HashSet<String>();
        var manglende = new HashSet<String>();
        for (var sak : saksnummer) {
            var cachede = sakCache.readIdenter(sak);
            if (cachede.isEmpty()) {
                manglende.add(sak);
            } else {
                resultat.addAll(cachede);
            }
        }
        if (!manglende.isEmpty()) {
            var før = System.currentTimeMillis();
            var hentet = fpsakPipKlient.personerForSaker(manglende);
            for (var sak : hentet) {
                if (sak.identer() != null) {
                    resultat.addAll(sak.identer());
                }
                if (skalCacheSak(sak)) {
                    sakCache.storeIdenter(sak.saksnummer(), sak.identer());
                    Optional.ofNullable(sak.saksident()).ifPresent(si -> sakCache.storeSaksident(sak.saksnummer(), si));
                }
            }
            LOG.info("[{} ms] Hent prefetch saker manglet {} hentet {}.", System.currentTimeMillis() - før, manglende.size(), hentet.size());
        }
        return resultat;
    }

    private static boolean skalCacheSak(SakMedPersonerDto sak) {
        return sak.registerdataStatus() == SakMedPersonerDto.RegisterdataStatus.REGISTERDATA_INNHENTET;
    }

    public void invaliderSak(String saksnummer) {
        LOG.info("Invalider sak {}", saksnummer);
        sakCache.removeIdenter(saksnummer);
    }
}
