#!/usr/bin/env python3

import argparse
from pathlib import Path
from typing import List, Optional, Tuple
import xml.etree.ElementTree as ET

from openpyxl import load_workbook


FHIR_NAMESPACE = "http://hl7.org/fhir"
ET.register_namespace("", FHIR_NAMESPACE)
FHIR = f"{{{FHIR_NAMESPACE}}}"


def read_codes(
    excel_path: Path,
    sheet_name: Optional[str],
) -> List[Tuple[str, str, Optional[str]]]:
    workbook = load_workbook(excel_path, read_only=True, data_only=True)
    worksheet = workbook[sheet_name] if sheet_name else workbook.worksheets[0]

    headers = [
        str(worksheet.cell(row=1, column=column).value or "").strip()
        for column in range(1, worksheet.max_column + 1)
    ]
    required_headers = {"Verdi", "Navn"}
    missing_headers = required_headers.difference(headers)
    if missing_headers:
        raise ValueError(
            f"Excel sheet {worksheet.title!r} is missing columns: "
            + ", ".join(sorted(missing_headers))
        )

    column_by_header = {header: index + 1 for index, header in enumerate(headers)}
    code_column = column_by_header["Verdi"]
    display_column = column_by_header["Navn"]
    definition_column = column_by_header.get("Forklaring")

    codes: List[Tuple[str, str, Optional[str]]] = []
    seen_codes: set[str] = set()
    for row in range(2, worksheet.max_row + 1):
        code = worksheet.cell(row=row, column=code_column).value
        display = worksheet.cell(row=row, column=display_column).value
        definition = (
            worksheet.cell(row=row, column=definition_column).value
            if definition_column
            else None
        )

        if code is None and display is None:
            continue

        code = str(code).strip() if code is not None else ""
        display = str(display).strip() if display is not None else ""
        definition = str(definition).strip() if definition is not None else None
        if not code:
            raise ValueError(f"Missing code in Excel row {row}")
        if not display:
            raise ValueError(f"Missing display name in Excel row {row} for code {code}")
        if code in seen_codes:
            raise ValueError(f"Duplicate code in Excel: {code}")

        seen_codes.add(code)
        codes.append((code, display, definition or None))

    if not codes:
        raise ValueError(f"Excel sheet {worksheet.title!r} contains no codes")
    return codes


def populate_code_system(
    code_system_path: Path,
    codes: List[Tuple[str, str, Optional[str]]],
) -> None:
    tree = ET.parse(code_system_path)
    root = tree.getroot()

    content = root.find(f"{FHIR}content")
    if content is None:
        content = ET.SubElement(root, f"{FHIR}content")
    content.set("value", "complete")

    for existing_concept in list(root.findall(f"{FHIR}concept")):
        root.remove(existing_concept)

    for code, display, definition in codes:
        concept = ET.SubElement(root, f"{FHIR}concept")
        concept.set("id", code)
        ET.SubElement(concept, f"{FHIR}code").set("value", code)
        ET.SubElement(concept, f"{FHIR}display").set("value", display)
        if definition:
            ET.SubElement(concept, f"{FHIR}definition").set("value", definition)

    ET.indent(tree, space="  ")
    tree.write(code_system_path, encoding="utf-8", xml_declaration=True)


def parse_args() -> argparse.Namespace:
    implementation_guides = Path(__file__).resolve().parent
    parser = argparse.ArgumentParser(
        description="Populate a FHIR CodeSystem with codes from an Excel workbook."
    )
    parser.add_argument(
        "--excel",
        type=Path,
        default=implementation_guides
        / "scr-terminology"
        / "9060-2026-12-27-1344.xlsx",
    )
    parser.add_argument(
        "--code-system",
        type=Path,
        default=implementation_guides
        / "scr-profiles"
        / "CategoriesOfHealthProfessionals.xml",
    )
    parser.add_argument("--sheet", help="Excel worksheet name; defaults to the first sheet")
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    codes = read_codes(args.excel.resolve(), args.sheet)
    populate_code_system(args.code_system.resolve(), codes)
    print(
        f"Populated {args.code_system.resolve()} with "
        f"{len(codes)} codes from {args.excel.resolve()}."
    )


if __name__ == "__main__":
    main()
