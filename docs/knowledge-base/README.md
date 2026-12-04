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

## Storage and migration

The current commit introduces the domain contract and deterministic auditor only. It does not
yet add a database, import pipeline, UI, cloud sync, or live source crawling. The next storage
step should implement a repository interface and SQLite/Room persistence with append-only
audit events. This separation keeps the knowledge layer usable by Android UI, tests and future
tools without depending on Compose.

## Suggested record lifecycle

`IMPORTED -> UNREVIEWED -> PARTIALLY_CONFIRMED / VERIFIED / DISPUTED`

A new game release may move a claim to `OUTDATED`; a documented correction may move it to
`REJECTED`. Preserve prior states and timestamps in the audit log.
