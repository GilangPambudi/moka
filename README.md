<div align="center">

# Moka

**Mobile Klip-Klop: cut a part of a YouTube, TikTok or Instagram video, fully on your Android phone.**

[![Build](https://img.shields.io/github/actions/workflow/status/GilangPambudi/moka/build.yml?branch=main&style=flat-square&label=Build)](https://github.com/GilangPambudi/moka/actions/workflows/build.yml)
![Android 10+](https://img.shields.io/badge/Android-10%2B%20(API%2029)-1B7F5C?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

</div>

---

Moka is the native Android version of [Klip-Klop](https://klip.pambudi.dev). Paste or share a link, pick the start and end, and the clip is saved to the phone. There is no server: yt-dlp, Python, QuickJS and FFmpeg all run on the device.

## Status

Work in progress, built in iterations on the `dev` branch.

| Iteration | What | State |
|---|---|---|
| 0 + 1 | Project, CI, both styles, onboarding, engine, link reading, settings | in progress |
| 2 | Preview player, range picker with zoom, time boxes, quality and format | planned |
| 3 | Download job, notification, save to the gallery | planned |
| 4 | History | planned |
| 5 | Instagram login, polish | planned |

## Two styles

- **Classic** (default): Klip-Klop's black and white look with IBM Plex Mono.
- **Modern**: the violet Material 3 Expressive look shared with Protol, with wallpaper colours on Android 12+.

Switch in Settings → Appearance → Style. Theme (light/dark), navigation bar and tab order work in both.

## How it works

- [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) 0.18 bundles Python 3.12, yt-dlp, QuickJS (for YouTube's JavaScript challenges) and FFmpeg as native libraries. Moka unpacks them on first start and updates yt-dlp from its GitHub releases.
- Reading a link uses the same yt-dlp call as Klip-Klop's `/api/info`; cutting uses the same `--download-sections` approach as Klip-Klop's server.
- Only `arm64-v8a` is built.

## Building from source

JDK 21 and the Android SDK (compile SDK 37) are needed.

```bash
./gradlew testDebugUnitTest   # link parser and file name tests
./gradlew assembleRelease     # signed with signing/debug.keystore unless MOKA_KEYSTORE is set
```

CI builds a test APK on every push to `main` and `dev`, and publishes a release for tags `v*`. A release key is used when the `MOKA_KEYSTORE_BASE64`, `MOKA_KEYSTORE_PASSWORD`, `MOKA_KEY_ALIAS` and `MOKA_KEY_PASSWORD` secrets are set.

## License

[MIT](LICENSE)
