# External Doomsday bot research

This document tracks publicly discoverable Doomsday: Last Survivors helper projects as
research references. It is not an endorsement and does not imply permission to copy,
redistribute, scrape private communities, or reuse their screenshots or code.

## Projects reviewed

| Project | Public reference | What is useful to study | Visual-material limitation |
|---|---|---|---|
| Project Clickable | https://screenflow.click/ | Screenshot-based image search, wait-for-image states, branching, repeat logic, logs, and multi-window execution. Public documentation describes OpenCV matching and screenshot capture. | Its website screenshots primarily show the bot editor/dashboard. A public demonstration video can be a research reference for game-screen states, but does not grant image redistribution rights. |
| pyDLS / DlsMulti | https://boosty.to/iggsergo | A known Doomsday bot project; useful as a lead for community workflows and historical task coverage. | Public project page points to a Telegram community. No public source repository or reusable image license was verified during this review. Do not assume code or image access. |
| DLS Farm | https://dls.farm/ | Public descriptions cover resource gathering, training, construction, research, alliance tasks, and multi-account management. | Public site/dashboard images are bot interface examples, not necessarily game UI templates. |
| LASTBOT | https://lastbot.farm/ | Public product material describes alliance support and cloud automation workflows. | Product pages are not a licensed library of game screenshots. |
| Doomsday Farm Bot | https://doomsdayfarmbot.pages.dev/ | Public page lists farming, Bounty Ground, troop healing, alliance gifts, and a Screen Guardian concept. It labels its program UI screenshots as version 1.0.3. | These are bot application screenshots, not automatically reusable game-screen templates. Permission remains unverified. |
| Fbots | https://fbots.org/doomsday-last-survivors-bot | Public feature descriptions and demo material can help identify common repetitive tasks and the way operators monitor runs. | Marketing images and dashboard data must not be treated as verified game facts or reusable game UI templates. |

## Findings relevant to DoomsdayMate

1. The most transferable idea is not a competitor's image collection; it is the observe → recognize → verify → log cycle.
2. Project Clickable publicly documents screenshot matching, wait states, branches, and execution logs. Its public changelog also describes repeated confirmations to reduce false disappearance detections.
3. Several services advertise automation for resource gathering, training, healing, alliance gifts, construction, research, and event workflows. These are candidate knowledge topics, not proof that a particular action is safe or supported by the current game version.
4. Bot dashboard screenshots must be separated from actual Doomsday game screenshots. They can inspire our own diagnostics UI but cannot identify in-game objects.
5. No competitor screenshots are copied into the app by this research pass.

## Next evidence collection steps

- Capture permitted in-game screenshots from a real game session for each screen and game version.
- Use public bot videos only to identify candidate screen states; record video URL, date, timestamp, and the game version if it can be established.
- Ask the respective author for permission before packaging any third-party screenshots or templates.
- Add each cleared image to the visual template catalog with a SHA-256 hash and review status.
- Test each template against multiple screen resolutions and against visually similar but incorrect screens.
- Keep all external bot-derived observations unverified until checked against official game information or reproducible in-game observations.


## User's own DoomsdayMate bots and project

These are first-party project assets and must be considered alongside external bots:

| Project | Reference | Role in this research |
|---|---|---|
| DoomsdayMate Android app | https://github.com/shramik900/DoomsdayMate/tree/native-kotlin-rebuild | The product being built. Its existing OCR, image matching, screen classification, and visual-template catalog are the implementation baseline. Do not treat its own screens as independent evidence about game facts. |
| DoomsdayMateArchiveBot | https://t.me/DoomsdayMateArchiveBot | User-created Telegram archive bot, added by the user to a private channel for collecting game materials. Treat archived posts, screenshots, and links as candidate source material; each item still needs provenance, version tagging, permission review, and factual verification. |

The Telegram archive bot is not automatically connected to this Android app or to this repository.
No private channel contents are assumed to have been read or imported. A future authorized
export/import should preserve message date, channel/source identity, original URL where
available, attached media hash, and game version if known. Private content must remain
private unless the user explicitly authorizes its use elsewhere.

The Android app's own screenshots, logs, and OCR outputs are useful for regression testing
and debugging, but they are observations from the user's environment, not independent
confirmation of game mechanics.
