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

import no.ntnu.folk.adamzk.scr.ScrProfiles;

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

    @Test
    void removesScrDeviceProfileFromContainedDevice() {
        DeviceUseStatement source = new DeviceUseStatement();
        source.setStatus(DeviceUseStatement.DeviceUseStatementStatus.ACTIVE);
        source.setDevice(new Reference("#deviceRef"));

        Device device = new Device();
        device.setId("deviceRef");
        device.getMeta().addProfile(ScrProfiles.KJ_DEVICE_PROFILE);
        device.getMeta().addProfile("http://example.org/fhir/StructureDefinition/other-device");
        source.addContained(device);

        DeviceUseStatement converted =
                new ScrMedicalDevicesImplantsConverter().parse(source);

        Device convertedDevice =
                (Device) converted.getContained().stream()
                        .filter(resource -> resource instanceof Device)
                        .findFirst()
                        .orElseThrow();

        assertTrue(convertedDevice.getMeta().getProfile().stream()
                .noneMatch(profile -> ScrProfiles.KJ_DEVICE_PROFILE.equals(profile.getValue())));
        assertEquals(1, convertedDevice.getMeta().getProfile().size());
        assertEquals("http://example.org/fhir/StructureDefinition/other-device",
                convertedDevice.getMeta().getProfile().get(0).getValue());
        assertEquals(ScrProfiles.KJ_DEVICE_PROFILE,
                ((Device) source.getContained().get(0)).getMeta().getProfile().get(0).getValue());
    }
}
