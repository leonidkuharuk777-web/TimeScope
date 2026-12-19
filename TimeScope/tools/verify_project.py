#!/usr/bin/env python3
"""Offline structural checks for TimeScope; does not replace an Android build/device test."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
checks = []

def check(name, condition, detail=""):
    checks.append((name, bool(condition), detail))

manifest_path = ROOT / "app/src/main/AndroidManifest.xml"
manifest = ET.parse(manifest_path).getroot()
android = "{http://schemas.android.com/apk/res/android}"
permissions = [p.attrib.get(android + "name", "") for p in manifest.findall("uses-permission")]
check("Usage access permission declared", "android.permission.PACKAGE_USAGE_STATS" in permissions)
check("No internet permission", "android.permission.INTERNET" not in permissions)
app = manifest.find("application")
check("Application label", app is not None and app.attrib.get(android + "label") == "TimeScope")

for xml in (ROOT / "app/src/main/res/values/styles.xml", ROOT / "app/src/main/res/drawable/ic_launcher.xml"):
    ET.parse(xml)
    check(f"Valid XML: {xml.name}", True)

main = (ROOT / "app/src/main/java/com/timescope/app/MainActivity.java").read_text()
repo = (ROOT / "app/src/main/java/com/timescope/app/UsageDataRepository.java").read_text()
detail = (ROOT / "app/src/main/java/com/timescope/app/AppDetailActivity.java").read_text()
checks_needed = {
    "Usage access settings intent": "ACTION_USAGE_ACCESS_SETTINGS" in main,
    "Six range presets": all(x in (ROOT / "app/src/main/java/com/timescope/app/UsageRange.java").read_text() for x in ["TODAY", "WEEK", "MONTH", "QUARTER", "YEAR", "ALL"]),
    "System yearly history query": "INTERVAL_YEARLY" in repo and "start = 0L" in repo,
    "App search": "addTextChangedListener" in main,
    "Sort modes": all(x in main for x in ["По времени", "По названию", "Недавние"]),
    "CSV export": "ACTION_CREATE_DOCUMENT" in main and "text/csv" in main,
    "Customizable themes": all(x in main for x in ["dark", "light", "system"]),
    "Accent palette": all(x in main for x in ["violet", "blue", "coral", "lime"]),
    "Per-app details": "Доля от общего времени" in detail and "Последняя активность" in detail,
    "No external network dependency": "INTERNET" not in manifest_path.read_text(),
}
for name, result in checks_needed.items():
    check(name, result)

# Guard against accidentally adding a blank activity or TODO placeholder.
java_files = list((ROOT / "app/src/main/java").rglob("*.java"))
check("Java source files present", len(java_files) >= 6, f"{len(java_files)} files")
for path in java_files:
    source = path.read_text()
    check(f"Package declaration: {path.name}", source.startswith("package com.timescope.app;"))
    check(f"Balanced braces: {path.name}", source.count("{") == source.count("}"))

failed = [item for item in checks if not item[1]]
for name, ok, detail in checks:
    print(("PASS" if ok else "FAIL") + "  " + name + (f" — {detail}" if detail else ""))
print(f"\n{len(checks)-len(failed)}/{len(checks)} checks passed")
if failed:
    sys.exit(1)
