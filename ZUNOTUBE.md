# ZunoTube

ZunoTube is an independently branded Android video client built from the NewPipe codebase, focused on YouTube.

## App identity

- Display name: ZunoTube
- Android application ID: `com.mm2ultimatehub.zunotube`
- Visual identity: graphite, ice-turquoise, and soft silver
- Main browsing source: YouTube
- Offline media: downloaded audio and video are available from the in-app Downloads area
- Background playback: audio uses the persistent media service and its notification controls
- Offline video: video is rendered in-app and hands audio playback to the media service when the app is backgrounded

The Android package namespace remains the upstream Java/Kotlin namespace for source compatibility; the installable application ID is separate. The user-facing service selector is intentionally omitted so browsing, search, subscriptions, and the home page stay on YouTube.

## Upstream and licensing

This project contains code derived from NewPipe. The upstream GPL-3.0-or-later license and relevant copyright notices remain applicable. Renaming, changing the icon, or redesigning the interface does not remove those obligations. Keep the corresponding source and license notices available when distributing builds.

## Release signing

The Android release workflow accepts these repository Actions secrets:

- `ZUNOTUBE_KEYSTORE_BASE64`
- `ZUNOTUBE_KEYSTORE_PASSWORD`
- `ZUNOTUBE_KEY_ALIAS`
- `ZUNOTUBE_KEY_PASSWORD`

Use a persistent release keystore and keep it private. Releases are built only through the signed release workflow; the APK certificate is verified against the configured keystore before publication.
