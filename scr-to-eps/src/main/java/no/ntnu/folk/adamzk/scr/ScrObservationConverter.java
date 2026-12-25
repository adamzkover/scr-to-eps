package no.ntnu.folk.adamzk.scr;

import org.hl7.fhir.r4.model.Observation;
import org.springframework.stereotype.Component;

import no.ntnu.folk.adamzk.eps.EpsProfiles;

@Component
public class ScrObservationConverter {

    public Observation convert(Observation scrObservation) {

        Observation epsObservation = new Observation();

        epsObservation.getMeta().addProfile(EpsProfiles.OBSERVATION_PROFILE);

        return epsObservation;

    }

}
