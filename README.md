<p align="center">
  <img src="app/src/main/res/drawable-xhdpi/banner.png" alt="CCloud for Android" width="420" />
</p>

<h1 align="center">CCloud for Android</h1>

<p align="center">
  <strong>A modern, remote-friendly Android client for browsing, streaming, and downloading movies and series.</strong><br/>
  Based on <a href="https://github.com/code3-dev/CCloud">code3-dev/CCloud</a>, built with Kotlin for phones, tablets, and Android TV, with a full Persian right-to-left interface.
</p>

<p align="center">
  <a href="https://github.com/frank-vpl/CCloud-Android/releases/latest"><img src="https://img.shields.io/github/v/release/frank-vpl/CCloud-Android?style=for-the-badge&logo=github&label=Latest%20Release&color=E5112A" alt="Latest release" /></a>
  <a href="https://github.com/frank-vpl/CCloud-Android/releases"><img src="https://img.shields.io/github/downloads/frank-vpl/CCloud-Android/total?style=for-the-badge&logo=github&label=Total%20Downloads&color=1F883D" alt="Total downloads across all releases" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-3DA639?style=for-the-badge&logo=opensourceinitiative&logoColor=white" alt="MIT License" /></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-6.0%2B%20(API%2023)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 6.0+ (API 23)" />
  <img src="https://img.shields.io/badge/Target%20SDK-API%2037-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Target and compile SDK 37" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Android%20TV-Leanback%20Ready-4285F4?style=for-the-badge&logo=androidtv&logoColor=white" alt="Android TV / Leanback ready" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Media3%20ExoPlayer-1.5.1-FF5722?style=for-the-badge&logo=android&logoColor=white" alt="AndroidX Media3 ExoPlayer 1.5.1" />
  <img src="https://img.shields.io/badge/HLS%20%2B%20DASH-Streaming%20Ready-0A66C2?style=for-the-badge&logo=android&logoColor=white" alt="HLS and DASH streaming" />
</p>

<p align="center">
  <a href="https://github.com/frank-vpl/CCloud-Android/releases"><strong>Download Latest APK</strong></a>
  &middot;
  <a href="#download-statistics"><strong>Live Download Stats</strong></a>
  &middot;
  <a href="#desktop-version"><strong>Desktop App</strong></a>
  &middot;
  <a href="#features"><strong>Features</strong></a>
  &middot;
  <a href="#tech-stack"><strong>Tech Stack</strong></a>
  &middot;
  <a href="#build-from-source"><strong>Build Guide</strong></a>
  &middot;
  <a href="#release-pipeline"><strong>Release Pipeline</strong></a>
</p>

---

## Table of Contents

- [Table of Contents](#table-of-contents)
- [Overview](#overview)
- [Download Statistics](#download-statistics)
- [Download and Installation](#download-and-installation)
  - [Phone or tablet](#phone-or-tablet)
  - [Android TV](#android-tv)
  - [Verify the checksum](#verify-the-checksum)
- [Desktop Version](#desktop-version)
- [Features](#features)
  - [Catalog and Discovery](#catalog-and-discovery)
  - [Smart Pagination and Automatic Retry](#smart-pagination-and-automatic-retry)
  - [Hero Carousel and Browsing](#hero-carousel-and-browsing)
  - [Playback Engine](#playback-engine)
  - [External Players and Direct Links](#external-players-and-direct-links)
  - [Favorites, History, and Continue Watching](#favorites-history-and-continue-watching)
  - [Downloads and Resume](#downloads-and-resume)
  - [Android TV and Remote Control](#android-tv-and-remote-control)
  - [Interface and Localization](#interface-and-localization)
  - [In-App Updates](#in-app-updates)
  - [Settings and Developer Contact](#settings-and-developer-contact)
- [Tech Stack](#tech-stack)
- [Application Details](#application-details)
- [Project Structure](#project-structure)
- [How It Works and Network Behavior](#how-it-works-and-network-behavior)
- [Permissions and Privacy](#permissions-and-privacy)
- [Build from Source](#build-from-source)
  - [Prerequisites](#prerequisites)
  - [Debug build](#debug-build)
  - [Release build](#release-build)
  - [Useful Gradle commands](#useful-gradle-commands)
- [Testing and Quality](#testing-and-quality)
- [Release Pipeline and Signing](#release-pipeline-and-signing)
  - [What the workflow does](#what-the-workflow-does)
  - [Required repository secrets](#required-repository-secrets)
  - [Verification certificate](#verification-certificate)
- [Changelog](#changelog)
  - [Unreleased (current `master`)](#unreleased-current-master)
  - [Version 2.2.7](#version-226)
  - [Version 2.2.5](#version-225)
- [Credits and License](#credits-and-license)
- [Developer and Support](#developer-and-support)

---

## Overview

**CCloud for Android** is based on the [code3-dev/CCloud](https://github.com/code3-dev/CCloud) project and re-engineered with native Android components and a custom programmatic UI. It brings the movie and series catalog, mirror-aware networking, playback, downloads, favorites, and streaming tools together in a single lightweight APK designed equally for touchscreens and TV remotes.

Looking for the desktop experience? Download **CCloud-GUI** for **Windows, Linux, and macOS** from [frank-vpl/CCloud-GUI](https://github.com/frank-vpl/CCloud-GUI).

The app targets Android 6.0 (API 23) and above, compiles against API 37, and ships as a **universal APK** with no separate CPU-architecture packages. The interface is Persian and stays right-to-left even when the device language is English; original titles and links are always shown in their native script.

> **Project status:** version `2.2.7` is the current release. Everything in this document describes the codebase on `master`, including improvements queued for the next version.

---

## Download Statistics

All counters below are **live badges powered by shields.io and GitHub Releases**. The all-time counter automatically sums downloads across **every published release and every attached asset**, so it stays accurate without any manual updates.

| Metric | Live counter |
| --- | --- |
| **All-time downloads (all releases combined)** | [![All-time downloads](https://img.shields.io/github/downloads/frank-vpl/CCloud-Android/total?style=for-the-badge&logo=github&label=All-Time%20Downloads&color=1F883D)](https://github.com/frank-vpl/CCloud-Android/releases) |
| **Downloads of the latest release** | [![Latest release downloads](https://img.shields.io/github/downloads/frank-vpl/CCloud-Android/latest/total?style=for-the-badge&logo=github&label=Latest%20Release%20Downloads&color=FF6B00)](https://github.com/frank-vpl/CCloud-Android/releases/latest) |
| **Current version** | [![Latest version](https://img.shields.io/github/v/release/frank-vpl/CCloud-Android?style=for-the-badge&logo=github&label=Version&color=E5112A)](https://github.com/frank-vpl/CCloud-Android/releases/latest) |
| **Total releases published** | [![Releases](https://img.shields.io/github/releases/frank-vpl/CCloud-Android?style=for-the-badge&logo=github&label=Releases&color=0A66C2)](https://github.com/frank-vpl/CCloud-Android/releases) |
| **Latest release date** | ![Release date](https://img.shields.io/github/release-date/frank-vpl/CCloud-Android?style=for-the-badge&logo=github&label=Released&color=8250DF) |
| **Repository activity** | ![Last commit](https://img.shields.io/github/last-commit/frank-vpl/CCloud-Android?style=for-the-badge&logo=github&label=Last%20Commit&color=00A86B) |

How the automatic counters work:

- The `total` endpoint (`/github/downloads/frank-vpl/CCloud-Android/total`) is the sum of download counts of **all assets in all GitHub releases**.
- The `latest/total` endpoint counts downloads of all assets in the **newest published release**.
- Because GitHub computes these numbers from real release asset downloads, each badge refreshes on its own as new releases are published or new downloads occur.

---

## Download and Installation

<p>
  <a href="https://github.com/frank-vpl/CCloud-Android/releases/latest"><img src="https://img.shields.io/badge/Get%20the%20Latest%20APK-Download%20from%20GitHub-E5112A?style=for-the-badge&logo=github&logoColor=white" alt="Download the latest APK from GitHub Releases" /></a>
</p>

Every release provides two files:

| File | Description |
| --- | --- |
| `CCloud-{version}-universal.apk` | Universal APK that runs on all supported CPU architectures. No ABI-specific package is required. |
| `CCloud-{version}-universal.apk.sha256` | SHA-256 checksum for verifying the downloaded APK. |

For the current release (`2.2.7`) the artifact names are `CCloud-2.2.7-universal.apk` and `CCloud-2.2.7-universal.apk.sha256`.

### Phone or tablet

1. Open the [latest release](https://github.com/frank-vpl/CCloud-Android/releases/latest) and download `CCloud-{version}-universal.apk`.
2. Download the matching `.sha256` file and verify the checksum (commands below).
3. Allow installation from unknown sources for your browser or file manager when prompted.
4. Open the APK and install it. Minimum requirement: Android 6.0 (API 23).

### Android TV

1. Install the same universal APK using a file manager, a downloader app, or `adb install CCloud-{version}-universal.apk`.
2. The app registers a Leanback launcher entry and TV banner, and does not require a touchscreen or gamepad.
3. Navigate with the D-pad and press the center key to select; press Back to return.

### Verify the checksum

Linux or macOS:

```sh
sha256sum -c CCloud-2.2.7-universal.apk.sha256
```

Windows PowerShell:

```powershell
Get-FileHash .\CCloud-2.2.7-universal.apk -Algorithm SHA256
```

Compare the printed digest with the contents of the `.sha256` file.

---

## Desktop Version

This repository hosts the **Android** app. For desktop computers, use the companion **CCloud-GUI** project, available for **Windows, Linux, and macOS**:

<p align="center">
  <a href="https://github.com/frank-vpl/CCloud-GUI"><img src="https://img.shields.io/badge/Download%20CCloud%20for%20Desktop-Windows%20%7C%20Linux%20%7C%20macOS-0078D4?style=for-the-badge&logo=github&logoColor=white" alt="Download CCloud-GUI for Windows, Linux, and macOS" /></a>
</p>

- **Desktop downloads and source:** [github.com/frank-vpl/CCloud-GUI](https://github.com/frank-vpl/CCloud-GUI)
- **Platforms:** Windows, Linux, macOS
- **Original base project:** [github.com/code3-dev/CCloud](https://github.com/code3-dev/CCloud)

---

## Features

### Catalog and Discovery

- **Movies and Series catalogs** with paged loading and filtering by genre and country.
- **Country browser** listing available countries, with duplicate entries removed and Iran hidden from the country picker while remaining intact inside film metadata.
- **Full-text search** across the catalog using the upstream search endpoint.
- **Sorting modes:** newest (`created`), release year (`year`), and IMDb rating (`imdb`).
- **Smart title filtering** that keeps titles with Latin characters, keeps mixed Persian/Latin titles, and hides empty, separator-only, or Persian/Arabic-only placeholder rows before artwork is fetched.
- **Persian metadata extraction** from descriptions, with a reliable fallback to the original title when the Persian title is missing.
- **Source normalization** that ignores unusable entries, rejects unsupported schemes and embedded credentials, and separates trailers from the main film so default playback opens the actual movie whenever possible.
- **Clipboard export** that formats film information with Persian title, original title, and metadata for sharing.

### Smart Pagination and Automatic Retry

- **Infinite scrolling:** the manual "Next Page" button is gone. Scrolling near the bottom of Movies, Series, or Countries automatically requests the next page and appends the new items.
- **Scroll position is preserved:** appended pages are de-duplicated by film key and merged into the existing list instead of replacing it.
- **Automatic network retries:** if a page or catalog request fails, it is retried up to **4 times** with exponential delays of **1s, 2s, 4s, and 8s**, while the loading indicator remains active.
- **Final fallback:** after all retries are exhausted, the screen shows the existing error notice with a manual retry action.
- **Safe request lifecycle:** every screen tracks a revision counter, so stale responses from an old screen or replaced connection are discarded.

### Hero Carousel and Browsing

- **Home hero carousel** featuring a large featured card with artwork, title, actions, and save button.
- **Swipe or tap navigation:** swipe the hero image right to bring in the next suggestion, swipe left for the previous one, or tap the empty left/right edges of the image; D-pad and buttons remain fully functional.
- **Full-banner reveal on TV:** navigating from a long poster grid back to the hero actions scrolls the whole banner into view, so the title, artwork, and buttons are never clipped.
- **Full-screen poster viewer:** on movie and series details pages, tap the hero poster (or use the expand button) to open the artwork in a full-screen modal viewer; tap the image, press Back, or use the close button to dismiss it.
- **Rails and poster grids** with remote-friendly focus motion and focus restoration when backing out of a detail screen.
- **Dynamic header** that updates the active section label as focus moves between navigation and content.

### Playback Engine

- **AndroidX Media3 ExoPlayer 1.5.1** with HLS and DASH modules for adaptive streaming, plus direct HTTP/HTTPS file playback.
- **Multi-quality source picker** for movies and episodes, with trailer sources labeled separately (`تیزر`) and excluded from default selection.
- **Adaptive quality cap** in settings: automatic, 480p, 720p, 1080p, or 2160p.
- **Hardware decoding preference** toggle for better performance on supported devices.
- **Playback controls:** play/pause, seek bar with left-to-right timeline, subtitle selection, quality selection, fullscreen toggle, landscape toggle, and next/previous episode.
- **Fullscreen and landscape are independent:** rotating the device or returning from another window preserves the selected player mode; fullscreen hides system bars and respects display cutouts.
- **Autoplay next episode** and **start in fullscreen** settings.
- **Resume support:** playback resumes from the last saved position; when fewer than 15 seconds remain at the end of a video, playback restarts from the beginning instead.
- **Subtitle customization:** adjustable subtitle color and size.

### External Players and Direct Links

- **Open with VLC:** sends the current stream link to an installed VLC app (`org.videolan.vlc`) when requested; the built-in player does not require VLC.
- **Direct link screen:** paste or open a direct media URL from the top-level "Direct Play" screen or from a film's detail screen.
- **File and external playback** through a `FileProvider` with grants for exported media files; internal playback still works without any external app.
- **Legacy HTTP support** is intentionally enabled for older sources, while HTTPS is recommended for private addresses and credentials.
- **Documented limit:** codec and audio/video compatibility depend on the device's hardware and software decoders.

### Favorites, History, and Continue Watching

- **My List (favorites)** with a dedicated screen and immediate visual feedback.
- **In-place favorite updates:** liking or unliking a poster or hero card updates its heart/save control immediately through registered watchers, **without reloading or redrawing the list** and without losing scroll position or loaded pages.
- **JSON export and import** of favorites for moving your list between devices or backing it up.
- **Watch history and resume positions** stored locally on the device for each item.
- **Continue Watching** section backed by saved playback progress.

### Downloads and Resume

- **Choose download method:** tapping download on a movie or series offers in-app download or opening the link in **IDM**, **Gopeed**, or **AB Download Manager**; if the chosen external app is not installed, a localized sheet offers to copy the link or download in-app instead.
- **Direct-file download queue** with up to two simultaneous downloads.
- **Background execution** through a foreground service with data-sync type and notification updates.
- **Resume support:** partial files are resumed with HTTP range requests (`Range`, `If-Range`, `ETag` validation).
- **Robust restart logic:** if the server returns `206` with an invalid range, or replies `200`, `412`, or `416`, the transfer restarts cleanly from the beginning instead of corrupting the file; temporary `.part` files are promoted to the final file only after completion.
- **Queue management:** pause, resume, cancel, and retry items; unfinished downloads can be resumed after closing and reopening the app.
- **Format scope:** downloads are intended for direct files. HLS and DASH streams play in the internal player.
- **Storage notice:** downloaded files live in the app's private storage; export anything you want to keep before uninstalling the app.

### Android TV and Remote Control

- **Custom D-pad focus engine** built for TV: directional navigation across posters, rails, buttons, and sidebar items with remembered focus positions per screen.
- **Clean sidebar highlight:** the TV sidebar uses a rounded translucent accent highlight around the icon instead of a heavy bordered focus box, fitting the icon column cleanly.
- **Sidebar access:** press the Menu key or move to the right edge (in the RTL layout) to enter the navigation rail.
- **Hero scrolling fix:** focus inside the tagged hero container scrolls the entire hero into view rather than only the focused button.
- **Remote playback shortcuts** when controls are hidden: center key toggles play/pause, left/right seek, up/down reveal controls; media play/pause/next/previous/subtitle keys are supported.
- **Leanback launcher support**, TV banner, no touchscreen requirement, and landscape-oriented TV layout.

### Interface and Localization

- **Persian RTL interface** that remains right-to-left even when the device is set to English.
- **Original titles and links** displayed in their native language and script.
- **Bundled Vazirmatn font** (regular and bold) for consistent Persian typography.
- **Three appearance modes:** dark (default), light, and follow device.
- **Custom programmatic UI:** no XML layouts; everything is built in Kotlin with reusable design primitives, animated focus states, icon glyphs, and toast feedback above sheets.
- **Responsive layouts** for phones, tablets, and TV, with adaptive rail sizing and card spacing.

### In-App Updates

- **Update checker** in Settings queries the latest stable release of `frank-vpl/CCloud-Android` through the public GitHub Releases API.
- **Strict validation:** update tags must be numeric versions such as `v2.2.7` or `2.2.10`; pre-releases, drafts, malformed tags, and unexpected hosts or repository pages are rejected.
- **Universal APK only:** only an asset named like `CCloud-{version}-universal.apk` from the matching release URL is accepted; architecture-specific or foreign assets are ignored.
- **Changelog and download handoff:** when a newer version is available, the app shows release details and helps you download the APK.
- **No secrets in the app:** update checks never use the catalog server, private keys, or GitHub tokens.

### Settings and Developer Contact

| Setting | Options / Behavior |
| --- | --- |
| Appearance | Dark, Light, System |
| Resume from last position | On / Off |
| Autoplay next episode | On / Off |
| Start in fullscreen | On / Off |
| Prefer hardware decoding | On / Off |
| Adaptive quality cap | Auto, 480p, 720p, 1080p, 2160p |
| Subtitle color and size | Custom style sheet |
| Server and key | Default upstream service, optional custom server URL and client key, toggle for automatic fallback mirrors |
| TV remote guide | Built-in reference sheet for remote keys |
| Check for updates | Queries the latest stable GitHub release |
| Developer contact | Telegram `@h3dev` (opens in browser), email `h3dev.pira@gmail.com` with send/copy options |
| About | Version information and credits |

> When a custom server URL or personal key is set, automatic fallback mirrors are disabled and requests go only to the configured service.

---

## Tech Stack

<p align="center">
  <img src="https://skillicons.dev/icons?i=kotlin,android,java,gradle,git,github,githubactions" alt="Kotlin, Android, Java, Gradle, Git, GitHub, GitHub Actions" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-Primary%20Language-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Java-21%20Toolchain-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Gradle-9.6.0-02303A?style=for-the-badge&logo=gradle&logoColor=white" alt="Gradle 9.6.0" />
  <img src="https://img.shields.io/badge/Android%20Gradle%20Plugin-9.5.0-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android Gradle Plugin 9.5.0" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/AndroidX%20Media3-ExoPlayer%201.5.1-FF5722?style=for-the-badge&logo=android&logoColor=white" alt="Media3 ExoPlayer 1.5.1" />
  <img src="https://img.shields.io/badge/AndroidX%20Core-1.8.0-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="AndroidX Core 1.8.0" />
  <img src="https://img.shields.io/badge/org.json-20240303-4A4A4A?style=for-the-badge&logo=json&logoColor=white" alt="org.json 20240303" />
  <img src="https://img.shields.io/badge/Robolectric-4.14.1%20%2F%204.18.1-6C63FF?style=for-the-badge&logo=android&logoColor=white" alt="Robolectric" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/JUnit-4-25A162?style=for-the-badge&logo=junit5&logoColor=white" alt="JUnit 4" />
  <img src="https://img.shields.io/badge/GitHub%20Actions-CI%2FCD-2088FF?style=for-the-badge&logo=githubactions&logoColor=white" alt="GitHub Actions" />
  <img src="https://img.shields.io/badge/Ubuntu-24.04-E95420?style=for-the-badge&logo=ubuntu&logoColor=white" alt="Ubuntu 24.04" />
  <img src="https://img.shields.io/badge/PowerShell-Signing%20Tool-5391FE?style=for-the-badge&logo=powershell&logoColor=white" alt="PowerShell signing tool" />
</p>

| Layer | Technology | Details |
| --- | --- | --- |
| **Language** | Kotlin | Entire Android app source; built with the Android Gradle Plugin's Kotlin support |
| **Platform** | Android SDK | `minSdk 23` (Android 6.0), `targetSdk 37`, `compileSdk 37`, Build Tools `37.0.0` |
| **Build system** | Gradle `9.6.0` (wrapper) + AGP `9.5.0` | Kotlin DSL build scripts, version catalog-free direct dependencies |
| **Runtime** | JDK 21 | Used for local builds and CI |
| **Media playback** | AndroidX Media3 `1.5.1` | `media3-exoplayer`, `media3-exoplayer-dash`, `media3-exoplayer-hls` |
| **Android support** | AndroidX Core `1.8.0` | Core KTX/utilities used for FileProvider and compatibility |
| **JSON** | `org.json:json:20240303` | Catalog parsing, library export/import, GitHub release parsing |
| **Unit testing** | JUnit `4.13.2` + Robolectric | Legacy `4.14.1` for API 23–33, modern `4.18.1` for API 34–37 |
| **Instrumented testing** | AndroidX Test | `runner:1.6.2`, `ext:junit:1.2.1` |
| **UI** | Custom programmatic Views | No XML layouts; custom `Stage` base, focus engine, icon set, and `Drawable` builders |
| **Typography** | Vazirmatn | Bundled Regular and Bold fonts under the SIL Open Font License |
| **CI/CD** | GitHub Actions | Ubuntu 24.04 runner, JDK 21, isolated release signing job |
| **Signing helper** | PowerShell | `tools/Configure-Signing.ps1` guides local keystore setup |

---

## Application Details

| Property | Value |
| --- | --- |
| **App name** | CCloud |
| **Package / application ID** | `com.hosseinpira.ccloud` |
| **Version** | `2.2.7` |
| **Version code** | `20206` |
| **Minimum Android** | 6.0 Marshmallow (API 23) |
| **Target / compile Android** | API 37 |
| **Build Tools** | `37.0.0` |
| **Gradle / AGP** | `9.6.0` / `9.5.0` |
| **JDK** | 21 |
| **Supported form factors** | Phones, tablets, Android TV / Leanback, gamepad/remote |
| **Interface language** | Persian (RTL), native titles preserved |
| **Theme modes** | Dark, Light, System |
| **Release artifact** | `CCloud-{version}-universal.apk` + `.sha256` |
| **Signing certificate SHA-256** | `7f02aa995289dea011c57ab2c3a56866e3fdca359946d121d8e38d8971da966b` |
| **License** | MIT (based on CCloud-GUI) |

---

## Project Structure

```text
CCloud-Android/
├── .github/
│   └── workflows/
│       └── android-release.yml      # Build, test, sign, verify, and publish releases
├── app/
│   ├── build.gradle.kts             # App module, SDK levels, dependencies, signing config
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml  # Permissions, TV launcher, FileProvider, service
│       │   ├── assets/              # Vazirmatn fonts + license texts
│       │   ├── java/com/hosseinpira/ccloud/
│       │   │   ├── CCloud.kt        # Application, preferences, library, transfers, artwork cache
│       │   │   ├── MainActivity.kt  # Navigation stack, D-pad engine, pagination, retry logic, sidebar
│       │   │   ├── Shelves.kt       # Hero carousel, rails, poster grids, in-place favorite controls
│       │   │   ├── LibraryScreens.kt# Catalog, search, details, seasons, favorites, downloads, settings
│       │   │   ├── Catalog.kt       # HTTP client, endpoints, parsing, mirrors, cache, dedupe
│       │   │   ├── Model.kt         # Data models, title/country filters, Persian metadata, URLs
│       │   │   ├── CinemaActivity.kt# Player activity and Media3 session integration
│       │   │   ├── PlayerControls.kt# Player commands, seek HUD, subtitle styling
│       │   │   ├── Downloads.kt     # Transfer engine, resume validation, foreground service
│       │   │   ├── Updates.kt       # GitHub release checker and APK validation
│       │   │   ├── HeroCarousel.kt  # Swipe/tap hero banner widget
│       │   │   └── Design.kt        # Theme, colors, icons, custom controls, Stage base
│       │   └── res/                 # Banner, app icon, styles, FileProvider paths
│       ├── legacy/                  # Robolectric config for API 23–33
│       ├── modern/                  # Robolectric config for API 34–37
│       ├── test/                    # ContractTest, RemoteSuite
│       └── androidTest/             # DevicePlaybackTest + sample media asset
├── tools/
│   └── Configure-Signing.ps1        # PowerShell helper for local release signing
├── GITHUB.md                        # English release/signing guide
├── TESTS.md                         # Test assessment report
├── LICENSE                          # MIT license
└── README.md
```

---

## How It Works and Network Behavior

CCloud for Android is a client for the same online service used by the original CCloud project.

- **Primary upstream:** `https://server-hi-speed-iran.info/api`
- **Automatic fallback mirrors:** `https://hostinnegar.com/api` and `https://windowsdiba.info/api`
- **Public client key:** the app ships with a public client key for the upstream service; you can override the server URL and key in Settings.
- **Mirror rules:** fallback mirrors are used only when no custom server/key is configured. Setting either a custom server URL or a custom key routes requests exclusively to that configuration.
- **Endpoint coverage:** movie and series filters, country posters, country list, genre list, search, seasons/episodes, and GitHub release checks.
- **URL building:** path segments and search terms are percent-encoded; keys are validated before building mirror requests.
- **Caching and request sharing:** catalog responses are cached for 120 seconds, and identical concurrent requests are coalesced so multiple screens or retries do not trigger duplicate downloads.
- **Validation:** HTML/error responses are parsed defensively, malformed JSON is rejected, and release checks reject unexpected tags or repository URLs.
- **Network dependency:** artwork, catalog data, and online playback require an internet connection and a working upstream service. The app does not bundle or host media itself.

---

## Permissions and Privacy

| Permission / Feature | Why it is used |
| --- | --- |
| `INTERNET` | Fetch catalog data, artwork, streams, downloads, and update checks |
| `ACCESS_NETWORK_STATE` | Detect connectivity state for requests and error handling |
| `WAKE_LOCK` | Keep playback and active transfers running while the screen is managed |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` | Run downloads in the background with a notification |
| `POST_NOTIFICATIONS` | Show download progress notifications on Android 13+ |
| `FileProvider` | Safely share downloaded files with external players without exposing storage |
| Leanback / TV features | Declared optional so the same APK installs on TV and touch devices |

Privacy highlights:

- **No accounts, analytics, ads, or telemetry.** Favorites, watch history, resume positions, server settings, and theme preferences are stored locally in app-private preferences.
- **Backups disabled:** `android:allowBackup="false"` keeps local preferences and downloaded metadata off cloud backups.
- **No signing key or API token embedded:** release signing happens only in CI or locally via environment variables; update checks use the public GitHub API.
- **Cleartext traffic:** enabled for compatibility with legacy HTTP media links. Use HTTPS for private servers and sensitive URLs.
- **Media rights:** artwork and media fetched from the upstream service belong to their respective owners.

---

## Build from Source

### Prerequisites

- **JDK 21**
- **Android SDK Platform 37** and **Build Tools 37.0.0**
- **Android Studio** (open the folder that contains `settings.gradle.kts`) or a command-line Gradle environment
- Internet access on the first build to download dependencies from Google Maven, Maven Central, and the Gradle Plugin Portal

On Windows, use `gradlew.bat` instead of `./gradlew`.

### Debug build

```sh
./gradlew :app:assembleDebug
```

The debug APK is written under `app/build/outputs/apk/debug/`.

### Release build

Set the keystore path and password using environment variables. If these variables are missing, the release output will be unsigned.

```sh
export CCLOUD_KEYSTORE="/absolute/path/to/ccloud.p12"
export CCLOUD_PASSWORD="your-keystore-password"
./gradlew :app:assembleRelease
```

On Windows PowerShell:

```powershell
$env:CCLOUD_KEYSTORE = "C:\secure\ccloud.p12"
$env:CCLOUD_PASSWORD = "your-keystore-password"
.\gradlew.bat :app:assembleRelease
```

Signing configuration:

- **Key alias:** `CCloud`
- **Keystore format:** `PKCS12`
- **Never commit** the keystore or its password to the repository.
- Keep backups of the keystore and password in two separate, secure locations; losing the signing key prevents publishing updates that existing users can install over the previous version.
- `tools/Configure-Signing.ps1` helps prepare signing configuration on Windows.

### Useful Gradle commands

| Command | Purpose |
| --- | --- |
| `./gradlew :app:assembleDebug` | Build the debug APK |
| `./gradlew :app:testDebugUnitTest -Plegacy=true` | Run unit tests for Android 6–13 (API 23–33) with Robolectric 4.14.1 |
| `./gradlew :app:testDebugUnitTest` | Run unit tests for Android 14–17 (API 34–37) with Robolectric 4.18.1 |
| `./gradlew :app:connectedDebugAndroidTest` | Run the instrumented playback and remote-key scenario on a connected device or TV |
| `./gradlew :app:assembleRelease` | Build the release APK (signed only when environment variables are set) |

---

## Testing and Quality

Testing combines fast JVM contract tests, multi-version Robolectric behavior tests, and a device-level playback scenario.

| Suite | Scope |
| --- | --- |
| **ContractTest** | Release version comparison as numbers, tag/release validation, universal APK selection, update checking isolation from the catalog server, title visibility rules, hidden-media filtering, Persian field extraction and fallbacks, country filtering and metadata, episode queue filtering, URL and playlist safety, endpoint route construction, request sharing/caching/expiry/refresh, trailer separation, resume boundary rules, and partial-download transfer behavior (`206`, invalid `206`, `200`, `412`, `416`). |
| **RemoteSuite** | Robolectric UI and behavior scenarios across the full supported API range. Two Robolectric versions are required because API 23–33 and API 34–37 need different test runtimes. |
| **DevicePlaybackTest** | Instrumented playback scenario using a sample file that exists only inside the test package, plus remote-control key handling on a connected phone or TV. |

Run the full unit matrix on a workstation:

```sh
./gradlew :app:testDebugUnitTest -Plegacy=true
./gradlew :app:testDebugUnitTest
```

Run device tests with a connected emulator or device:

```sh
./gradlew :app:connectedDebugAndroidTest
```

See [TESTS.md](TESTS.md) for the detailed test assessment.

---

## Release Pipeline and Signing

The automated pipeline lives in [`.github/workflows/android-release.yml`](.github/workflows/android-release.yml).

### What the workflow does

1. Triggers manually with `workflow_dispatch`, including a boolean `publish` input.
2. Uses a concurrency group so overlapping release builds do not race each other.
3. Runs on **Ubuntu 24.04** with **JDK 21**.
4. Runs the unit-test matrix for **Android 6–13** (`-Plegacy=true`) and **Android 14–17**.
5. Builds the release APK.
6. Signs the APK in a **separate sign job** using repository secrets.
7. Verifies **v1, v2, and v3 APK signatures** and checks the certificate SHA-256 fingerprint.
8. Publishes a GitHub Release tagged `v{version}` only for the official repository (`frank-vpl/CCloud-Android`) when publishing is enabled.
9. Uploads:
   - `CCloud-{version}-universal.apk`
   - `CCloud-{version}-universal.apk.sha256`

### Required repository secrets

Only secret **names** are listed here; values are never stored in the repository or the app.

| Secret | Purpose |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded signing keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Signing key alias (`CCloud`) |
| `KEY_PASSWORD` | Key password |

### Verification certificate

```text
SHA-256: 7f02aa995289dea011c57ab2c3a56866e3fdca359946d121d8e38d8971da966b
```

For a step-by-step English walkthrough of keystore setup and signing, see [GITHUB.md](GITHUB.md). The local Windows helper is [tools/Configure-Signing.ps1](tools/Configure-Signing.ps1).

---

## Changelog

### Unreleased (current `master`)

- **Infinite scroll pagination:** the "Next Page" button was removed from Movies, Series, and Countries; scrolling near the bottom automatically loads the next page and appends results without resetting the list.
- **Automatic retry with backoff:** failed catalog requests retry automatically up to four times with 1s, 2s, 4s, and 8s delays before showing the manual retry state.
- **In-place favorites:** liking or unliking a film updates the heart or save control in place via watchers, without reloading or redrawing the list or losing scroll position.
- **TV sidebar redesign:** replaced the heavy bordered focus box with a clean rounded accent highlight sized to the icon column.
- **Full hero reveal on TV:** returning from deep scroll to the hero buttons scrolls the entire hero banner into view so the top artwork and title are not clipped.
- **Header clipping fix:** scrolled content is now clipped to the scroll viewport, so posters and section titles no longer draw behind or overlap the top title/logo bar on home, movies, series, and details screens.
- **Download method chooser with external managers:** movie and series downloads can be sent to the built-in downloader, IDM, Gopeed, or AB Download Manager, with a localized fallback sheet when the chosen external app is unavailable.
- **Developer contact in Settings:** added Telegram (`@h3dev`, opens in browser) and email (`h3dev.pira@gmail.com`) with send, copy, and open options.

### Version 2.2.7

- The player's top-left button shows an exit icon in fullscreen and an enter icon in normal mode; toggling works by tapping it, double-tapping the center of the video, or pressing `F` / `F11`.
- Returning to fullscreen frees status/navigation bar insets and keeps controls clear of display cutouts.
- "Landscape view" is now independent from "fullscreen"; rotation and returning from other windows preserve the selected player mode, and the "Start in fullscreen" setting is not altered for the next playback.

### Version 2.2.5

- Settings now include "Check for updates", which checks the latest stable release of the Android repository, shows release notes when a newer version is available, and offers the APK for download.
- The home hero card supports swiping right to bring in the next suggestion and swiping left for the previous one, plus tapping the empty left/right edges. Card buttons and TV remote keys still work.
- The video timeline runs left-to-right: times near the start appear on the left and times near the end on the right.
- On phones and tablets, a "Landscape view" button sits next to fullscreen and toggles back to the device orientation on a second press; TV stays landscape.

---

## Credits and License

- **License:** [MIT](LICENSE). CCloud for Android is based on [code3-dev/CCloud](https://github.com/code3-dev/CCloud) and derives from the CCloud-GUI project, distributed under the MIT license. The original license text is included in [LICENSE](LICENSE) and `app/src/main/assets/CCloud-LICENSE.txt`.
- **Desktop app:** CCloud-GUI is available for Windows, Linux, and macOS at [github.com/frank-vpl/CCloud-GUI](https://github.com/frank-vpl/CCloud-GUI).
- **Font:** **Vazirmatn** is bundled with the app under the SIL Open Font License; see `app/src/main/assets/OFL-Vazirmatn.txt`.
- **Libraries:** AndroidX, Media3/ExoPlayer, the Kotlin standard library, and Guava are distributed under the Apache License 2.0; license texts are bundled in `app/src/main/assets/Apache-2.0.txt` and with the app's dependencies.
- **Media and artwork:** rights to fetched images and media belong to their respective owners.
- **Project maintainer:** Hossein Pira (h3dev).

---

## Developer and Support

<p align="center">
  <a href="https://t.me/h3dev"><img src="https://img.shields.io/badge/Telegram-%40h3dev-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" alt="Telegram @h3dev" /></a>
  <a href="mailto:h3dev.pira@gmail.com"><img src="https://img.shields.io/badge/Email-h3dev.pira%40gmail.com-EA4335?style=for-the-badge&logo=gmail&logoColor=white" alt="Email h3dev.pira@gmail.com" /></a>
  <a href="https://github.com/frank-vpl/CCloud-Android/issues"><img src="https://img.shields.io/badge/GitHub-Issues-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub Issues" /></a>
</p>

- **Telegram:** [@h3dev](https://t.me/h3dev) — also available inside the app under **Settings → Developer contact**.
- **Email:** [h3dev.pira@gmail.com](mailto:h3dev.pira@gmail.com)
- **Releases and APK downloads:** [github.com/frank-vpl/CCloud-Android/releases](https://github.com/frank-vpl/CCloud-Android/releases)
- **Source code:** [github.com/frank-vpl/CCloud-Android](https://github.com/frank-vpl/CCloud-Android)

---

<p align="center">
  <sub>CCloud for Android &middot; Built with Kotlin &middot; MIT License &middot; Made for phones, tablets, and Android TV</sub>
</p>
