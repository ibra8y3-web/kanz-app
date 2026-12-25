<div align="center">
  <img src="docs/icon.png" alt="Kanz app icon" width="112">

  <h1>Kanz — Open-Source Android App Store</h1>
  <p><strong>Discover open-source apps. Download with confidence. Share without the internet.</strong></p>
  <p>
    <a href="https://kanz-store.pages.dev/"><strong>Visit Kanz Store</strong></a>
    &nbsp;·&nbsp;
    <a href="https://github.com/ibra8y3-web/kanz-app"><strong>Repository</strong></a>
    &nbsp;·&nbsp;
    <a href="https://kanz-store.pages.dev/submit/"><strong>Submit an App</strong></a>
    &nbsp;·&nbsp;
    <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest"><strong>Download Android App</strong></a>
  </p>
  <p>
    <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Android">
    <img src="https://img.shields.io/badge/Minimum%20Android-7.0%20(API%2024)-3DDC84" alt="Android 7.0+">
    <img src="https://img.shields.io/badge/Language-Java-orange?logo=openjdk&logoColor=white" alt="Java">
    <a href="LICENSE"><img src="https://img.shields.io/github/license/ibra8y3-web/kanz-app" alt="MIT License"></a>
    <a href="https://github.com/ibra8y3-web/kanz-app/releases"><img src="https://img.shields.io/github/v/release/ibra8y3-web/kanz-app" alt="Latest release"></a>
  </p>
</div>

---

## What is Kanz?

**Kanz** is a native Android app store focused on discovering, installing, and keeping open-source Android applications up to date. It brings app discovery, catalog browsing, downloads, installation, and update management into one lightweight application.

Kanz combines a locally stored app catalog with background catalog synchronization and multiple download sources. It also includes practical tools that go beyond a conventional app list: lightweight delta updates, offline download queuing, and direct app sharing between nearby phones over the same Wi-Fi network or hotspot.

The project is built in Java with the Android SDK. It does not require a WebView to render the main store interface.

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.jpg" alt="Kanz home screen with app discovery and featured apps" width="32%">
  <img src="docs/screenshots/categories.jpg" alt="Kanz app categories" width="32%">
  <img src="docs/screenshots/downloads.jpg" alt="Kanz downloads and update management" width="32%">
</p>

## Highlights

### App discovery and catalog
- Browse a large catalog of Android applications from supported open-source repositories.
- Search the local catalog and, when available, extend discovery with live GitHub repository search.
- Explore curated sections such as featured apps, recently added apps, recently updated apps, favorites, and lightweight apps.
- Browse apps through categorized collections, including games, communication, privacy, browsers, media, reading, education, productivity, finance, health, maps and navigation, system tools, development, and more.
- Sort app lists by name, date added, latest update, or download size.
- Open detailed app pages with descriptions, version information, APK size, license information, and available release details.

### Downloads and installation
- Download APKs through Android's Download Manager with visible progress and notifications.
- Install downloaded packages through Android's package installation flow.
- Keep track of downloaded, installed, and in-progress apps.
- Detect installed apps and compare their installed versions with catalog releases.
- Review app permissions added by an update before proceeding with installation.
- Use available repository mirrors and fallback download sources where supported.
- Verify APK integrity with SHA-256 when a trusted digest is available.

### Updates
- Check the catalog for new revisions in the background.
- Receive update availability for apps installed through Kanz.
- Schedule automatic update downloads over Wi-Fi.
- Use **Kanz Lite** to download binary differences between APK versions when a compatible patch is available, instead of downloading the entire APK again. If the patch cannot be used, Kanz falls back to the normal full download.
- Preserve the normal Android installation process after an update has been prepared.

### Offline downloads
- Add apps to the **Offline Bag** and let Kanz queue their downloads for when Wi-Fi becomes available.
- Keep a list of queued apps and remove items when they are no longer needed.
- Resume the workflow without having to find each app again.

### Kanz Nearby — phone-to-phone sharing
- Share APKs already available on one Kanz device with another nearby Kanz device.
- Discover nearby devices on the same Wi-Fi network or mobile hotspot.
- Transfer apps directly between devices without an internet connection or a central server.
- Use a short pairing code to authorize the receiving device.
- Browse the available shared apps and choose what to receive.

### Personalization and convenience
- Save favorite apps and share a favorites list.
- Create and browse curated app lists included with the catalog.
- Switch between light, dark, and system appearance.
- Use the available Arabic, English, and French interface translations.
- Keep app icons cached locally to reduce repeated network requests.

### External GitHub discovery
- Search GitHub for Android projects and inspect repository details and published releases.
- Review available license and release information before downloading an APK.
- External GitHub results are clearly treated as **not reviewed by the Kanz catalog**. They are separate from catalog-verified entries; only install software from developers you trust.

## Catalog sources

The bundled catalog is built from supported repositories and sources, including:

- F-Droid
- IzzyOnDroid
- Guardian Project
- CalyxOS
- microG
- Molly
- Bitwarden
- KDE Android repositories

Repository availability and individual app versions can change over time. The catalog is synchronized independently of the Android application release.

## The Kanz Store website

The companion website provides a web-based way to explore the Kanz catalog and submit Android projects for consideration.

- **Store website:** https://kanz-store.pages.dev/
- **Submit an app:** https://kanz-store.pages.dev/submit/
- **Android source code:** https://github.com/ibra8y3-web/kanz-app

Submitting an app does not guarantee publication. Submitted projects are checked against the catalog's eligibility and release requirements.

## How catalog inclusion works

The catalog crawler searches supported project-hosting services, checks repository metadata, and looks for public APK releases. Its configured checks include:

- An accepted open-source license, subject to the configured trusted-owner exception.
- A repository that is not archived.
- Fork and exclusion rules.
- A published, non-draft APK release.
- APK filename and configured size checks.
- A SHA-256 digest supplied by the source or calculated by the crawler.

These are automated eligibility and integrity checks. **They are not a guarantee that every listed application has undergone a manual security audit.** Always review the upstream project, permissions, release notes, and developer before installing software.

## Technology

| Area | Implementation |
| --- | --- |
| Android application | Java and Android SDK |
| Minimum Android version | Android 7.0 (API 24) |
| Target SDK | Android 14 (API 34) |
| Downloads | Android Download Manager |
| Package installation | Android PackageInstaller |
| Catalog storage | Bundled TSV data and compressed JSON catalog |
| Background work | Android JobScheduler |
| Lightweight updates | Binary-delta patching with full-download fallback |
| Nearby transfers | Direct local-network transfer over Wi-Fi or hotspot |
| QR generation | Local QR encoder |
| Build system | Shell build script and Android SDK tools |

## Build from source

### Requirements

- JDK 17
- Android SDK Platform 34
- Android SDK Build-Tools 34
- A configured Android SDK environment

### Build

```bash
git clone https://github.com/ibra8y3-web/kanz-app.git
cd kanz-app/android

export KS_PASS="YOUR_KEYSTORE_PASSWORD"
bash build.sh
```

The build script produces the Android APK at:

```text
android/almasdar-store.apk
```

Use your own signing configuration when building locally. Never commit keystore passwords, private signing keys, or other credentials.

## Project structure

| Directory / file | Purpose |
| --- | --- |
| `android/app/src/store/` | Main Android application source |
| `android/app/assets/` | Bundled catalog, categories, translations, and lists |
| `android/app/res/` | Android resources and application theme |
| `android/native/` | Native library integration |
| `crawler/` | Catalog discovery, validation, and publishing code |
| `tests/` | Offline crawler tests |
| `docs/screenshots/` | Application screenshots used in this README |
| `release/` | APK artifact used by the release workflow |
| `.github/workflows/` | Automated release workflow |
| `build.sh`, `android/build.sh` | Build scripts |

## Tests

Run the offline catalog crawler tests with:

```bash
python3 tests/test_offline.py
```

A successful run prints:

```text
ALL OFFLINE TESTS PASSED
```

## Contributing

Contributions are welcome.

- Report bugs and request features through [GitHub Issues](https://github.com/ibra8y3-web/kanz-app/issues).
- Submit code changes through a [Pull Request](https://github.com/ibra8y3-web/kanz-app/pulls).
- Suggest an Android app through the [Kanz app submission page](https://kanz-store.pages.dev/submit/).

Please keep changes focused and include clear reproduction steps for bug reports.

## Security

For security concerns, follow the instructions in [SECURITY.md](SECURITY.md). Do not publish exploit details in a public issue.

## License

Kanz is released under the [MIT License](LICENSE).
