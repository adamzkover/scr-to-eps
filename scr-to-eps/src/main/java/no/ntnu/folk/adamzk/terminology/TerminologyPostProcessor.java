package no.ntnu.folk.adamzk.terminology;

import java.util.Objects;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.DomainResource;
import org.hl7.fhir.r4.model.PractitionerRole;
import org.hl7.fhir.r4.model.Resource;

public final class TerminologyPostProcessor {

    private TerminologyPostProcessor() {
    }

    public static void process(Bundle bundle) {
        Objects.requireNonNull(bundle, "bundle");

        for (Bundle.BundleEntryComponent entry : bundle.getEntry()) {
            processResource(entry.getResource());
        }
    }

    private static void processResource(Resource resource) {
        if (resource == null) {
            return;
        }

        if (resource instanceof PractitionerRole practitionerRole) {
            practitionerRole.getCode().forEach(code -> code.setCoding(
                    code.getCoding().stream()
                            .map(coding -> {
                                if (TerminologyService.SCR_CATEGORIES_OF_HEALTH_PROFESSIONALS_SYSTEM
                                        .equals(coding.getSystem())) {
                                    return TerminologyService.translate(
                                            coding.getSystem(),
                                            coding.getCode(),
                                            "PractitionerRole " + practitionerRole.getId());
                                }
                                return coding;
                            })
                            .toList()));
        }

        if (resource instanceof DomainResource domainResource) {
            for (Resource contained : domainResource.getContained()) {
                processResource(contained);
            }
        }
    }
}
