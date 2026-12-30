package no.ntnu.folk.adamzk.terminology;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.hl7.fhir.r4.model.ConceptMap;
import org.hl7.fhir.r4.model.Coding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.parser.IParser;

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

    public static final String SCR_IMPLANTS_AND_OTHER_FOREIGN_BODIES_SYSTEM =
            "http://nhn.no/kj/fhir/CodeSystem/ImplantsAndOtherForeignBodies";

    public static final String SCR_CATEGORIES_OF_HEALTH_PROFESSIONALS_SYSTEM =
            "http://nhn.no/kj/fhir/CodeSystem/CategoriesOfHealthProfessionals";

    public static final String SCR_ICD_10_SYSTEM = "http://nhn.no/kj/fhir/CodeSystem/ICD-10";

    public static final String SCR_CRITICAL_MEDICAL_CONDITION_REASON_SYSTEM =
            "http://nhn.no/kj/fhir/CodeSystem/CriticalMedicalConditionReason";

    public static final String SCR_PROCEDURE_CODE_SYSTEM = "http://nhn.no/kj/fhir/CodeSystem/OngoingTreatment";

    public static final String SCR_SUBCATEGORIES_OF_CRITICAL_INFORMATION_SYSTEM = "http://nhn.no/kj/fhir/CodeSystem/SubcategoriesOfCriticalInformation";

    private static final Map<String, Coding> terminologyMap = loadTerminologyMap();

    private static final Map<String, Coding> unitMap = new HashMap<>();

    private static final Map<String, String> criticalMedicalConditionReasonMap = Map.of(
            "1", "May affect level of consciousness",
            "2", "May seriously affect respiration",
            "3", "May cause bleeding tendency",
            "4", "May cause circulatory failure",
            "5", "Risk of problems under anesthesia",
            "6", "Risk of complications during surgery",
            "7", "Risk of life-threatening complications if medication treatment is changed",
            "8", "Diagnosis is covered by the definition of critical condition");

    static {
        unitMap.put("7480|tablett", new Coding()
                .setSystem(SNOMED_CT_SYSTEM)
                .setCode("421026006")
                .setDisplay("Oral tablet"));
        unitMap.put("9088|Døgn", new Coding().setSystem(UCUM_SYSTEM).setCode("d"));
    }

    private static Map<String, Coding> loadTerminologyMap() {
        InputStream input = TerminologyService.class.getResourceAsStream(
                "/terminology-concept-map.json");
        if (input == null) {
            throw new IllegalStateException(
                    "Required terminology resource '/terminology-concept-map.json' was not found");
        }

        IParser parser = FhirContext.forR4Cached().newJsonParser();
        ConceptMap conceptMap = (ConceptMap) parser.parseResource(
                new InputStreamReader(input, StandardCharsets.UTF_8));

        Map<String, Coding> result = new HashMap<>();
        for (ConceptMap.ConceptMapGroupComponent group : conceptMap.getGroup()) {
            for (ConceptMap.SourceElementComponent element : group.getElement()) {
                if (element.getTarget().isEmpty()) {
                    continue;
                }
                var target = element.getTargetFirstRep();
                Coding coding = new Coding()
                        .setSystem(group.getTarget())
                        .setCode(target.getCode());
                if (target.hasDisplay()) {
                    coding.setDisplay(target.getDisplay());
                }
                result.put(group.getSource() + "|" + element.getCode(), coding);
            }
        }
        return Map.copyOf(result);
    }

    public static Coding translate(String system, String code) {
        return translate(system, code, "unknown source");
    }


    public static Coding translate(String system, String code, String source) {
        if (system != null && system.startsWith("http://terminology.hl7.org")) {
            return new Coding().setSystem(system).setCode(code);
        }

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


    public static Coding translateUnit(String system, String unit) {
        return translateUnit(system, unit, "unknown source");
    }


    public static Coding translateUnit(String system, String unit, String source) {
        String key = system + "|" + unit;
        Coding translation = unitMap.get(key);
        if (translation == null) {
            String message = "No unit translation found for source '" + source
                    + "', system '" + system + "' and unit '" + unit + "'";
            logger.error(message);
            throw new IllegalArgumentException(message);
        }
        return translation;
    }

    public static String translateCriticalMedicalConditionReason(Coding coding) {
        if (coding == null
                || !SCR_CRITICAL_MEDICAL_CONDITION_REASON_SYSTEM.equals(coding.getSystem())
                || !coding.hasCode()) {
            throw new IllegalArgumentException("Invalid critical medical condition reason coding");
        }

        String translation = criticalMedicalConditionReasonMap.get(coding.getCode());
        if (translation == null) {
            String message = "No critical medical condition reason translation found for code '"
                    + coding.getCode() + "'";
            logger.error(message);
            throw new IllegalArgumentException(message);
        }
        return translation;
    }

}
