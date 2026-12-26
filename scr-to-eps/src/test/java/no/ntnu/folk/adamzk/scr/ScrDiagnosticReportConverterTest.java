package no.ntnu.folk.adamzk.scr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Narrative.NarrativeStatus;
import org.hl7.fhir.r4.model.StringType;
import org.junit.jupiter.api.Test;

import no.ntnu.folk.adamzk.eps.EpsProfiles;

class ScrDiagnosticReportConverterTest {

    @Test
    void generatesNarrativeFromDiagnosticReportData() {
        DiagnosticReport source = new DiagnosticReport();
        source.setStatus(DiagnosticReport.DiagnosticReportStatus.FINAL);
        source.addCategory(new CodeableConcept().setText("Laboratory"));
        source.getCode().setText("GFR");
        source.setConclusion("Renal function is normal");
        source.addConclusionCode(new CodeableConcept()
                .setText("Normal renal function"));
        source.addExtension()
                .setUrl(ScrProfiles.EXT_DIAGNOSTIC_REPORT_COMMENT)
                .setValue(new Annotation().setText("Additional finding"));

        DiagnosticReport converted =
                new ScrDiagnosticReportConverter().parse(source);

        assertEquals(NarrativeStatus.GENERATED, converted.getText().getStatus());
        String narrative = converted.getText().getDivAsString();
        assertTrue(narrative.contains("Status:</strong> Final (final)"), narrative);
        assertTrue(narrative.contains("Category:</strong> Laboratory"), narrative);
        assertTrue(narrative.contains("Report:</strong> GFR"), narrative);
        assertTrue(narrative.contains("Conclusion:</strong> Renal function is normal"), narrative);
        assertTrue(narrative.contains("Conclusion code:</strong> Normal renal function"), narrative);
        assertTrue(narrative.contains("Note:</strong> Additional finding"), narrative);
    }

    @Test
    void convertsInfItemValuesToAnnotations() {
        DiagnosticReport source = new DiagnosticReport();
        org.hl7.fhir.r4.model.Extension infItem = source
                .addExtension()
                .setUrl(ScrProfiles.EXT_DIAGNOSTIC_REPORT_INFITEM);
        infItem.addExtension().setUrl("valueString").setValue(new StringType("Lab result"));

        DiagnosticReport converted =
                new ScrDiagnosticReportConverter().parse(source);

        assertEquals(1, converted
                .getExtensionsByUrl(EpsProfiles.EXT_DIAGNOSTIC_REPORT_NOTE).size());
        org.hl7.fhir.r4.model.Type value = converted
                .getExtensionsByUrl(EpsProfiles.EXT_DIAGNOSTIC_REPORT_NOTE)
                .get(0).getValue();
        Annotation annotation = assertInstanceOf(Annotation.class, value);
        assertEquals("Lab result", annotation.getText());
    }

    @Test
    void formatsCodeableConceptCommentWithAllCodingsAndText() {
        CodeableConcept comment = new CodeableConcept()
                .addCoding(new Coding("http://example.org/system", "code-1", "First display"))
                .addCoding(new Coding("http://example.org/other", "code-2", "Second display"))
                .setText("Comment text");

        DiagnosticReport source = new DiagnosticReport();
        source.addExtension(ScrProfiles.EXT_DIAGNOSTIC_REPORT_COMMENT, comment);

        DiagnosticReport converted =
                new ScrDiagnosticReportConverter().parse(source);

        Annotation annotation = (Annotation) converted
                .getExtensionByUrl(EpsProfiles.EXT_DIAGNOSTIC_REPORT_NOTE)
                .getValue();
        assertEquals(
                "First display (code-1), Second display (code-2), Comment text",
                annotation.getText());
    }
}
