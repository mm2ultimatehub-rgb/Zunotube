# ZunoTube

ZunoTube is an independently branded Android video client built from the NewPipe codebase.

## App identity

- Display name: ZunoTube
- Android application ID: `com.mm2ultimatehub.zunotube`
- Initial ZunoTube version: `0.1.0`
- Visual identity: charcoal background, metallic red, and silver
- Android package namespace remains the upstream Java/Kotlin namespace for source compatibility; the installable application ID is separate.

## Upstream and licensing

This project contains code derived from NewPipe. The upstream GPL-3.0-or-later license and relevant copyright notices remain applicable. Renaming, changing the icon, or redesigning the interface does not remove those obligations. Keep the corresponding source and license notices available when distributing builds.

## Release signing

The Android release workflow accepts these repository Actions secrets:

- `ZUNOTUBE_KEYSTORE_BASE64`
- `ZUNOTUBE_KEYSTORE_PASSWORD`
- `ZUNOTUBE_KEY_ALIAS`
- `ZUNOTUBE_KEY_PASSWORD`

Use a persistent release keystore and keep it private. Without all four secrets, the workflow deliberately labels its Release APK as unsigned; Android will not install that artifact until it is signed.
