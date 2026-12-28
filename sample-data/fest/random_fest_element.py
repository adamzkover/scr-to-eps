#!/usr/bin/env python3

import argparse
import copy
import random
import xml.etree.ElementTree as ET


SUPPORTED_TYPES = ("Legemiddelpakning", "LegemiddelMerkevare")


def local_name(tag):
    if tag.startswith("{"):
        return tag.rsplit("}", 1)[1]
    return tag


def pick_random_element(fest_file, element_type):
    selected = None
    count = 0
    capture_depth = 0

    for event, element in ET.iterparse(fest_file, events=("start", "end")):
        if event == "start":
            if capture_depth > 0:
                capture_depth += 1
            elif local_name(element.tag) == element_type:
                capture_depth = 1
            continue

        if capture_depth > 0:
            capture_depth -= 1
            if capture_depth == 0:
                count += 1
                if random.randint(1, count) == 1:
                    selected = copy.deepcopy(element)
                element.clear()
            continue

        element.clear()

    if selected is None:
        raise ValueError(
            f"No {element_type} elements found in FEST file"
        )

    return selected


def main():
    parser = argparse.ArgumentParser(
        description="Print a random element from a FEST XML file"
    )
    parser.add_argument("fest_file", help="Path to the FEST XML file")
    parser.add_argument("element_type", choices=SUPPORTED_TYPES)
    args = parser.parse_args()

    ET.register_namespace("", "http://www.kith.no/xmlstds/eresept/forskrivning/2014-12-01")

    try:
        element = pick_random_element(args.fest_file, args.element_type)
    except (OSError, ET.ParseError, ValueError) as error:
        parser.error(str(error))

    print(ET.tostring(element, encoding="unicode", xml_declaration=False))


if __name__ == "__main__":
    main()
