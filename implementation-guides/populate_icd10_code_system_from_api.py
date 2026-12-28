#!/usr/bin/env python3

import argparse
import json
from pathlib import Path
import time
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET


FHIR_NAMESPACE = "http://hl7.org/fhir"
ET.register_namespace("", FHIR_NAMESPACE)
FHIR = f"{{{FHIR_NAMESPACE}}}"

API_URL = (
    "https://fat.kote.helsedirektoratet.no/"
    "api/code-systems/ICD10"
)
MAX_PAGE_SIZE = 5000


def fetch_json(url: str, timeout: int = 120, retries: int = 3) -> dict:
    request = urllib.request.Request(
        url,
        headers={
            "Accept": "application/json",
            "User-Agent": "scr-to-eps/1.0",
        },
    )

    last_error = None
    for attempt in range(1, retries + 1):
        try:
            with urllib.request.urlopen(request, timeout=timeout) as response:
                if response.status != 200:
                    raise RuntimeError(
                        f"API returned HTTP {response.status} for {url}"
                    )
                return json.loads(response.read().decode("utf-8"))
        except Exception as error:
            last_error = error
            if attempt < retries:
                time.sleep(attempt)

    raise RuntimeError(f"Failed to fetch {url}: {last_error}") from last_error


def fetch_all_codes(page_size: int) -> list[tuple[str, str]]:
    first_url = build_page_url(1, page_size)
    first_response = fetch_json(first_url)
    if not first_response.get("succeeded"):
        raise RuntimeError(f"API request failed: {first_url}")

    total_pages = int(first_response["totalPages"])
    total_records = int(first_response["totalRecords"])
    codes: list[tuple[str, str]] = []
    seen_codes: set[str] = set()

    for page_number in range(1, total_pages + 1):
        response = (
            first_response
            if page_number == 1
            else fetch_json(build_page_url(page_number, page_size))
        )
        if not response.get("succeeded"):
            raise RuntimeError(f"API request failed on page {page_number}")

        for record in response.get("data", []):
            code_value = record.get("codeValue")
            name_norwegian = record.get("nameNorwegian")
            if code_value is None:
                raise RuntimeError(
                    f"API record on page {page_number} has no codeValue"
                )
            if name_norwegian is None:
                raise RuntimeError(
                    f"API record {code_value!r} on page {page_number} "
                    "has no nameNorwegian"
                )

            code = str(code_value).strip()
            display = str(name_norwegian).strip()
            if not code:
                raise RuntimeError(
                    f"API record on page {page_number} has an empty codeValue"
                )
            if not display:
                raise RuntimeError(
                    f"API record {code!r} on page {page_number} "
                    "has an empty nameNorwegian"
                )
            if code not in seen_codes:
                seen_codes.add(code)
                codes.append((code, display))

    if len(seen_codes) != total_records:
        raise RuntimeError(
            f"Fetched {len(seen_codes)} unique codes, "
            f"but API reported {total_records} records"
        )
    return codes


def build_page_url(page_number: int, page_size: int) -> str:
    query = urllib.parse.urlencode(
        {
            "pageNumber": page_number,
            "pageSize": page_size,
        }
    )
    return f"{API_URL}?{query}"


def populate_code_system(
    code_system_path: Path,
    codes: list[tuple[str, str]],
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
        description="Populate the ICD-10 FHIR CodeSystem from the Norwegian terminology API."
    )
    parser.add_argument(
        "--code-system",
        type=Path,
        default=implementation_guides
        / "scr-profiles"
        / "ICD10.xml",
    )
    parser.add_argument(
        "--page-size",
        type=int,
        default=MAX_PAGE_SIZE,
        choices=range(1, MAX_PAGE_SIZE + 1),
    )
    return parser.parse_args()


def main() -> None:
    args = parse_args()
    codes = fetch_all_codes(args.page_size)
    populate_code_system(args.code_system.resolve(), codes)
    print(
        f"Populated {args.code_system.resolve()} with "
        f"{len(codes)} codes from the ICD-10 API."
    )


if __name__ == "__main__":
    main()
