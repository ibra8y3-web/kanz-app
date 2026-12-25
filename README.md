<div align="center">
  <img src="docs/icon.png" alt="Kanz app icon" width="112">

  <h1>Kanz</h1>
  <p><strong>Discover. Install. Stay up to date.</strong></p>
  <p>An open-source Android app store for discovering, downloading, and managing free Android applications.</p>

  <p>
    <a href="https://kanz-store.pages.dev/"><strong>🌐 Open Kanz Store</strong></a>
    ·
    <a href="https://kanz-store.pages.dev/"><strong>➕ Submit an App</strong></a>
    ·
    <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest"><strong>⬇ Download APK</strong></a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 7.0+">
    <a href="https://github.com/ibra8y3-web/kanz-app/blob/main/LICENSE"><img src="https://img.shields.io/github/license/ibra8y3-web/kanz-app" alt="MIT License"></a>
    <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest"><img src="https://img.shields.io/github/v/release/ibra8y3-web/kanz-app?label=Latest%20release" alt="Latest release"></a>
  </p>
</div>

---

## Catalog at a glance

<div align="center">
  <table>
    <tr>
      <td align="center"><h2>16,859</h2><sub>Apps in the catalog</sub></td>
      <td align="center"><h2>16,759</h2><sub>Compatible apps</sub></td>
      <td align="center"><h2>29</h2><sub>Installed apps shown</sub></td>
    </tr>
  </table>
  <sub>Catalog figures shown in the supplied Kanz Store screenshots; values may change as the catalog updates.</sub>
</div>

## About Kanz

Kanz is a free and open-source Android app store designed to make discovering trusted open-source software simple. Browse a large app catalog, search by name, explore categories and alternatives, view app details, and download applications from a clean interface.

The catalog brings together software from community-maintained sources, including F-Droid, IzzyOnDroid, Guardian Project, CalyxOS, microG, Molly, Bitwarden, and KDE.

## Features

- **Discover apps:** Search the catalog and browse apps by category.
- **Explore alternatives:** Find alternatives to popular services and applications.
- **App details:** Review descriptions, source projects, versions, and available information.
- **Downloads:** Download apps and track download progress.
- **Updates:** Check installed apps for available updates.
- **Favorites and lists:** Save apps and organize them into custom lists.
- **Multilingual interface:** Arabic, English, and French.
- **Personalized appearance:** Light, dark, and system themes.

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.jpg" alt="Kanz app home screen" width="31%">
  &nbsp;
  <img src="docs/screenshots/categories.jpg" alt="Kanz app categories" width="31%">
  &nbsp;
  <img src="docs/screenshots/downloads.jpg" alt="Kanz download manager" width="31%">
</p>

## Download

Get the latest official Android release:

<p align="center">
  <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest">
    <img src="https://img.shields.io/badge/Download-Kanz%20for%20Android-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="Download Kanz for Android">
  </a>
</p>

1. Open the [latest release](https://github.com/ibra8y3-web/kanz-app/releases/latest).
2. Download the APK file.
3. Open the downloaded file on your Android device.
4. Allow installation when Android asks for permission, then complete setup.

**Requirements:** Android 7.0 (API 24) or later. An internet connection is required for catalog browsing, downloads, and synchronization.

## Visit the web store

- **Kanz Store:** [https://kanz-store.pages.dev/](https://kanz-store.pages.dev/)
- **Submit an app:** [Open the app submission page](https://kanz-store.pages.dev/)
- **Catalog source repository:** [ibra8y3-web/kanz](https://github.com/ibra8y3-web/kanz)

## Build from source

The Android application and its build script are maintained in the `android/` directory. The project currently uses a shell-based build process.

### Requirements

- JDK 17
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0

### Build steps

```bash
git clone https://github.com/ibra8y3-web/kanz-app.git
cd kanz-app/android

export KS_PASS="YOUR_KEYSTORE_PASSWORD"
bash build.sh
```

The script produces `android/almasdar-store.apk`.

> **Signing key:** Updates must be signed with the same keystore as the installed app. Keep `android/ks.jks` and its password backed up securely. Never publish signing credentials.

## Project structure

| Path | Description |
| --- | --- |
| `android/` | Android application source and build script |
| `release/kanz.apk` | APK artifact used by the release workflow |
| `version.txt` | Release version metadata |
| `docs/screenshots/` | App screenshots |
| `crawler/` and `config.json` | Catalog discovery and configuration |
| `tests/` | Offline crawler tests |

The catalog service and published catalog data are maintained separately in the [Kanz catalog repository](https://github.com/ibra8y3-web/kanz).

## Security

Catalog inclusion is not a guarantee of a manual security audit. Before installing an app, review its upstream repository, license, release notes, and requested permissions.

To report a security issue, see [SECURITY.md](SECURITY.md). For contribution guidelines, see [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Kanz is distributed under the [MIT License](LICENSE).
