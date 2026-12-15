# Panelume roadmap

Panelume is an ad-free Android reader for manhwa, manga, manhua, webtoons and comics. The work below focuses on getting into a chapter quickly, reading offline and returning to the same spot.

## Available now — 0.2.9

- Continuous vertical reading with bookmarks and a Continue Reading card.
- Pinch-to-zoom, double-tap reset, and panning; the 0.2.6 hotfix separates the stable base image cache from detail rendering.
- Offline chapters and support for local PDF, CBZ and ZIP files.
- Reading time by chapter and day, plus English and Russian interfaces.
- Empty-library search/import actions, last search, known alternate titles, per-source progress and retry, chapter preparation controls.
- Stable APK download filename and release SHA-256 checksums.

[Download the latest signed APK](https://github.com/Lephiziel/panelume/releases/latest/download/Panelume.apk) · [What changed](CHANGELOG.md)

## 0.2.7 shipped — reliability and progress export

- Synthetic offline catalogue fixtures, queue recovery and bookmark tests.
- Local timing of first visible panel (local, cached, network); collect actual pilot samples before choosing streaming work.
- Read-only JSON progress export; files are excluded. Restore and merge remain a separate gated task.

## 0.2.8 shipped — conservative progress import

- Validate version 1 exports, preview matches/skips, merge only identical chapter files already present. Existing valid bookmarks are retained; per-day time and read state use max for idempotent imports. No chapter or settings replacement.
- Clean-install reconstruction, offline-file transfer, settings import and device testing remain open.

## 0.2.9 shipped — offline storage overview

- Report chapter archive sizes and missing or empty files by series. No deletion, repair, or full archive validation yet.
- Record device and pilot scenarios in [testing/pilot.md](docs/testing/pilot.md); no device results claimed.

## 0.2.10 preview — portable library ZIP

- Export metadata and registered chapter archives/covers; restore only into an empty database, with strict ZIP paths, bounded extraction and SHA-256 verification before inserting rows.
- Repeated restore refuses to modify the populated library. Existing JSON merge remains available.
- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.2.10): 17 regression tests passed on synthetic fixtures. Latest stable remains 0.2.9. Full physical-device restore with real CBZ/PDF, preferences transfer, and safe removal of offline files while retaining progress remain open.

## 0.2.11 preview — optional settings transfer

- Preview and individually opt in to restoring language, download-network policy and last search from existing v1 library ZIPs.
- Validate known fields strictly; ignore missing, unknown or invalid fields. No settings are changed if library restoration fails. Never transfer setup completion, diagnostic metrics or pending jobs.
- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.2.11): 20 regression tests passed. Keep the latest stable release at 0.2.9 until physical-device clean-install recovery is verified. Next: separate offline availability from reading metadata before enabling file removal.

## 0.2.12 preview — free offline space without losing progress

- Separate registered chapter metadata from actual archive presence without a schema migration.
- Explicit single-chapter eviction for catalogue downloads; local imports are excluded. Reopen through the current catalogue and retain chapter ID, reading history and bookmark on same-page-count replacement.
- ZIP backups keep metadata and covers of unavailable online chapters; old complete v1 ZIPs still import. ZIPs with omitted archives require the new reader.
- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.2.12): 24 regression tests passed. Real-device eviction, restore and re-download checks remain outstanding. Same page count does not prove identical content. Latest stable remains 0.2.9. Next: storage management and first-panel performance.

## 0.2.13 preview — storage management

- Select catalogue downloads by series, sorted by archive size, with completed-only filter enabled by default, selection preview and explicit confirmation.
- Remove only confirmed file identities; skip changed entries, reject active readers/downloads, protect local imports and report partial results.
- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.2.13): 26 regression tests passed. Real-device storage and recovery testing remains open. Latest stable remains 0.2.9. Next: first-panel performance and pilot measurements before streaming.

## 0.3.0 preview — opening performance

- Hash completed online chapter ZIP bytes while writing, including the central directory, rather than reopening the whole file for a separate SHA-256 pass. Keep archive/image inspection and durable sync.
- Show last and median successful first-panel latency over up to 20 samples per opening type, local to the device and scoped to this build. No speedup is claimed before measured comparisons.
- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.0): 29 regression tests passed. Latest stable remains 0.2.9. Next: collect paired baseline/candidate measurements and live catalogue checks; evaluate bounded prefetch or streaming only after identifying bottlenecks. Device recovery and upgrade gates remain open.

## 0.3.1 preview — bounded offline tile prefetch

- Prefetch at most two upcoming base-resolution tiles after the current viewport is rendered, only while idle, focused and not zoomed.
- Keep speculative art in a separate 4 MiB cache; promote only on visibility. One decode in flight, retry speculative failures on demand, discard stale geometry results.
- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.1): 33 regression tests passed. No network prefetch or chapter streaming; real-device scroll smoothness and memory measurements remain open. Latest stable remains 0.2.9. Next: reduce chapter opening overhead and prioritize user-requested downloads.

## 0.3.2 preview — registered chapter page index

- Reuse page dimensions already inspected during import/download; lazily index older registered CBZ/PDF chapters on first successful open.
- Bounded, versioned, checksummed optional sidecar tied to registered archive hash, format, length, modification time and page count. Missing, invalid or stale entries fall back to full page inspection. ZIP entry enumeration and PDF page-count checks remain.
- Cache is not a replacement for content integrity verification; private archives are immutable under normal app operations. No DB or backup-format migration. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.2): 36 regression tests passed. Physical-device speed measurements remain open. Next: prioritize user-requested downloads.

## 0.3.3 preview — interactive download priority

- Yield an in-flight bulk transfer between images when a queued interactive request exists, retaining the bulk job and restarting its incomplete archive later.
- Promoting the current job preserves its progress and updates its network mode; never preempt another interactive transfer or a completed archive.
- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.3): 39 regression tests passed. No additional workers or schema migration. Partial archive reuse and real-device latency/bandwidth measurements remain open. Next: optional automatic preparation of the next chapter.

## 0.3.4 preview — optional next-chapter preparation

- Opt-in, off by default. After 75% of visible/contiguous reading, resolve exactly the next item in the current catalogue feed; never skip an external entry or guess when identity is ambiguous.
- Queue at most one new bulk job when the queue is idle and the configured network policy permits it. Do not retry failed jobs or restore intentionally evicted archives automatically.
- End card rechecks the saved successor and opens it directly when available; otherwise offer explicit download or the catalogue list. With no feed, label the next local entry as the next saved chapter.
- No DB or backup migration. Device-local opt-in is not restored from backups. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.4): 43 regression tests passed; the original signing certificate and application ID are preserved. Real-device navigation, network usage and latency remain unverified.

## 0.3.5 preview — retry-safe next-chapter preparation

- Retry transient catalogue/network failures after a cooldown; reuse the resolved successor instead of re-fetching the catalogue.
- If the user scrolls below the threshold, disables the option, loses eligibility, or the download queue is busy, do not enqueue; retry only when the reader becomes eligible again.
- Distinguish queued, already-present/failed/evicted, busy and invalid successor states. Never auto-retry failed or intentionally evicted chapters.
- No DB migration. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.5): 44 regression tests passed; the original signing certificate and application ID are preserved. Real-device metered/unmetered transitions and queue contention remain to be tested.

## 0.3.6 preview — quick chapter navigation from the reader

- Add a chapter-list shortcut to the reader toolbar for catalogue-backed chapters. Reuse the existing catalogue screen and return to the same series.
- Clear the current reader from the activity stack before showing the catalogue; if a catalogue is already present, refresh it with the same title rather than stacking readers/catalogues.
- Preserve the current bookmark before leaving. Manual/imported chapters keep their existing toolbar unchanged. No DB or backup migration. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.6): 45 regression tests passed; the original signing certificate and application ID are preserved.

## Android runtime validation — merged

- Add an API 35 emulator workflow and instrumented regression tests for real CBZ/PDF rendering, portable library restore, damaged archive rejection, and bookmark/statistics persistence. No release version or production database changes.
- Three native runtime tests passed on API 35 in [CI](https://github.com/Lephiziel/panelume/actions/runs/46121440214). Queue recovery and cancellation coverage merged. Physical-device and signed-upgrade validation remain separate.

## 0.3.7 preview — device QA fixes

- Fix next-chapter preparation/navigation and duplicate Atsumaru chapter numbers following the OnePlus 10 Pro report (10/11 manual scenarios passed on 0.3.6).
- Preserve existing chapter identity where possible; no destructive migration. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.7) published from source commit `2584fd581cdfe254a17ed90cb72bc7baf449c2a7`. Build and API 28/35 runtime CI passed; original certificate and v2/v3 signatures verified. Physical retest remains pending. Stable remains 0.2.9.

## Cross-version runtime recovery — merged

- Extend emulator coverage to Android 9 and Android 15, using generated real CBZ archives for eviction, portable restore and same-layout re-download. Verify changed page counts are refused without losing history, and local imports remain protected.
- Four native tests passed on each of Android 9 and Android 15 in [CI](https://github.com/Lephiziel/panelume/actions/runs/46125984894). Physical-device clean-install and signed-upgrade validation remain open.

## Opening-speed instrumentation — merged

- Scope timing windows by installed versionCode/versionName; separate total online wait from reader initialization/rendering, and allow voluntary sharing of anonymous aggregate measurements. No streaming implementation or speedup claim without comparable pilot data.

## Release signing input — merged

- Separate unsigned release input from CI debug APK; record checked-out source SHA and input checksum. Reject any public APK with a non-original signing certificate or mismatched package/version. Original-key signing and preview publication succeeded for 0.3.7; the published APK digest matches the locally signed APK. Physical signed-upgrade validation remains open. Portable Java signer export is now available from CI.

## Next-chapter handoff — merged

- Reuse the catalogue screen for explicit successor requests and preserve the incoming request through recreation. Open the exact already-downloaded chapter without waiting for a live feed; never substitute another chapter. Resolve navigation at the visible end before completion, independently of automatic download permission.
- Include catalogue waiting in redirected online opening samples; no speedup claimed without pilot results. Build and runtime checks passed; physical navigation retest pending.

## Atsumaru translation choices — merged

- Retain all distinct release IDs in one numbered chapter row and offer an explicit translation picker with team name (or public group ID if unavailable) and per-release availability. Prefer the current team for subsequent chapters when no existing release identity takes priority. Never overwrite another release's bookmarks or archive. Bulk download uses one representative per number. Build and runtime checks passed.
- Investigate [My Life as a Loser 2 chapter 3](https://github.com/Lephiziel/panelume/issues/34) separately; live failure cause and retest are outstanding.

## Preferred translation team — merged

- Store an optional per-title device-local scanlation group ID. Choose the group on the catalogue screen; bulk downloads and next-chapter navigation prefer it when available. Exact current/pending IDs take priority, unavailable groups fall back to the automatic representative, and existing downloads are not rewritten or cancelled. No database or backup migration. Build and API 28/35 runtime CI passed.

## 0.3.8 preview

- Package merged next-chapter handoff, grouped translation chooser and persistent team preference. VersionCode 24. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.8) published from f703c878e8c52d6627013146ee0ded737438be84; original certificate and release asset digest verified. Physical retest remains pending. Do not mark the reported chapter 3 download failure resolved without device evidence.

## Download failure diagnostics — merged

- Preserve the existing download retry/access policy while recording bounded stage, page index and HTTP/error codes in a new additive SQLite v3 column. The failed-job menu offers voluntary sharing of the release identifier and codes; never includes image URLs, paths, exception text or credentials. Migration and regression tests passed on main; Issue #34 still requires actual evidence.

## 0.3.9 preview — migration gate

- Add native runtime tests on API 28/35 for frozen v1 and v2 database schemas, including real archive, bookmark, reading time, legacy queue recovery and diagnostic persistence after reopening. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.9) published from source commit `ff3660c5f35bab10c012195fdef9a5bf77edc3a3`. Build and API 28/35 runtime CI passed, including legacy migration fixtures. Original certificate, APK v2/v3 and both published APK hashes verified. Physical signed upgrade remains pending; do not promote stable yet.

## Chapter metadata integrity — merged

- Reject incomplete or contradictory Atsumaru page metadata rather than registering a silently truncated archive. Preserve existing explicit page ordering and unnumbered feed ordering; identical repeated index/image entries remain deduplicated. Add direct translation choice and diagnostic sharing from a failed chapter opening. Build and runtime CI passed on main a42d8cffe925239bf982e432cd577738f62286b4. These synthetic regressions do not establish the live cause of issue #34.

## 0.3.10 preview — published

- [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.10) published on 2026-12-06 from source `1bd8b3b69e0ed2a0e180e363d5e2748be577c908`, versionCode 26. Includes integrity fixes, cross-source recovery and both experimental native adapters. Build and API 28/35 runtime CI passed; both public APK assets have SHA-256 `ebc92bd52027afee35b5ce25aaa0ff347dc90eb793ca7e44f374c2e5ad13b756`. Physical signed upgrade and live adapter validation remain open; stable remains 0.2.9.

## Cross-source chapter recovery — merged

- Offer a user-initiated alternative search from failed catalogue opening and chapter long press. Search the existing comic providers in parallel (bounded workers), match exact normalized titles and chapter labels, never silently merge release identities or download automatically. WEBTOON uses visible episode labels rather than its internal sequence ID.
- Add browser-only publisher searches for Tapas, Tappytoon, Manta and Lezhin Comics; these are not native download adapters and respect official access rules. Independently verified official WEBTOON My Life as a Loser 2 episode 3 is available at episode_no=4; the original Atsumaru failure remains unconfirmed.

## Native source expansion — merged adapters

- MangaKatana and MangaBall join the native catalogue and existing download path. Include both in alternative discovery and check registry membership in tests. Live catalogue/feed/page availability remains unverified; see [validation checklist](docs/testing/additional-sources.md). Never conflate browser publisher searches with native integrations.

## Atsumaru vertical chapter order — released

- Owner reported scrambled panels starting from chapter 19 while the website displays correctly (2026-12-07). The old parser reorders the array by optional numeric metadata and drops duplicate indices. The current public reader integration in Keiyoushi enumerates array positions instead: https://github.com/keiyoushi/extensions-source/tree/main/src/en/atsumaru. Preserve API sequence without executing scripts or modifying image content. Validate with synthetic parser and Android archive/tile fixtures. Existing archives must be refreshed explicitly. The signed 0.3.11 preview passed main build/runtime/publication checks; on 2026-12-15 the owner reported that the chapters are now fine. This confirms the reported display symptom is resolved for the owner, not all other live-provider or upgrade cases.

## Discovery source controls — merged

- Add a persistent, device-local enabled-source selection for catalogue and alternative discovery. Default all providers enabled; require at least one. Disabling a discovery provider does not unregister it or alter its saved titles, download queue, next-chapter navigation or archives. New providers remain enabled by default. Test preference recovery and alternative search filtering. No DB or portable backup migration.

## 0.3.12 preview candidate

- Package the merged discovery-source selection with versionCode 28. Verify exact main CI and original signing certificate before publication. Source-selection UI and other physical tests remain outstanding.

## Priorities

| Stage | What readers can expect us to work on |
| :-- | :-- |
| **Now** | P0: re-test next-chapter preparation, Atsumaru translation selection and saved progress on 0.3.11; extend physical-device coverage beyond the initial OnePlus 10 Pro checks, especially signed upgrades, offline reading and interrupted downloads. |
| **Next** | Collect pilot first-panel latency, live catalogue availability and next-chapter preparation results. Decide whether online streaming is justified only after measuring the current download-to-first-panel path. |
| **After that** | Complete physical-device verification of portable library restore (0.2.10–0.2.11 previews) and offline storage eviction/restore (0.2.12–0.2.13 previews); fix any recovery regressions before promoting a newer stable release. |
| **Exploring** | A right-to-left page mode for manga, faster online chapter opening and better ways to move between chapters. |

Timing depends on testing and reader feedback. If you try Panelume, tell us where you got stuck or what would make you use it again. [Reader feedback](https://github.com/Lephiziel/panelume/issues/1) · [Report a bug or suggest a feature](https://github.com/Lephiziel/panelume/issues/new/choose)
