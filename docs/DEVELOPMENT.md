# Development

- `app/src/main`: shared launcher, local HTML UI, photo/icon features, network indicators and VPN widget integration, plus an opt-in hash-checked nature-photo downloader. Both editions declare Internet permission.
- `app/src/full`: video player/controller, provider API, video trust configuration and notices.
- `app/src/lite`: photo-only controller and Lite label.

The bootstrap exposes the edition's video capability to the UI. Lite hides video controls and excludes the implementation from its APK.

Use JDK 21, Android SDK Platform 35 and the checked-in wrapper:

```sh
./gradlew :app:assembleFullDebug :app:assembleLiteDebug
python3 scripts/check-source.py
```

Keep SDK paths, local media, signing keys and build outputs out of Git. GitHub Actions builds both debug variants and uploads test APK artifacts. Public release APKs are built separately and signed locally with a private persistent release key; GitHub Actions does not have that key. Release assets include APK SHA-256 checksums and the public signing-certificate fingerprint. Never upload the keystore or its password.

Packaging validation compiles both variants and checks Lite's manifest/DEX/assets for absence of video and provider code. Device validation should cover remote navigation, Home/Back, persistence, photo imports, icon packs, optional VPN setup and Full's video lifecycle/failure fallback.

App brand glow uses CSS borders and static shadows on focused/hovered app tiles, with no Rive dependency or continuous pulse. AppAccent samples a 24×24 original Android icon once per app per activity; the UI uses curated colours for known brands and validates sampled RGB values before use. The Appearance preference defaults on for existing installs and persists an explicit off selection.

## Publishing a stable update

Increase versionCode and versionName. Build and sign both release variants with the original public key. Put the files in a clean directory named as stillframe-full-X.Y.Z.apk and stillframe-lite-X.Y.Z.apk. With Android build tools on PATH, run:

    python3 scripts/release-feed.py DIRECTORY X.Y.Z "Short release notes"

Attach the two versioned APKs, their stable copies stillframe-full.apk and stillframe-lite.apk, and the generated full.json and lite.json to the same stable GitHub release tagged vX.Y.Z. Set it as latest only after uploading all six assets. Test all four /releases/latest/download/ URLs. Keep prereleases out of the stable feed.

For a Lite-only update, also put the previous versioned Full APK and its full.json in the release directory. Pass `--full-version X.Y.Z` with the previous Full version to release-feed.py. Upload the unchanged Full files, both stable aliases, the versioned Lite APK and both descriptors. Verify that the Full descriptor still names the original Full release.
