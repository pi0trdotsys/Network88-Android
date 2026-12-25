<div align="center">

<img src="docs/screenshots/app_icon.png" width="96" alt="">

# Network88

**An Android app that measures how fast your internet connection is and keeps a history of the results.**

🇬🇧 English · [🇵🇱 Polski](README.pl.md)

[![CI](https://github.com/pi0trdotsys/Network88-Android/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/Network88-Android/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/pi0trdotsys/Network88-Android)](https://github.com/pi0trdotsys/Network88-Android/releases/latest)
![Android 5+](https://img.shields.io/badge/Android-5%2B-3DDC84?logo=android&logoColor=white)
[![License](https://img.shields.io/github/license/pi0trdotsys/Network88-Android)](LICENSE)

[**Download**](https://github.com/pi0trdotsys/Network88-Android/releases/latest) · [Changelog](CHANGELOG.md) · [Report a problem](https://github.com/pi0trdotsys/Network88-Android/issues)

</div>

One button measures download, upload and ping in about 20 seconds. The test uses several connections at once, so it doesn't show too little on a fast link. Every result goes to a history stored only on the phone.

## Screenshots

| Test result | History |
|---|---|
| <img src="docs/screenshots/en/home.png" width="240" alt="Main screen: a round gauge with 94.2 Mbps, download, upload, ping, IP address, subnet mask and the Run test again button"> | <img src="docs/screenshots/en/history.png" width="240" alt="Measurement history: a list of results with the date, download, upload, ping, IP address and subnet mask"> |

*The screens show sample data.*

The notification after a test:

<img src="docs/screenshots/en/notification.png" width="420" alt="Notification: Usable, but slow, 9.9 Mbps down, 9.5 Mbps up, tap to open Network88 and test again">

## Features

- **Download and upload speed:** in Mbps, on a round gauge that moves during the test.
- **Ping:** the time in which google.com answers, in milliseconds.
- **Your address on Wi-Fi:** the IP address of the phone in the local network and the subnet mask.
- **A verdict in plain words:** the notification after a test says whether the connection is fast or slow, and opens the app when you tap it.
- **History:** the 100 most recent results with the date. The last one is on the screen as soon as you open the app.
- **A test that isn't lost:** it keeps running when you rotate the phone.
- **Polish and English:** the app follows the language of your phone, and the **Language** button lets you choose one yourself.
- **Updates from inside the app:** you see every change first, then the app downloads, checks and installs the new version.

## Getting started

### Install

1. On a phone with Android 5 or newer, download `Network88-<version>.apk` from the [latest release](https://github.com/pi0trdotsys/Network88-Android/releases/latest).
2. Open the file. Android asks whether your browser may install apps; allow it and confirm.
3. On new phones Google Play Protect may stop the installation, because the app was built for an older Android. If you trust this project, choose **More details** and then **Install anyway**.
4. Open the app and tap **Run speed test**.

A test uses the whole connection for about 20 seconds. At 100 Mbps the download alone is about 125 MB, so be careful with mobile data.

### Update

The app looks for a new version when you open it, at most every 6 hours. About once a day it also checks in the background, even if you never open it, and sends one notification per version, with the list of changes and an **Update** button. A checkbox in the **Updates** window turns the notifications off. Before the update it lists every change since your version, including the versions you skipped. Then it downloads the APK, checks its SHA-256, package name, version and signature, and hands it to Android. The first time, Android asks whether Network88 may install apps. Your history stays, and after the update the app shows once what is new.

You can also check yourself with the **Updates** button on the main screen, where the history of changes is kept. An update and a speed test never run at the same time.

Versions older than 2.2 can't update themselves. Install the new APK over the old one once. On Android older than 7.1 the app doesn't look for updates, so there you always do it this way.

### Build from source

You need JDK 17 and the Android SDK (API 31).

```sh
git clone https://github.com/pi0trdotsys/Network88-Android.git
cd Network88-Android
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Your own build is signed with a different key than the released one, so uninstall the released app first. This deletes its history.

## How the test works

1. Download and upload are measured one after the other, so that they don't take the connection away from each other.
2. For download the app opens 6 connections at once, for upload 4, all to a nearby server of Cloudflare (`speed.cloudflare.com`), and adds up the transferred data. One connection to a distant server can't fill a fast link, which is why simple tests show too little.
3. Each part takes about 10 seconds. The first 2 are not counted, because a connection needs a moment to reach full speed.
4. At the end the app sends one ping to google.com.

The scale of the gauge is logarithmic: it is full at 1000 Mbps. The verdict depends only on the download speed:

| Download | Verdict |
|---|---|
| from 150 Mbps | ⚡ Blazing fast connection |
| from 50 Mbps | 🚀 Fast connection |
| from 15 Mbps | ✅ Solid connection |
| from 5 Mbps | 🐢 Usable, but slow |
| below 5 Mbps | ⚠️ Very slow connection |

## History file

The app keeps the results in `measurements.json` in its private storage, the newest first, at most 100 of them. **Clear history** in the menu of the history screen deletes them all. One entry looks like this:

```json
{
  "timestamp": 1751800200000,
  "downloadMbps": 94.2,
  "uploadMbps": 12.7,
  "pingMs": 24,
  "ipAddress": "192.168.0.14",
  "subnetMask": "255.255.255.0"
}
```

`timestamp` is the time in milliseconds since 1970. `pingMs` is `-1` when there was no answer, and the address and the mask are empty without Wi-Fi.

## Privacy

- Results, with the local IP address, stay on the phone. If Android's own backup is turned on, it may include them. There is no account and no analytics.
- The app connects to three places: Cloudflare during a test, where it downloads and sends meaningless data, google.com for the ping, and GitHub for the list of this project's releases (when you open the app and about once a day in the background) and an update you ask for. It sends nothing about you or your results; each of them sees your IP address, like any website.

## Tech stack

- **Android app:** Java, Material Components (dark theme), AndroidX (AppCompat, ConstraintLayout, RecyclerView), View Binding; the gauge is drawn in the app's own view
- **Speed test:** [OkHttp](https://github.com/square/okhttp)
- **History:** JSON, with `org.json`
- **Android versions:** from 5.0 (`minSdk 21`), built for Android 12 (`targetSdk 31`)
- **GitHub Actions:** tests, builds, security checks and releases

## Development

The code is in `app/src/main/java/com/example/network88/`.

| File or folder | What it does |
|---|---|
| `MainActivity.java` | the main screen, the ping, the address and the notification |
| `AppLanguage.java`, `res/values/`, `res/values-pl/` | the language and the texts in English and Polish |
| `SpeedGaugeView.java` | the gauge |
| `speedtest/` | the speed test |
| `data/` | the results and the history file |
| `HistoryActivity.java`, `HistoryAdapter.java` | the history screen |
| `update/` | updates from inside the app |
| [`CHANGELOG.md`](CHANGELOG.md) | changes in every version; the app shows the same text before and after an update |

The first command runs the tests, also that every text exists in both languages, and Android Lint; GitHub Actions does the same for every change. The second one needs a connected, unlocked phone or an emulator with internet access and also rotates the screen during a real test:

```sh
./gradlew testDebugUnitTest lintDebug
./gradlew connectedDebugAndroidTest
```

To release a version, raise `versionName` and `versionCode` in `app/build.gradle`, describe the changes in `CHANGELOG.md` (in Polish, then in English under `### English`), merge, and run the **Release** workflow in GitHub Actions.

## Project status

Active. Known limitations:

- Play Protect may block the installation on new phones, because the app was built for Android 12.
- On Android 5.0 to 7.1 the app was checked only in automated tests, not on a phone.
- The IP address and the subnet mask appear only on Wi-Fi.
- Version 2.1 doesn't open on Android 7.1 and older, and rotating the phone during a test closes it. Newer versions don't have these problems.

## License

MIT, see [LICENSE](LICENSE).
