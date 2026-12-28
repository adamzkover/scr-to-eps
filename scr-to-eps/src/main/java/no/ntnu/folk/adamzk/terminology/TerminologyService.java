package no.ntnu.folk.adamzk.terminology;

import java.util.HashMap;
import java.util.Map;

import org.hl7.fhir.r4.model.Coding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * This class represents terminology services.
 */
public class TerminologyService {

    private static final Logger logger = LoggerFactory.getLogger(TerminologyService.class);

    public static final String ATC_SYSTEM = "http://www.whocc.no/atc";

    public static final String HL7_EVENT_TIMING_SYSTEM = "http://hl7.org/fhir/event-timing";

    public static final String HL7_CONDITION_CATEGORY = "http://terminology.hl7.org/CodeSystem/condition-category";

    public static final String HL7_OBSERVATION_CATEGORY = "http://terminology.hl7.org/CodeSystem/observation-category";

    public static final String ICD_10_SYSTEM = "http://hl7.org/fhir/sid/icd-10";

    public static final String LOINC_SYSTEM = "http://loinc.org";

    public static final String UCUM_SYSTEM = "http://unitsofmeasure.org";

    public static final String SNOMED_CT_SYSTEM = "http://snomed.info/sct";

    public static final String LEGEMIDDEL_VIRKESTOFF_ID_SYSTEM =
            "https://farmalogg.no/legemiddelvirkestoff-id";

    public static final String SCR_ABS_LIST_SYSTEM = "http://nhn.no/kj/fhir/CodeSystem/CriticalMedicalConditionAbsoluteList";

    public static final String SCR_ICD_10_SYSTEM = "http://nhn.no/kj/fhir/CodeSystem/ICD-10";

    public static final String SCR_PROCEDURE_CODE_SYSTEM = "http://nhn.no/kj/fhir/CodeSystem/OngoingTreatment";

    public static final String SCR_SUBCATEGORIES_OF_CRITICAL_INFORMATION_SYSTEM = "http://nhn.no/kj/fhir/CodeSystem/SubcategoriesOfCriticalInformation";

    private static Map<String, Coding> terminologyMap = new HashMap<>();

    private static Map<String, String> unitMap = new HashMap<>();

    static {

        // SCR Absolute Lis
        terminologyMap.put("http://nhn.no/kj/fhir/CodeSystem/CriticalMedicalConditionAbsoluteList|1",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("19346006")
                .setDisplay("Marfan's syndrome")
        );

        // ATC codes in AllergyIntolerance
        terminologyMap.put("http://nhn.no/kj/fhir/CodeSystem/ATC|J01AA10",
                new Coding().setSystem(ATC_SYSTEM)
                .setCode("J01AA10")
                .setDisplay("Penimepicycline")
        );
        terminologyMap.put("http://nhn.no/kj/fhir/CodeSystem/ATC|J01CA04",
                new Coding().setSystem(ATC_SYSTEM)
                .setCode("J01CA04")
                .setDisplay("Amoxicillin")
        );
        // Manifestation in AllergyIntolerance
        terminologyMap.put("http://nhn.no/kj/fhir/CodeSystem/TypeOfReaction|1",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("39579001")
                .setDisplay("Anaphylaxis")
        );

        // SCR Procedure category
        terminologyMap.put("http://nhn.no/kj/fhir/CodeSystem/SubcategoriesOfCriticalInformation|5",
                new Coding().setSystem(HL7_CONDITION_CATEGORY)
                .setCode("problem-list-item")
                .setDisplay("Problem List Item")
        );

        // SCR Procedure Codes
        terminologyMap.put("http://nhn.no/kj/fhir/CodeSystem/OngoingTreatment|5",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("265764009")
                .setDisplay("Renal dialysis")
        );
        terminologyMap.put("http://nhn.no/kj/fhir/CodeSystem/OngoingTreatment|6",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("266707007")
                .setDisplay("Drug addiction therapy")
        );

        // Medication
        terminologyMap.put("https://farmalogg.no/varenummer|090031",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("322827001")
                .setDisplay("Naratriptan (as naratriptan hydrochloride) 2.5 mg oral tablet"));
        terminologyMap.put("https://farmalogg.no/varenummer|230540",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("372584000")
                .setDisplay("Atorvastatin 20 mg oral tablet"));
        terminologyMap.put(
                LEGEMIDDEL_VIRKESTOFF_ID_SYSTEM + "|ID_1383FD01-56D1-49E1-A0F0-F95F8255E7FA",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("437870000")
                .setDisplay("Ropinirole (as ropinirole hydrochloride) 4 mg prolonged-release oral tablet"));
        terminologyMap.put("2.16.578.1.12.4.1.1.7448|53",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("421026006")
                .setDisplay("Oral tablet")
        );
        terminologyMap.put("2.16.578.1.12.4.1.1.7448|25",
                new Coding().setSystem(SNOMED_CT_SYSTEM)
                .setCode("373864002")
                .setDisplay("Prolonged-release oral tablet")
        );

        // DiagnosticReport
        terminologyMap.put("http://ehelse.no/fhir/CodeSystem/no-kodeverk-8202|LAB",
                new Coding().setSystem(LOINC_SYSTEM)
                .setCode("11502-2")
                .setDisplay("Laboratory report")
        );

        // Observation
        terminologyMap.put("http://ehelse.no/fhir/CodeSystem/no-kodeverk-8202|CLIN",
                new Coding().setSystem(HL7_OBSERVATION_CATEGORY)
                .setCode("laboratory")
                .setDisplay("Laboratory")
        );
        terminologyMap.put("http://ehelse.no/fhir/CodeSystem/no-kodeverk-7280-nlk|NPU28812",
                new Coding().setSystem(LOINC_SYSTEM)
                .setCode("69405-9")
                .setDisplay("Glomerular filtration rate [Volume Rate/Area] in Serum, Plasma or Blood by based on 1.73 sq M")
        );
        terminologyMap.put("http://ehelse.no/fhir/CodeSystem/no-kodeverk-7280-nlk|NPU19754",
                new Coding().setSystem(LOINC_SYSTEM)
                .setCode("4548-4")
                .setDisplay("Hemoglobin A1c")
        );

        // Dosage in MedicationStatement
        terminologyMap.put("8325|1",
                new Coding().setSystem(HL7_EVENT_TIMING_SYSTEM)
                .setCode("MORN")
        );
        terminologyMap.put("8325|5",
                new Coding().setSystem(HL7_EVENT_TIMING_SYSTEM)
                .setCode("EVE")
        );

        unitMap.put("7480|tablett", "{tbl}");
        unitMap.put("9088|Døgn", "d");

    }

    public static Coding translate(String system, String code) {
        return translate(system, code, "unknown source");
    }


    public static Coding translate(String system, String code, String source) {
        String key = system + "|" + code;
        Coding translation = terminologyMap.get(key);
        if (translation == null) {
            String message = "No terminology translation found for source '" + source
                    + "', system '" + system + "' and code '" + code + "'";
            logger.error(message);
            throw new IllegalArgumentException(message);
        }
        return translation;
    }


    public static String translateUnit(String system, String unit) {
        return translateUnit(system, unit, "unknown source");
    }


    public static String translateUnit(String system, String unit, String source) {
        String key = system + "|" + unit;
        String translation = unitMap.get(key);
        if (translation == null) {
            String message = "No unit translation found for source '" + source
                    + "', system '" + system + "' and unit '" + unit + "'";
            logger.error(message);
            throw new IllegalArgumentException(message);
        }
        return translation;
    }

}
