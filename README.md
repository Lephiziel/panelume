<p align="center">
  <img src="docs/hero.svg" width="1000" alt="Panelume — a native Android reader for vertical comics">
</p>

<h1 align="center">Panelume</h1>

<p align="center">
  <strong>Read manhwa, manga, manhua, webtoons and comics on Android.</strong><br>
  Scroll through a chapter and come back to the exact spot you left.
</p>

<p align="center">
  <a href="https://github.com/Lephiziel/panelume/releases/latest/download/Panelume.apk"><img src="https://img.shields.io/badge/Download_APK-0.2.9-F7AE72?style=for-the-badge&logo=android&logoColor=20211F" alt="Download Panelume 0.2.9 APK"></a>
</p>

<p align="center">
  <small>Latest preview: <a href="https://github.com/Lephiziel/panelume/releases/tag/v0.3.10">Panelume 0.3.10</a> (pre-release; stable download remains 0.2.9).</small>
</p>

<p align="center">
  <strong>Ad-free</strong> · Android 8.0+ · English and Russian
</p>

<p align="center">
  <a href="#install-panelume">How to install</a> ·
  <a href="docs/README.ru.md">Русский</a> ·
  <a href="ROADMAP.md">Roadmap</a> ·
  <a href="https://github.com/Lephiziel/panelume/issues/1">Share feedback</a>
</p>

## Install Panelume

1. On your phone, tap **Download APK** above or open the [release page](https://github.com/Lephiziel/panelume/releases/latest) and select `Panelume.apk` under **Assets**.
2. Open the downloaded file and follow Android’s installation prompt. If Android asks, allow your browser or file manager to install apps.
3. Open **Panelume**, search for a title and choose a source. Open the first unread chapter or resume your last unfinished chapter. Search remembers your last query and lets you retry only failed sources.

**Already using a compatible Panelume Next 0.2.2 or later?** Install this APK over it without uninstalling to keep your library and reading progress. Panelume 0.2.1 has a separate library.

## What you can read

Read **manhwa, manga, manhua, webtoons and other comics**. Search the available English-language catalogues or import your own **PDF, CBZ or ZIP** files from **Library → +**.

**Ad-free reading.** Panelume itself shows no ads. External sites may show ads or require an episode to be unlocked on their site.

## Reading in Panelume

<p align="center">
  <img src="docs/reading-flow.svg" width="640" alt="Find a title, read or save a chapter, and pick up where you left off">
</p>

| Feature | What you get |
| :-- | :-- |
| **Continuous scroll** | Panels join into a single vertical strip. Tap the page to hide the controls. |
| **Zoom and pan** | Pinch to magnify up to 4×; double-tap to zoom or reset. Drag across magnified panels. Base tiles stay cached while higher-resolution details load. |
| **Pick up where you left off** | Chapter bookmarks remember the page and offset. The home screen puts your latest chapter one tap away. |
| **Take a series offline** | Save individual chapters or queue a series. See progress, retry failed downloads or cancel from Downloads. Series posters stay visible offline once loaded. |
| **Bring your own files** | Open PDF, CBZ or ZIP image archives from your device or a direct HTTPS link. |
| **Offline storage** | See space used by chapter archives and missing/empty files by series. No files are removed. |
| **Export progress** | Save a private JSON snapshot of library metadata, bookmarks, read status, statistics and settings. Chapter files are excluded. Import previews and merges progress into identical local chapter files; clean-install recovery is not yet available. |
| **Track reading time** | See totals by day and chapter. The timer runs while the reader is visible, the app has focus and the device is awake and unlocked. |

## Online catalogues

| Source | Available content |
| :-- | :-- |
| **WEBTOON** | English catalogue and publicly readable episodes. Episodes that require unlocking open at the source. |
| **Weeb Central** | English catalogue and public chapter lists. |
| **MangaRead** | English catalogue and public chapter images. |
| **MangaDex** | Manga, manhwa, manhua and other series with English chapters, with translation-group credits. |
| **Atsumaru** | Additional English-language comic catalogue, public chapter lists and pages via JSON API. |
| **MangaKatana** (experimental) | Native English catalogue, chapter lists and supported public reader pages; live validation pending. |
| **MangaBall** (experimental) | Native English catalogue and chapter lists, alternate translations and supported public reader pages; live validation pending. |
| **Internet Archive Comics** | Public-domain and openly licensed comics. |
| **Pepper & Carrot** | Openly licensed fantasy webcomic by David Revoy. |
| **xkcd** | Free English-language webcomic archive. |

Try **Viral Hit** or **How to Fight** to compare listings across sources. Search also recognizes **My Life as a Loser**, **Loser Life**, **Loser's Life**, and **Life Completely Ruined** and shows its official WEBTOON listing without relying on live catalogue search. You can paste a direct Weeb Central series URL into the search field as a fallback. Chapter availability depends on the source; WEBTOON's Daily Pass episodes must be unlocked on WEBTOON.

**Keep your reading progress when updating:** install the newer APK **over** your existing compatible Panelume installation, without uninstalling or clearing its data. The APK must use the same Android application ID and compatible signing key as the installed version. The series database, chapter bookmarks, offline files and reading statistics remain in the existing app data; this change introduces no database migration. A differently signed APK cannot be installed as an in-place update.

## Feedback and contributions

- Share your experience in the [reader feedback thread](https://github.com/Lephiziel/panelume/issues/1). English and Russian are welcome.
- Use the [issue picker](https://github.com/Lephiziel/panelume/issues/new/choose) for bug reports and feature requests. For a bug, include your app version, Android version and steps to reproduce.
- See [what changed](CHANGELOG.md) and [what's planned](ROADMAP.md).

## For developers

<details>
<summary>Build from source</summary>

[Android build checks](https://github.com/Lephiziel/panelume/actions/workflows/android.yml)

Use **JDK 17**, **Android SDK Platform 35** and **Gradle 8.9**. Open the project in Android Studio or run:

```sh
gradle assembleDebug
```

For a standalone Linux build, also install Android Build Tools 35.0.0 and `zip`, then set `ANDROID_SDK_ROOT`:

```sh
./tools/build-apk.sh
adb install -r out/Panelume-0.2.9.apk
```

To update an existing installation, sign with its original key. The standalone script accepts a keystore path through `PANELUME_DEBUG_KEYSTORE`.

</details>

## Credits

The WEBTOON adapter ports episode discovery and page extraction from [Zehina’s Webtoon-Downloader](https://github.com/Zehina/Webtoon-Downloader). See its [MIT notice](app/src/main/assets/third-party/webtoon-downloader-MIT.txt).


### 0.2.4 source-discovery update

Version 0.2.4 adds Atsumaru as a catalogue source and alternate-title lookup for My Life as a Loser. Its availability is subject to upstream catalogues and licensing. **Do not install a CI/debug APK as an upgrade unless its signer matches the installed APK.** The build script can create a fresh debug key; a fresh key is not the key used for a past published release. The official 0.2.4 release APK is signed with the same certificate as 0.2.3. For custom builds, obtain the original keystore privately (do not commit it) and set `PANELUME_DEBUG_KEYSTORE` to its path for an in-place upgrade.
