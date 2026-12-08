# DLS visual source register

This directory separates **source discovery** from **asset approval**.

- `source-registry.csv`: websites/channels/code projects, their known terms and permitted research use.
- `png-candidate-register.csv`: individual candidate groups. Each real image must eventually receive its own record, direct file URL, exact SHA-256, game version, and rights decision.

## Status meanings

- `REFERENCE_ONLY`: research and taxonomy only; never copied into the APK or runtime template folder.
- `NOT_DOWNLOADED`: no local bytes exist, so SHA-256 must remain empty.
- `PENDING`: file-level license/permission review is incomplete.
- `APPROVED`: may be considered for training/runtime only after source, rights, integrity, and visual QA are all documented.

The wiki category pages state CC-BY-SA unless otherwise noted, but this is not a substitute for checking each image's file page, author, attribution, and any separate restrictions. Official IGG/social media is not automatically reusable. Public access is not permission to redistribute.

Never invent a checksum. Calculate SHA-256 from the exact downloaded file bytes and record the result. For user-provided screenshots, record the contributor's explicit permission and capture metadata.
