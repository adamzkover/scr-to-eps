package no.ntnu.folk.adamzk.scr;

import org.hl7.fhir.r4.model.Annotation;
import org.hl7.fhir.r4.model.CodeType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.DiagnosticReport;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Narrative.NarrativeStatus;
import org.hl7.fhir.r4.model.PrimitiveType;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Type;
import org.hl7.fhir.utilities.Utilities;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import no.ntnu.folk.adamzk.eps.EpsProfiles;
import no.ntnu.folk.adamzk.terminology.TerminologyService;

import java.util.ArrayList;
import java.util.List;

@Component
public class ScrDiagnosticReportConverter {

    private static final Logger logger = LoggerFactory.getLogger(ScrDiagnosticReportConverter.class);

    public DiagnosticReport parse(DiagnosticReport scrDiagnosticReport) {

        DiagnosticReport epsDiagnosticReport = new DiagnosticReport();
        epsDiagnosticReport.getMeta().addProfile(EpsProfiles.DIAGNOSTIC_REPORT_PROFILE);
        epsDiagnosticReport.setId(scrDiagnosticReport.getIdElement());

        // Transfer the SCR comment extensions to EPS note extensions
        for (Extension commentExtension : scrDiagnosticReport.getExtensionsByUrl(ScrProfiles.EXT_DIAGNOSTIC_REPORT_COMMENT)) {
            Extension epsNoteExtension = epsDiagnosticReport
                    .addExtension().setUrl(EpsProfiles.EXT_DIAGNOSTIC_REPORT_NOTE);
            String extensionType = commentExtension.getValue().fhirType();
            if ("Annotation".equals(extensionType)) {
                logger.debug("Handling comment extension of type Annotation");
                epsNoteExtension.setValue(commentExtension.getValue());
                // Handle the comment extension here
            } else if ("CodeableConcept".equals(extensionType)) {
                logger.debug("Handling comment extension of type CodeableConcept");
                Annotation annotation = new Annotation();
                annotation.setText(codeableConceptToString(
                        (CodeableConcept) commentExtension.getValue()));
                epsNoteExtension.setValue(annotation);
                // Handle the comment extension here
            } else {
                logger.warn("Unhandled comment extension type: " + extensionType);
            }
        }

        // Transfer the SCR infItem extensions to EPS note extensions
        if (scrDiagnosticReport.hasExtension(ScrProfiles.EXT_DIAGNOSTIC_REPORT_INFITEM)) {
            Extension infItemExtension = scrDiagnosticReport
                    .getExtensionByUrl(ScrProfiles.EXT_DIAGNOSTIC_REPORT_INFITEM);
            infItemExtension.getExtension().forEach(infItemChildExtension -> {
                Extension epsExtension = epsDiagnosticReport.addExtension()
                        .setUrl(EpsProfiles.EXT_DIAGNOSTIC_REPORT_NOTE);
                String extensionType = infItemChildExtension.getValue().fhirType();
                if ("Annotation".equals(extensionType)) {
                    epsExtension.setValue(typeToAnnotation(infItemChildExtension.getValue()));
                } else if ("CodeableConcept".equals(extensionType)) {
                    epsExtension.setValue(typeToAnnotation(infItemChildExtension.getValue()));
                } else if ("string".equals(extensionType)) {
                    epsExtension.setValue(typeToAnnotation(infItemChildExtension.getValue()));
                } else if ("dateTime".equals(extensionType)) {
                    epsExtension.setValue(typeToAnnotation(infItemChildExtension.getValue()));
                } else {
                    logger.warn("Unhandled infItem child extension type: " + extensionType);
                }
            });
        }

        // identifier can be transferred unchanged
        epsDiagnosticReport.setIdentifier(scrDiagnosticReport.getIdentifier());

        // basedOn can be transferred unchanged
        epsDiagnosticReport.setBasedOn(scrDiagnosticReport.getBasedOn());

        // status can be transferred unchanged
        epsDiagnosticReport.setStatus(scrDiagnosticReport.getStatus());

        // map national category code to LOINC
        scrDiagnosticReport.getCategory().forEach(category -> {
                CodeableConcept epsCategory = epsDiagnosticReport.addCategory();
                if (category.hasText()) {
                    epsCategory.setText(category.getText());
                }
                category.getCoding().forEach(coding -> {
                    epsCategory.addCoding(TerminologyService.translate(coding.getSystem(), coding.getCode(),
                            "DiagnosticReport " + scrDiagnosticReport.getId() + " category"));
                });
        });

        // map national code to LOINC
        if (scrDiagnosticReport.getCode().hasText()) {
            epsDiagnosticReport.getCode().setText(scrDiagnosticReport.getCode().getText());
        }
        scrDiagnosticReport.getCode().getCoding().forEach(coding -> {
            epsDiagnosticReport.getCode().addCoding(TerminologyService.translate(coding.getSystem(), coding.getCode(),
                    "DiagnosticReport " + scrDiagnosticReport.getId() + " code"));
        });

        // the subject is handled elsewhere

        // encounter can be transferred unchanged
        epsDiagnosticReport.setEncounter(scrDiagnosticReport.getEncounter());

        // transfer effectiveDateTime if present
        if (scrDiagnosticReport.hasEffectiveDateTimeType()) {
            epsDiagnosticReport.setEffective(scrDiagnosticReport.getEffectiveDateTimeType());
        } else {
            epsDiagnosticReport.setEffective(new DateTimeType());
            epsDiagnosticReport.getEffective().addExtension()
                    .setUrl(EpsProfiles.EXT_MISSING_DATA)
                    .setValue(new CodeType("unknown"));
        }

        // issued can be transferred unchanged
        epsDiagnosticReport.setIssued(scrDiagnosticReport.getIssued());

        // performer can be transferred unchanged
        epsDiagnosticReport.setPerformer(scrDiagnosticReport.getPerformer());

        // resultsInterpreter can be transferred unchanged
        epsDiagnosticReport.setResultsInterpreter(scrDiagnosticReport.getResultsInterpreter());

        // specimen can be transferred unchanged
        epsDiagnosticReport.setSpecimen(scrDiagnosticReport.getSpecimen());

        // result can be transferred unchanged
        epsDiagnosticReport.setResult(scrDiagnosticReport.getResult());

        // imagingStudy can be transferred unchanged
        epsDiagnosticReport.setImagingStudy(scrDiagnosticReport.getImagingStudy());

        // media can be transferred unchanged
        epsDiagnosticReport.setMedia(scrDiagnosticReport.getMedia());

        // conclusion can be transferred unchanged
        epsDiagnosticReport.setConclusion(scrDiagnosticReport.getConclusion());

        // conclusionCode can be transferred unchanged
        epsDiagnosticReport.setConclusionCode(scrDiagnosticReport.getConclusionCode());

        // presentedForm can be transferred unchanged
        epsDiagnosticReport.setPresentedForm(scrDiagnosticReport.getPresentedForm());

        generateNarrative(epsDiagnosticReport);

        return epsDiagnosticReport;

    }

    private void generateNarrative(DiagnosticReport diagnosticReport) {
        StringBuilder narrative = new StringBuilder("<div xmlns=\"http://www.w3.org/1999/xhtml\">");

        if (diagnosticReport.hasStatus()) {
            appendParagraph(narrative, "Status", formatCode(diagnosticReport.getStatus().toCode()));
        }
        for (CodeableConcept category : diagnosticReport.getCategory()) {
            appendCodeableConcept(narrative, "Category", category);
        }
        appendCodeableConcept(narrative, "Report", diagnosticReport.getCode());

        if (diagnosticReport.hasEncounter()) {
            appendReference(narrative, "Encounter", diagnosticReport.getEncounter());
        }
        if (diagnosticReport.hasEffective()) {
            appendParagraph(narrative, "Effective", formatType(diagnosticReport.getEffective()));
        }
        if (diagnosticReport.hasIssued()) {
            appendParagraph(narrative, "Issued", diagnosticReport.getIssuedElement().getValueAsString());
        }
        for (Reference performer : diagnosticReport.getPerformer()) {
            appendReference(narrative, "Performer", performer);
        }
        for (Reference interpreter : diagnosticReport.getResultsInterpreter()) {
            appendReference(narrative, "Results interpreter", interpreter);
        }
        for (Reference specimen : diagnosticReport.getSpecimen()) {
            appendReference(narrative, "Specimen", specimen);
        }
        for (Reference result : diagnosticReport.getResult()) {
            appendReference(narrative, "Result", result);
        }
        for (Reference imagingStudy : diagnosticReport.getImagingStudy()) {
            appendReference(narrative, "Imaging study", imagingStudy);
        }
        for (var media : diagnosticReport.getMedia()) {
            appendReference(narrative, "Media", media.getLink());
        }

        if (diagnosticReport.hasConclusion()) {
            appendParagraph(narrative, "Conclusion", diagnosticReport.getConclusion());
        }
        for (CodeableConcept conclusionCode : diagnosticReport.getConclusionCode()) {
            appendCodeableConcept(narrative, "Conclusion code", conclusionCode);
        }
        for (var presentedForm : diagnosticReport.getPresentedForm()) {
            String value = presentedForm.hasTitle()
                    ? presentedForm.getTitle()
                    : (presentedForm.hasUrl() ? presentedForm.getUrl() : null);
            appendParagraph(narrative, "Presented form", value);
        }
        for (Extension noteExtension : diagnosticReport.getExtensionsByUrl(
                EpsProfiles.EXT_DIAGNOSTIC_REPORT_NOTE)) {
            if (noteExtension.getValue() instanceof Annotation annotation
                    && annotation.hasText()) {
                appendParagraph(narrative, "Note", annotation.getText());
            }
        }

        narrative.append("</div>");
        diagnosticReport.getText()
                .setStatus(NarrativeStatus.GENERATED)
                .setDivAsString(narrative.toString());
    }

    private void appendCodeableConcept(
            StringBuilder narrative, String label, CodeableConcept concept) {
        String value = formatCodeableConcept(concept);
        if (value != null) {
            appendParagraph(narrative, label, value);
        }
    }

    private String formatCodeableConcept(CodeableConcept concept) {
        if (concept == null || (!concept.hasText() && !concept.hasCoding())) {
            return null;
        }

        String text = concept.hasText() ? concept.getText().trim() : null;
        String codes = concept.getCoding().stream()
                .map(this::formatCoding)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .collect(java.util.stream.Collectors.joining(", "));
        if (text != null && !text.isBlank()) {
            return codes.isEmpty() ? text : text + " (" + codes + ")";
        }
        return codes.isEmpty() ? null : codes;
    }

    private String formatCoding(Coding coding) {
        String code = coding.hasCode() ? coding.getCode() : null;
        String display = coding.hasDisplay() ? coding.getDisplay().trim() : null;
        if (display == null || display.isBlank()) {
            display = code == null ? null : humanize(code);
        }
        if (display == null || display.isBlank()) {
            return code == null || code.isBlank() ? null : "(" + code + ")";
        }
        return code == null || code.isBlank() ? display : display + " (" + code + ")";
    }

    private String formatCode(String code) {
        return code == null || code.isBlank()
                ? null
                : humanize(code) + " (" + code + ")";
    }

    private String humanize(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String readable = code.replaceAll("([a-z])([A-Z])", "$1 $2")
                .replace('_', ' ')
                .replace('-', ' ');
        return Character.toUpperCase(readable.charAt(0)) + readable.substring(1);
    }

    private String formatType(Type value) {
        if (value instanceof PrimitiveType<?> primitive) {
            return primitive.getValueAsString();
        }
        return value.fhirType();
    }

    private void appendReference(
            StringBuilder narrative, String label, Reference reference) {
        if (reference == null) {
            return;
        }
        String value = reference.hasDisplay()
                ? reference.getDisplay()
                : (reference.hasReference() ? reference.getReference() : null);
        appendParagraph(narrative, label, value);
    }

    private void appendParagraph(StringBuilder narrative, String label, String value) {
        if (value != null && !value.isBlank()) {
            narrative.append("<p><strong>")
                    .append(Utilities.escapeXml(label))
                    .append(":</strong> ")
                    .append(Utilities.escapeXml(value))
                    .append("</p>");
        }
    }

    private Annotation typeToAnnotation(Type value) {
        if (value instanceof Annotation annotation) {
            return new Annotation().setText(annotation.hasText() ? annotation.getText() : null);
        }
        if (value instanceof CodeableConcept concept) {
            return new Annotation().setText(codeableConceptToString(concept));
        }
        if (value instanceof PrimitiveType<?> primitive) {
            return new Annotation().setText(primitive.getValueAsString());
        }
        return new Annotation();
    }

    private String codeableConceptToString(CodeableConcept concept) {
        if (concept == null) {
            return null;
        }

        List<String> values = new ArrayList<>();
        for (Coding coding : concept.getCoding()) {
            String code = coding.hasCode() ? coding.getCode().trim() : null;
            String display = coding.hasDisplay() ? coding.getDisplay().trim() : null;

            if (code != null && !code.isBlank() && display != null && !display.isBlank()) {
                values.add(display + " (" + code + ")");
            } else if (code != null && !code.isBlank()) {
                values.add(code);
            } else if (display != null && !display.isBlank()) {
                values.add(display);
            }
        }

        if (concept.hasText()) {
            String text = concept.getText().trim();
            if (!text.isBlank()) {
                values.add(text);
            }
        }

        return String.join(", ", values);
    }

}
