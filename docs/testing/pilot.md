# Reader pilot and release checks

No physical-device or reader results are claimed by this checklist. Record actual observations; a passing compile or Robolectric fixture is not a substitute for them.

## Before inviting readers

- Use a disposable device or emulator profile; do not uninstall a reader's existing copy.
- Use the official signed APK and verify its published SHA-256. For upgrade tests start from a compatible released version.
- Use original or openly licensed comic panels and a small CBZ/PDF. Record exact device model, Android version, APK tag, network conditions, time and outcome.
- Do not collect titles, history, or identifying information from participants unless they separately consent.

## Five repeatable checks

| ID | Steps | Pass condition |
| --- | --- | --- |
| U1 | Install the previous signed release; import a CBZ and PDF, download an available chapter, scroll mid-panel, read one chapter, record daily time. Install the candidate over it. | Library, files, poster, bookmark, completed state and daily time remain. Any loss blocks stable release. |
| R1 | Open a long vertical chapter; cross 1.25x repeatedly, pan, double tap, rotate, close and reopen. | No visible flicker or jumps during pinch; progress remains near the expected position; no accidental completion. |
| D1 | Queue two chapters; interrupt network or stop the process; restart with permitted Wi-Fi, retry and cancel another job. | No phantom ready chapters or duplicates; completed downloads remain readable offline. |
| B1 | Export JSON; re-import twice; try an invalid/truncated copy and a copy whose chapter file is absent. | Preview agrees with actual matches; valid bookmarks stay; time does not double; invalid file rejected; absent files skipped. Clean-install reconstruction is still outstanding. |
| T1 | Open the same local, cached and newly downloaded chapter on a fixed network and log first-panel latency; lock screen and resume across midnight. | Time to first panel is recorded by type; reading time excludes background/locked periods. Record measurements, not estimates. |

## Pilot record

Start with 10–15 volunteers. Observe five independent installation attempts and aim for at least four successful first readings. For the first ten launches with known outcomes, at least eight should reach a visible panel within a day before treating first-session work as validated. Use a fresh group to repeat if a gate fails.

| Date | APK | Device/Android | Scenario ID | Network | First-panel seconds | Outcome | Failure reason |
| --- | --- | --- | --- | --- | ---: | --- | --- |
| — | — | — | — | — | — | Not yet measured | — |

Do not infer installations from APK download counts. Revisit the streaming prototype only if repeated first-session delays are observed on comparable chapters and networks. Keep offline deletion disabled until reading metadata can survive file removal and restoration.

## Paired opening-performance experiment (0.3.0)

Compare 0.2.13 and 0.3.0 on separate disposable profiles with the same device, chapter, page count, network and source. Never downgrade a populated installation. Record at least 10 attempts per version and opening type, including failed attempts and bytes transferred. Alternate versions or use matching network conditions; distinguish cached, local and newly downloaded chapters. Report median latency for successful attempts, success fraction and range; do not infer a speedup from CI or combine different sources. The app shows a rolling median of up to 20 successful openings per type for 0.3.0; older last-only metrics are not included. No measurements yet.

## Tile prefetch comparison (0.3.1)

Compare 0.3.0 and 0.3.1 using identical long CBZ and PDF chapters on disposable profiles. Observe blank-tile time, frame timing, peak memory and scroll/zoom/rotation behavior during the same slow-scroll and fast-fling sequences. Test a malformed image and rapid direction changes. A single speculative decode can finish before a newly visible tile; no extra worker is created. Record actual results before claiming improved smoothness. No device results yet.

## Page index comparison (0.3.2)

Use a real long CBZ and PDF on disposable profiles. Compare 0.3.1 and 0.3.2, recording cold index miss and subsequent index hits separately; test imported and freshly downloaded files. Delete only the derived page-index sidecar in a test profile and verify opening still works and positions match. Repeat with a truncated sidecar and a restored ZIP backup (index absent). Record first-panel latency, page count, position and errors. No device measurements yet.

## Interactive priority (0.3.3)

On an unmetered network start a long bulk download and wait until at least one page has arrived. Tap another chapter: at the next safe image boundary, the bulk job must return to the queue with its partial archive removed, and the interactive chapter must start before any queued bulk job. After completion the original job may restart from page one. Tap the currently running bulk chapter in a separate run: it must continue without restarting or duplicating. Repeat with a metered network, bulk downloads disallowed, and an explicit chapter request; queued bulk jobs must stay blocked. Record wait time, bytes retransferred, failures and progress before and after restart. Also test cancellation, process death, offline use and bookmark retention. No physical-device results yet.

## Next chapter preparation (0.3.4)

The signed preview is published at [v0.3.4](https://github.com/Lephiziel/panelume/releases/tag/v0.3.4). CI reports 43 tests, with zero failures or skips; this is not a substitute for physical-device testing.

In a disposable profile, enable the new option, open a downloadable catalogue chapter, read contiguously past 75% and verify at most one following chapter is queued when idle. Repeat with the option off, metered network blocked, a paused queue, a failed job, a previously evicted successor, an external successor and the final chapter. Confirm no automatic duplicate or retry. Tap the end card after the download completes and verify the actual next chapter opens at its own saved position. Also test navigating away during catalogue lookup and process restart. Record actual wait time and network bytes. No device results yet.

## Retry-safe next chapter preparation (0.3.5)

The signed preview is published at [v0.3.5](https://github.com/Lephiziel/panelume/releases/tag/v0.3.5). CI reports 44 tests, with zero failures or skips; this is not a substitute for physical-device testing.

Enable preparation, pass 75%, then simulate a temporary catalogue failure and confirm a single retry after the cooldown. While the feed lookup is in flight, scroll back below 75%, disable the option, lose focus, or switch to a disallowed metered network; confirm no job is enqueued and that preparation can resume after the condition clears. Keep another foreground/background job queued and confirm the successor is retried only after the queue becomes idle without fetching the catalogue again. A failed successor job and an evicted successor must not be retried automatically. Check process death, repeated resume/focus events, cancellation, and duplicate protection. No physical-device results yet.

## Reader chapter navigator (0.3.6)

The signed preview is published at [v0.3.6](https://github.com/Lephiziel/panelume/releases/tag/v0.3.6). CI reports 45 tests, with zero failures or skips; this is not a substitute for physical-device testing.

Open a catalogue-backed chapter and tap the new chapters icon in the reader toolbar. Confirm the catalogue opens for the same series, the current reader is removed from the stack, and selecting another chapter opens at its own saved position. Repeat when the catalogue is already lower in the activity stack for the same and a different title, and when the reader was launched from Downloads rather than Catalog. Check manual/imported chapters show no shortcut, toolbar accessibility labels, back navigation, process recreation and bookmark retention. No physical-device results yet.

## Android emulator regression gate

Run `gradle :app:connectedDebugAndroidTest` on a disposable Android 15/API 35 emulator. The Android device regression workflow runs real native image/PDF decoding, portable ZIP restoration into a fresh isolated database, corrupt-backup rejection, and persistent bookmark/statistics checks with generated original fixtures. Inspect its instrumentation XML reports; a successful JVM test or build alone is insufficient. The workflow does not test the original release signing key, physical pinch gestures, live catalogues, or in-place upgrades from the previous signed stable APK. Physical-device and pilot gates remain separate. Never run these fixtures on a personal production library.

## Physical-device report — 2026-11-28, v0.3.6

Owner-reported on OnePlus 10 Pro, latest Android version installed (exact OS/build not recorded). Ten of eleven manual checks passed: in-place update, search/download, zoom/scroll, bookmark persistence, chapter-list navigation, interrupted download recovery, reading time, offline archive removal and re-download, backup export/JSON merge, and opening-speed screen. No numeric latency samples or clean-install ZIP restore results supplied. These are aggregate self-reported outcomes, not a fully logged multi-device experiment.

Two failures/observations: after enabling next-chapter preparation and reading Solo Leveling chapter 1, the end card offered the chapter list rather than the next chapter (source/network/queue state not confirmed); Atsumaru's Solo Leveling catalogue shows multiple copies of chapter numbers. Candidate changes: collapse repeated normalized numbers for Atsumaru while preserving explicitly requested/saved/queued identities; use visible scroll progress rather than contiguous page-count frontier for opt-in preparation; resolve navigation independently of bulk-download policy. Existing archive identities and completion rules are unchanged. Re-test both on the same device before release promotion.


## 0.3.7 candidate retest

Install only the original-certificate-signed candidate over 0.3.6. On Wi-Fi with an idle queue, enable next-chapter preparation, open an available Solo Leveling chapter and scroll beyond 75%; verify exactly one subsequent chapter is prepared. At the end, confirm the next chapter opens or is explicitly downloaded, not a duplicate chapter number. Repeat with preparation disabled (navigation should still resolve without speculative downloads). In Atsumaru, verify numeric order, one row per normalized number, existing downloads/positions and decimal chapters; do not delete duplicate archives to force a pass. Record source, exact Android build, network and observed results. No physical retest results yet.


## Cross-version runtime and offline recovery (candidate)

The runtime workflow now targets API 28 and 35. A new native test creates valid CBZ images, records progress, verifies active-reader protection, evicts a catalogue archive without deleting history, restores a portable ZIP into a fresh isolated database, rejects re-download with a changed page count, then registers a matching-layout replacement and renders it. Local imported chapters must remain available. Synthetic downloads do not test live sources, and the isolated database is not a signed APK upgrade. Inspect both emulator jobs before recording a pass.


## Opening-speed phase report (candidate)

Settings offers Share speed report with build, Android API and the last/median/count of up to 20 successful samples for local, cached, online total, online wait and online reader phases. The latter two partition successful online opening at reader onCreate; wait is not pure transfer time and includes queue/polling/navigation. No title, source, URL, history or device identifier is exported. Old hard-coded 0.3.6 samples are ignored; collect fresh samples. Compare fixed network and comparable chapters, record failed attempts separately, and do not infer streaming benefit from successful samples alone.


## Next-chapter handoff (candidate)

While the reader is open, prepare a successor if enabled. Verify end-of-chapter navigation when preparation completes during the handoff, including an offline catalogue with an already available exact archive, and repeated use of the chapter list/next chapter. A missing archive must still resolve the requested exact ID from a successful feed; no implicit skip or retry. Confirm Back returns to the catalogue rather than stacking readers. Repeat with preparation disabled: visible-end lookup may occur, but no speculative download. Redirected opening measurements now include time before catalogue resolution.


## Atsumaru translation picker (candidate)

Open a title with multiple releases of the same chapter number. Verify one row per number, the available translations in the picker, distinct release IDs and availability, and explicit retry via a different translation without deleting old progress. Check chapter 3 of My Life as a Loser 2 separately; record exact team/release and error if it fails. Test automatic next chapter with two teams and offline navigation with both versions already saved. Names may fall back to group IDs. No live success claim yet.

Also verify successor lookup when the current exact release is an alternative rather than the displayed representative; ambiguous identities must not trigger navigation.


## Preferred translation team (candidate)

Select a team in an Atsumaru catalogue, leave and reopen the title, and verify the preference persists. Check another title has its own setting. Verify the selected team is used for bulk download and the next chapter when offered; an absent group falls back to the automatic choice. Explicit chapter picker remains available; changing the preference must not cancel jobs, delete archives or change reading history. Reset to Automatic. Device-local preference is not part of portable backup.


## 0.3.9 upgrade candidate

The API 28/35 runtime suite now includes legacy v1/v2 schema fixtures with a real CBZ, bookmark and statistics, plus v2 interrupted and failed queue entries. These tests are not signed APK upgrades on a physical device. Retest the original signed upgrade on the user's existing library without uninstalling; verify translation selection and failed-job diagnostic sharing. Do not claim issue #34 fixed without actual chapter evidence.


## Chapter metadata integrity (merged, pending physical retest)

When a chapter fails, use the catalogue's translation chooser to select an alternative exact release, or share its diagnostic. No automatic substitution of another release. Fixtures cover missing images, conflicting indices, mixed numbered/unnumbered entries and exact duplicate entries. The live chapter 3 problem remains open pending evidence.

## 0.3.10 preview candidate

Install the signed preview over 0.3.9 without uninstalling. Check existing downloads and reading history, then retry the exact chapter 3 release; if it fails, choose another available translation or share the bounded diagnostic from the catalogue. Do not mark the original release fixed without a successful retest.


## Cross-source chapter recovery (candidate)

Fail an opening, then tap Find chapter in other sources; long press also works on chapter rows. Verify incremental source results, explicit selection and no automatic download, separate bookmarks, and cancellation on dismissal. My Life as a Loser 2 chapter 3 has an official WEBTOON browser link with episode_no=4 (premiere is episode 0); do not substitute the original series or episode_no=3. If a title exists but its chapter cannot be matched, show title-only results. Publisher search shortcuts open the browser and do not imply availability. Synthetic fixtures do not establish the live Atsumaru failure cause.

## Atsumaru order hotfix (0.3.11 candidate)

Install over 0.3.10. Retest a newly downloaded affected chapter (19 or later) against the same translation on the website. For previously downloaded chapters, use Offline storage to remove only affected archives, not the library record, and download again. The old order cannot be recovered from numbered archive filenames alone. The existing safeguard refuses to inherit a bookmark if the page count changed. Verify the chapter sequence, panel joins at image boundaries, reopening and progress; report exact title and release if the defect persists. Synthetic tests do not establish the live chapter response.


## Owner retest (2026-12-15)

The owner reports that chapters now display correctly after the 0.3.11 hotfix. Treat the reported scrambled-panel symptom as resolved for the owner; no additional claims about other releases, storage migrations or the specific chapter 3 download error.

## Discovery source controls (candidate)

Disable two providers in Search sources and rerun a query: only enabled providers should be requested and visible, with matching progress counts. Verify cancel leaves settings unchanged, All restores defaults, an empty selection is refused, settings persist across app restarts, and a disabled provider remains usable from an existing saved title. Check alternative discovery excludes disabled providers. No archive or history changes.

## 0.3.12 preview candidate

Install over 0.3.11 without uninstalling. Verify source controls, selection persistence, existing library access and alternative discovery. This candidate changes no database schema or saved archive order.
