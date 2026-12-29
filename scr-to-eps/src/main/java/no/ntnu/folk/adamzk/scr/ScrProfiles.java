package no.ntnu.folk.adamzk.scr;

public class ScrProfiles {

    /**
     * The SCR Device profile.
     */
    public static final String KJ_DEVICE_PROFILE = "http://nhn.no/kj/fhir/StructureDefinition/KjDevice";

    /**
     * The SCR AllergyIntolerance profile.
     */
    public static final String ALLERGY_INTOLERANCE_PROFILE = "http://nhn.no/kj/fhir/StructureDefinition/KjAllergyIntolerance";

    /**
     * The SCR (critical medical) Condition profile.
     */
    public static final String CRITICAL_MEDICAL_CONDITION_PROFILE = "http://nhn.no/kj/fhir/StructureDefinition/KjConditionCriticalMedicalCondition";

    /**
     * The SCR DeviceUseStatement profile.
     */
    public static final String DEVICE_USE_STATEMENT_PROFILE = "http://nhn.no/kj/fhir/StructureDefinition/KjDeviceUseStatement";

    /**
     * The SCR DiagnosticReport profile.
     */
    public static final String DIAGNOSTIC_REPORT_PROFILE = "http://nhn.no/fhir/nilar/StructureDefinition/nilar-diagnostic-report";

    /**
     * The SCR Observation profile.
     */
    public static final String OBSERVATION_PROFILE = "http://nhn.no/fhir/nilar/StructureDefinition/nilar-observation";

    /**
     * The SCR Procedure profile.
     */
    public static final String PROCEDURE_PROFILE = "http://nhn.no/kj/fhir/StructureDefinition/KjProcedure";

    /**
     * The Recorded Date Extension in the SCR Procedure.
     */
    public static final String EXT_PROCEDURE_RECORDED_DATE = "http://nhn.no/kj/fhir/StructureDefinition/KjRecordedDateTime";

    /**
     * The Comment Extension in the SCR DiagnosticReport.
     */
    public static final String EXT_DIAGNOSTIC_REPORT_COMMENT = "http://nhn.no/fhir/nilar/StructureDefinition/nilar-comment";

    /**
     * The InfItem Extension in the SCR DiagnosticReport.
     */
    public static final String EXT_DIAGNOSTIC_REPORT_INFITEM = "http://nhn.no/fhir/nilar/StructureDefinition/nilar-inf-item";

    /**
     * The DiagnosticReport Reference Extension in the SCR Observation.
     */
    public static final String EXT_OBSERVATION_DIAGNOSTIC_REPORT = "http://nhn.no/fhir/nilar/StructureDefinition/nilar-diagnostic-report-ref";

}
