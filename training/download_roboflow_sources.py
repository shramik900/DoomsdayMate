#!/usr/bin/env python3
"""Download public DLS Roboflow datasets and merge their YOLOv8 labels.

Requires ROBOFLOW_API_KEY (Roboflow free account API key).
Downloads only the pinned public dataset versions listed in roboflow_sources.json.
Images are deduplicated by SHA-256; perceptually similar screenshots are grouped
by dHash so near-identical frames cannot leak across train/val/test splits.
"""
from __future__ import annotations

import csv
import hashlib
import json
import os
import shutil
from collections import defaultdict
from pathlib import Path

import yaml
from PIL import Image
from roboflow import Roboflow

ROOT = Path(__file__).resolve().parent
RAW = ROOT / "raw"
DOWNLOADS = ROOT / "roboflow_downloads"
SOURCES = json.loads((ROOT / "roboflow_sources.json").read_text(encoding="utf-8"))
CLASS_NAMES = sorted({name for source in SOURCES for name in source["classes"]})
CLASS_TO_ID = {name: index for index, name in enumerate(CLASS_NAMES)}
IMAGE_EXTS = {".jpg", ".jpeg", ".png", ".webp", ".bmp"}


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def dhash(path: Path) -> int:
    with Image.open(path) as image:
        pixels = list(image.convert("L").resize((9, 8)).getdata())
    value = 0
    for row in range(8):
        for col in range(8):
            value = (value << 1) | int(pixels[row * 9 + col] > pixels[row * 9 + col + 1])
    return value


def hamming(a: int, b: int) -> int:
    return (a ^ b).bit_count()


def load_names(data: dict) -> list[str]:
    names = data.get("names", [])
    if isinstance(names, dict):
        return [str(names[index]) for index in range(len(names))]
    return [str(name) for name in names]


def find_label(image_path: Path, dataset_root: Path) -> Path:
    parts = list(image_path.parts)
    try:
        index = parts.index("images")
        parts[index] = "labels"
        candidate = Path(*parts).with_suffix(".txt")
        if candidate.is_file():
            return candidate
    except ValueError:
        pass
    candidate = dataset_root / "labels" / image_path.with_suffix(".txt").name
    return candidate


def iter_images(dataset_root: Path, data: dict):
    for split in ("train", "valid", "val", "test"):
        entry = data.get(split)
        if not entry:
            continue
        path = Path(entry)
        path = path if path.is_absolute() else dataset_root / path
        if path.is_file():
            for line in path.read_text(encoding="utf-8").splitlines():
                candidate = Path(line.strip())
                yield candidate if candidate.is_absolute() else dataset_root / candidate
        elif path.is_dir():
            yield from sorted(p for p in path.rglob("*") if p.suffix.lower() in IMAGE_EXTS)


def main() -> None:
    api_key = os.environ.get("ROBOFLOW_API_KEY", "").strip()
    if not api_key:
        raise SystemExit("Set ROBOFLOW_API_KEY in the environment or GitHub Actions secret.")
    if RAW.exists():
        shutil.rmtree(RAW)
    if DOWNLOADS.exists():
        shutil.rmtree(DOWNLOADS)
    (RAW / "images").mkdir(parents=True)
    (RAW / "labels").mkdir(parents=True)
    DOWNLOADS.mkdir(parents=True)

    rf = Roboflow(api_key=api_key)
    merged: dict[str, dict] = {}
    manifest_rows = []

    for source in SOURCES:
        slug = source["project"]
        destination = DOWNLOADS / slug
        project = rf.workspace(source["workspace"]).project(source["project"])
        dataset = project.version(int(source["version"])).download("yolov8", location=str(destination))
        dataset_root = Path(dataset.location)
        config_path = dataset_root / "data.yaml"
        if not config_path.is_file():
            raise SystemExit(f"Roboflow export has no data.yaml: {config_path}")
        config = yaml.safe_load(config_path.read_text(encoding="utf-8"))
        source_names = load_names(config)
        allowed = set(source["classes"])
        unknown = set(source_names) - allowed
        if unknown:
            raise SystemExit(f"{source['name']}: unexpected class names: {sorted(unknown)}")

        image_count = 0
        for image_path in iter_images(dataset_root, config):
            if not image_path.is_file():
                continue
            image_hash = sha256(image_path)
            label_path = find_label(image_path, dataset_root)
            if image_hash not in merged:
                ext = image_path.suffix.lower() or ".jpg"
                image_name = f"{image_hash[:20]}{ext}"
                destination_image = RAW / "images" / image_name
                shutil.copy2(image_path, destination_image)
                merged[image_hash] = {"image": destination_image, "labels": set(), "sources": set(), "dhash": dhash(image_path)}
            record = merged[image_hash]
            record["sources"].add(source["source_id"])
            if label_path.is_file():
                for raw in label_path.read_text(encoding="utf-8").splitlines():
                    row = raw.strip().split()
                    if not row:
                        continue
                    source_class_id = int(row[0])
                    source_class = source_names[source_class_id]
                    canonical_id = CLASS_TO_ID[source_class]
                    record["labels"].add(" ".join([str(canonical_id), *row[1:]]))
            image_count += 1
        manifest_rows.append({
            "source_id": source["source_id"], "dataset": source["name"],
            "version": source["version"], "listed_images": source["count"],
            "downloaded_image_paths_seen": image_count, "license": source["license"],
            "source_url": source["url"]
        })
        print(f"{source['name']} v{source['version']}: processed {image_count} images")

    # Group exact and near-duplicate frames by perceptual dHash.
    hashes = list(merged.keys())
    parent = list(range(len(hashes)))
    def find(i):
        while parent[i] != i:
            parent[i] = parent[parent[i]]
            i = parent[i]
        return i
    def union(a, b):
        ra, rb = find(a), find(b)
        if ra != rb:
            parent[max(ra, rb)] = min(ra, rb)

    for i in range(len(hashes)):
        hi = merged[hashes[i]]["dhash"]
        for j in range(i + 1, len(hashes)):
            if hamming(hi, merged[hashes[j]]["dhash"]) <= 5:
                union(i, j)

    root_ids = [find(i) for i in range(len(hashes))]
    cluster_names = {root: f"grp{n:05d}" for n, root in enumerate(sorted(set(root_ids)))}
    manifest = []
    for i, image_hash in enumerate(hashes):
        record = merged[image_hash]
        group = cluster_names[find(i)]
        old_image = record["image"]
        new_image = RAW / "images" / f"{group}__{image_hash[:16]}{old_image.suffix.lower()}"
        if old_image != new_image:
            old_image.rename(new_image)
        label_path = RAW / "labels" / f"{new_image.stem}.txt"
        label_path.write_text("\n".join(sorted(record["labels"])) + ("\n" if record["labels"] else ""), encoding="utf-8")
        manifest.append({
            "filename": new_image.name, "sha256": image_hash, "dhash_group": group,
            "source_ids": ";".join(sorted(record["sources"])), "label_count": len(record["labels"])
        })

    with (ROOT / "roboflow_download_manifest.csv").open("w", newline="", encoding="utf-8") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(manifest[0].keys()) if manifest else ["filename"])
        writer.writeheader()
        writer.writerows(manifest)
    with (ROOT / "roboflow_source_downloads.csv").open("w", newline="", encoding="utf-8") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(manifest_rows[0].keys()))
        writer.writeheader()
        writer.writerows(manifest_rows)

    print(f"Unique images: {len(merged)}; perceptual groups: {len(set(root_ids))}")
    print("Next: python prepare_dataset.py --raw raw --out dataset --classes " + str(len(CLASS_NAMES)))


if __name__ == "__main__":
    main()
