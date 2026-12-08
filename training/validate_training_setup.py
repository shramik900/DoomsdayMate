#!/usr/bin/env python3
"""Validate the pinned DLS dataset manifest and Android label taxonomy."""
from __future__ import annotations

import json
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parent
SOURCES = ROOT / "roboflow_sources.json"
DATA_YAML = ROOT / "data.yaml"
ANDROID_LABELS = REPO / "native/app/src/main/assets/models/dls_icons_labels.txt"

def fail(message: str) -> None:
    raise SystemExit(f"VALIDATION FAILED: {message}")

def main() -> None:
    sources = json.loads(SOURCES.read_text(encoding="utf-8"))
    if len(sources) != 6:
        fail(f"expected 6 pinned Roboflow sources, found {len(sources)}")
    expected_total = sum(int(item["count"]) for item in sources)
    if expected_total != 1320:
        fail(f"expected 1320 listed source images, found {expected_total}")

    names = yaml.safe_load(DATA_YAML.read_text(encoding="utf-8"))["names"]
    if isinstance(names, dict):
        names = [names[i] for i in sorted(names)]
    names = [str(x) for x in names]
    if len(names) != 62 or len(set(names)) != len(names):
        fail(f"expected 62 unique training classes, found {len(names)}")
    android = [line.strip() for line in ANDROID_LABELS.read_text(encoding="utf-8").splitlines() if line.strip()]
    if names != android:
        fail("training/data.yaml class order differs from Android dls_icons_labels.txt")

    for item in sources:
        required = ("source_id", "name", "workspace", "project", "version", "count", "license", "url", "classes")
        missing = [key for key in required if key not in item or item[key] in (None, "", [])]
        if missing:
            fail(f"{item.get('name', 'unnamed source')} missing fields: {', '.join(missing)}")
        unknown = sorted(set(item["classes"]) - set(names))
        if unknown:
            fail(f"{item['name']} contains classes absent from taxonomy: {unknown}")

    print(f"OK: {len(sources)} pinned sources, {expected_total} listed images, {len(names)} matching classes.")
    print("Note: listed image count is not a downloaded/unique-file count.")

if __name__ == "__main__":
    main()
