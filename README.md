# Sportzzz

Never miss the action.

Native Android sports dashboard for Formula 1, UFC and NBA with a Rust API. New installs connect automatically to https://sportzzz-gu1p.onrender.com/. Choose **Use demo** in Settings for simulated scores.

## Android downloads

When a test build is available, open [Releases](https://github.com/sucxay/sportzzz/releases) on your Android phone, select a prerelease and download **Sportzzz.apk** under Assets. Requires Android 8 or newer. Private repositories require a GitHub login with access.

## Development

- [Build, install and run on a physical phone](sportzzz/README.md)
- [Data sources and backend configuration](sportzzz/docs/providers.md)
- [Android](sportzzz/android) and [Rust](sportzzz/backend) source

## Publishing a test build

The manual Sportzzz debug build workflow checks the project without publishing. To publish a prerelease, push a new tag such as `v0.1.0-alpha.1` at the reviewed commit. The tag workflow runs Android assembly, JVM tests, instrumentation test compilation, lint, APK signature verification and the Rust checks. After both jobs pass it publishes the APK and SHA-256 checksum. Device tests require a separate phone.

The downloadable build is debug-signed and allows HTTP for development. Hosted runners generate temporary keys. A production release needs a stable private signing key, HTTPS and device validation.
