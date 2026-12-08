#!/usr/bin/env python3
"""Check that the canonical YAML taxonomy matches the Android labels and sources."""
from pathlib import Path
import json
import yaml

root = Path(__file__).resolve().parent
config = yaml.safe_load((root / "data.yaml").read_text(encoding="utf-8"))
names = config["names"]
if isinstance(names, dict):
    ordered = [names[i] for i in range(len(names))]
else:
    ordered = list(names)
android = (root.parent / "native/app/src/main/assets/models/dls_icons_labels.txt").read_text(encoding="utf-8").splitlines()
sources = json.loads((root / "roboflow_sources.json").read_text(encoding="utf-8"))
assert ordered == android, "data.yaml and Android label order differ"
assert len(ordered) == len(set(ordered)), "duplicate class names"
assert sum(int(source["count"]) for source in sources) == 1320, "source image count changed; update documentation"
assert all(source["version"] > 0 and source["url"].startswith("https://") for source in sources)
print(f"OK: {len(ordered)} classes, {len(sources)} pinned sources, 1320 listed source images.")
