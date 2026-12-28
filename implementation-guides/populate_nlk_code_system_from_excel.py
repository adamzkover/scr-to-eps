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
) -> List[Tuple[str, str]]:
    workbook = load_workbook(excel_path, read_only=True, data_only=True)
    worksheet = workbook[sheet_name] if sheet_name else workbook.worksheets[0]

    codes: List[Tuple[str, str]] = []
    seen_codes: set[str] = set()

    for row_number, row in enumerate(
        worksheet.iter_rows(min_row=2, min_col=1, max_col=6, values_only=True),
        start=2,
    ):
        code_value = row[0]
        valid_until_value = row[2]
        display_value = row[5]

        if valid_until_value is not None:
            continue
        if code_value is None and display_value is None:
            continue

        code = str(code_value).strip() if code_value is not None else ""
        display = str(display_value).strip() if display_value is not None else ""
        if not code:
            raise ValueError(f"Missing code in Excel row {row_number}")
        if not display:
            raise ValueError(
                f"Missing display term in Excel row {row_number} for code {code}"
            )
        if code in seen_codes:
            raise ValueError(f"Duplicate active code in Excel: {code}")

        seen_codes.add(code)
        codes.append((code, display))

    if not codes:
        raise ValueError(f"Excel sheet {worksheet.title!r} contains no active codes")

    workbook.close()
    return codes


def populate_code_system(
    code_system_path: Path,
    codes: List[Tuple[str, str]],
) -> None:
    tree = ET.parse(code_system_path)
    root = tree.getroot()

    content = root.find(f"{FHIR}content")
    if content is None:
        content = ET.SubElement(root, f"{FHIR}content")
    content.set("value", "complete")

    for existing_concept in list(root.findall(f"{FHIR}concept")):
        root.remove(existing_concept)

    for code, display in codes:
        concept = ET.SubElement(root, f"{FHIR}concept")
        ET.SubElement(concept, f"{FHIR}code").set("value", code)
        ET.SubElement(concept, f"{FHIR}display").set("value", display)

    ET.indent(tree, space="  ")
    tree.write(code_system_path, encoding="utf-8", xml_declaration=True)


def parse_args() -> argparse.Namespace:
    implementation_guides = Path(__file__).resolve().parent
    parser = argparse.ArgumentParser(
        description="Populate the Norwegian Laboratory Code System from its Excel workbook."
    )
    parser.add_argument(
        "--excel",
        type=Path,
        default=implementation_guides
        / "scr-terminology"
        / "NLK-2026-12-27-1832.xlsx",
    )
    parser.add_argument(
        "--code-system",
        type=Path,
        default=implementation_guides
        / "scr-profiles"
        / "CodeSystem-no-kodeverk-7280-nlk.codesystem.xml",
    )
    parser.add_argument("--sheet", help="Excel worksheet name; defaults to the first sheet")
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    codes = read_codes(args.excel.resolve(), args.sheet)
    populate_code_system(args.code_system.resolve(), codes)
    print(
        f"Populated {args.code_system.resolve()} with "
        f"{len(codes)} active codes from {args.excel.resolve()}."
    )


if __name__ == "__main__":
    main()
