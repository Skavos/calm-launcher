"""Prints all visible texts of a uiautomator dump, one per line (for reviewing copy)."""
import sys
import xml.etree.ElementTree as ET

try:
    root = ET.parse(sys.argv[1]).getroot()
except ET.ParseError:
    sys.exit(0)
for node in root.iter("node"):
    for attr in ("text", "content-desc"):
        value = node.get(attr, "").strip()
        if value:
            print(f"  [{attr}] {value}")
