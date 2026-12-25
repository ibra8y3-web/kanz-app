<div align="center">
  <img src="docs/icon.png" alt="Kanz app icon" width="112">

  <h1>Kanz · كنز</h1>
  <p><strong>Your home for discovering open-source Android apps.</strong></p>
  <p>Explore trusted open-source projects, find the apps you need, and manage downloads and updates — all in one place.</p>

  <p>
    <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest"><img src="https://img.shields.io/github/v/release/ibra8y3-web/kanz-app?label=Latest%20release" alt="Latest release"></a>
    <a href="https://github.com/ibra8y3-web/kanz-app/blob/main/LICENSE"><img src="https://img.shields.io/github/license/ibra8y3-web/kanz-app" alt="MIT License"></a>
    <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 7.0 or newer">
    <a href="https://github.com/ibra8y3-web/kanz-app/actions/workflows/release.yml"><img src="https://github.com/ibra8y3-web/kanz-app/actions/workflows/release.yml/badge.svg" alt="Release workflow"></a>
  </p>

  <p>
    <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest/download/kanz.apk"><strong>⬇ Download Kanz</strong></a>
    · <a href="https://ibra8y3-web.github.io/kanz/">Explore the catalog</a>
    · <a href="https://github.com/ibra8y3-web/kanz">Catalog repository</a>
  </p>
</div>

---

## About Kanz

Kanz is an open-source Android app store built to make discovering free and open-source software easier. Browse apps by category, search for what you need, review app details and releases, then download directly from a clean, lightweight interface.

The catalog brings together apps from community-maintained sources such as **F-Droid, IzzyOnDroid, F-Droid Archive, Guardian Project, CalyxOS, microG, Molly, Bitwarden and KDE**, alongside supported project discovery.

## Features

| Discover | Download |
| --- | --- |
| Browse apps by category and search by name. | Download apps and follow progress. |
| View descriptions, source projects and release history. | Continue to Android's installation screen. |
| Compare apps and explore available screenshots. | Review older releases when available. |

| Stay up to date | Make it yours |
| --- | --- |
| Check installed apps for available updates. | Save apps to favorites and custom lists. |
| Schedule update checks and Wi-Fi downloads. | Share lists and open Kanz links. |
| Refresh the catalog as new apps are published. | Export and restore your installed-app list. |

**A comfortable experience:** Kanz supports Arabic, English and French, with light, dark and system appearance modes.

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.jpg" alt="Kanz home screen" width="23%">
  &nbsp;
  <img src="docs/screenshots/categories.jpg" alt="Browse app categories" width="23%">
  &nbsp;
  <img src="docs/screenshots/home-sync.jpg" alt="Catalog synchronization" width="23%">
  &nbsp;
  <img src="docs/screenshots/downloads.jpg" alt="Download manager" width="23%">
</p>

## Download and install

**Get the latest official version:**

<p align="center">
  <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20Release-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="Download the latest Kanz release">
  </a>
</p>

1. Download the APK from the [latest release](https://github.com/ibra8y3-web/kanz-app/releases/latest), or [get it directly](https://github.com/ibra8y3-web/kanz-app/releases/latest/download/kanz.apk).
2. Open the downloaded file on your Android device.
3. When prompted, allow your browser or file manager to install apps.
4. Review the installation prompt and finish installing Kanz.

**Requirements:** Android 7.0 (API 24) or later. An internet connection is needed for catalog browsing, downloads and synchronization.

You can also browse the [Kanz web catalog](https://ibra8y3-web.github.io/kanz/).

## Build from source

The Android application and its custom build script are maintained in `android/`. The project currently uses a shell-based build process rather than a Gradle wrapper.

### Requirements

- JDK 17
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0
- The local toolchain layout expected by `android/build.sh`:

```text
android/
├── jdk-17.0.21.1+2/
├── sdk/
│   ├── build-tools/34.0.0/
│   └── platforms/android-34/android.jar
└── build.sh
```

### Build

```bash
git clone https://github.com/ibra8y3-web/kanz-app.git
cd kanz-app/android

# Set the password for your signing keystore.
export KS_PASS="YOUR_KEYSTORE_PASSWORD"

bash build.sh
```

The script produces `android/almasdar-store.apk`.

> **Signing key:** Updates must use the same keystore as the installed app. Keep `android/ks.jks` and its password backed up securely. Never publish them. A different keystore creates a different signing identity, so Android will not install that APK as an update to an app signed with the original key.

## Publishing a release

Automated releases are handled by [`.github/workflows/release.yml`](.github/workflows/release.yml). The workflow runs when `release/kanz.apk` or `version.txt` changes on `main` or `master`, and it can also be started manually.

To publish a new version:

1. Update the Android version name and version code in `android/app/AndroidManifest.xml`.
2. Set the matching version in `version.txt`. Its first value is used as the release tag.
3. Build and sign the APK using the existing release keystore.
4. Replace `release/kanz.apk` with the new APK.
5. Commit and push the APK and version metadata.

GitHub Actions creates the matching `v<version>` release, or replaces the APK asset if that tag already exists.

## Project structure

| Path | Description |
| --- | --- |
| `android/` | Android application source, manifest and build script |
| `release/kanz.apk` | APK artifact used by the release workflow |
| `version.txt` | Release version and Android version-code metadata |
| `docs/screenshots/` | Screenshots displayed in this README |
| `crawler/` and `config.json` | Catalog discovery and configuration |
| `tests/` | Offline crawler test suite |

The catalog service and its published data are maintained separately in the [Kanz catalog repository](https://github.com/ibra8y3-web/kanz).

## Security and trust

Kanz helps you discover open-source apps, but **catalog checks are not a substitute for a security audit**. Before installing an app, review its upstream repository, license, release notes and requested permissions. Android will always show the final installation prompt.

To report a security issue, read [SECURITY.md](SECURITY.md). For contribution guidelines, see [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Kanz is distributed under the [MIT License](LICENSE).

---

<div dir="rtl" align="right">

## كنز · Kanz

**كنز** متجر تطبيقات لأجهزة أندرويد، صُمّم ليسهّل عليك اكتشاف التطبيقات مفتوحة المصدر والوصول إليها من مكان واحد. ابحث عن التطبيقات، تصفّحها حسب الأقسام، اطّلع على تفاصيلها وإصداراتها، وحمّل ما تحتاجه من خلال واجهة بسيطة ومنظمة.

يجمع الكتالوج تطبيقات من مصادر ومجتمعات مفتوحة المصدر، من بينها **F-Droid وIzzyOnDroid وGuardian Project وCalyxOS وmicroG وMolly وBitwarden وKDE**، إلى جانب اكتشاف مشروعات أخرى مدعومة.

### المميزات

- **اكتشاف التطبيقات:** البحث بالاسم وتصفح التطبيقات حسب الأقسام.
- **تفاصيل واضحة:** الاطلاع على وصف التطبيق ومصدره وإصداراته المتاحة.
- **إدارة التنزيلات:** تحميل التطبيقات ومتابعة تقدم التنزيل.
- **متابعة التحديثات:** معرفة التحديثات المتاحة للتطبيقات المثبتة، مع إمكانية جدولة الفحص والتنزيل عبر Wi-Fi.
- **المفضلة والقوائم:** حفظ التطبيقات وإنشاء قوائم مخصصة ومشاركتها.
- **المقارنة والاستكشاف:** مقارنة التطبيقات وعرض الصور والإصدارات السابقة المتاحة.
- **النسخ الاحتياطي:** تصدير قائمة التطبيقات المثبتة واستعادتها.
- **واجهة تناسبك:** العربية والإنجليزية والفرنسية، مع الوضع الفاتح والداكن ووضع النظام.

### لقطات من التطبيق

<p align="center">
  <img src="docs/screenshots/home.jpg" alt="الشاشة الرئيسية" width="23%">
  &nbsp;
  <img src="docs/screenshots/categories.jpg" alt="أقسام التطبيقات" width="23%">
  &nbsp;
  <img src="docs/screenshots/home-sync.jpg" alt="مزامنة الكتالوج" width="23%">
  &nbsp;
  <img src="docs/screenshots/downloads.jpg" alt="التنزيلات" width="23%">
</p>

### التحميل والتثبيت

<p align="center">
  <a href="https://github.com/ibra8y3-web/kanz-app/releases/latest/download/kanz.apk">
    <img src="https://img.shields.io/badge/تحميل_كنز-أحدث_إصدار-2ea44f?style=for-the-badge&logo=android&logoColor=white" alt="تحميل أحدث إصدار من كنز">
  </a>
</p>

1. افتح [صفحة الإصدارات الرسمية](https://github.com/ibra8y3-web/kanz-app/releases/latest)، أو [حمّل ملف APK مباشرة](https://github.com/ibra8y3-web/kanz-app/releases/latest/download/kanz.apk).
2. افتح الملف بعد اكتمال التنزيل.
3. اسمح للمتصفح أو مدير الملفات بتثبيت التطبيقات عند ظهور طلب أندرويد.
4. راجع شاشة التثبيت وأكمل العملية.

**متطلبات التشغيل:** أندرويد 7.0 أو أحدث، واتصال بالإنترنت لتصفح الكتالوج وتنزيل التطبيقات ومزامنتها.

يمكنك أيضًا زيارة [كتالوج كنز على الويب](https://ibra8y3-web.github.io/kanz/).

### البناء من المصدر

يعتمد مسار البناء الحالي على JDK 17 وAndroid SDK 34 وأدوات البناء 34.0.0، باستخدام السكربت `android/build.sh`.

للاطلاع على خطوات البناء كاملة، راجع قسم [Build from source](#build-from-source) أعلاه.

**تنبيه بخصوص التوقيع:** يجب استخدام مفتاح التوقيع الأصلي `android/ks.jks` عند إصدار تحديث للتطبيق. احتفظ بنسخة آمنة من المفتاح وكلمة مروره، ولا ترفعهما إلى مستودع عام. استخدام مفتاح مختلف يمنع تثبيت التحديث فوق النسخة الموقعة بالمفتاح الأصلي.

### الأمان والثقة

وجود التطبيق في الكتالوج لا يعني أنه خضع لمراجعة أمنية يدوية. راجع مستودع المشروع الأصلي والترخيص وملاحظات الإصدار والصلاحيات المطلوبة قبل تثبيت أي تطبيق.

### المساهمة والترخيص

نرحب بالمساهمات والاقتراحات والبلاغات. راجع [دليل المساهمة](CONTRIBUTING.md) و[سياسة الأمان](SECURITY.md).

المشروع متاح بموجب [رخصة MIT](LICENSE).

</div>
