# Changelog

## 0.3.12 (candidate; not yet released)

- Manage enabled catalogues from search; search and alternative discovery use the selected providers. All sources are enabled by default, selection persists locally, and at least one must remain enabled.
- Disabled discovery sources remain registered: existing downloads, library, reading progress and next-chapter navigation are unaffected. No database or portable backup migration.
- Version code 28. Source-selection fixtures and API 28/35 runtime checks passed on PR #49; release CI, signing and physical validation remain required.

## 0.3.11 (preview)

- Fix a reader-order mismatch in Atsumaru: respect the source's supplied `readChapter.pages` array instead of sorting or deduplicating by the optional `number` field. Preserve every position, validate images and retain the existing HTTPS allowlist.
- Regression fixtures cover shuffled/repeated/missing metadata and the CBZ-to-Android tile pipeline using synthetic colored vertical slices. The owner confirmed that the chapters now display correctly (2026-12-15).
- Existing downloaded archives retain their old byte order. Remove only the affected offline files using Offline storage, then download again after upgrading. Reading history stays; the existing changed-page-count guard remains in effect. Do not remove the whole library.
- Version code 27; no new DB migration. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.11) published from `9edf0090990f7e84785ed3e679ac89439e22a425`; main build/runtime and publication checks passed.

## 0.3.10 (preview)

- Reject missing or contradictory Atsumaru page metadata instead of silently saving incomplete chapters; retain deterministic page order and identical duplicate handling.
- Offer explicit translation alternatives and voluntary diagnostic sharing directly from a failed catalogue opening.
- Add experimental native MangaKatana and MangaBall adapters with search, chapter enumeration and ordered page retrieval. Preserve separate English releases in MangaBall. Live server validation is outstanding.
- Search matching titles and chapters across integrated sources on failure or long press, including the two new adapters. Publisher searches remain browser-only.
- Version code 26; no new database migration. Synthetic regression tests passed for the changes on main. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.10) published on 2026-12-06; build and API 28/35 runtime CI passed. Physical retest remains required. Issue #34 is not confirmed fixed.

## 0.3.9 (preview)

- Show bounded stage, page number and HTTP/error codes for failed downloads; optionally share the release identifier and diagnostic codes, without URLs or exception text.
- Add SQLite v3 diagnostic column; retain queue, archive identity and reading progress. Add native v1/v2 upgrade regression coverage with real CBZ rendering and persisted queue state.
- Version code 25. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.9) published after build and API 28/35 runtime CI passed. Original certificate, APK v2/v3 and published asset SHA-256 verified. Physical signed upgrade and issue #34 remain unverified.

## 0.3.8 (preview)

- Preserve explicit next-chapter handoff during catalogue recreation and open the exact cached release without waiting for the live feed.
- Group Atsumaru chapters by number while retaining individual translation releases; show team names or IDs and download availability in a picker.
- Remember the preferred translation team per title for bulk download and next-chapter navigation; fall back when unavailable. Exact current/pending IDs take priority. Existing archives and reading progress remain intact.
- No database or application ID change. [Signed preview](https://github.com/Lephiziel/panelume/releases/tag/v0.3.8) published; build, API 28/35 runtime CI and original certificate checks passed. Physical retest remains outstanding. Issue #34 (chapter 3 download) remains open; metadata requests from CI were refused with HTTP 403, not a confirmed chapter-specific failure.

## 0.3.7 (preview)

- Fix opt-in next-chapter preparation to use visible scroll progress and re-arm cooldown after pause/resume. Resolve next-chapter navigation independently of bulk-download preferences.
- Collapse duplicate Atsumaru chapter numbers, preferring explicit, saved and queued release identities. Existing archives and reading progress are not deleted or migrated.
- Add persistent queue and cancelled registration tests plus native Android 15 CBZ/PDF rendering and backup restore checks.
- Extend native runtime tests to Android 9 and Android 15, including eviction and portable restore.
- Add version-scoped opening speed diagnostics, split online waiting and rendering, and optional aggregate sharing.
- No database or application ID change. [Signed preview release](https://github.com/Lephiziel/panelume/releases/tag/v0.3.7) published after build and API 28/35 runtime CI passed. Original certificate, APK v2/v3 and published SHA-256 verified; physical retest remains pending.

## 0.3.6 (preview)

- Add a chapter-list shortcut to the reader toolbar for catalogue-backed chapters.
- Reuse an existing catalogue activity safely and avoid stacking reader/catalogue screens when navigating between chapters.
- Save the current reading position before leaving. No DB migration; reset per-build latency samples. [Preview release](https://github.com/Lephiziel/panelume/releases/tag/v0.3.6), 45 automated regression tests passed.

## 0.3.5 (preview)

- Retry transient catalogue/network failures after a cooldown.
- Reuse the resolved next chapter when the download queue is busy; retry once it becomes idle.
- Keep automatic retries away from failed, already downloaded or intentionally evicted chapters.
- No DB migration; reset per-build latency samples. [Preview release](https://github.com/Lephiziel/panelume/releases/tag/v0.3.5), 44 automated regression tests passed.

## 0.3.4 (preview)

- Optional preparation of one next catalogue chapter near the end of reading, off by default and governed by series download network policy.
- Avoid duplicate, failed or intentionally evicted chapters; do not wake a paused queue.
- Refresh the end-card successor, distinguish a saved chapter from a verified next catalogue entry, and offer the chapter list when needed.
- No schema migration; reset per-build latency samples. [Preview release](https://github.com/Lephiziel/panelume/releases/tag/v0.3.4), 43 automated regression tests passed.

## 0.3.3 (preview)

- Prioritize requested chapters over in-flight bulk downloads at image boundaries.
- Keep interrupted bulk jobs queued; incomplete archives are discarded and restarted later.
- Respect promotion of an already-running job without duplicating it or retaining stale bulk network restrictions.
- No schema migration; reset per-build latency samples.

## 0.3.2 (preview)

- Cache validated page dimensions locally to avoid repeated image-header/PDF-page scans on opening registered chapters.
- Reuse inspection results from imports and downloads; rebuild missing, invalid or stale indexes automatically.
- Preserve archive enumeration, page-count checks, rendering and existing backup formats. Reset per-build latency samples.

## 0.3.1 (preview)

- Bounded ahead-of-viewport tile prefetch while reading an already-open chapter.
- Separate 4 MiB speculative cache, foreground priority between tile jobs, no speculative work while pinching, scrolling by touch or flinging.
- Reset version-specific opening latency sample window. No database or backup migration.

## 0.3.0 (preview)

- Compute online CBZ SHA-256 during archive writing, avoiding a separate full-file read before inspection.
- Keep existing image/ZIP validation, size limits and disk sync before registration.
- Add local median and sample count for first-panel latency, separately for local, cached and online openings.
- No database or backup migration; real-world speedup and physical-device recovery remain unverified.

## 0.2.13 (preview)

- Manage offline archive space by series, largest first, with optional completed-only selection and explicit confirmation.
- Report actual archive bytes removed, skipped/changed entries and failures.
- Protect local imports, open reader files and active downloads; preserve reading metadata. No schema migration.

## 0.2.12 (preview)

- Remove a catalogue chapter download without removing its reading history, bookmark or cover.
- Redownload unavailable catalogue chapters under their existing database ID; reject a changed page count or format.
- Preserve missing catalogue chapter metadata in portable ZIP backups; older complete ZIP backups remain supported.
- No database migration. Real-device checks remain required.

## 0.2.11 (preview)

- Add individually selectable settings restoration from existing portable library ZIPs: language, download-network policy and last search.
- Keep all choices off by default, warn when mobile-data downloads would be enabled, and avoid submitting a restored search until the reader opens Search.
- Ignore invalid or unknown preferences; apply selected settings only after successful library recovery. No database or backup-format migration.

## 0.2.10 (preview)

- Add a local ZIP library backup with version-1 progress metadata, chapter archives and covers.
- Preview and restore into an empty library only, validate archive hashes and bounds, stage files before committing metadata, refuse duplicate restores.
- Preferences and pending download jobs remain excluded from restoration; real-device clean-install verification is required.

## 0.2.9

- Add a read-only offline storage overview with local chapter archive sizes and missing/empty file counts, grouped by series and source.
- Add isolated tests for missing, empty and present chapter archives; no deletion or data-schema change.
- Document repeatable device upgrade, reading, offline and pilot scenarios.

## 0.2.8

- Preview and merge v1 progress exports into existing identical chapter files without replacing valid bookmarks.
- Merge read status and daily reading time monotonically using max, avoiding duplicate imports.
- Skip missing/different content; no clean-install library reconstruction or chapter file import yet.

## 0.2.7

- Add offline regression fixtures for catalogues and queue recovery, and bookmark/export checks.
- Show local-only first-panel opening measurements in settings.
- Export library metadata, bookmarks, daily reading time and settings as JSON; no restore yet and no chapter files included.
- Keep database schema, application ID and existing chapter storage unchanged.

## 0.2.6

- Keep base image tiles stable while pinching and double-tapping; zoom no longer clears the displayed tile cache.
- Decode higher-resolution detail tiles after the gesture, using a separate bounded cache and retaining base images as a fallback.
- Keep the existing database, bookmark format, source IDs and Android package ID unchanged.
- Add tile-geometry and search-alias regression checks; real-device gesture and upgrade checks are still required.
- Empty library offers Find a title and Open a file; the last search is restored after restarting.
- Search shows completed source count and partial failures, with targeted retries and alternate-title fallback.
- Series pages offer direct chapter opening and visible preparation, retry and cancellation controls.

## 0.2.5

- Added pinch-to-zoom from 1× to 4×, double-tap zoom/reset and horizontal panning.
- Increased tile resolution while zoomed and preferred original-quality MangaDex pages for new downloads.
- Expanded MangaDex discovery to all original languages with English chapters.
- Added Internet Archive Comics, Pepper & Carrot and xkcd catalogues.
- Retained the Android application ID, original signing certificate, database schema and chapter storage format.

## 0.2.4

- Added Atsumaru as an additional English comic catalogue using its public JSON API.
- Improved discovery for My Life as a Loser / Loser Life and supported direct Weeb Central series URLs.
- Published an update APK signed with the original 0.2.3 release certificate, preserving Android app identity and existing local data.
- Kept the SQLite schema, reading position files, and existing source IDs unchanged.

## 0.2.3

- Restored the Panelume launcher name and reduced the symbol inside the icon.
- Preserved the application ID and signing identity of Panelume Next 0.2.2 for the distributed APK.

## 0.2.2

- Removed rendering seams between panels.
- Gave decimal chapter numbers room beside their titles.
- Cached series posters separately so they remain visible offline.
