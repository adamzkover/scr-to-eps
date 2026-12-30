package no.ntnu.folk.adamzk.terminology;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.PractitionerRole;
import org.hl7.fhir.r4.model.DeviceUseStatement;
import org.junit.jupiter.api.Test;

class TerminologyPostProcessorTest {

    @Test
    void translatesContainedPractitionerRoleHealthProfessionalCategory() {
        PractitionerRole role = new PractitionerRole();
        role.setId("recorderRef");
        role.addCode().addCoding(new Coding()
                .setSystem(TerminologyService.SCR_CATEGORIES_OF_HEALTH_PROFESSIONALS_SYSTEM)
                .setCode("LE")
                .setDisplay("Lege"));

        DeviceUseStatement statement = new DeviceUseStatement();
        statement.addContained(role);

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(statement);

        TerminologyPostProcessor.process(bundle);

        Coding coding = role.getCodeFirstRep().getCodingFirstRep();
        assertEquals(TerminologyService.SNOMED_CT_SYSTEM, coding.getSystem());
        assertEquals("MAPPING_REQUIRED", coding.getCode());
        assertEquals("SNOMED CT mapping required", coding.getDisplay());
    }

    @Test
    void translatesTopLevelPractitionerRoleHealthProfessionalCategory() {
        PractitionerRole role = new PractitionerRole();
        role.setId("role-1");
        role.addCode().addCoding(new Coding()
                .setSystem(TerminologyService.SCR_CATEGORIES_OF_HEALTH_PROFESSIONALS_SYSTEM)
                .setCode("LE")
                .setDisplay("Lege"));

        Bundle bundle = new Bundle();
        bundle.addEntry().setResource(role);

        TerminologyPostProcessor.process(bundle);

        Coding coding = role.getCodeFirstRep().getCodingFirstRep();
        assertEquals(TerminologyService.SNOMED_CT_SYSTEM, coding.getSystem());
        assertEquals("MAPPING_REQUIRED", coding.getCode());
    }
}
