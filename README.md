<p align="center">
  <img src="docs/screenshots/app_icon.png" width="112" alt="Network88 app icon">
</p>

# Network88 (Network88-Android)

**Android network speed test: download/upload, ping, IP info and history · Test prędkości sieci na Androida: pobieranie, wysyłanie, ping, informacje o IP i historia**

[![CI](https://github.com/pi0trdotsys/Network88-Android/actions/workflows/ci.yml/badge.svg)](https://github.com/pi0trdotsys/Network88-Android/actions/workflows/ci.yml)
[![License](https://img.shields.io/github/license/pi0trdotsys/Network88-Android)](LICENSE)

*Speed test, reimagined.*

Network88 is a network utility app that measures your connection quality and keeps a local history of every test. It runs a proper multi-connection speed test with a live animated gauge, and stores each result as JSON on the device.

### Screenshots

<p>
  <img src="docs/screenshots/home.png" width="240px" alt="Home screen with the animated speed gauge and download, upload, ping, IP and subnet results">
  &nbsp;
  <img src="docs/screenshots/notification.png" width="240px" alt="Result notification with a connection-quality verdict and the measured speeds">
  &nbsp;
  <img src="docs/screenshots/history.png" width="240px" alt="Measurement history screen listing previous speed tests">
</p>

## Features

- Measure **download speed** (Mbps)
- Measure **upload speed** (Mbps)
- Send a **ping** and read the round-trip time in ms
- Show your **IP address** and **subnet mask**
- A live, animated **speed gauge** that fills as the test runs
- **Measurement history** persisted locally as JSON, viewable in-app
- Restores your **last result** on launch so the screen is never empty
- Result notification with a **connection-quality verdict** and one-tap reopen
- **Updates from inside the app**, always with the full list of changes, including those of skipped versions

## Tech stack

- Java, minSdk 21 / targetSdk 31
- Material Components (dark theme, cards, circular progress)
- AndroidX (AppCompat, ConstraintLayout, RecyclerView), View Binding
- [OkHttp](https://github.com/square/okhttp) for the multi-connection speed test
- `org.json` for local history persistence

## Getting started

Download the latest APK from the [latest release](https://github.com/pi0trdotsys/Network88-Android/releases/latest) (requires Android 7.0 or above).

To build it yourself you need JDK 17 and the Android SDK:

```sh
./gradlew :app:assembleDebug
```

CI also runs the unit tests and lint: `./gradlew testDebugUnitTest lintDebug`. `RotationTest` needs a phone: `./gradlew connectedDebugAndroidTest`.

## How the speed test works

Download and upload run **sequentially** (never at the same time) so they don't compete for the same link. Each phase opens **several parallel connections** to Cloudflare's global CDN (`speed.cloudflare.com`) and sums the bytes transferred - a single connection to a distant server can't saturate a fast link, which is the classic reason a naive test under-reports high-speed connections. The rate is measured over a steady-state window **after discarding an initial warm-up** (TCP slow-start), so the ramp-up doesn't drag the number down.

## Updates

When the app opens, at most every six hours, it reads the public list of this repository's releases. If there is a newer one, it shows everything that changed since the installed version, downloads the APK, checks its size, SHA-256, package, version and signature, and hands it to Android's installer. An update and a speed test never run at the same time. On Android older than 7.0 the app does not look for updates. Nothing about you or your measurements is sent. The descriptions come from [CHANGELOG.md](CHANGELOG.md).

## Measurement history (JSON)

Every completed test is appended to `measurements.json` in the app's private storage (newest first, capped at the 100 most recent entries). Each entry stores the timestamp, download and upload rates, ping, IP address and subnet mask:

```json
[
  {
    "timestamp": 1751800200000,
    "downloadMbps": 94.2,
    "uploadMbps": 12.7,
    "pingMs": 24,
    "ipAddress": "192.168.0.14",
    "subnetMask": "255.255.255.0"
  }
]
```

## Project status

Active

## License

MIT - see [LICENSE](LICENSE)
