# ZunoTube release and versioning

## Automatic versions

Every successful build from the `dev` or `zuno-customize` branch receives a unique patch release based on the GitHub Actions workflow run number:

- Version name: `0.1.<run number>`
- Android version code: `2000 + run number`
- Release tag: `v0.1.<run number>`

The workflow builds a Release APK, verifies the package signature against the configured ZunoTube keystore, creates a SHA-256 checksum, and publishes a GitHub Release. The app's update checker reads the latest release and compares its Android version code with the installed app.

For a manually selected semantic-version tag such as `v0.2.0`, the workflow uses the tag as the version name and calculates a monotonically increasing version code using the major, minor, and patch values.

## Required GitHub Actions secrets

Configure these four repository secrets. They must all refer to the same persistent keystore:

- `ZUNOTUBE_KEYSTORE_BASE64`
- `ZUNOTUBE_KEYSTORE_PASSWORD`
- `ZUNOTUBE_KEY_ALIAS`
- `ZUNOTUBE_KEY_PASSWORD`

The build fails rather than publishing an unsigned APK when any secret is missing, the keystore cannot be opened, or the resulting APK certificate does not match the configured keystore.

## Signing key safety

Never commit the keystore or its passwords to this repository. Keep a separate encrypted backup of the keystore. Every future release must use the same signing certificate so Android can install it as an update.

## Upstream licensing

ZunoTube contains code derived from NewPipe and must continue to comply with the upstream GPL-3.0-or-later license. Keep copyright notices, license texts, and corresponding source code available when distributing builds.
