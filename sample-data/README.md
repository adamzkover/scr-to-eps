# Sample data generation instructions

This file describes requirements for the test data in this directory.

## Evaluating output

Run `python3 sample-data/evaluate_test_case_output.py sample-data/patient-N/output-eps/eps.json`
to count the configured output elements. Elements marked with the FHIR
data-absent-reason extension are not counted as present, including primitive
elements whose extension is stored in the underscore-prefixed companion field.
Composition and Patient resources are excluded from element counts, as are
MedicationStatement.status and MedicationStatement.effectiveDateTime.
The summary reports all occurrences of that extension in the Bundle separately
from the total of specified elements, including occurrences in excluded resources.

## Background

The application reads data in the Norwegian Summary Care Record (SCR) format and converts it to the European Patient Summary (EPS) format. Sample data in the SCR format is necessary for testing the application.

## Patients

Test data is associated with a number of different patients.

- Patient directories `patient-0` and `patient-1` are static and must not be updated.
- Sample data generation must update only the `input-scr` folder for `patient-2` through `patient-9`.
- Do not modify `Patient.json`, delete existing patient directories, or create or modify files in `output-eps`.
- Before generation, remove only existing generated files in the target patient's `input-scr` folder. Preserve source files that the user has marked as static or otherwise asked to retain.

## Information categories

Generate SCR input data in the following information categories:

| Information category | SCR format or profile |
|---|---|
| Problems | `KjConditionCriticalMedicalCondition` |
| Allergies and Intolerances | `KjAllergyIntolerance` |
| Medication Summary | M1 e-prescription |
| Results | `NilarDiagnosticReport` and `NilarObservation` |
| Procedures | `KjProcedure` |
| Medical Devices and Implants | `KjDeviceUseStatement` |

## Number of resources

Each patient should have 0–5 items in each information category. This makes it possible for a patient to have no items in a category.

- Count source items independently of their later processing or representation.
- Generate one M1 e-prescription for one medication item.
- Generate one Nilar lab report and one matching Nilar observation for one result item.
- Generate one FHIR resource for each item in Problems, Allergies and Intolerances, Procedures, and Medical Devices and Implants.
- Do not use 0 for every category. Create a random number from 0 to 5 separately for each category.

When a category requires a 0–5 count, the count is deliberately independent for every patient and category. At least one patient should omit each category where appropriate, and at least one patient should have several items in a category.

## Diversity of data

The test data should be as diverse as possible. Generally, if a condition or a drug is used for one patient, it should not be used for another patient.

Some coded elements will necessarily be the same; for example, the CLIN and LAB category codes for diagnostic reports and observations. For coded elements, check the terminology resources in `implementation-guides/scr-profiles` and choose randomly. Use the code and display name from the relevant code system.

Track values used while generating the patient set to avoid unnecessary repetition:

- Prefer unique condition codes across patients.
- Prefer unique allergy substances across patients.
- Prefer unique procedure codes across patients.
- Prefer unique medical devices across patients.
- Prefer unique drugs across patients.

Drugs can be defined with `Legemiddelpakning`, `LegemiddelMerkevare`, or `LegemiddelVirkestoff` elements.

New drugs can be fetched from `sample-data/fest/fest251.xml`. Use `sample-data/fest/random_fest_element.py` with `Legemiddelpakning` or `LegemiddelMerkevare` to select a random drug element:

```bash
python3 sample-data/fest/random_fest_element.py \
  sample-data/fest/fest251.xml \
  Legemiddelpakning
```

There should also be some diversity in the optional elements. If the SCR profile describes or restricts an element (for example with cardinality restriction or terminology binding) and the element is optional, then some instances should have the element and others should not.

## Profile requirements

Before generating an item, inspect its StructureDefinition and relevant terminology resources. Generate only values that comply with:

- Cardinalities and required elements.
- Required or bound coded values.
- Profile-specific extensions and their types.
- Reference and contained-resource requirements.
- Status and clinical status codes.

The relevant profile files are under `implementation-guides/scr-profiles`.

Apply these category-specific checks:

- Problems: `KjConditionCriticalMedicalCondition` requires exactly one `evidence` item containing exactly one coded or text reason.
- Allergies: `KjAllergyIntolerance` must identify the allergy substance and use valid clinical, verification, category, criticality, and reaction codes.
- Medication Summary: wrap FEST medication data in a valid M1 e-prescription according to `eprescription-schemas/ER-M1-2013-10-08.xsd` and `eprescription-schemas/Forskrivning-2013-10-08.xsd`.
- Results: create a `NilarDiagnosticReport` and a matching `NilarObservation`. The observation's `nilar-diagnostic-report-ref` extension must reference the corresponding report, and the two resources must share the patient and plausible dates.
- Procedures: `KjProcedure` must use a valid status, category, ongoing-treatment code, subject, and recorded date.
- Medical Devices and Implants: `KjDeviceUseStatement` must contain a valid Device, device status, use status, subject, and applicable implant or valid-until extensions.

For every FHIR resource:

- Use a unique resource ID.
- Set `Patient/patient-N` consistently in the subject or patient reference.
- Use valid dates and times, with onset or implantation before recorded or effective dates where applicable.
- Use display names corresponding to the selected coded values.
- Include contained practitioner roles when required by the profile.

## Data consistency

- Observation effective dates should correspond to the matching DiagnosticReport date.
- Procedure start/performed dates should be plausible relative to the recorded date.
- Device implantation dates should precede recording dates, and valid-until dates should follow implantation.
- Prescription dates, expiration dates, and dosing periods should be internally plausible.
- Do not create broken references. Every local or contained reference must resolve within the generated input.

## Reproducibility

When a random choice is made, optionally accept or generate a seed and record it outside `input-scr`, so the generated dataset can be reproduced. The seed must not be written into patient SCR resources.

Preserve a set-level accounting of generated counts and selected conditions, drugs, coded values, and optional elements in agent notes or the task result, if the execution environment supports this.

## Patient overview table

After generating all patients, create an overview table in Markdown with:

- One row per patient in `patient-2` through `patient-9`.
- One column per information category:
  - Problems
  - Allergies and Intolerances
  - Medication Summary
  - Results
  - Procedures
  - Medical Devices and Implants
- One entry for each item in the category.
- The main code and short display name for each item.

Use the following category-specific values:

| Category | Main code | Short display name |
|---|---|---|
| Problems | ICD-10 code from `Condition.code.coding` | ICD-10 display name |
| Allergies and Intolerances | ATC or other main allergen code from `AllergyIntolerance.code.coding` | Allergen display name |
| Medication Summary | FEST `Id` of the selected `Legemiddelpakning` or `LegemiddelMerkevare` | `NavnFormStyrke` |
| Results | Main NLK code from `Observation.code.coding` | NLK observation display name |
| Procedures | Ongoing-treatment code from `Procedure.code.coding` | Procedure display name |
| Medical Devices and Implants | Implants-and-other-foreign-bodies code from the contained `Device.type.coding` | Device display name |

Format each item as `<code> - <short display name>`. Separate multiple items with semicolons or list them in separate paragraphs inside the table cell.

Example:

| Patient | Problems | Allergies and Intolerances | Medication Summary | Results | Procedures | Medical Devices and Implants |
|---|---|---|---|---|---|---|
| patient-2 | J45 - Asthma | J01CA04 - Amoxicillin | ID_D08875D3-2C94-4923-8CE3-860AFR7D4F0 - Amoxicillin tablet 500 mg | NPU19754 - Hemoglobin A1c | 6 - Medicine-assisted rehabilitation | 12 - Artificial hip joint |

If a category has no items, use `None`. Keep display names short and consistent; omit notes, dates, doses, and optional details from the overview. If an item has no FEST `Id`, leave the medication code as `None` and state that in the generation notes rather than inventing a value.

## Verifying test data

Test data should be validated after it is generated. Do not convert or validate `output-eps` data as part of source generation.

Set `FHIR_VALIDATOR_JAR` to the validator JAR and validate each generated patient folder or its JSON resources:

```bash
java -jar "$FHIR_VALIDATOR_JAR" \
  -version 4.0.1 \
  -ig implementation-guides/scr-profiles \
  sample-data/patient-N/input-scr
```

Validate XML M1 sources separately or use the appropriate validator for the e-prescription schema when available.

Errors should always be resolved. Ask the user if uncertain.

Some warning and information messages can be ignored:

- dom-6: 'A resource should have narrative for robust management'
- Reference to draft CodeSystem http://... from active ValueSet http://...

## Completion checklist

For each patient `patient-2` through `patient-9`:

- Existing `Patient.json` and `output-eps` are unchanged.
- Only the target `input-scr` folder was modified.
- No stale generated source files remain, unless explicitly preserved.
- Resource counts vary between categories and patients.
- Optional elements vary across instances.
- Coded values follow the profile terminology resources.
- Nilar report-observation pairs are complete and reference each other correctly.
- M1 prescriptions are valid and contain plausible dosing and dates.
- Every local reference resolves.
- Validation reports zero errors.
