# Changelog

The app shows the same descriptions before and after an update. A new version is a new section at the top, written for the people who use the app.

## 2.2

- Update from inside the app (Android 7.1 or newer): a new version is offered with the full list of changes, downloaded, checked and installed in place. Your history stays.
- "Updates" on the main screen checks for a new version on demand and shows the history of changes.
- The app is in Polish and English. It follows the language of your phone, and the new "Language" button on the main screen lets you choose one yourself. Your history stays and is shown in both languages.
- Rotating the phone or closing the app during a speed test no longer crashes it. After a rotation the test keeps running.
- The app opens again on Android 7.1 and older.
- An animated splash screen with the NullPointer Studio logo.
- Once a day the app checks for a new version in the background and sends a notification with the changes and an "Update" button. The checkbox is in the "Updates" window. It needs Android 7.1 or newer.

## 2.1 (2026-07-08)

New look.

- New app icon, also as a themed icon on Android 13.
- Redesigned home screen with an animated speed gauge that fills as the test runs.
- Colour-coded download and upload, and a clearer main button.
- The result notification leads with a verdict on the connection, shows download, upload and ping on one line, and opens the app when tapped.

## 2.0.2 (2026-07-06)

Accurate measurements.

- Fast connections are no longer under-reported (for example 10 Mbps on a 250 Mbps line). The test uses several parallel connections to Cloudflare's global network.
- The warm-up at the start of a test no longer lowers the result.
- All test traffic is encrypted (HTTPS).
- Ping values are checked before they are shown and saved.

## 2.0.1 (2026-07-06)

- The speed test works again. The server used before was unreachable and every test ended with an error.
