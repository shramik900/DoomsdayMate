#!/usr/bin/env python3
"""Diagnose target-class coverage in the merged Roboflow raw dataset.

Counts canonical YOLO boxes and records which pinned sources advertise each
class. Per-source observed counts are indicative when exact duplicate images
were merged, because merged labels are attributed to the union of source IDs.
"""
from __future__ import annotations

import argparse
import csv
import json
from collections import Counter, defaultdict
from pathlib import Path

TARGETS = ("healing", "text_input", "war_shooter_up")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", type=Path, default=Path("."))
    parser.add_argument("--registry", type=Path, default=Path("roboflow_sources.json"))
    parser.add_argument("--manifest", type=Path, default=Path("roboflow_download_manifest.csv"))
    parser.add_argument("--out", type=Path, default=Path("target_source_coverage.csv"))
    args = parser.parse_args()

    sources = json.loads((args.root / args.registry).read_text(encoding="utf-8"))
    class_names = sorted({name for source in sources for name in source["classes"]})
    class_to_id = {name: index for index, name in enumerate(class_names)}
    source_by_id = {source["source_id"]: source for source in sources}
    advertised = defaultdict(list)
    for source in sources:
        for name in source["classes"]:
            advertised[name].append(source["source_id"])

    source_images = defaultdict(set)
    manifest_path = args.root / args.manifest
    with manifest_path.open(newline="", encoding="utf-8") as stream:
        for row in csv.DictReader(stream):
            for source_id in filter(None, row.get("source_ids", "").split(";")):
                source_images[source_id].add(row["filename"])

    box_counts = Counter()
    image_counts = Counter()
    source_box_counts = Counter()
    source_class_images = defaultdict(set)
    labels_dir = args.root / "raw" / "labels"
    if not labels_dir.is_dir():
        raise SystemExit(f"Missing labels directory: {labels_dir}")

    for label_path in sorted(labels_dir.glob("*.txt")):
        filename = label_path.stem
        source_ids = [
            source_id for source_id, names in source_images.items()
            if any(name.rsplit(".", 1)[0] == filename for name in names)
        ]
        seen_in_image = set()
        for line_no, line in enumerate(label_path.read_text(encoding="utf-8").splitlines(), 1):
            fields = line.split()
            if not fields:
                continue
            if len(fields) != 5:
                raise SystemExit(f"{label_path}:{line_no}: expected 5 YOLO fields")
            try:
                class_id = int(fields[0])
            except ValueError as exc:
                raise SystemExit(f"{label_path}:{line_no}: invalid class id") from exc
            if not 0 <= class_id < len(class_names):
                raise SystemExit(f"{label_path}:{line_no}: class id {class_id} outside taxonomy")
            name = class_names[class_id]
            box_counts[name] += 1
            seen_in_image.add(name)
            for source_id in source_ids:
                source_box_counts[(source_id, name)] += 1
                source_class_images[(source_id, name)].add(filename)
        for name in seen_in_image:
            image_counts[name] += 1

    rows = []
    for name in class_names:
        rows.append({
            "class_name": name,
            "class_id": class_to_id[name],
            "boxes_total": box_counts[name],
            "images_total": image_counts[name],
            "advertised_source_ids": ";".join(advertised[name]),
            "observed_source_box_counts": ";".join(
                f"{sid}:{source_box_counts[(sid, name)]}"
                for sid in advertised[name]
            ),
        })
    output = args.root / args.out
    with output.open("w", newline="", encoding="utf-8") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)

    print("Target-class raw coverage:")
    missing = []
    for name in TARGETS:
        count = box_counts[name]
        images = image_counts[name]
        print(f"  {name}: {count} boxes in {images} images; advertised by {advertised[name]}")
        if count == 0:
            missing.append(name)
    print(f"Report: {output}")
    if missing:
        raise SystemExit("Missing target classes in raw labels: " + ", ".join(missing))
    print("All three target classes have raw examples. Continue with split and dataset audit.")


if __name__ == "__main__":
    main()
