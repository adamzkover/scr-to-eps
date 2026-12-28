#!/usr/bin/env python3

import copy
import json
import random
import shutil
import uuid
import xml.etree.ElementTree as ET
from pathlib import Path


SEED = 20261228
PATIENT_IDS = range(2, 10)
CATEGORIES = (
    "Problems",
    "Allergies and Intolerances",
    "Medication Summary",
    "Results",
    "Procedures",
    "Medical Devices and Implants",
)

ROOT = Path(__file__).resolve().parent
FEST_FILE = ROOT / "fest" / "fest251.xml"

CONDITIONS = [
    ("J45", "Astma"),
    ("I10", "Essensiell hypertensjon"),
    ("E11", "Diabetes mellitus type 2"),
    ("I25", "Kronisk iskemisk hjertesykdom"),
    ("F20", "Schizofreni"),
    ("J44", "Annen kronisk obstruktiv lungesykdom"),
]

ALLERGIES = [
    ("J01CA04", "Amoksicillin"),
    ("J01AA10", "Penimepisyklin"),
    ("N02BA01", "Acetylsalisylsyre"),
    ("C07AB02", "Metoprolol"),
    ("J01DD08", "Cefiksim"),
]

PROCEDURES = [
    ("5", "Dialyse"),
    ("6", "LAR (Legemiddelassistert rehabilitering)"),
    ("9", "Pågående poliklinisk behandling - smerteklinikk"),
    ("11", "Pågående utredning/oppfølging av mistenkt eller verifisert malign lidelse"),
    ("14", "Annen viktig behandling"),
]

DEVICES = [
    ("9", "Pacemaker"),
    ("10", "Implantert hjertestarter (ICD)"),
    ("13", "Coronar stent"),
    ("19", "Ortopedisk protese eller implantat"),
    ("30", "Veneport"),
]

LABS = [
    ("NPU19748", "P-CRP", 8, "mg/L", "mg/L"),
    ("NPU02187", "B-Glukose", 5.8, "mmol/L", "mmol/L"),
    ("NOR05172", "B-Hemoglobin", 140, "g/L", "g/L"),
    ("NPU28812", "Nyre-estimert GFR (ikke-justert)", 72, "mL/min", "mL/min"),
]


def local_name(tag):
    return tag.rsplit("}", 1)[1] if tag.startswith("{") else tag


def child_text(element, name):
    for child in element.iter():
        if local_name(child.tag) == name:
            return child.text or ""
    return ""


def child_attr(element, name, attr):
    for child in element.iter():
        if local_name(child.tag) == name:
            return child.attrib.get(attr, "")
    return ""


def practitioner_role(patient_name="Siri Fjell"):
    return {
        "resourceType": "PractitionerRole",
        "id": "recorderRef",
        "practitioner": {
            "identifier": {
                "system": "urn:oid:2.16.578.1.12.4.1.4.4",
                "value": "935782164",
            },
            "display": patient_name,
        },
        "organization": {
            "identifier": {
                "system": "urn:oid:2.16.578.1.12.4.1.4.101",
                "value": "992188431",
            },
            "display": "Fjell legekontor",
        },
        "code": [
            {
                "coding": [
                    {
                        "system": "http://nhn.no/kj/fhir/CodeSystem/CategoriesOfHealthProfessionals",
                        "code": "LE",
                        "display": "Lege",
                    }
                ]
            }
        ],
    }


def write_json(path, resource):
    path.write_text(json.dumps(resource, indent=2, ensure_ascii=False) + "\n")


def make_condition(patient, code, display, index):
    active = random.random() < 0.75
    recorder = practitioner_role()
    data = {
        "resourceType": "Condition",
        "id": str(uuid.uuid4()),
        "meta": {
            "profile": [
                "http://nhn.no/kj/fhir/StructureDefinition/KjConditionCriticalMedicalCondition"
            ]
        },
        "contained": [recorder],
        "extension": [
            {
                "url": "http://nhn.no/kj/fhir/StructureDefinition/KjSourceOfInformation",
                "valueCoding": {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/SourceOfInformation",
                    "code": "7",
                    "display": "Opplyst av ansvarlig behandler",
                },
            }
        ],
        "clinicalStatus": {
            "coding": [
                {
                    "system": "http://terminology.hl7.org/CodeSystem/condition-clinical",
                    "code": "active" if active else "inactive",
                    "display": "Active" if active else "Inactive",
                }
            ]
        },
        "verificationStatus": {
            "coding": [
                {
                    "system": "http://terminology.hl7.org/CodeSystem/condition-ver-status",
                    "code": "confirmed",
                    "display": "Confirmed",
                }
            ]
        },
        "category": [
            {
                "coding": [
                    {
                        "system": "http://nhn.no/kj/fhir/CodeSystem/SubcategoriesOfCriticalInformation",
                        "code": "5",
                        "display": "Kritisk medisinsk tilstand",
                    }
                ]
            }
        ],
        "code": {
            "coding": [
                {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/ICD-10",
                    "code": code,
                    "display": display,
                    "userSelected": True,
                }
            ]
        },
        "subject": {"reference": f"Patient/{patient}"},
        "recordedDate": "2026-10-03T10:30:00+02:00",
        "recorder": {"reference": "#recorderRef"},
        "evidence": [
            {
                "code": [
                    {
                        "coding": [
                            {
                                "system": "http://nhn.no/kj/fhir/CodeSystem/CriticalMedicalConditionReason",
                                "code": "8",
                                "display": "Diagnosen omfattes av definisjonen av kritisk tilstand",
                            }
                        ]
                    }
                ]
            }
        ],
    }
    if random.random() < 0.8:
        data["onsetDateTime"] = f"{2018 + index % 8}-09-12T00:00:00+02:00"
    if random.random() < 0.65:
        data["note"] = [
            {"text": f"{display} registrert som kritisk medisinsk tilstand med oppfølgingsbehov."}
        ]
    return data


def make_allergy(patient, code, display):
    recorder = practitioner_role()
    data = {
        "resourceType": "AllergyIntolerance",
        "id": str(uuid.uuid4()),
        "meta": {
            "profile": [
                "http://nhn.no/kj/fhir/StructureDefinition/KjAllergyIntolerance"
            ]
        },
        "contained": [recorder],
        "extension": [
            {
                "url": "http://nhn.no/kj/fhir/StructureDefinition/KjSourceOfInformation",
                "valueCoding": {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/SourceOfInformation",
                    "code": "2",
                    "display": "Observert av registrerende helsepersonell",
                },
            }
        ],
        "clinicalStatus": {
            "coding": [
                {
                    "system": "http://terminology.hl7.org/CodeSystem/allergyintolerance-clinical",
                    "code": "active",
                    "display": "Active",
                }
            ]
        },
        "verificationStatus": {
            "coding": [
                {
                    "system": "http://terminology.hl7.org/CodeSystem/allergyintolerance-verification",
                    "code": "confirmed",
                    "display": "Confirmed",
                }
            ]
        },
        "category": ["medication"],
        "criticality": random.choice(["high", "low"]),
        "code": {
            "coding": [
                {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/ATC",
                    "code": code,
                    "display": display,
                }
            ]
        },
        "patient": {"reference": f"Patient/{patient}"},
        "recordedDate": "2026-10-03T10:30:00+02:00",
        "recorder": {"reference": "#recorderRef"},
    }
    if random.random() < 0.8:
        data["onsetDateTime"] = "2024-05-14T09:30:00+02:00"
    reaction_code = random.choice(["1", "2", "3", "10", "13"])
    reaction_display = {
        "1": "Anafylaktisk reaksjon",
        "2": "Blodtrykksfall",
        "3": "Arytmi (hjerterytmeforstyrrelse)",
        "10": "Hudreaksjon INA",
        "13": "Oppkast, diaré, magesmerter",
    }[reaction_code]
    data["reaction"] = [
        {
            "manifestation": [
                {
                    "coding": [
                        {
                            "system": "http://nhn.no/kj/fhir/CodeSystem/TypeOfReaction",
                            "code": reaction_code,
                            "display": reaction_display,
                        }
                    ]
                }
            ]
        }
    ]
    if random.random() < 0.6:
        data["note"] = [
            {"text": f"Registrert reaksjon knyttet til {display}. Pasienten følges opp ved behandling."}
        ]
    return data


def make_procedure(patient, code, display):
    recorder = practitioner_role()
    data = {
        "resourceType": "Procedure",
        "id": str(uuid.uuid4()),
        "meta": {
            "profile": ["http://nhn.no/kj/fhir/StructureDefinition/KjProcedure"]
        },
        "contained": [recorder],
        "extension": [
            {
                "url": "http://nhn.no/kj/fhir/StructureDefinition/KjRecordedDateTime",
                "valueDateTime": "2026-10-03T10:30:00+02:00",
            },
            {
                "url": "http://nhn.no/kj/fhir/StructureDefinition/KjSourceOfInformation",
                "valueCoding": {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/SourceOfInformation",
                    "code": "2",
                    "display": "Observert av registrerende helsepersonell",
                },
            },
        ],
        "status": random.choice(["in-progress", "completed"]),
        "category": {
            "coding": [
                {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/SubcategoriesOfCriticalInformation",
                    "code": "6",
                    "display": "Behandling",
                }
            ]
        },
        "code": {
            "coding": [
                {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/OngoingTreatment",
                    "code": code,
                    "display": display,
                }
            ],
            "text": display,
        },
        "subject": {"reference": f"Patient/{patient}"},
        "recorder": {"reference": "#recorderRef"},
    }
    if random.random() < 0.8:
        data["performedDateTime"] = "2026-09-20T09:15:00+02:00"
    if random.random() < 0.6:
        data["note"] = [
            {"text": f"Oppfølging av {display.lower()} er planlagt og dokumentert."}
        ]
    return data


def make_device(patient, code, display):
    data = {
        "resourceType": "DeviceUseStatement",
        "id": str(uuid.uuid4()),
        "meta": {
            "profile": [
                "http://nhn.no/kj/fhir/StructureDefinition/KjDeviceUseStatement"
            ]
        },
        "contained": [
            {
                "resourceType": "Device",
                "id": "deviceRef",
                "meta": {
                    "profile": [
                        "http://nhn.no/kj/fhir/StructureDefinition/KjDevice"
                    ]
                },
                "status": "active",
                "type": {
                    "coding": [
                        {
                            "system": "http://nhn.no/kj/fhir/CodeSystem/ImplantsAndOtherForeignBodies",
                            "code": code,
                            "display": display,
                        }
                    ],
                    "text": display,
                },
            },
            practitioner_role(),
        ],
        "extension": [
            {
                "url": "http://nhn.no/kj/fhir/StructureDefinition/KjImplanted",
                "valueDateTime": "2022-06-12T08:40:00+02:00",
            },
            {
                "url": "http://nhn.no/kj/fhir/StructureDefinition/KjSourceOfInformation",
                "valueCoding": {
                    "system": "http://nhn.no/kj/fhir/CodeSystem/SourceOfInformation",
                    "code": "7",
                    "display": "Opplyst av ansvarlig behandler",
                },
            },
        ] + (
            [{
                "url": "http://nhn.no/kj/fhir/StructureDefinition/KjValidUntil",
                "valueDateTime": "2042-06-12T00:00:00+02:00",
            }] if random.random() < 0.7 else []
        ),
        "status": random.choice(["active", "completed"]),
        "subject": {"reference": f"Patient/{patient}"},
        "source": {"reference": "#recorderRef"},
        "recordedOn": "2026-10-03T10:30:00+02:00",
        "device": {"reference": "#deviceRef"},
    }
    if random.random() < 0.5:
        data["note"] = [{"text": f"{display} kontrolleres ved oppfølging."}]
    return data


def make_labs(patient, code, display, value, unit, code_unit):
    report_id = str(uuid.uuid4())
    observation_id = str(uuid.uuid4())
    report = {
        "resourceType": "DiagnosticReport",
        "id": report_id,
        "meta": {
            "profile": [
                "http://nhn.no/fhir/nilar/StructureDefinition/nilar-diagnostic-report"
            ]
        },
        "extension": [
            {
                "url": "http://nhn.no/fhir/nilar/StructureDefinition/nilar-report-date",
                "valueDateTime": "2026-10-03T10:30:00+02:00",
            }
        ],
        "status": random.choice(["registered", "preliminary", "final"]),
        "category": [
            {
                "coding": [
                    {
                        "system": "http://ehelse.no/fhir/CodeSystem/no-kodeverk-8202",
                        "code": "LAB",
                        "display": "Laboratoriemedisin",
                    }
                ]
            }
        ],
        "code": {
            "coding": [
                {
                    "system": "http://ehelse.no/fhir/CodeSystem/no-kodeverk-8202",
                    "code": "LAB",
                    "display": "Laboratoriemedisin",
                }
            ],
            "text": display,
        },
        "subject": {"reference": f"Patient/{patient}"},
    }
    observation = {
        "resourceType": "Observation",
        "id": observation_id,
        "meta": {
            "profile": [
                "http://nhn.no/fhir/nilar/StructureDefinition/nilar-observation"
            ]
        },
        "contained": [practitioner_role()],
        "extension": [
            {
                "url": "http://nhn.no/fhir/nilar/StructureDefinition/nilar-diagnostic-report-ref",
                "valueReference": {"reference": f"DiagnosticReport/{report_id}"},
            }
        ],
        "status": random.choice(["registered", "preliminary", "final"]),
        "category": [
            {
                "coding": [
                    {
                        "system": "http://ehelse.no/fhir/CodeSystem/no-kodeverk-8202",
                        "code": "CLIN",
                        "display": "Medisinsk biokjemi",
                    }
                ]
            }
        ],
        "code": {
            "coding": [
                {
                    "system": "http://ehelse.no/fhir/CodeSystem/no-kodeverk-7280-nlk",
                    "code": code,
                    "display": display,
                }
            ]
        },
        "subject": {"reference": f"Patient/{patient}"},
        "effectiveDateTime": "2026-10-03T10:30:00+02:00",
        "performer": [{"reference": "#recorderRef"}],
        "valueQuantity": {
            "value": value,
            "unit": unit,
            "system": "http://unitsofmeasure.org",
            "code": code_unit,
        },
    }
    if random.random() < 0.75:
        observation["interpretation"] = [
            {
                "coding": [
                    {
                        "system": "http://terminology.hl7.org/CodeSystem/v3-ObservationInterpretation",
                        "code": "N",
                        "display": "Normal",
                    }
                ]
            }
        ]
    if random.random() < 0.55:
        observation["note"] = [{"text": f"{display} kontrolleres ved neste planlagte kliniske oppfølging."}]
    return report, observation


def read_fest_packages():
    packages = []
    capture_depth = 0
    for event, element in ET.iterparse(FEST_FILE, events=("start", "end")):
        if event == "start":
            if capture_depth:
                capture_depth += 1
            elif local_name(element.tag) == "Legemiddelpakning":
                capture_depth = 1
            continue
        if capture_depth:
            capture_depth -= 1
            if capture_depth == 0:
                packages.append(copy.deepcopy(element))
                element.clear()
            continue
        element.clear()
    return packages


def fest_value(package, name):
    for element in package.iter():
        if local_name(element.tag) == name:
            return element.attrib.get("DN") or element.attrib.get("V") or (element.text or "")
    return ""


def fest_atc(package):
    for element in package.iter():
        if local_name(element.tag) == "Atc":
            return element.attrib.get("V", ""), element.attrib.get("DN", "")
    return "", ""


def make_m1(package, patient, index):
    fest_id = child_text(package, "Id")
    varenr = child_text(package, "Varenr")
    if not varenr:
        varenr = f"{770000 + index}"
    atc_code, atc_display = fest_atc(package)
    name = child_text(package, "NavnFormStyrke") or atc_display or "Legemiddel"
    dose_form = child_attr(package, "LegemiddelformKort", "DN") or "Tablett"
    dose_form_code = child_attr(package, "LegemiddelformKort", "V") or "53"

    M1 = "http://www.kith.no/xmlstds/eresept/m1/2013-10-08"
    FS = "http://www.kith.no/xmlstds/eresept/forskrivning/2013-10-08"
    ET.register_namespace("", M1)
    ET.register_namespace("fs", FS)

    resept = ET.Element(f"{{{M1}}}Resept")
    ET.SubElement(resept, f"{{{M1}}}Forskrivningsdato").text = "2026-10-03"
    ET.SubElement(resept, f"{{{M1}}}Utloper").text = "2027-10-03"
    dok = ET.SubElement(resept, f"{{{M1}}}ReseptDokLegemiddel")
    vare = ET.SubElement(dok, f"{{{M1}}}Varegruppekode")
    vare.set("DN", "Legemiddel")
    vare.set("V", "L")
    ET.SubElement(dok, f"{{{M1}}}Antall").text = "1"
    ET.SubElement(dok, f"{{{M1}}}Mengde", {"V": str(random.choice([30, 50, 100])), "U": "stk"})
    forskrivning = ET.SubElement(dok, f"{{{FS}}}Forskrivning")
    ET.SubElement(forskrivning, f"{{{FS}}}Bruksomrade").text = f"MOT {atc_display.upper() or 'BEHANDLING'}"
    ET.SubElement(forskrivning, f"{{{FS}}}DosVeiledEnkel").text = "En dose daglig etter behandlingsplan"
    bruk = ET.SubElement(forskrivning, f"{{{FS}}}Bruk")
    bruk.set("DN", "Fast")
    bruk.set("V", "1")
    dosering = ET.SubElement(forskrivning, f"{{{FS}}}Dosering")
    ET.SubElement(dosering, f"{{{FS}}}Starttidspunkt", {"V": "2026-10-03"})
    fast = ET.SubElement(dosering, f"{{{FS}}}DoseFastTidspunkt")
    ET.SubElement(fast, f"{{{FS}}}Mengde", {"V": "1", "U": "tablett"})
    ET.SubElement(fast, f"{{{FS}}}Intervall", {"V": "1", "U": "Døgn"})
    ET.SubElement(fast, f"{{{FS}}}Tidsomrade", {"DN": "Morgen", "V": "1"})
    pakning = ET.SubElement(forskrivning, f"{{{FS}}}Legemiddelpakning")
    atc = ET.SubElement(pakning, f"{{{FS}}}Atc")
    atc.set("V", atc_code)
    atc.set("S", "2.16.578.1.12.4.1.1.7180")
    atc.set("DN", atc_display)
    ET.SubElement(pakning, f"{{{FS}}}NavnFormStyrke").text = name
    reseptgruppe = ET.SubElement(pakning, f"{{{FS}}}Reseptgruppe")
    reseptgruppe.set("V", "C")
    reseptgruppe.set("DN", "Reseptgruppe C")
    dose = ET.SubElement(pakning, f"{{{FS}}}LegemiddelformKort")
    dose.set("V", dose_form_code)
    dose.set("S", "2.16.578.1.12.4.1.1.7448")
    dose.set("DN", dose_form)
    ET.SubElement(pakning, f"{{{FS}}}Varenr").text = varenr
    if random.random() < 0.7:
        info = ET.SubElement(pakning, f"{{{FS}}}PakningsinfoResept")
        ET.SubElement(info, f"{{{FS}}}Varenavn").text = atc_display or name
        ET.SubElement(info, f"{{{FS}}}Pakningsstr").text = str(random.choice([30, 50, 100]))
        ET.SubElement(info, f"{{{FS}}}EnhetPakning", {
            "V": "stk",
            "S": "2.16.578.1.12.4.1.1.7452",
            "DN": "stykk",
        })
    ET.SubElement(resept, f"{{{M1}}}OppdatertFest").text = "2026-10-03T10:30:00"
    ET.indent(resept, space="  ")
    return ET.tostring(resept, encoding="unicode", xml_declaration=True), fest_id, name


def counts_for_patients(rng):
    counts = {}
    for patient in PATIENT_IDS:
        counts[patient] = {
            category: rng.randint(0, 5)
            for category in CATEGORIES
        }
    for category in CATEGORIES:
        if sum(counts[p][category] for p in PATIENT_IDS) == 0:
            patient = rng.choice(list(PATIENT_IDS))
            counts[patient][category] = rng.randint(1, 3)
    return counts


def main():
    rng = random.Random(SEED)
    random.seed(SEED)
    counts = counts_for_patients(rng)
    packages = read_fest_packages()
    if not packages:
        raise RuntimeError("No Legemiddelpakning elements found in FEST file")

    used_conditions = set()
    used_allergies = set()
    used_procedures = set()
    used_devices = set()
    used_meds = set()
    overview = {}

    for patient_number in PATIENT_IDS:
        patient = f"patient-{patient_number}"
        input_dir = ROOT / patient / "input-scr"
        input_dir.mkdir(parents=True, exist_ok=True)
        for old in input_dir.iterdir():
            if old.is_file():
                old.unlink()

        row = {category: [] for category in CATEGORIES}

        condition_pool = [item for item in CONDITIONS if item[0] not in used_conditions]
        if not condition_pool:
            condition_pool = CONDITIONS
        for index in range(counts[patient_number]["Problems"]):
            code, display = rng.choice(condition_pool)
            used_conditions.add(code)
            condition_pool = [item for item in condition_pool if item[0] != code]
            write_json(
                input_dir / f"scr-condition-{code.lower().replace('.', '-')}-{index + 1}.json",
                make_condition(patient, code, display, index),
            )
            row["Problems"].append(f"{code} - {display}")

        allergy_pool = [item for item in ALLERGIES if item[0] not in used_allergies]
        if not allergy_pool:
            allergy_pool = ALLERGIES
        local_allergy_codes = set()
        for index in range(counts[patient_number]["Allergies and Intolerances"]):
            allergy_pool = [item for item in allergy_pool if item[0] not in local_allergy_codes]
            if not allergy_pool:
                allergy_pool = [item for item in ALLERGIES if item[0] not in local_allergy_codes]
            code, display = rng.choice(allergy_pool)
            used_allergies.add(code)
            local_allergy_codes.add(code)
            allergy_pool = [item for item in allergy_pool if item[0] != code]
            write_json(
                input_dir / f"scr-allergy-{code.lower()}-{index + 1}.json",
                make_allergy(patient, code, display),
            )
            row["Allergies and Intolerances"].append(f"{code} - {display}")

        for index in range(counts[patient_number]["Medication Summary"]):
            available = [package for package in packages if child_text(package, "Id") not in used_meds]
            package = rng.choice(available or packages)
            fest_id = child_text(package, "Id")
            used_meds.add(fest_id)
            xml_text, _, name = make_m1(package, patient, index)
            (input_dir / f"m1-ep-{index + 1}.xml").write_text(xml_text, encoding="utf-8")
            atc_code, _ = fest_atc(package)
            row["Medication Summary"].append(f"{fest_id} - {name}")

        lab_pool = list(LABS)
        for index in range(counts[patient_number]["Results"]):
            code, display, value, unit, code_unit = rng.choice(lab_pool)
            lab_pool = [item for item in lab_pool if item[0] != code]
            if not lab_pool:
                lab_pool = list(LABS)
            report, observation = make_labs(patient, code, display, value, unit, code_unit)
            write_json(input_dir / f"scr-lab-diagnosticreport-{code.lower()}-{index + 1}.json", report)
            write_json(input_dir / f"scr-lab-observation-{code.lower()}-{index + 1}.json", observation)
            row["Results"].append(f"{code} - {display}")

        procedure_pool = [item for item in PROCEDURES if item[0] not in used_procedures]
        if not procedure_pool:
            procedure_pool = PROCEDURES
        for index in range(counts[patient_number]["Procedures"]):
            code, display = rng.choice(procedure_pool)
            used_procedures.add(code)
            procedure_pool = [item for item in procedure_pool if item[0] != code]
            if not procedure_pool:
                procedure_pool = [item for item in PROCEDURES if item[0] not in used_procedures]
                if not procedure_pool:
                    procedure_pool = PROCEDURES
            write_json(
                input_dir / f"scr-procedure-{code}-{index + 1}.json",
                make_procedure(patient, code, display),
            )
            row["Procedures"].append(f"{code} - {display}")

        device_pool = [item for item in DEVICES if item[0] not in used_devices]
        if not device_pool:
            device_pool = DEVICES
        for index in range(counts[patient_number]["Medical Devices and Implants"]):
            code, display = rng.choice(device_pool)
            used_devices.add(code)
            device_pool = [item for item in device_pool if item[0] != code]
            if not device_pool:
                device_pool = [item for item in DEVICES if item[0] not in used_devices]
                if not device_pool:
                    device_pool = DEVICES
            write_json(
                input_dir / f"scr-device-{code}-{index + 1}.json",
                make_device(patient, code, display),
            )
            row["Medical Devices and Implants"].append(f"{code} - {display}")

        overview[patient] = row

    lines = [
        "# Generated patient overview",
        "",
        f"Random seed: `{SEED}`",
        "",
        "| Patient | Problems | Allergies and Intolerances | Medication Summary | Results | Procedures | Medical Devices and Implants |",
        "|---|---|---|---|---|---|---|",
    ]
    for patient in overview:
        cells = [
            "; ".join(overview[patient][category]) or "None"
            for category in CATEGORIES
        ]
        lines.append("| " + " | ".join([patient] + cells) + " |")
    (ROOT / "patient-overview.md").write_text("\n".join(lines) + "\n", encoding="utf-8")

    print(json.dumps({"seed": SEED, "counts": counts}, indent=2))


if __name__ == "__main__":
    main()
