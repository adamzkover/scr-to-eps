package no.ntnu.folk.adamzk.scr;

import org.hl7.fhir.r4.model.CodeType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Narrative.NarrativeStatus;
import org.hl7.fhir.r4.model.Observation;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.PrimitiveType;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Range;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Type;
import org.hl7.fhir.utilities.Utilities;
import org.springframework.stereotype.Component;

import no.ntnu.folk.adamzk.eps.EpsProfiles;
import no.ntnu.folk.adamzk.terminology.TerminologyService;


@Component
public class ScrObservationConverter {

    public Observation parse(Observation scrObservation) {

        Observation epsObservation = new Observation();
        epsObservation.getMeta().addProfile(EpsProfiles.OBSERVATION_PROFILE);
        epsObservation.setId(scrObservation.getIdElement());

        epsObservation.setContained(scrObservation.getContained());

        // transfer the diagnostic report reference from SCR to EPS observation if present
        if (scrObservation.hasExtension(ScrProfiles.EXT_OBSERVATION_DIAGNOSTIC_REPORT)) {
            epsObservation.addExtension(ScrProfiles.EXT_OBSERVATION_DIAGNOSTIC_REPORT,
                    scrObservation.getExtensionByUrl(ScrProfiles.EXT_OBSERVATION_DIAGNOSTIC_REPORT).getValue());
        }

        // TODO transfer information from the specification extension

        // TODO transfer information from the structuredinfo extension

        // identifier can be transferred unchanged
        epsObservation.setIdentifier(scrObservation.getIdentifier());

        // basedOn can be transferred unchanged
        epsObservation.setBasedOn(scrObservation.getBasedOn());

        // partOf can be transferred unchanged
        epsObservation.setPartOf(scrObservation.getPartOf());

        // status can be transferred unchanged
        epsObservation.setStatus(scrObservation.getStatus());

        // map national category code to LOINC
        scrObservation.getCategory().forEach(category -> {
                CodeableConcept epsCategory = epsObservation.addCategory();
                if (category.hasText()) {
                    epsCategory.setText(category.getText());
                }
                category.getCoding().forEach(coding -> {
                    epsCategory.addCoding(TerminologyService.translate(coding.getSystem(), coding.getCode(),
                            "Observation " + scrObservation.getId() + " category"));
                });
        });

        // map national codes to LOINC
        if (scrObservation.getCode().hasText()) {
            epsObservation.getCode().setText(scrObservation.getCode().getText());
        }
        scrObservation.getCode().getCoding().forEach(coding -> {
            epsObservation.getCode().addCoding(TerminologyService.translate(coding.getSystem(), coding.getCode(),
                    "Observation " + scrObservation.getId() + " code"));
        });

        // subject is handled elsewhere

        // focus can be transferred if the resource type is allowed
        scrObservation.getFocus().forEach(focus -> {
            // get the reference target type
            String targetType = focus.getType();
            if ("Patient".equals(targetType) || "RelatedPerson".equals(targetType) || "Group".equals(targetType)
                    || "Device".equals(targetType) || "Location".equals(targetType)) {
                epsObservation.addFocus(focus);
            }
        });

        // encounter can be transferred unchanged
        epsObservation.setEncounter(scrObservation.getEncounter());

        // transfer effectiveDateTime if present
        if (scrObservation.hasEffectiveDateTimeType()) {
            epsObservation.setEffective(scrObservation.getEffectiveDateTimeType());
        } else {
            epsObservation.setEffective(new DateTimeType());
            epsObservation.getEffective().addExtension()
                    .setUrl(EpsProfiles.EXT_MISSING_DATA)
                    .setValue(new CodeType("unknown"));
        }

        // issued can be transferred unchanged
        epsObservation.setIssued(scrObservation.getIssued());

        // performer can be transferred unchanged
        epsObservation.setPerformer(scrObservation.getPerformer());

        // value can be transferred unchanged
        // TODO Handle mapping values of type CodeableConcept
        epsObservation.setValue(scrObservation.getValue());

        // dataAbsentReason can be transferred unchanged
        epsObservation.setDataAbsentReason(scrObservation.getDataAbsentReason());

        // map national codes in interpretation
        scrObservation.getInterpretation().forEach(interpretation -> {
            CodeableConcept epsInterpretation = epsObservation.addInterpretation();
            if (interpretation.hasText()) {
                epsInterpretation.setText(interpretation.getText());
            }
            interpretation.getCoding().stream()
                    .map(coding -> TerminologyService.translate(coding.getSystem(), coding.getCode(),
                            "Observation " + scrObservation.getId() + " interpretation"))
                    .forEach(epsInterpretation::addCoding);
        });

        // note can be transferred unchanged
        scrObservation.getNote().forEach(epsObservation::addNote);

        // bodySite can be transferred unchanged
        epsObservation.setBodySite(scrObservation.getBodySite());

        // map national codes in method
        scrObservation.getMethod().getCoding().stream()
                .map(coding -> TerminologyService.translate(coding.getSystem(), coding.getCode(),
                        "Observation " + scrObservation.getId() + " method"))
                .forEach(epsObservation.getMethod()::addCoding);

        // specimen can be transferred unchanged
        epsObservation.setSpecimen(scrObservation.getSpecimen());

        // device can be transferred unchanged
        epsObservation.setDevice(scrObservation.getDevice());

        // referenceRange can be transferred unchanged
        epsObservation.setReferenceRange(scrObservation.getReferenceRange());

        // hasMember can be transferred unchanged
        epsObservation.setHasMember(scrObservation.getHasMember());

        // derivedFrom can be transferred if the resource type is allowed
        scrObservation.getDerivedFrom().forEach(derivedFrom -> {
            // get the reference target type
            String targetType = derivedFrom.getType();
            if ("Observation".equals(targetType) || "ImagingStudy".equals(targetType)) {
                epsObservation.addDerivedFrom(derivedFrom);
            }
        });

        // component can be transferred unchanged
        epsObservation.setComponent(scrObservation.getComponent());

        generateNarrative(epsObservation);

        return epsObservation;

    }

    private void generateNarrative(Observation observation) {
        StringBuilder narrative = new StringBuilder("<div xmlns=\"http://www.w3.org/1999/xhtml\">");

        if (observation.hasStatus()) {
            appendParagraph(narrative, "Status", formatCode(observation.getStatus().toCode()));
        }
        for (CodeableConcept category : observation.getCategory()) {
            appendCodeableConcept(narrative, "Category", category);
        }
        appendCodeableConcept(narrative, "Observation", observation.getCode());

        if (observation.hasEffective()) {
            appendParagraph(narrative, "Effective", formatType(observation.getEffective()));
        }
        if (observation.hasIssued()) {
            appendParagraph(narrative, "Issued", observation.getIssuedElement().getValueAsString());
        }
        for (Reference performer : observation.getPerformer()) {
            appendReference(narrative, "Performer", performer);
        }

        if (observation.hasValue()) {
            appendParagraph(narrative, "Value", formatType(observation.getValue()));
        }
        appendCodeableConcept(narrative, "Data absent reason", observation.getDataAbsentReason());
        for (CodeableConcept interpretation : observation.getInterpretation()) {
            appendCodeableConcept(narrative, "Interpretation", interpretation);
        }
        for (var note : observation.getNote()) {
            appendParagraph(narrative, "Note", note.getText());
        }
        appendCodeableConcept(narrative, "Body site", observation.getBodySite());
        appendCodeableConcept(narrative, "Method", observation.getMethod());
        appendReference(narrative, "Specimen", observation.getSpecimen());
        appendReference(narrative, "Device", observation.getDevice());

        for (var referenceRange : observation.getReferenceRange()) {
            appendParagraph(narrative, "Reference range",
                    joinValues(formatType(referenceRange.getLow()),
                            formatType(referenceRange.getHigh())));
            if (referenceRange.hasText()) {
                appendParagraph(narrative, "Reference range", referenceRange.getText());
            }
        }
        for (var component : observation.getComponent()) {
            appendCodeableConcept(narrative, "Component", component.getCode());
            if (component.hasValue()) {
                appendParagraph(narrative, "Component value", formatType(component.getValue()));
            }
            appendCodeableConcept(narrative, "Component data absent reason",
                    component.getDataAbsentReason());
        }

        narrative.append("</div>");
        observation.getText()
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
        if (code == null || code.isBlank()) {
            return null;
        }
        String display = humanize(code);
        return display + " (" + code + ")";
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
        if (value == null) {
            return null;
        }
        if (value instanceof PrimitiveType<?> primitive) {
            return primitive.getValueAsString();
        }
        if (value instanceof Quantity quantity) {
            String amount = quantity.hasValue()
                    ? quantity.getValue().stripTrailingZeros().toPlainString()
                    : null;
            String unit = quantity.hasUnit() ? quantity.getUnit() : null;
            return joinValues(amount, unit);
        }
        if (value instanceof CodeableConcept concept) {
            return formatCodeableConcept(concept);
        }
        if (value instanceof Period period) {
            return joinValues(
                    period.hasStart() ? period.getStartElement().getValueAsString() : null,
                    period.hasEnd() ? "to " + period.getEndElement().getValueAsString() : null);
        }
        if (value instanceof Range range) {
            return joinValues(formatType(range.getLow()), formatType(range.getHigh()));
        }
        return value.fhirType();
    }

    private String joinValues(String first, String second) {
        if (first == null || first.isBlank()) {
            return second == null || second.isBlank() ? null : second;
        }
        return second == null || second.isBlank() ? first : first + "; " + second;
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

}
