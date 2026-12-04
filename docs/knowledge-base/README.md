# DoomsdayMate Knowledge Base — v1

This layer is independent of Compose/UI and game-control code. The Kotlin domain model lives in
`native/app/src/main/java/com/doomsdaymate/nativeapp/knowledge`.

## Data contract

A knowledge record is a **claim**, not an unqualified fact. Every claim stores:
- stable ID, subject, predicate and value;
- exact game version and language;
- source IDs, publication date (if known), and last checked timestamp;
- review status and reviewer notes.

Every source stores its URL, title, publisher, language, type, publication/access dates and an
`evidenceGroup`. Copies, mirrors and reposts from the same original source must share an
evidence group and count as one independent source.

Conflicts link two or more claim IDs, explain the disagreement, and retain a resolution history.
Never overwrite an old claim to hide a change: add a replacement claim and mark the old one
OUTDATED with a reason in the audit history.

## Review statuses

- `UNREVIEWED`: imported, not evaluated.
- `PARTIALLY_CONFIRMED`: at least one source exists, but evidence is insufficient.
- `VERIFIED`: a primary source (official publisher or reproducible in-game test) plus at least
  one independent evidence group supports the claim, with no open conflict.
- `DISPUTED`: at least one unresolved conflict exists.
- `OUTDATED`: the claim belongs to an older game version or has been superseded.
- `REJECTED`: evidence shows the claim is false or unreliable; retain it for auditability.

The initial auditor is deliberately conservative. It only returns VERIFIED when the linked
sources include a primary source and at least two distinct evidence groups in total, and no
open conflict. Human review is still required before publication.

## Answer policy

Only VERIFIED claims may be stated as facts. Other statuses must be presented with a clear
qualification (or withheld when the answer could mislead). If sources disagree, show both
claims, their versions and sources; do not choose one silently. Never combine data from
different game versions without labeling the difference.

## Storage, audit and imports

The Android module now includes a Room database backed by SQLite:
`doomsday_knowledge.db`. The persistence layer is isolated from Compose and game-control code.

Tables:
- `knowledge_sources`: source identity and provenance metadata.
- `knowledge_claim_revisions`: append-only claim snapshots, unique by claim ID and revision.
- `claim_source_links`: normalized claim-to-source relationships.
- `claim_conflicts`: disagreement metadata.
- `knowledge_audit_log`: append-only import and claim/conflict events.
- `source_import_batches`: source version, SHA-256 fingerprint, import time and item count.
 
`KnowledgeRepository.importPackage` accepts a typed, already-parsed import package and writes
its contents in one database transaction. A repeated source ID + source version + identical fingerprint is skipped. Reusing a source version with different content is rejected; the importer requires a new source version instead of silently discarding changed data. Reusing an existing conflict ID is also rejected so an older disagreement cannot be silently overwritten.
A later source version can add a new claim revision; prior revisions remain available through
`claimHistory`. Import events and version/fingerprint metadata are retained for audit.

KnowledgeFileImporter adds bounded, offline file parsing:
- JSON schema version 1 includes source metadata, source version, claims and optional conflicts.
- CSV uses a caller-supplied source and the exact header `id,subject,predicate,value,gameVersion,language,publishedAt,checkedAt,notes`.
- Input is UTF-8, limited to 1 MiB and 5,000 claims. Malformed UTF-8, unknown JSON fields, duplicate claim IDs, malformed dates, invalid references and non-HTTPS source URLs are rejected.
- CSV supports quoted fields, escaped double quotes and quoted line breaks; malformed quote placement is rejected. No URL is fetched and no network request is made.
- Every parsed/imported claim is forced to `UNREVIEWED`, even if an input attempts to label it VERIFIED.
- The importer creates a SHA-256 content fingerprint. Re-importing the same source ID + source version is idempotent. The Android CSV picker derives a stable source ID from the source URL and publisher, so choosing the same CSV source/version again is detected as a duplicate.

The Android About screen now exposes system document-picker actions for JSON and CSV. JSON contains its own source metadata; CSV asks the user for source metadata before opening the picker. File reading, parsing and the Room transaction run on the IO dispatcher. Import results and errors are shown in the UI. The typed repository remains responsible for the single database transaction. No cloud sync or game-control action is wired to this repository.

Example templates are in `docs/knowledge-base/examples/`. They contain illustrative placeholder data only, not verified Doomsday: Last Survivors facts.

Automated tests cover JSON/CSV validation, file-size limits, Room persistence, duplicate imports, append-only revisions, audit entries and invalid source references.

Room schema export is configured under `native/app/schemas`; database schema changes must
increment the Room database version and include a migration rather than silently discarding data.

## Suggested record lifecycle

`IMPORTED -> UNREVIEWED -> PARTIALLY_CONFIRMED / VERIFIED / DISPUTED`

A new game release may move a claim to `OUTDATED`; a documented correction may move it to
`REJECTED`. Preserve prior states and timestamps in the audit log.
