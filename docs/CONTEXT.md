# Moka: handoff context

Everything a new session needs to continue Moka without the chat it was built in (10 Dec 2026).
Read this first, then `docs/PROJECT.md` for the full spec.

## Sources

| What | Where |
|---|---|
| Full spec (PRD, SRS, 46 FRs, 22 NFRs, data, screens, motion, errors, iterations, risks), Indonesian | `docs/PROJECT.md` (export of the Claude doc "Moka: dokumen proyek"; its three diagrams are placeholders in the export) |
| Clickable mockup, both styles | `docs/mockup/Classic.dc.html`, `docs/mockup/Modern.dc.html` (Claude design-canvas files; they need the canvas runtime to render). `moka.src.html` is the template both were made from (`__SKIN__` = `mono` or `gdds`) |
| Source app Moka ports | Klip-Klop web app (Next.js + yt-dlp + ffmpeg): `src/lib/platforms.ts`, `filenames.ts`, `downloader.ts`, `preview.ts`, `src/app/api/info/route.ts`, `src/app/globals.css`, `scripts/*.test.mjs` |
| App Moka copies its shell from | Protol (`GilangPambudi/protol`): theme, nav bar, settings, CI, signing |

## Status

- Branch `dev` has every iteration (0 to 7, one commit each), all CI runs green. `main` = `dev` up to the crash reporter commit.
- Releases: **v0.1.0** and **v0.1.1** (v0.1.1 adds the crash screen) on GitHub Releases.
- **v0.1.0 crashes right after launch on a Galaxy S21 FE** (One UI shows "Moka is crashing frequently"). Cause unknown: no log was available. Nothing has run on a phone yet, so treat every screen as untested.
- v0.1.1 opens a plain-view crash screen (separate `:crash` process) with Copy and Share, so the stack trace can be read on the phone. With a phone on USB, use adb instead.

## First job: find the startup crash

```bash
./gradlew assembleDebug                       # debug = no R8; appId dev.pambudi.moka.debug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c && adb shell monkey -p dev.pambudi.moka.debug 1
adb logcat -b crash -d                        # the stack trace
```

Then the same with the release APK (`./gradlew assembleRelease`, appId `dev.pambudi.moka`). If only release crashes, it is R8 (`isMinifyEnabled` + `isShrinkResources` in `app/build.gradle.kts`, rules in `app/proguard-rules.pro`).

Suspects, most likely first (none confirmed):
1. R8 in release: Jackson inside youtubedl-android, kotlinx.serialization classes outside `dev.pambudi.moka.data` (`engine/FormatInfo`), WorkManager, Media3.
2. `MokaApp.onCreate` work on the main thread: `Library.init` (JSON file), `Notifier.ensureChannels`, `Downloads.sweep`, `WorkManager` (androidx.startup).
3. Classic style is the default and the only one using IBM Plex Mono (`ui/theme/Theme.kt`: `PlexMono`, `typographyOf`, `ClassicShapes`, `MaterialExpressiveTheme(shapes = …)`).
4. `Locales.apply` in `MainActivity` recreating the activity on first run.
5. Manifest additions: WorkManager `SystemForegroundService` merge (`dataSync`), `CancelReceiver`, `PROCESS_TEXT` filter.

## Build, test, release

- No local Android SDK was available in the original session; CI (`.github/workflows/build.yml`) was the compiler. Each push to `main`/`dev` runs `testDebugUnitTest` then `assembleRelease` and uploads `Moka-buildN.apk`.
- Unit tests (pure Kotlin): `app/src/test/java/dev/pambudi/moka/` (link parser ported from Klip-Klop's tests, file names, time boxes, zoom window, quality and size estimate).
- Strings: edit `tools/strings.py` (English + Indonesian side by side), then `python3 tools/gen_strings.py`. Never edit `res/values*/strings.xml` by hand.
- **Release: never push a tag** (the Claude session's git access refuses tag pushes with 403, and it is not needed). Dispatch the workflow; `softprops/action-gh-release` creates the tag and release:
  ```bash
  gh api -X POST repos/GilangPambudi/moka/actions/workflows/build.yml/dispatches -f ref=main -f 'inputs[version]=v0.1.2'
  ```
  A dispatch on `main` shares the concurrency group with the push build of `main`, which then shows as cancelled; harmless.
- Commits: Conventional Commits (`feat(scope): …`), English, no AI attribution trailers. Work on `dev`; `main` only gets green builds.
- Signing: `signing/debug.keystore` (password `android`) unless `MOKA_KEYSTORE_*` secrets exist. License: GPL-3.0 (bundles youtubedl-android GPL-3.0 and GPL FFmpeg).

## Code map (`app/src/main/java/dev/pambudi/moka`)

| File | Role |
|---|---|
| `MokaApp.kt` | Installs `CrashReporter`, inits `AppStore`, `Library`, notification channels, Instagram state; resumes queued jobs |
| `MainActivity.kt` | Edge to edge, locale, theme; takes `ACTION_SEND` / `PROCESS_TEXT` links and notification extras (retry, open History) |
| `CrashReporter.kt` | Uncaught-exception handler + `CrashActivity` (plain views, `:crash` process) |
| `data/Models.kt`, `AppStore.kt` | `Settings` (style CLASSIC/MODERN, theme, palette, nav, tabs, language, default quality/format, video folder) in SharedPreferences `moka`; share/tab request flows |
| `data/Library.kt` | `ClipRecord` (history) and `JobRecord` (downloads) in `filesDir/library.json`; active jobs become INTERRUPTED on a new process |
| `data/Output.kt` | `OutputFormat` MP4, MP3, M4A, OGG, OPUS |
| `engine/Engine.kt` | youtubedl-android wrapper: prepare/init, first-run yt-dlp update, version, reset to bundled, probe (Klip-Klop's info call; local MP4 preview for TikTok/IG), error classification to `E_*` codes |
| `engine/Downloads.kt`, `DownloadRunner.kt` | Queue drained by one foreground `DownloadWorker`; yt-dlp args ported from Klip-Klop `downloader.ts` (`--download-sections`, `--force-keyframes-at-cuts`, m4a audio source); progress from a `--progress-template` |
| `engine/Saver.kt` | MediaStore save (Movies/Moka, Download/Moka, Music/Moka) with " (2)" names, metadata, 320 px thumbnails, exists/delete |
| `engine/Notifier.kt` | Progress (Cancel), done (Play, Share), failed (Retry) notifications |
| `engine/Instagram.kt` | WebView cookies → Netscape `noBackupFilesDir/ig_cookies.txt`, passed with `--cookies` |
| `player/PreviewPlayer.kt` | `MokaPlayer` (one ExoPlayer, UI state flow, stop-at-End ticker); `PreviewPlayer` singleton for the Clip tab |
| `ui/AppRoot.kt` | Pager with 3 tabs, nav bar hide on scroll, pushed pages (Engine, details, Instagram, licenses), full-screen player |
| `ui/NavBar.kt`, `Common.kt`, `PlayerViews.kt` | Nav bar (4 styles, centre paste button), shared rows/cards/snackbars, video player with controls, seek bar with range band |
| `ui/theme/Theme.kt` | Classic (Klip-Klop mono tokens, Plex Mono, 8 dp, 2 dp borders) and Modern (GDDS violet, Figtree, wallpaper colours) via `LocalStyle` |
| `ui/screens/ClipScreen.kt`, `ClipSession.kt`, `EditorCards.kt`, `JobCard.kt` | Clip tab: URL field + platform menu, clipboard chip, player area, info, range card (zoom slider, HH:MM:SS boxes, ±1, use position, `?t=` offer), output card, download + progress card |
| `ui/screens/HistoryScreen.kt`, `ClipDetailsScreen.kt` | History groups/filters/queue/menu/delete-undo/missing files; details page |
| `ui/screens/SettingsScreen.kt`, `EngineScreen.kt`, `InstagramScreen.kt`, `LicensesScreen.kt`, `OnboardingScreen.kt` | The rest |
| `util/` | `LinkParser` (platforms.ts port), `Filenames`, `Quality`, `TimeText`, `Range` (zoom window), `Locales`, `Clipboard`, `ClipIntents`, `Cache` |

## Decisions (with the owner)

- Name Moka, package `dev.pambudi.moka`, YouTube + TikTok + Instagram, English default with Indonesian, Instagram login in v1.
- Two styles ship in the app: **Classic** (default, Klip-Klop mono) and **Modern** (violet GDDS like Protol). Same layout, only tokens differ.
- Engine: youtubedl-android 0.18.1 (Python 3.12, QuickJS, FFmpeg bundled); no Chaquopy, no separate native build workflow.
- Cutting: Klip-Klop's way (x264 re-encode of the section in yt-dlp/ffmpeg). Switch to Media3 Transformer only if a 1-minute 720p clip takes over 30 s on the Galaxy M23.
- APK target ≤ 60 MB (v0.1.0: 59.6 MB). arm64-v8a only, minSdk 29.
- License GPL-3.0. Repo public.
- Signing and CI like Protol; push per iteration to `dev`; this repo's commits and pushes need no approval; releases only when asked.

## Deviations from `docs/PROJECT.md`

- History and jobs in a JSON file, not Room (avoids KSP); settings in SharedPreferences, not DataStore.
- No "cut padding" setting (Transformer plan dropped).
- TikTok/Instagram preview = small MP4 downloaded to `cacheDir/preview` (≤ 200 MB, swept after 30 min), like Klip-Klop's `probeWithPreview`.
- Cancel stops the yt-dlp process instead of cancelling WorkManager work, so queued jobs survive.
- Notification Retry opens the app and retries there.
- Section downloads go through ffmpeg, so percent is often missing: the card shows the stage with an indeterminate bar.
- Instagram row says "Signed in" without @username.
- Engine page shows the yt-dlp version and bundled/updated; QuickJS/FFmpeg versions are not exposed by the library.
- Storage check refuses to start when free space < 3 × the size estimate (skipped when bitrates are unknown).

## Known gaps to check on a phone

- Every flow: onboarding (engine unpack + first update), probe per platform, preview (YouTube direct stream, TikTok/IG local file), range slider drag and zoom, time boxes, `?t=` offer, download per format, notifications, cancel, interrupted jobs after killing the app, history actions, missing-file marking, Instagram sign-in, engine update/reset, clear cache, both styles in light and dark, Indonesian strings, landscape.
- Speed of cutting on the M23 (decides Transformer).
