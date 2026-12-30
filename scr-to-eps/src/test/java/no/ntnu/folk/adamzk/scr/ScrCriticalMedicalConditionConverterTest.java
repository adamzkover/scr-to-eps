package no.ntnu.folk.adamzk.scr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.junit.jupiter.api.Test;

import no.ntnu.folk.adamzk.terminology.TerminologyService;

class ScrCriticalMedicalConditionConverterTest {

    @Test
    void movesCriticalMedicalConditionReasonFromCodeToEnglishDetail() {
        Condition source = new Condition();
        source.addEvidence()
                .setCode(java.util.List.of(
                        new CodeableConcept().setText("Ignored text").addCoding(new Coding()
                                .setSystem(TerminologyService.SCR_CRITICAL_MEDICAL_CONDITION_REASON_SYSTEM)
                                .setCode("8")
                                .setDisplay("Diagnosen omfattes av definisjonen av kritisk tilstand"))
                        .addCoding(new Coding()
                                .setSystem(TerminologyService.SCR_CRITICAL_MEDICAL_CONDITION_REASON_SYSTEM)
                                .setCode("7")
                                .setDisplay("Fare for livstruende komplikasjon hvis legemiddel-behandling endres"))));

        Condition converted = new ScrCriticalMedicalConditionConverter().parse(source);

        assertTrue(converted.getEvidenceFirstRep().getCode().isEmpty());
        assertEquals(2, converted.getEvidenceFirstRep().getDetail().size());
        assertEquals(
                "Diagnosis is covered by the definition of critical condition",
                converted.getEvidenceFirstRep().getDetailFirstRep().getDisplay());
        assertEquals(
                "Risk of life-threatening complications if medication treatment is changed",
                converted.getEvidenceFirstRep().getDetail().get(1).getDisplay());
    }
}
