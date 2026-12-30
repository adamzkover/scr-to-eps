package no.ntnu.folk.adamzk.terminology;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TerminologyServiceTest {

    @Test
    void translatesKnownCode() {
        org.hl7.fhir.r4.model.Coding coding =
                TerminologyService.translate(
                        "http://nhn.no/kj/fhir/CodeSystem/ATC",
                        "J01AA10");

        assertEquals(TerminologyService.ATC_SYSTEM, coding.getSystem());
        assertEquals("J01AA10", coding.getCode());
    }

    @Test
    void returnsOriginalCodeForHl7TerminologySystem() {
        String system = "http://terminology.hl7.org/CodeSystem/allergyintolerance-clinical";
        org.hl7.fhir.r4.model.Coding coding =
                TerminologyService.translate(system, "active", "AllergyIntolerance status");

        assertEquals(system, coding.getSystem());
        assertEquals("active", coding.getCode());
        assertFalse(coding.hasDisplay());
    }

    @Test
    void throwsForUnknownCode() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> TerminologyService.translate(
                        "http://example.org",
                        "unknown",
                        "AllergyIntolerance allergy-1"));

        assertTrue(exception.getMessage().contains("http://example.org"));
        assertTrue(exception.getMessage().contains("unknown"));
        assertTrue(exception.getMessage().contains("AllergyIntolerance allergy-1"));
    }

    @Test
    void throwsForUnknownUnitAndIncludesSource() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> TerminologyService.translateUnit(
                        "7480",
                        "ampulle",
                        "M1 Dosering Mengde unit"));

        assertTrue(exception.getMessage().contains("M1 Dosering Mengde unit"));
        assertTrue(exception.getMessage().contains("7480"));
        assertTrue(exception.getMessage().contains("ampulle"));
    }

    @Test
    void translatesCriticalMedicalConditionReasonCodingToEnglish() {
        org.hl7.fhir.r4.model.Coding coding = new org.hl7.fhir.r4.model.Coding()
                .setSystem(TerminologyService.SCR_CRITICAL_MEDICAL_CONDITION_REASON_SYSTEM)
                .setCode("7");

        assertEquals(
                "Risk of life-threatening complications if medication treatment is changed",
                TerminologyService.translateCriticalMedicalConditionReason(coding));
    }

    @Test
    void throwsForUnknownCriticalMedicalConditionReason() {
        org.hl7.fhir.r4.model.Coding coding = new org.hl7.fhir.r4.model.Coding()
                .setSystem(TerminologyService.SCR_CRITICAL_MEDICAL_CONDITION_REASON_SYSTEM)
                .setCode("99");

        assertThrows(
                IllegalArgumentException.class,
                () -> TerminologyService.translateCriticalMedicalConditionReason(coding));
    }
}
