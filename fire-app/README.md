# Maxi’s Mighty Mindgames — Amazon Fire

Native Android/Jetpack Compose port of the iOS app, designed for Amazon Fire tablets. It does not depend on Google Play Services and does not request internet, camera, location, or advertising permissions. Microphone access is optional and requested only when a grown-up records a family spelling prompt.

## Included

- First-run setup, multiple child profiles, writing-hand preference, profile switching, and local progress
- Responsive two-column portrait and four-column landscape hub
- Circuit Challenge with connector-answer gameplay, 70-level Story Mode, 10 Quick Play presets, custom Puzzle Maker, hidden mode, summaries, and local two-page puzzle PDFs
- Dot-to-Dot Discovery with the audited 84-picture iOS catalogue, tap/trace modes, spoken hints, resume, subitising, number writing, zoom, and 406 semantic colour masks
- Star Speller with the complete England Year 1 library, six practice groups, adaptive 3/5/10-word sessions, authored contexts, hints, saved sessions, and mandatory handwriting
- Comet Writer with all 62 explicit iOS formation paths, three assistance stages, path-based scoring, Quick Practice, Letter Academy, word missions, Flight School, Paper Mission, Daily Mission, and mastery
- Passcode-protected Mission Control with profiles, custom words and optional recordings, progress history/replay, play timer, and a local progress PDF
- Sound preferences, player renaming, progress totals, and parent-gated data clearing
- Android backup/device-transfer support for local profile data

## Parity

Version `1.5.2` implements the shipping iOS 1.5 product contract on Fire, with the matching scale- and position-adaptive Fly Solo handwriting update. The platform-specific implementation is native Compose and local Android storage/PDF/audio rather than SwiftUI, UserDefaults, and AVFoundation. The auditable acceptance checklist is in [`PARITY.md`](PARITY.md).

## Fire compatibility

- `minSdk 22`: Fire OS 5 and newer
- `targetSdk 35`: modern Android behavior without requiring Google services
- Both portrait and landscape layouts
- 48dp or larger primary touch targets
- D-pad/focus-capable Material controls throughout; drawing remains touch/stylus input

## Build

Open `fire-app` in Android Studio, or run:

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./gradlew test assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

For an Amazon Appstore release, provide the private signing values without adding secrets to source control:

```bash
export MAX_PUZZLES_KEYSTORE_PATH=/absolute/path/to/upload-keystore.p12
export MAX_PUZZLES_KEYSTORE_PASSWORD='...'
export MAX_PUZZLES_KEY_ALIAS=max-puzzles-amazon
export MAX_PUZZLES_KEY_PASSWORD='...'
./gradlew assembleRelease
```

The signed APK is written to `app/build/outputs/apk/release/app-release.apk`.

## Device QA

Before submission, test on a physical Fire HD 10 (Fire OS 8) at minimum:

1. Fresh install → first profile → profile picker → hub.
2. Complete Quick Play and a Story level; export and open both Circuit PDF pages.
3. Open each Dot tier, exercise tap and trace, colour a picture, pinch to zoom, then force-stop and resume.
4. Complete a Star Speller mission through every mandatory handwriting step; resume one unfinished mission.
5. Exercise every Comet assistance mode with finger and stylus; confirm stylus-only ignores finger input.
6. Create a parent passcode, add a family word/context, grant and deny microphone permission, record a prompt, replay writing, export progress, and expire/remove a play timer.
7. Rotate during every game, background and resume, then navigate all non-drawing controls with a Bluetooth keyboard or D-pad.
8. Run `./gradlew test lint assembleDebug assembleRelease bundleRelease`.
9. Run Amazon’s App Testing Service and current Appstore test criteria on the signed release candidate.
