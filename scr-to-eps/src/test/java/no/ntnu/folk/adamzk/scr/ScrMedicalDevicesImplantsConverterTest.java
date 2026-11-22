package no.ntnu.folk.adamzk.scr;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.DateTimeType;
import org.hl7.fhir.r4.model.Device;
import org.hl7.fhir.r4.model.DeviceUseStatement;
import org.hl7.fhir.r4.model.Narrative.NarrativeStatus;
import org.hl7.fhir.r4.model.Reference;
import org.junit.jupiter.api.Test;

class ScrMedicalDevicesImplantsConverterTest {

    @Test
    void generatesNarrativeFromTransferredDeviceUseStatementData() {
        DeviceUseStatement source = new DeviceUseStatement();
        source.setStatus(DeviceUseStatement.DeviceUseStatementStatus.ACTIVE);
        source.setRecordedOnElement(new DateTimeType("2021-03-14T12:21:53+01:00"));
        source.setSource(new Reference().setDisplay("Responsible clinician"));
        source.setDevice(new Reference("#deviceRef"));
        source.addReasonCode().setText("Cardiac monitoring");
        source.setBodySite(new CodeableConcept().setText("Chest"));
        source.addNote().setText("Check device annually");

        Device device = new Device();
        device.setId("deviceRef");
        device.getType().setText("Pacemaker");
        source.addContained(device);

        DeviceUseStatement converted =
                new ScrMedicalDevicesImplantsConverter().parse(source);

        assertEquals(NarrativeStatus.GENERATED, converted.getText().getStatus());
        String narrative = converted.getText().getDivAsString();
        assertTrue(narrative.contains("Status:</strong> Active (active)"), narrative);
        assertTrue(narrative.contains("Recorded on:</strong> 2021-03-14T12:21:53+01:00"), narrative);
        assertTrue(narrative.contains("Source:</strong> Responsible clinician"), narrative);
        assertTrue(narrative.contains("Device:</strong> Pacemaker"), narrative);
        assertTrue(narrative.contains("Reason:</strong> Cardiac monitoring"), narrative);
        assertTrue(narrative.contains("Body site:</strong> Chest"), narrative);
        assertTrue(narrative.contains("Check device annually"), narrative);
    }
}
