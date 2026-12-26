"""Prints the centre "x y" of the first UI node whose text or description matches.

Usage: find.py <ui.xml> <text> [exact|prefix|row]   (exit code 1 if nothing matches)
"row" is an exact match outside text fields: the search result, not the typed text.
"""
import re
import sys
import xml.etree.ElementTree as ET

path, wanted = sys.argv[1], sys.argv[2]
mode = sys.argv[3] if len(sys.argv) > 3 else "exact"
try:
    root = ET.parse(path).getroot()
except ET.ParseError:
    sys.exit(1)
for node in root.iter("node"):
    if mode == "row" and node.get("class") == "android.widget.EditText":
        continue
    for attr in ("text", "content-desc"):
        value = node.get(attr, "")
        if (mode in ("exact", "row") and value == wanted) or (mode == "prefix" and value.startswith(wanted)):
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds", "")))
            print((x1 + x2) // 2, (y1 + y2) // 2)
            sys.exit(0)
sys.exit(1)
