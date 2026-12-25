# Daily Dua for iPhone

The same app as `../dua-tracker`, built with Compose Multiplatform. The screens, duas, surahs and settings are
**the Android files themselves**, copied in at build time (`sharedCode` in `build.gradle.kts`), so a new surah or a
changed screen reaches both apps.

| Part | Where |
|---|---|
| Shared code | `../dua-tracker/app/src/main/java`, all but the files excluded in `build.gradle.kts` |
| iPhone versions of the Android-only parts | `src/iosMain/kotlin/com/dailydua/tracker` (`platform`, `playback`, `reminders`) |
| Audio, mushaf pages, Quran font | taken from `../dua-tracker/app/src/main` by `project.yml` |
| App shell, icon | `iosApp/` |
| Test that walks through the app | `iosApp/UITests/ScreenTour.swift` |

Rules:
- Keep `android.*`, `androidx.activity`, `androidx.core`, `media3` and `java.*` out of the shared files. Put such code in
  the Android `platform` package and give this project a function with the same name.
- Check quickly without a Mac: `gradle compileKotlinIosSimulatorArm64` here (works on Linux), and
  `gradle :app:compileDebugKotlin` in `dua-tracker` with an Android SDK.
- `.github/workflows/dua-ios.yml` builds on a Mac runner (free, the repo is public), runs the tour on a simulated iPhone
  (about 25 minutes) and pushes pictures and `log.txt` to the branch `dua-ios-shots`. It fails when the tour fails.

Different on iPhone:
- Zikr is counted by tapping only. Volume-button and screen-off counting are Android only.
- No backup file or restore button; saved settings are part of the phone's own backup.
- The player asks for no permission; notifications are asked for when a reminder is turned on.

Not done: signing and distribution. Installing on a real iPhone needs an Apple Developer account (99 USD a year) for
TestFlight or the App Store. Zaheer has no iPhone or Mac and has not decided. He must create the account and add any
signing keys as GitHub secrets himself. Never tested on a real iPhone: sound, lock-screen controls, a reminder ringing.
