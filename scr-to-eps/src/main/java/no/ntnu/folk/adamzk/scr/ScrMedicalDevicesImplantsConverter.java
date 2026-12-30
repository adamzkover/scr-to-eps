package no.ntnu.folk.adamzk.scr;

import java.util.List;

import org.hl7.fhir.r4.model.CodeType;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.DeviceUseStatement;
import org.hl7.fhir.r4.model.Narrative.NarrativeStatus;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.PrimitiveType;
import org.hl7.fhir.r4.model.Quantity;
import org.hl7.fhir.r4.model.Range;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.Timing;
import org.hl7.fhir.r4.model.Type;
import org.hl7.fhir.utilities.Utilities;
import org.springframework.stereotype.Component;

import no.ntnu.folk.adamzk.eps.EpsProfiles;
import no.ntnu.folk.adamzk.terminology.TerminologyService;

@Component
public class ScrMedicalDevicesImplantsConverter {

    public DeviceUseStatement parse(DeviceUseStatement scrDeviceUseStatement) {

        DeviceUseStatement epsDeviceUseStatement = new DeviceUseStatement();
        epsDeviceUseStatement.getMeta().addProfile(EpsProfiles.DEVICE_USE_STATEMENT_PROFILE);

        epsDeviceUseStatement.setContained(copyContainedResources(scrDeviceUseStatement.getContained()));

        // identifier can be transferred unchanged
        epsDeviceUseStatement.setIdentifier(scrDeviceUseStatement.getIdentifier());

        // basedOn can be transferred unchanged
        // TODO Handle reference targets
        epsDeviceUseStatement.setBasedOn(scrDeviceUseStatement.getBasedOn());

        // status can be transferred unchanged
        epsDeviceUseStatement.setStatus(scrDeviceUseStatement.getStatus());

        // subject (Patient) is handled elsewhere

        // derivedFrom can be transferred unchanged
        // TODO Handle reference targets
        epsDeviceUseStatement.setDerivedFrom(scrDeviceUseStatement.getDerivedFrom());

        // timing can be transferred unchanged
        // timing is optional in SCR, but required in EPS
        if (scrDeviceUseStatement.getTiming() == null) {
            epsDeviceUseStatement.setTiming(new Period());
            epsDeviceUseStatement.getTiming().addExtension()
                    .setUrl(EpsProfiles.EXT_MISSING_DATA)
                    .setValue(new CodeType("unknown"));
        } else {
            epsDeviceUseStatement.setTiming(scrDeviceUseStatement.getTiming());
        }

        // recordedOn can be transferred unchanged
        epsDeviceUseStatement.setRecordedOn(scrDeviceUseStatement.getRecordedOn());

        // source can be transferred unchanged
        // TODO Handle reference targets
        epsDeviceUseStatement.setSource(scrDeviceUseStatement.getSource());

        // device can be transferred unchanged
        // TODO Handle reference targets
        epsDeviceUseStatement.setDevice(scrDeviceUseStatement.getDevice());

        // reasonCode can be transferred unchanged
        epsDeviceUseStatement.setReasonCode(scrDeviceUseStatement.getReasonCode());

        // reasonReferance can be transferred unchanged
        // TODO Handle reference targets
        epsDeviceUseStatement.setReasonReference(scrDeviceUseStatement.getReasonReference());

        // bodySite can be transferred unchanged
        epsDeviceUseStatement.setBodySite(scrDeviceUseStatement.getBodySite());

        // note can be transferred unchanged
        epsDeviceUseStatement.setNote(scrDeviceUseStatement.getNote());

        generateNarrative(epsDeviceUseStatement);

        return epsDeviceUseStatement;
        
    }

    private void generateNarrative(DeviceUseStatement epsDeviceUseStatement) {
        StringBuilder narrative = new StringBuilder("<div xmlns=\"http://www.w3.org/1999/xhtml\">");

        if (epsDeviceUseStatement.hasStatus()) {
            appendParagraph(narrative, "Status",
                    formatCode(epsDeviceUseStatement.getStatus().toCode()));
        }
        if (epsDeviceUseStatement.hasTiming()) {
            appendParagraph(narrative, "Timing", formatType(epsDeviceUseStatement.getTiming()));
        }
        if (epsDeviceUseStatement.hasRecordedOn()) {
            appendParagraph(narrative, "Recorded on",
                    epsDeviceUseStatement.getRecordedOnElement().getValueAsString());
        }
        appendReference(narrative, "Source", epsDeviceUseStatement.getSource());
        appendDevice(narrative, epsDeviceUseStatement);

        for (CodeableConcept reason : epsDeviceUseStatement.getReasonCode()) {
            appendCodeableConcept(narrative, "Reason", reason);
        }
        for (Reference reasonReference : epsDeviceUseStatement.getReasonReference()) {
            appendReference(narrative, "Reason reference", reasonReference);
        }
        appendCodeableConcept(narrative, "Body site", epsDeviceUseStatement.getBodySite());
        for (var note : epsDeviceUseStatement.getNote()) {
            appendParagraph(narrative, "Note", note.getText());
        }

        narrative.append("</div>");
        epsDeviceUseStatement.getText()
                .setStatus(NarrativeStatus.GENERATED)
                .setDivAsString(narrative.toString());
    }

    private void appendDevice(StringBuilder narrative, DeviceUseStatement statement) {
        Reference device = statement.getDevice();
        if (device == null || (!device.hasReference() && !device.hasDisplay())) {
            return;
        }

        if (device.hasReference()) {
            String reference = device.getReference();
            if (reference.startsWith("#")) {
                Resource contained = findContained(statement.getContained(), reference.substring(1));
                if (contained instanceof Device containedDevice) {
                    String value = formatCodeableConcept(containedDevice.getType());
                    if (value == null && containedDevice.hasDeviceName()) {
                        value = containedDevice.getDeviceNameFirstRep().getName();
                    }
                    if (value != null) {
                        appendParagraph(narrative, "Device", value);
                        return;
                    }
                }
            }
        }
        appendReference(narrative, "Device", device);
    }

    private Resource findContained(List<Resource> contained, String id) {
        for (Resource resource : contained) {
            if (resource.hasId() && resource.getIdElement().getIdPart().equals(id)) {
                return resource;
            }
        }
        return null;
    }

    private List<Resource> copyContainedResources(List<Resource> containedResources) {
        return containedResources.stream()
                .map(resource -> {
                    if (resource instanceof Device device) {
                        Device epsDevice = device.copy();
                        epsDevice.getMeta().getProfile().removeIf(profile ->
                                ScrProfiles.KJ_DEVICE_PROFILE.equals(profile.getValue()));
                        epsDevice.getType().setCoding(
                                epsDevice.getType().getCoding().stream()
                                        .map(coding -> TerminologyService.translate(
                                                coding.getSystem(),
                                                coding.getCode(),
                                                "Device " + epsDevice.getId() + " type"))
                                        .toList());
                        return epsDevice;
                    }
                    if (resource instanceof org.hl7.fhir.r4.model.DomainResource domainResource) {
                        return domainResource.copy();
                    }
                    return resource.copy();
                })
                .toList();
    }

    private void appendCodeableConcept(StringBuilder narrative, String label, CodeableConcept concept) {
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
        return display == null ? null : display + " (" + code + ")";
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
        if (value instanceof Quantity quantity) {
            String amount = quantity.hasValue() ? quantity.getValue().stripTrailingZeros().toPlainString() : null;
            String unit = quantity.hasUnit() ? quantity.getUnit() : null;
            return joinValues(amount, unit);
        }
        if (value instanceof Period period) {
            return joinValues(
                    period.hasStart() ? period.getStartElement().getValueAsString() : null,
                    period.hasEnd() ? "to " + period.getEndElement().getValueAsString() : null);
        }
        if (value instanceof Range range) {
            return joinValues(
                    range.hasLow() ? formatType(range.getLow()) : null,
                    range.hasHigh() ? "to " + formatType(range.getHigh()) : null);
        }
        if (value instanceof Timing timing) {
            if (timing.hasCode()) {
                return formatCodeableConcept(timing.getCode());
            }
            if (timing.hasEvent()) {
                return timing.getEvent().stream()
                        .map(event -> event.getValueAsString())
                        .filter(event -> event != null && !event.isBlank())
                        .distinct()
                        .collect(java.util.stream.Collectors.joining(", "));
            }
        }
        return value.fhirType();
    }

    private String joinValues(String first, String second) {
        if (first == null || first.isBlank()) {
            return second == null || second.isBlank() ? null : second;
        }
        return second == null || second.isBlank() ? first : first + "; " + second;
    }

    private void appendReference(StringBuilder narrative, String label, Reference reference) {
        if (reference == null) {
            return;
        }
        String value = reference.hasDisplay() ? reference.getDisplay()
                : reference.hasReference() ? reference.getReference() : null;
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
