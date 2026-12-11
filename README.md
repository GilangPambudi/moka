<div align="center">

# Moka

**Mobile Klip-Klop: cut a part of a YouTube, TikTok or Instagram video, fully on your Android phone.**

[![Build](https://img.shields.io/github/actions/workflow/status/GilangPambudi/moka/build.yml?branch=main&style=flat-square&label=Build)](https://github.com/GilangPambudi/moka/actions/workflows/build.yml)
![Android 10+](https://img.shields.io/badge/Android-10%2B%20(API%2029)-1B7F5C?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square)
[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square)](LICENSE)

</div>

---

Moka is a native Android version of [Klip-Klop](https://klip.pambudi.dev). Paste or share a link, pick the start and end, and the clip is saved to the phone. There is no server: yt-dlp, Python, QuickJS and FFmpeg all run on the device.

## Features

- Paste a link or share a video to Moka from YouTube, TikTok, Instagram or the browser
- Reads the title, length and available qualities on the phone
- Preview player with Klip-Klop's controls: tap to play, double-tap to jump 5 s, full screen
- Downloads in the background with a notification; clips land in Movies/Moka or Music/Moka
- History with filters, share, open with, cut again and delete with undo
- Two styles: Classic and Modern, each with light and dark themes
- English and Bahasa Indonesia
- yt-dlp can be updated from inside the app when a site changes
- Updates itself from GitHub Releases: Settings → About → Update app checks the latest release, downloads the APK, verifies its SHA-256 and opens Android's installer (no check on app start)
- Floating navigation bar whose active highlight fills the whole tab slot and slides with the swipe

## Two styles

- **Classic** (default): Klip-Klop's black and white look with IBM Plex Mono.
- **Modern**: the violet Material 3 Expressive look shared with Protol, with wallpaper colours on Android 12+.

Switch in Settings → Appearance → Style. Theme (light/dark), navigation bar and tab order work in both.

## How it works

```mermaid
flowchart LR
    A[Link from Share,<br/>paste or clipboard] --> B[yt-dlp probe<br/>title, length, qualities]
    B --> C[Preview player<br/>pick Start and End]
    C --> D[Download job<br/>yt-dlp + FFmpeg cut]
    D --> E[Movies/Moka<br/>or Music/Moka]
```

- [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) 0.18 bundles Python 3.12, yt-dlp, QuickJS (for YouTube's JavaScript challenges) and FFmpeg as native libraries. Moka unpacks them on first start and updates yt-dlp from its GitHub releases.
- Reading a link uses the same yt-dlp call as Klip-Klop's `/api/info`. YouTube previews stream straight from YouTube; TikTok and Instagram previews are small MP4 files in the cache.
- Cutting uses Klip-Klop's approach: `--download-sections` with `--force-keyframes-at-cuts`, so the clip starts and ends on the second you picked. Audio is cut from the m4a stream and converted with FFmpeg.
- Downloads run one at a time in a WorkManager foreground job, so they continue when Moka is closed.
- Instagram posts that need a login use the cookies from Settings → Accounts → Instagram, stored only on the phone.
- Only `arm64-v8a` is built.

## Building from source

JDK 21 and the Android SDK (compile SDK 37) are needed.

```bash
python3 tools/gen_strings.py  # after editing tools/strings.py
./gradlew testDebugUnitTest   # link parser, file names, range and size math
./gradlew assembleRelease     # signed with signing/debug.keystore unless MOKA_KEYSTORE is set
```

CI builds a test APK on every push to `main` and `dev`, and publishes a release for tags `v*`. A release key is used when the `MOKA_KEYSTORE_BASE64`, `MOKA_KEYSTORE_PASSWORD`, `MOKA_KEY_ALIAS` and `MOKA_KEY_PASSWORD` secrets are set.

## Download

Test builds are attached to each run on the [Actions](https://github.com/GilangPambudi/moka/actions/workflows/build.yml) page. Releases are on the [Releases](https://github.com/GilangPambudi/moka/releases) page.

## License

Moka is licensed under the [GNU General Public License v3.0](LICENSE), the same as youtubedl-android, which it bundles together with FFmpeg and other open source components. Settings → About → Open source licenses lists them.
