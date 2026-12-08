# DLS Roboflow dataset intake

The source search found a directly relevant public set of DLS UI datasets under the Roboflow Universe workspace **AI bot**. The preview images visually match Doomsday: Last Survivors screens (shelter, resource HUD, hospital, world search and marches). Six pinned datasets are configured below, currently listing **1,320 images** in total. The counts are project/version listings, not a guarantee of unique frames.

## Pinned sources

| Dataset | Version | Images | License | Purpose |
|---|---:|---:|---|---|
| HARVEST | 23 | 357 | MIT | Resource HUD, resources, troop types |
| HEAL | 20 | 314 | CC BY 4.0 | Hospital/healing buttons |
| WORLD_SEARCH | 24 | 105 | CC BY 4.0 | World search, resource collection |
| BUILD | 15 | 319 | CC BY 4.0 | Shelter/building and upgrade controls |
| MARCHES | 3 | 158 | CC BY 4.0 | March, battle, flag and map markers |
| Doomsday (TestWorkspace) | 8 | 67 | CC BY 4.0 | Healing queue and troop controls |

Source register: `roboflow_sources.csv`; machine-readable pinned versions/classes: `roboflow_sources.json`.

## Download and prepare

1. Create a free Roboflow account and copy its API key from the account settings.
2. Set `ROBOFLOW_API_KEY` as an environment variable (never commit it). In GitHub Actions, add it as a repository Actions secret with that exact name.
3. From this directory run:

```bash
python -m pip install -r requirements.txt
python download_roboflow_sources.py
python prepare_dataset.py --raw raw --out dataset --classes 62
```

The downloader uses the Roboflow SDK to fetch the exact pinned versions in YOLOv8 format, remaps source class IDs into the canonical class order in `data.yaml`, deduplicates exact images by SHA-256, groups near-duplicates by perceptual difference hash, and writes source/hash manifests. The existing split script keeps each perceptual group in one split.

The generated `dataset/` directory is not committed to Git. Keep the two CSV manifests with the dataset artifact for attribution and traceability. The sources are licensed by their contributors under the terms shown on their project pages; preserve attribution and each dataset's license when redistributing. This does not grant rights to the underlying IGG game artwork beyond the dataset contributor's stated license. If redistribution rights for an individual image are disputed, remove that image.

## Quality gates

- These are annotated full-screen game captures, not a ready-made set of transparent PNG button templates.
- The oldest datasets are from 2024–2025; game UI may have changed. Validate all labels against current in-game captures.
- Check every source's class map and image quality before training.
- Check train/validation/test class balance and false positives.
- Do not use the test split for tuning.
- The Roboflow model/dataset named `Last Survivors 1.2` was excluded: its preview shows a different game UI and its labels do not match DLS.
- `DLS_Obs_Dect` was not merged: the project acronym and broad classes are insufficient proof that it is the same game.

No trained `dls_icons_yolo.tflite` is claimed until this merged dataset is downloaded, validated, trained, exported, and checked on held-out current-game screenshots.
