# Moka

Native Android port of Klip-Klop (Kotlin, Jetpack Compose, youtubedl-android). Before any work, read `docs/CONTEXT.md` (status, code map, decisions, how to build and release) and, for behaviour questions, `docs/PROJECT.md` (full spec in Indonesian).

- Work on `dev`; `main` only gets green builds.
- Strings: edit `tools/strings.py`, run `python3 tools/gen_strings.py`.
- Run `./gradlew testDebugUnitTest assembleDebug` before pushing when an Android SDK is available.
- Release by dispatching `.github/workflows/build.yml` with `inputs[version]`; never push tags.
- Commits: Conventional Commits, English, no AI attribution trailers.
