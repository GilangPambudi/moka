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

- Branch `dev` has every iteration (0 to 7), the startup crash fixes and the first round of on-phone UI fixes. Releases: **v0.1.0**, **v0.1.1** (crash screen), and the next release with the fixes below.
- **Startup crash (v0.1.0, v0.1.1), fixed 10 Dec 2026, found on a Galaxy M23 over adb.** Release only (debug ran fine), so R8. Two causes, one rule each in `app/proguard-rules.pro`:
  1. `NoSuchMethodException: androidx.work.impl.WorkDatabase_Impl.<init>` from `androidx.startup.InitializationProvider`, before `Application.onCreate` (which is why the v0.1.1 crash screen never showed). WorkManager 2.10 pulls Room 2.6.1, whose consumer rule keeps `*_Impl` classes but not their no-arg constructor, and R8 full mode strips it. Fix: `-keep class * extends androidx.room.RoomDatabase { <init>(); }`.
  2. Engine stuck on "failed": `RuntimeException: class AsiExtraField is not a concrete class` in `YoutubeDL.initPython` → `ZipUtils.unzip`. commons-compress 1.12 creates zip extra-field classes with `newInstance()`, and R8 removed their constructors. Fix: `-keep class * implements org.apache.commons.compress.archivers.zip.ZipExtraField { <init>(); }`.
- On the M23 (release build): onboarding reaches engine "Ready" (yt-dlp updated on first run), and a YouTube probe and preview work. A YouTube probe takes about 40 s.
- To debug on a phone: `./gradlew assembleDebug` (no R8, appId `dev.pambudi.moka.debug`) or `assembleRelease` (appId `dev.pambudi.moka`), `adb install -r …`, `adb shell monkey -p <appId> 1`, `adb logcat -b crash -d`. R8 removals are listed in `app/build/outputs/mapping/release/usage.txt`; obfuscated names resolve through `mapping.txt`.
- UI changes from the first phone review (owner's notes): Klip-Klop slogan as subtitle; file names use `-`; phone-style player (back 5 / play / forward 5 in the middle, time and mute/fullscreen at the bottom, no stop button, no range marks), portrait again after leaving full screen; trim-frame range slider; ±1 buttons dropped (FR-21); one Preview button; Whole video next to Clip length; Format and Quality as two dropdowns like Klip-Klop mobile; size estimate hidden (still used for the storage check); Classic buttons 8 dp (`StyleSpec.button`), Modern stays pill; "floating with paste" nav style dropped; navbar indicator fills the tab slot like Sheesh's `FloatingPillNavBar`; real YouTube/TikTok/Instagram logos (Simple Icons paths, monochrome).
- Second round: Preview/Download can be pinned above the navbar once a video is loaded (Settings → "Pin Preview and Download", on by default; not yet confirmed on a phone). Download shows its stage ("Fetching video info", Downloading, Cutting with a percent from ffmpeg's `-progress`, Saving). Quality labels follow YouTube's `format_note` (a 3840×1920 video is 2160p, not 1920p), and downloads pick the stream with `-S res:<label>` instead of a `height<=` filter, which also fits vertical videos. Instagram login was blank: the WebView needs explicit `MATCH_PARENT` layout params (same fix as Streaktok's login).
- YouTube probe: it took about 40 s on the M23, almost all of it QuickJS solving the player JS challenge (youtubedl-android passes `--js-runtimes quickjs:` and `--no-cache-dir` unless a request sets `--cache-dir`; a cache did not help). The probe now uses `player_client=default,android_vr;player_skip=js`: about 5 s on an S21 FE, full quality list, and a 360p `android_vr` preview link. That link answers 403 to a request over about 3 MB or an open `Range`, so the player reads it in 1 MB chunks (`player/ChunkedDataSource.kt`). Downloads still solve the challenge.
- Screens outside a `Scaffold` had black text in dark mode (Compose's default content color); `MainActivity` now wraps the app in a `Surface`.
- Version codes are 1000 + the CI run number, so a CI APK installs over a local test build.
- From now on, phone testing uses the APK built by GitHub Actions, not local builds.
- 12 Dec 2026, "perfect navbar actived": both floating nav styles (Floating, Floating with labels) now share one layout like Sheesh's `FloatingPillNavBar`: equal `weight(1f)` slots in a row padded 6 dp, the indicator fills the whole slot (icon and label), keeps its size and only slides with the pager; active icon and label share one colour (Modern `onPrimaryContainer`, Classic `onPrimary`), label not bold; ripple clipped to the indicator shape. Modern bar: 1 dp `outlineVariant` 65% border + shadow; Classic keeps its 12 dp bar, 2 dp `outline` border and 8 dp indicator. The two floating styles now differ only by icon size (24 vs 22 dp).
- 12 Dec 2026, in-app updater: Settings → About → "Update app" (replaces the plain Version row and shows the version). Tap → `releases/latest` → dialog "Version X is available" with trimmed notes, Update / Later → install permission once (`ACTION_MANAGE_UNKNOWN_APP_SOURCES`, resumes on return) → download to `cacheDir/update` with percent → SHA-256 from the `.apk.sha256` asset (missing or mismatch = error, file deleted) → `PackageInstaller` confirm screen. No check on app start (owner's choice). Debug builds compare and report only. Code: `update/Updater.kt`, `AppUpdate.kt` (state outside the UI), `UpdateReceiver.kt`, `ui/screens/UpdateRow.kt`. Updates only install when the release is signed with the same key as the installed app (currently `signing/debug.keystore` in CI).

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
| `update/` | In-app updater: `Updater` (GitHub release, download, SHA-256, PackageInstaller), `AppUpdate` (state), `UpdateReceiver` (confirm screen) |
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

- Done on the M23: onboarding, YouTube probe.
- Every flow: probe for TikTok and Instagram, preview (YouTube direct stream, TikTok/IG local file), range slider drag and zoom, time boxes, `?t=` offer, download per format, notifications, cancel, interrupted jobs after killing the app, history actions, missing-file marking, Instagram sign-in, engine update/reset, clear cache, both styles in light and dark, Indonesian strings, landscape.
- Speed of cutting on the M23 (decides Transformer).
