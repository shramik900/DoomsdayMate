# Visual template catalog

DoomsdayMate uses version-aware visual templates as one signal for screen recognition.
OCR text is useful for reading labels, but it is not proof that a screen or a button
has been identified. A template match must be combined with independent anchors and
a fresh capture before any later action policy can consider a screen verified.

## Template record

Each template record stores:

- stable `templateId` and `screenId`;
- human-readable object label, semantic `objectClass`, and relative asset path under `visual-templates/`;
- exact Doomsday: Last Survivors game version and optional locale;
- source kind, source name, HTTPS source URL, and source version/date;
- SHA-256 of the exact image bytes;
- permission status and review status;
- minimum visual-match confidence.

The Kotlin model and validation rules live in
`native/app/src/main/java/com/doomsdaymate/nativeapp/vision/VisualTemplateCatalog.kt`.

## Visual object classes

Every runtime template must be assigned one explicit class: `UI_ICON`, `RESOURCE_ICON`, `BUILDING`, `CHARACTER`, `HERO_PORTRAIT`, `MAP_MARKER`, `BUTTON`, `EVENT_BADGE`, or `SCREEN_PANEL`. `UNKNOWN` is documentation-only and is rejected for recognition. This separates visually similar but semantically different objects and makes later class-specific matching and QA possible.

## Sources, including other bots

Openly published screenshots or visual references from other Doomsday bots can be
collected as research leads. Record the bot/project name, public source URL, version
or capture date, and hash. Do not assume that a public image is free to redistribute.

- `REFERENCE_ONLY`: may be documented for research, but is not packaged or used by
  the app's runtime recognizer.
- `UNKNOWN` or `RESTRICTED`: never package or use as a runtime template.
- `REDISTRIBUTION_ALLOWED`: runtime use is still blocked until the record is reviewed.

A third-party bot image is eligible for runtime recognition only when explicit
redistribution permission is recorded and the template has passed review. If permission
is unclear, keep only its public reference and independently recreate or capture a
permitted template instead.

## Version handling

Do not silently reuse a template across game versions. Add a separate record for each
version in which the appearance is confirmed. If a screen changed after an update,
mark the old template as version-specific and add a new one. Unknown game versions
must not be treated as current.

## Review checklist

1. Confirm that the source is reachable over HTTPS and is the stated project/source.
2. Confirm the exact game version or mark it unknown outside the runtime catalog.
3. Confirm rights to package the image; a public URL alone is not permission.
4. Compute SHA-256 from the exact image file.
5. Review that the image depicts the stated object and screen.
6. Test it against screenshots from the same game version and different devices/scales.
7. Keep at least two distinct screen anchors; one match must never prove the screen.
8. Record false positives and remove or lower-confidence templates that match unrelated screens.

## Current implementation boundary

The catalog model and validation tests are in place. This does **not** mean that a
library of third-party bot images has already been collected, licensed, or integrated.
The current screen analyzer performs OCR and contains an OpenCV template-matching
primitive; the reviewed, versioned image library and end-to-end screen-object
localization still need to be built and tested on real game captures.

No gameplay action is triggered by importing or matching a template.
