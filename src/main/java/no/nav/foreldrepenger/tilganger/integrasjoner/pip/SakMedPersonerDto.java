package no.nav.foreldrepenger.tilganger.integrasjoner.pip;

import java.util.Set;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;

public record SakMedPersonerDto(String saksnummer, String saksident, Set<String> identer, RegisterdataStatus registerdataStatus) {

    public enum RegisterdataStatus {
        @JsonEnumDefaultValue REGISTERDATA_IKKE_INNHENTET,
        REGISTERDATA_INNHENTET
    }
}
