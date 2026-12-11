# DLS real-game screenshot source candidates

Research date: 2026-12-09
Repository branch: `native-kotlin-rebuild`

This is a provenance/research index, **not an approved training dataset**. Do not copy any image or video frame into `raw/images` until the individual asset's reuse and machine-learning/training permissions have been verified and recorded.

## Direct game screenshot candidates

| Asset | Source | What it shows / possible use | Rights and status |
|---|---|---|---|
| Google Play screenshot A | https://play-lh.googleusercontent.com/60cB69QAqAyT7dzUnfMJphfs1LnwUyVu6kEEcrUxS5In_oM0kBTlNJVfIlp7j6g788ORbPT1AaInWzpHiGuuRQ=w526-h296 | Official store image; appears to be a Dune collaboration promotional scene, not a clean in-game UI capture. | IGG/store asset; no training reuse permission verified. Reference only. |
| Google Play screenshot B | https://play-lh.googleusercontent.com/OQz6DwQYJMGer88IKptv-YdVxARg_cCuKAo1TwhAuU4cRSVj2eoP47orAxCkmz34871l4egvdjtx9EkshgzmaQ=w526-h296 | Shelter / world presentation candidate; image includes promotional text. | IGG/store asset; no training reuse permission verified. Reference only. |
| Google Play screenshot C | https://play-lh.googleusercontent.com/2-FkuD3UO03vnaNresK7Itah0e7ah2i9EOz-Yzoqw22ZdH9-rTwkDoa5gfM00vp14Ci4jWtNf0RF-w6nTVA0=w526-h296 | Official store screenshot candidate; inspect before use. | IGG/store asset; no training reuse permission verified. Reference only. |
| Google Play screenshot D | https://play-lh.googleusercontent.com/076WKgcUW83FHtYl0kI-6ZE2VoXPKI76pwMnH2BbjGg71zzW4z_Y-LVVK_dfyCq-d4UPrxwC45R_5ZnzCiwBzQ=w526-h296 | Official store screenshot candidate; inspect before use. | IGG/store asset; no training reuse permission verified. Reference only. |
| Google Play screenshot E | https://play-lh.googleusercontent.com/V9FC4jcfqApRAB9ZL-yqEEigyEYa32bN9BaFcPL7RPYMpwmKg7-XaKP0BhFeKh_AKKqS0olletA41-5UPK8S=w526-h296 | Official store screenshot candidate; inspect before use. | IGG/store asset; no training reuse permission verified. Reference only. |
| Google Play screenshot F | https://play-lh.googleusercontent.com/dhCbp4R0cqNTTYis8jxVA71avI5vnbg4fOPTxFFIT0UBRO6OPsBNXJ3H4c6cp-C1qJ9pX5gP5NY24XSR4El4Ag=w526-h296 | Shelter customization / build scene with UI; useful for broad UI reference, not the three missing classes. | IGG/store asset; no training reuse permission verified. Reference only. |

Store page: https://play.google.com/store/apps/details?id=com.igg.android.doomsdaylastsurvivors

## Gameplay video leads

| Source | Relevance | Rights and status |
|---|---|---|
| https://www.youtube.com/watch?v=X0JvOzhz1yA | Community short titled “Doomsday last survivors auto healing”; promising lead for locating a healing screen/state. Search result description contains healing-related game terms, but actual frame content has not been verified. | Creator-owned video; no frame extraction or training permission verified. Contact creator / obtain permission first. |
| https://www.youtube.com/watch?v=-Qj3h7EPKDA | General mobile gameplay walkthrough; may help identify authentic UI screens and labels. | Creator-owned video; no frame extraction or training permission verified. |
| https://www.youtube.com/@doomsdaylastsurvivors | Official game channel; authentic gameplay/video reference. | IGG-owned material; no ML-training permission verified. |

## Community image sources

- Screenshot category: https://doomsday-last-survivors.fandom.com/wiki/Category:Screenshots
- Image index: https://doomsday-last-survivors.fandom.com/wiki/Category:Images

Fandom states community content is CC BY-SA unless otherwise noted. This is not a blanket license for every embedded file: inspect the file page, author, source, and per-file license before reuse. Record attribution and share-alike obligations for every approved image.

## Missing-class acquisition plan

| Class | Online lead found | Current decision |
|---|---|---|
| `healing` | Community auto-healing video above; Roboflow public source previously advertised the class but the downloaded merged labels had no instances. | Candidate only; need inspect frames and verify permission, or capture in-game. |
| `text_input` | Official store and general walkthrough sources exist, but no verified frame of the exact text-entry UI was found. | No approved image; capture actual in-game chat/search/input screen. |
| `war_shooter_up` | General game footage and store assets exist, but no verified frame with this exact icon/state was found. | No approved image; capture the relevant upgrade screen in-game. |

## Required record for every approved image

Store a copy only after permission/license is confirmed. Record:
- original URL and access date;
- creator/rightsholder and exact license or written permission;
- attribution text and any share-alike requirement;
- SHA-256;
- capture context and game version;
- annotation file and class IDs;
- whether the image contains personal/player identifiers (blur or exclude them).

Do not treat promotional artwork, ads, collab art, thumbnails, or UI mockups as detector training screenshots. Do not fabricate missing UI states or annotate an unrelated icon as one of the three target classes.


## Additional targeted community leads (found 2026-12-09)

| Source | Relevant evidence | Rights and status |
|---|---|---|
| https://www.youtube.com/watch?v=ald-sRnXUuM | Community video explicitly titled “Doomsday last survivors free healing”; better targeted lead than generic gameplay. The page description alone does not confirm a usable frame or the exact UI class. | Creator-owned video; request permission before extracting frames or training. |
| https://doomsday-last-survivors.fandom.com/wiki/Category:Talent_images | Community wiki lists talent-tree image files including “Ranged Squad talents.png”, “Attack talents.png”, “Skills talents.png” and “Support talents.png”. Possible reference for identifying the game's ranged/shooter upgrade UI, not yet confirmed as the exact `war_shooter_up` class. | Wiki says community content is CC BY-SA unless otherwise noted. Verify each file's author, source, and individual license; attribute and comply with share-alike. |
| https://doomsday-last-survivors.fandom.com/wiki/Ranged_Squad | Documents actual ranged-squad talent tree and its ATK/DEF/HP/speed upgrades. Useful to identify the correct target state before annotation. | Page text is CC BY-SA unless otherwise noted; images need per-file license review. |
| https://doomsday-last-survivors.fandom.com/wiki/Angela | Documents Angela's healing skills (“Medical Attention”, “Field Surgery”, “Morphine Doses”). A good reference to identify what the healing UI should depict. | Page text is CC BY-SA unless otherwise noted; images need per-file license review. |
| https://doomsday-last-survivors.fandom.com/wiki/Liam_McFadden | Documents “First Aid Operations” and the healing factor for lightly wounded squads. | Page text is CC BY-SA unless otherwise noted; images need per-file license review. |
| https://doomsdayguides.blogspot.com/ | Community guide pages include game UI images and tutorials such as alliance, auto-rally, and hero guides. Individual image rights are not established by the page. | Candidate source only; obtain creator permission or verify individual licenses. |

The two healing videos are leads for manual review, not proof that the frames contain the desired detector bounding box. The wiki pages help identify the correct feature but do not replace current-version in-game captures.

## Current acquisition result

No image has been imported into the training dataset yet. Online sources found so far either have unverified rights (official store / YouTube / community blog) or require per-file license and attribution checks (Fandom). The only defensible next step for training data is to obtain explicit permission for selected creator material or capture the missing screens directly in the user's own game session.


## Raw Roboflow audit result (workflow run 48189536041)

The diagnostic artifact was successfully preserved even though the coverage gate failed. It confirms the three target labels are present in the source taxonomy but have **zero annotated boxes** in the downloaded raw labels:

| Target class | Source advertising the class | Raw boxes | Related labels that do have boxes |
|---|---|---:|---|
| `healing` | RF-006 / Doomsday v8 | 0 | `button_heal`: 131; `button_deep_heal`: 50; `finish_heal`: 140; `start_heal`: 44; `base_heal`: 59 |
| `text_input` | RF-006 / Doomsday v8 | 0 | `input_box`: 699; `search_input_box`: 27 |
| `war_shooter_up` | RF-004 / BUILD v15 | 0 | `war_shooter`: 48; other upgrade labels: `war_fighter_up`: 19; `war_rider_up`: 20; `war_vehicle_up`: 30 |

This points to missing annotations / taxonomy mismatch in the published source exports, not a split bug: the zero counts were measured before train/validation/test splitting. Do not silently relabel `input_box` as `text_input` or `war_shooter` as `war_shooter_up`; verify the intended object definition visually first.

Diagnostic artifact: GitHub Actions run https://github.com/shramik900/DoomsdayMate/actions/runs/48189536041 (artifact `dlsmate-source-coverage-diagnostic`).


## Further source review (2026-12-09)

| Source | New findings | Dataset decision |
|---|---|---|
| https://doomsday.quest/talents/ | Talent Planner describes talent-tree values and states that its data comes from in-game screens. The fetched page exposed no direct image assets. It is useful for understanding upgrade categories and the vocabulary around ranged-squad talents. | Reference only; no screenshot file was available to license or annotate. |
| https://doomsday.quest/scanner/ | Site advertises a hero screenshot scanner. The landing page links to the scanner, but the fetched public page did not expose a reusable screenshot dataset or direct image links. | No training images obtained. Do not scrape user-uploaded screenshots or private user data. |
| https://www.youtube.com/watch?v=M20Hl1ZzMCY | “Best Auto Healing Guide | Doomsday Last Survivors” by ArmouRedGG, published 2024-07-26; description explicitly discusses hospital and troop auto-healing. Strong lead for locating authentic healing UI. | Creator-owned video; request explicit permission for frame extraction and ML training. |
| https://www.youtube.com/watch?v=HtET5zi8cYg | “Auto Healing Guide | Troops Always Battle Ready” by ArmouRedGG, published 2024-05-30. Another focused healing walkthrough. | Creator-owned video; request explicit permission before frame extraction/training. |
| https://www.reddit.com/r/DoomsdayLastSurvivors/comments/1y20qgd/i_made_a_free_guide_site_for_doomsday_last/ | Site author reports that some talent-plan data came from in-game screenshots contributed by a community member. This confirms a potential route to ask for permission from the contributor, but does not grant rights to the images. | Contact author/contributor and obtain written permission plus original image files and attribution terms. |

### Updated status

- Healing: two additional targeted auto-healing video leads found; no licensed frames obtained.
- Upgrade UI: the Talent Planner provides stronger semantic reference for ranged-squad talents, but no direct screenshot asset was exposed.
- Text input: no new verified screenshot source found; still requires a genuine in-game text-entry capture or a creator-provided image with explicit permission.
- No new image files were added to the dataset, and no annotations were fabricated.


## Text-entry and troop-upgrade leads (2026-12-09, second pass)

| Source | Relevant evidence | Dataset decision |
|---|---|---|
| https://www.youtube.com/watch?v=UYohHTtSsuM | Fen Gaming beginner guide (2023-01-27); description explicitly says it covers chat and translation messages, changing name and profile picture, and other tabs. This is a targeted lead for the real chat/text-entry UI. | Creator-owned video; no frame extraction or ML-training permission verified. Ask creator first. |
| https://www.youtube.com/watch?v=kB8weEGzGYk | ArmouRedGG Top Commander Day 4 guide (2025-01-02); description says it demonstrates vehicle upgrades, talent-tree essentials and squad setup. | Creator-owned video; no frame extraction or ML-training permission verified. Ask creator first. |
| https://doomsday-last-survivors.fandom.com/wiki/Overall | Wiki documents the Overall talent tree, including Ranged Attack and Ranged HP nodes. Helps distinguish ranged troop talent concepts from the war_shooter_up detector label. | Reference text only; not a screenshot and not a substitute for visual class verification. |
| https://www.reddit.com/r/DoomsdayLastSurvivors/comments/1lue8nv | Community discussion explains that text messages in Bounty Ground are selected through the on-screen emoji/text menu and commander-profile settings. This narrows the screen state to capture. | Text evidence only; no reusable screenshot asset or training permission. |

No new image files were acquired. These are targeted creator/community leads; the detector still needs actual screenshots and per-asset permission before annotation/training.

## Japanese Gamerch direct screenshot review (2026-12-09)

The Japanese Gamerch troop-training guide was opened and its embedded image links were followed to the original CDN PNG files. These are verified direct image assets from real game UI, not search thumbnails:

| Direct image | Observed screen / useful reference | Rights and dataset decision |
|---|---|---|
| https://cdn.gamerch.com/contents/wiki/4289/entry/4kyN6Uy0.png | Hospital treatment screen: wounded squads, progress bars, remaining capacity, timer, instant-heal and speed-up controls. Relevant visual reference for the healing workflow. | Gamerch explicitly prohibits unauthorized use/reposting of its data and images and displays ©2023 IGG. Do not copy into training data without written permission from the relevant rights holder. |
| https://cdn.gamerch.com/contents/wiki/4289/entry/IRaBtCUV.png | Infantry squad upgrade screen: before/after troop cards, resource costs, progress slider, quantity, upgrade and instant-complete controls. | Same restriction; reference only pending written permission. |
| https://cdn.gamerch.com/contents/wiki/4289/entry/TcobK2Ck.png | Infantry training screen: troop rank selector, troop character render, training progress, quantity, costs and speed-up. | Same restriction; reference only pending written permission. |
| https://cdn.gamerch.com/contents/wiki/4289/entry/eAz5DpFC.png | Military technology research tree with connected upgrade nodes and troop-related nodes. | Same restriction; reference only pending written permission. |
| https://cdn.gamerch.com/contents/wiki/4289/entry/2aH7hLkV.png | Squad composition screen with hero portraits, troop rows, quantity sliders and ready button. | Same restriction; reference only pending written permission. |
| https://cdn.gamerch.com/contents/wiki/4289/entry/Xee0Be5v.png | Shelter/world map screen with buildings, level-up markers and mission/task overlay. | Same restriction; reference only pending written permission. |

Source article: https://gamerch.com/doomsday/758309

The article identifies its author/editor and gives a rights notice stating that the site independently creates/edits its content and that unauthorized reuse/reposting of its data and images is prohibited. It also shows an IGG rights credit. The CDN URLs are therefore recorded only as provenance and visual references. None of these files has been downloaded into the dataset, annotated, or used for training.

### Class mapping caution

- The hospital screenshot is a useful workflow reference, but it is not automatically a valid healing detector example: the exact target bounding box/class definition must match the label spec.
- The squad-upgrade screenshot is a useful upgrade-flow reference, but the visible troop type is infantry, not proof of the war_shooter_up class. Do not relabel it as shooter.
- The squad composition and research screens do not show the exact text_input UI; the missing class remains unsourced.
- The Japanese guide is dated 2026-11-16 and may not reflect every current UI variant or language.

### Result of this pass

Six direct original image URLs have been verified and visually inspected. They improve the visual specification for healing and troop upgrade states, but zero images are approved for ML training because the source explicitly restricts unauthorized reuse. The three raw-source coverage gaps remain open until permission-cleared screenshots or fresh in-game captures are obtained.

## Current-version and Korean community leads (2026-12-09, third pass)

| Source | What was verified | Use / rights status |
|---|---|---|
| https://play.google.com/store/apps/details?id=com.igg.android.doomsdaylastsurvivors | Google Play release notes for v1.63.0 (Nov 18, 2026) say Hospital Auto-Heal was added: commanders can configure resources and Speedups to automatically heal wounded troops; Quick Training in Barracks was also improved. | Official current-version behavior reference. Store screenshots are not automatically licensed for ML training. Re-capture the current UI in-game or obtain written permission from IGG. |
| https://apps.apple.com/cy/app/doomsday-ls-x-dune-part-3/id1552206075 | App Store release notes independently confirm the Hospital Auto-Heal and Quick Training changes in v1.63.0. | Cross-platform confirmation of the new workflow; not a training image source. |
| https://gall.dcinside.com/mgallery/board/view/?id=igg&no=7580&page=1 | Korean community post (2026-10-28) by shana** includes two original attachments: Screenshot_20261028_130345_HealBotLite.png and Screenshot_20261028_130449_Doomsday.png. The post describes an Android treatment program and DLS farming service. | Candidate for understanding third-party healing automation and possibly the adjacent game UI. The first attachment is a bot UI, not a game screen. The second is described as a Doomsday screenshot but needs direct visual inspection. Creator permission is not verified; do not train on either file. |
| https://gall.dcinside.com/mgallery/board/view/?id=igg&no=6692&t=cv | Korean community post (2026-09-23) lists two original attachments named Screenshot_20260923-122539_Doomsday.jpg and Screenshot_20260923-122628_Doomsday.jpg, with a troop-creation context. | Potential troop training/upgrade UI; exact contents require inspection and author permission. Reference lead only. |
| https://gall.dcinside.com/mgallery/board/view/?id=igg&no=6703&t=cv | Korean community post (2026-09-23) lists two original attachments named Screenshot_20260923_164057_Doomsday.jpg and Screenshot_20260923_164221_Doomsday.jpg, in an arena defense-squad setup discussion. | Potential squad-selection UI; not proof of `war_shooter_up`. Author permission required. |
| https://doomsday.quest/events/ | Current event guide references Hospital Auto Heal and says it uses configured resources and Speedups to heal wounded troops automatically. | Useful current feature description; page states it draws from official notices, in-game event screens and published guides. No reusable training image file was exposed. |
| https://doomsday.quest/talents/ | Talent Planner lists current Ranged Squad talent effects, including Ranged ATK, skill damage and targeted-shot upgrades, with values sourced from in-game screens. | Strong semantic reference for ranged-upgrade states, but no direct image file or training license. |

### Updated class interpretation

- `healing`: the game now has a distinct Hospital Auto-Heal flow in v1.63.0. The label specification must decide whether `healing` means the hospital screen, the auto-heal control, an active healing state, or an individual heal button. These are visually different objects and should not be mixed into one bounding-box class without an explicit definition.
- `text_input`: still no verified permitted native-game text-entry screenshot. The existing Korean posts are not a confirmed source for this target.
- `war_shooter_up`: ranged-squad talent information is now better documented, but no inspected source confirms a screenshot of the exact target icon/state. Infantry upgrade images must not be used as shooter examples.

### Download / inspection outcome

The DCInside page exposes direct attachment download links in its HTML, but the file host did not return usable image bytes through the current download route. Therefore the two attachments are catalogued as leads only; no local files, labels, or training examples were created. Ask the poster for original files and written ML-training permission, or capture the screens directly from the user's own game session.

### Next acquisition priority

1. Ask IGG whether current in-game screenshots may be used for non-commercial ML model training; official support address listed on Google Play: help.doomsday.android@igg.com.
2. Contact the DCInside poster shana** for the original game screenshot (not the HealBotLite interface) and explicit training permission.
3. Capture the current v1.63.0 Hospital Auto-Heal screen, chat/text-entry dialog, and ranged-squad upgrade screen directly in-game, with player IDs and chat content redacted.


## Doomsday Diary — additional Japanese original-screen leads (2026-12-10)

Source article: https://doomsday-diary.com/%E3%83%81%E3%83%A3%E3%83%97%E3%82%BF%E3%83%BC%E6%94%BB%E7%95%A511%EF%BC%88t2%E5%85%B5%E5%A3%AB%E3%81%AE%E8%A7%A3%E6%94%BE%E3%83%BB%E8%A8%93%E7%B7%B4%E3%83%BB%E3%82%A2%E3%83%83%E3%83%97%E3%82%B0/  
Canonical article URL: https://doomsday-diary.com/%E3%83%81%E3%83%A3%E3%83%97%E3%82%BF%E3%83%BC%E6%94%BB%E7%95%A511%EF%BC%88t2%E5%85%B5%E5%A3%AB%E3%81%AE%E8%A7%A3%E6%94%BE%E3%83%BB%E8%A8%93%E7%B7%B4%E3%83%BB%E3%82%A2%E3%83%83%E3%83%97%E3%82%B0/

The article is dated 2024-11-05 and describes the training/upgrade distinction. Its embedded original screenshots were opened from the source site:

| Direct image | Observed content | DLSMate decision |
|---|---|---|
| https://doomsday-diary.com/wp-content/uploads/2024/11/3F3A83A0-F975-4365-96A5-33154CA7DFA4_1_105_c-1024x472.jpeg | Cavalry/biker training screen with the generic upgrade control highlighted by the author. | Reference only. It is a rider/biker screen, not a ranged/shooter example. |
| https://doomsday-diary.com/wp-content/uploads/2024/11/9512997B-285F-4E82-9CA3-F7FF276DD6AE_1_105_c-1024x472.jpeg | Cavalry/biker upgrade preview with tier I → tier II counts and resource costs. | Reference only. It is not a positive example for `war_shooter_up`. |
| https://doomsday-diary.com/wp-content/uploads/2024/11/CC4314AD-B7BF-4F39-9D0C-5DB8E28C4852_1_102_o-1024x472.jpeg | Higher-tier biker selected in the cavalry training screen. | Reference only; wrong troop type for the missing shooter class. |
| https://doomsday-diary.com/wp-content/uploads/2024/11/FB27B744-36E9-4779-BDE6-EEB1B2FA849A_1_105_c-1-1024x472.jpeg | Military research unlock page for Advance Fighter. | Reference only; research unlock, not a troop-upgrade button. |
| https://doomsday-diary.com/wp-content/uploads/2024/11/29337DCF-5023-4ED0-86E8-F37491A5E4A1_1_105_c-1024x472.jpeg | Military research tree showing Advance Sniper among the four tier-II troop unlocks. | Semantic reference that the game has a distinct sniper/ranged troop branch; not a `war_shooter_up` training example. |

The page explicitly identifies its screenshots as the author's game captures and carries ©2024 Doomsday Diary. No ML-training license or reuse permission was found. Do not copy, crop, annotate, or train on these files without permission from the author. The screenshot host being directly accessible does not grant reuse rights.

### What this pass establishes

- A public, direct-source screenshot set now confirms the training-versus-upgrade screen structure and the presence of a separate sniper troop branch.
- The available upgrade screenshots show bikers/cavalry only. They must not be relabeled as `war_shooter_up`.
- The sniper image is a research-unlock tree, not the troop-upgrade state. It can guide terminology and screen navigation, but not the missing detector label.
- No new image has been downloaded into the dataset, no annotation has been created, and no training permission has been granted.
- `text_input` remains without a verified image lead. `healing` remains limited to older hospital-screen references plus the newer v1.63.0 Auto-Heal release-note description; an actual current-version capture is still needed.

### Permission target

Ask the site author (displayed as yoko11) for permission to use selected original game screenshots specifically for cropping, bounding-box annotation, ML training/evaluation, and distribution of a derived model. Ask separately for a current sniper/ranged upgrade screen and a current Hospital Auto-Heal screen if available. No message has been sent.


## Global search pass — healing video and chat-screen leads (2026-12-10)

This pass searched indexed English, Japanese, Korean, Russian and Chinese results. It produced useful visual-navigation leads, but did not produce any new permission-cleared training images.

| Source | Finding | Dataset decision |
|---|---|---|
| https://www.youtube.com/watch?v=d-_TEraLx7Q | DLS Aadi, “Doomsday Last Survivors Auto heal in android”, 2024-12-17. Description explicitly says to zoom out and center the Hospital, select wounded troops, start healing, and collect them; it also mentions entering troop counts. | Video is a creator's recorded gameplay/tutorial. No frame has been extracted or added. Ask creator for explicit permission to capture/extract frames for ML training and derived-model distribution. The description's mention of typing numbers is not proof of a native chat/text-input field. |
| https://www.youtube.com/watch?v=M20Hl1ZzMCY | ArmouRedGG, “Best Auto Healing Guide”, 2024-07-26. Older hospital auto-healing tutorial. | Additional healing workflow reference only. No frames extracted; creator permission still required. It predates the v1.63.0 Hospital Auto-Heal feature. |
| https://www.lelequstore.com/soft/38519.html | Search index exposes three images labelled “匿名聊天截图” (anonymous-chat screenshots) on a DLS app listing page. | Unverified third-party repost. The page could not be opened for provenance or rights inspection, and the images could not be verified as original game UI. Do not download, annotate, or train from this lead. Search for the original uploader/source instead. |
| https://doomsday-last-survivors.fandom.com/wiki/Category:Talent_images | The wiki's Talent images category lists “Ranged Squad talents.png”; category footer says community content is CC BY-SA unless otherwise noted. | Potentially reusable under CC BY-SA only after inspecting the exact file page, author, source and any file-specific exception. It is a talent-tree reference, not a Ranged Barracks troop-upgrade screenshot; it cannot fill `war_shooter_up`. The file page was not accessible in this pass. |
| https://doomsday-last-survivors.fandom.com/wiki/Ranged_Barracks | Confirms a separate Ranged Barracks building for training/upgrading ranged squads. | Navigation and class-semantics reference only. No suitable direct screenshot exposed. |

### Updated acquisition conclusions

- `healing`: there are now multiple public tutorials describing the older Hospital workflow, plus the official v1.63.0 Auto-Heal release note. None supplies a verified, permission-cleared current Auto-Heal screenshot. The current feature must be captured in-game or licensed directly.
- `text_input`: a search result claims anonymous-chat screenshots exist, but source provenance and image contents could not be verified. No valid training sample is available yet. Do not treat troop-count typing or bot-app input fields as the game's chat text-entry control.
- `war_shooter_up`: the separate Ranged Barracks is confirmed, and a Ranged Squad talent-tree image is listed by the community wiki. Neither is the missing troop-upgrade button/state. Need an actual Ranged Barracks upgrade screen showing the target.
- No new third-party file was downloaded, no frames were extracted, no labels were added, and no training permissions were granted.

### Practical next source requests

1. ArmouRedGG / DLS Aadi: request permission for specific video frames and/or original stills showing the Hospital UI; ask separately for current v1.63.0 Auto-Heal.
2. IGG support: ask for permission-cleared current screenshots of Hospital Auto-Heal, Alliance/World chat composer, and Ranged Barracks upgrade.
3. DLS players: request their own current-version captures of those three screens, with player names, IDs, alliance coordinates and private messages redacted. A screenshot supplied by a player still needs confirmation that they own it or may grant reuse permission.


## Additional visual leads found 2026-12-11

These are discovery leads only. They are **not approved training images** and must not be copied into `raw/images` until the individual owner/license permits ML training and the exact UI target is verified.

| Candidate | Direct image / page | Potential value | Decision |
|---|---|---|---|
| Hospital treatment scene | https://image.winudf.com/v2/image1/Y29tLmlnZy5hbmRyb2lkLmRvb21zZGF5bGFzdHN1cnZpdm9yc19zY3JlZW5faWRfNV8xNzc5ODA5OTk0XzA0Ng/screen-5.jpg?fakeurl=1&type=.jpg | Shows hospital beds and green healing markers; likely useful for locating the healing feature, but not necessarily the exact `healing` button/state. | Reference only; third-party store mirror, rights unverified. |
| Treatment-progress scene | https://img.utdstc.com/screen/2ee/85a/2ee85aa9b6e624adf50fd827c47cfb972056216b332ec69a5a2937f5370a6bdd%3A600 | Treatment progress overlay and hospital scene. | Reference only; source page is an app mirror, rights unverified. |
| Ranged hero / skill panel | https://blog-imgs-162.fc2.com/f/m/3/fm3junyou/20230324215609b04.jpg | Shows ranged hero and upgrade controls; may help identify the correct ranged/shooter upgrade context. | Reference only; Japanese guide image, exact `war_shooter_up` box not confirmed, rights unverified. |
| Weapon upgrade panel | https://assets.st-note.com/img/1738350757-KvWenFEzZbiwIa3xR2S45sVh.jpg?fit=bounds&height=2000&quality=85&width=2000 | Shows a weapon upgrade panel with troop firepower values; may help understand upgrade-screen variants. | Reference only; exact target class and rights unverified. |
| Chat / text-entry UI concept | https://mir-s3-cdn-cf.behance.net/project_modules/1400_webp/45cb43126598011.613093d88573b.jpg | Behance UI design showing chat text-entry field and message composer. | Design reference only; not a real in-game capture, do not train detector on it. |

Relevant pages for manual inspection:
- Auto-healing gameplay guide: https://www.youtube.com/watch?v=HtET5zi8cYg
- Auto-healing community short: https://www.youtube.com/watch?v=X0JvOzhz1yA
- Hero / squad guide with upgrade screenshots: https://mutekinoyururi.com/doomsday-beginner-guide/
- Official App Store update notes for Hospital and Auto Heal features: https://apps.apple.com/us/app/doomsday-last-survivors/id1552206075

### Coverage audit from workflow run 48189536041

The diagnostic artifact confirms the issue is in the downloaded source labels, before train/validation splitting:
- `healing` (canonical class 26): 0 boxes in 0 images; only advertised by RF-006.
- `text_input` (canonical class 51): 0 boxes in 0 images; only advertised by RF-006.
- `war_shooter_up` (canonical class 58): 0 boxes in 0 images; advertised by RF-004.

All six Roboflow exports were downloaded (1,320 listed image paths across sources), but the three target classes have no surviving annotations in the merged raw labels. This is not a split-stratification problem. Next diagnostic must inspect the pinned source exports' actual `data.yaml` class names and per-image label files before changing mappings. Do not relabel unrelated panels or fabricate samples to pass the gate.
