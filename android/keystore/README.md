# Release signing keystore

`universal-mt5-release.jks` is the **open-source sideload signing keystore** used by GitHub Actions to
produce signed, installable release APKs.

| Field    | Value          |
|----------|----------------|
| Store    | `universal-mt5-release.jks` |
| Alias    | `universalmt5` |
| Store/key password | `universalmt5` |
| Validity | 30 years       |

## Why is this committed?

Android refuses to install unsigned APKs (`App not installed` / `Invalid package`). Committing a public
keystore lets every CI build ship a **signed** APK with a **stable signing identity**, so releases
upgrade in place instead of forcing an uninstall.

This keystore is **not** a secret and must **never** be used for Google Play publishing.

## Using your own keystore

Add these repository secrets — the build prefers them automatically:

- `ANDROID_KEYSTORE_BASE64` — `base64 -w0 your-release.jks`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Note: switching signing identities means users must uninstall the previous build once.
