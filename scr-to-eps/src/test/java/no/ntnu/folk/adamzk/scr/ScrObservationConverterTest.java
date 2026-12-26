package no.ntnu.folk.adamzk.scr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Narrative.NarrativeStatus;
import org.junit.jupiter.api.Test;

import no.ntnu.folk.adamzk.terminology.TerminologyService;

class ScrObservationConverterTest {

    @Test
    void generatesNarrativeFromObservationData() {
        Observation source = new Observation();
        source.setStatus(Observation.ObservationStatus.FINAL);
        source.addCategory(new CodeableConcept().setText("Laboratory"));
        source.getCode().setText("GFR");
        source.setValue(new Quantity().setValue(85).setUnit("mL/min"));
        source.addInterpretation(new CodeableConcept().setText("Normal"));
        source.addNote().setText("Follow-up not required");

        Observation converted =
                new ScrObservationConverter().convert(source);

        assertEquals(NarrativeStatus.GENERATED, converted.getText().getStatus());
        String narrative = converted.getText().getDivAsString();
        assertTrue(narrative.contains("Status:</strong> Final (final)"), narrative);
        assertTrue(narrative.contains("Category:</strong> Laboratory"), narrative);
        assertTrue(narrative.contains("Observation:</strong> GFR"), narrative);
        assertTrue(narrative.contains("Value:</strong> 85; mL/min"), narrative);
        assertTrue(narrative.contains("Interpretation:</strong> Normal"), narrative);
        assertTrue(narrative.contains("Note:</strong> Follow-up not required"), narrative);
    }

    @Test
    void mapsEachInterpretationCodeableConceptAndTransfersText() {
        Observation source = new Observation();
        source.addInterpretation()
                .setText("First interpretation")
                .addCoding(new Coding(
                        "http://ehelse.no/fhir/CodeSystem/no-kodeverk-7280-nlk",
                        "NPU28812",
                        "Source display"));
        source.addInterpretation()
                .setText("Second interpretation")
                .addCoding(new Coding("http://example.org", "unmapped", "Unmapped"));

        Observation converted =
                new ScrObservationConverter().convert(source);

        assertEquals(2, converted.getInterpretation().size());
        assertEquals("First interpretation",
                converted.getInterpretationFirstRep().getText());
        assertEquals("69405-9",
                converted.getInterpretationFirstRep().getCodingFirstRep().getCode());
        assertEquals(TerminologyService.LOINC_SYSTEM,
                converted.getInterpretationFirstRep().getCodingFirstRep().getSystem());
        assertEquals("Second interpretation",
                converted.getInterpretation().get(1).getText());
        assertEquals(0, converted.getInterpretation().get(1).getCoding().size());
    }
}
