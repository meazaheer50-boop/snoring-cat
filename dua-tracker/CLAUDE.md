# Daily Dua: context for the next chat

Read this before changing anything. Last updated 25 Dec 2026.

## The project

Zaheer's Android app of duas, adhkar and selected surahs. He shares the APK with friends.
Repo `meazaheer50-boop/snoring-cat`, branch **`dua-tracker`**, folder `dua-tracker/`, package `com.dailydua.tracker`.
Kotlin 2.0.20, Compose (BOM 2024.09.03), Material 3, media3, DataStore, minSdk 26, targetSdk 35.

**How he works:** short messages, often with a phone screenshot. He wants the change built, tested and the
`DailyDua.apk` file sent in the chat, with a short, honest summary. His phone is a Huawei Nova 10.

## What he asked for (do not undo)

- Liquid glass look; faith-themed backgrounds. Aurora, Fajr, Ink, Tawaf and Candle were removed on request.
- Opening: a plain page where a pen writes the salam, slow and minimalist, with a switch in Settings.
- Quran pages in **both** styles, Clean (default) and Lined, with a switch. Pages or Text is remembered.
- Page view of a short surah shows only that surah. Heart in the bottom bar. Brightness button: light, mid, dark.
- Zikr counts with volume down, also with the screen off.
- Backup is local, automatic, and restores without prompting.
- Benefits is a clear button, lighter than Start reading.
- First run says that not all 114 surahs are included.

## Code map (`app/src/main/java/com/dailydua/tracker/`)

| File | What it does |
|---|---|
| `data/Dua.kt` | `Dua` model, the daily duas and the audio readers. `SampleDuas.all` joins everything. |
| `data/Adhkar.kt`, `LifeDuas.kt`, `MoreDuas.kt` | The library. **`LifeDuas.kt` is generated: edit `tools/build_duas.py`.** |
| `data/<Name>Data.kt` | Timed lines for each recitation. |
| `data/Mushaf.kt` | Surahs in the Quran tab: page counts for both styles, benefits. |
| `data/DuaRepository.kt` | DataStore: settings, progress, reminders, last page and last verse, backup JSON. |
| `platform/AutoBackup.kt` | Local automatic backup and restore. |
| `data/IslamicDate.kt` | Umm al-Qura date with a day adjustment. |
| `playback/ZikrCounter.kt` | Shared counts and the screen-off counting service. |
| `ui/DuaSheet.kt` | Dua sheet and tap counter. Buttons must stay visible for long duas. |
| `ui/QuranScreen.kt` | Surah cards and the reader (pages and text). |
| `ui/DuaReaderScreen.kt` | Reader that follows the audio line by line. |
| `ui/Components.kt`, `BackgroundStyles.kt` | Glass components, backgrounds, tab bar. |
| `app/src/androidTest/.../ScreenTour.kt` | The UI tour. Extend it with every feature. |

Adding a surah: follow `ADDING_SURAHS.md`.

## Religious text: rules

- **Never type Arabic from memory.** Quran comes from the `quran-json` npm package (Tanzil Uthmani). Hadith comes from
  `github.com/fawazahmed0/hadith-api` (`editions/ara-<book>.min.json`), or Hisnul Muslim (`github.com/wafaaelmaandy/Hisn-Muslim-Json`).
- Show the reference, and say so when scholars differ on the grade.
- SRT files or captions are for timing only, never for wording.
- State of the checks: all hadith adhkar compared with the collections. Qunoot and Khatm were typed by ear or from captions and
  only partly corrected. The English and transliterations are not checked by a scholar.
  Seven Khatm lines were corrected from meaning and should be heard: 5:46, 7:18, 7:44, 12:09, 14:05, 14:37, 14:50.

## Build and test (compile in the sandbox, test and release on GitHub Actions)

- `dua-android.yml` builds on push and updates the pre-release `dua-tracker-latest` with `DailyDua.apk`.
- `dua-ui-test.yml` runs the tour on an emulator and pushes screenshots to branch `dua-ui-shots`.
- After pushing: `sh dua-tracker/tools/check_ci.sh <folder>`. About 9 minutes. Look at the screenshots, not only the result.
- `gh release` commands are blocked. Fetch the APK with:
  `id=$(gh api repos/meazaheer50-boop/snoring-cat/releases/tags/dua-tracker-latest --jq '.assets[]|select(.name=="DailyDua.apk")|.id')`
  then `gh api -H "Accept: application/octet-stream" repos/meazaheer50-boop/snoring-cat/releases/assets/$id > DailyDua.apk`
- Signing uses repo secrets `DUA_KEYSTORE_B64` and `DUA_KEYSTORE_PASSWORD`. Never commit keys. A new key would stop updates installing.
- Commit as `Claude <noreply@anthropic.com>`. No force-push. A "push negotiation failed" warning is harmless.
- Put `[skip ci]` in the message for documentation-only commits.

## Lessons

- **Screen-off volume keys:** Android 13+ gives them to a remote-volume media session only when casting. The service plays
  silence, reads the media volume every 40 ms, counts each step down and puts the volume back. Volume broadcasts arrive
  late and merged on a busy phone, so do not rely on them. The tour presses the key as root (`tools/press_volume.sh`).
- Sheet text takes `weight(1f, fill = false)`; a fixed height pushed Close off his screen.
- The text view saves a verse, not a scroll offset, so it survives size changes.
- Clear focus after a search, or the first Back press is swallowed.
- Use `hide_error_dialogs` in the emulator, or launcher pop-ups fail the tour.

## Waiting on Zaheer

1. Audio for more surahs (As-Sajdah was suggested). Al-Fatihah, Al-Falaq, Al-Kafirun and Al-Baqarah 285-286 were added 25 Dec 2026.
2. A photo of his mosque's timetable, for prayer times (the biggest missing feature) and reminders tied to prayers.
3. Whether screen-off counting works on his Huawei.

Ideas offered, not yet chosen: Ramadan section (about 8 Feb 2027), home screen widget,
sharing a dua as a picture, qibla.

## iPhone version and shared code (26 Dec 2026)

- `../dua-ios` builds the same app for iPhone from these files; read its `README.md` before editing. Android-only code
  lives in the `platform` package here (`Platform.kt`, `PlatformUi.kt`, `AutoBackup`, `ZikrCounterService`, `SalamIntro`...).
- `data/Day.kt` replaces `java.time.LocalDate`; the UI tour checks it against the phone's calendar.
- The Silk background was removed at his request (too close to Dunes). Dunes is the default, also for anyone who had Silk.
- Both apps can be compiled in the sandbox: the Android SDK installs from dl.google.com with `sdkmanager`.
- Backgrounds were redrawn on 26 Dec 2026 at his request: all designs live in `ui/Backdrops.kt` (class `Backdrop`), the list in
  `ui/BackgroundStyles.kt`. Dome and Embers were removed; Night sky, Mountain, Madinah, Al-Quds, Mushaf, Tilework and Sakura (his idea) added.
  Settings shows a picture of each (`BackdropPreview`). Shapes that do not move go through `BackdropCache`.
  Designs he has turned down, do not bring back: Ripple, Fireflies, Aurora, Fajr, Ink, Tawaf, Candle, Silk, Dome, Embers.

## Motion and solid glass (26 Dec 2026)

- Zaheer asked for motion in every background and for cards and buttons that are less transparent. Every design must visibly change within about 1.5 s; the test phone has animations off, so motion is checked by comparing drawn frames.
- `glassSurface` draws a solid `frost` under its tint so text reads over any picture. On `GlassVariant.EMERALD` in the dark theme use `c.ink` for text, not `c.onBrand` (dark on dark).

## Playing without stutter (26 Dec 2026)

- `PlayerHub.state` ticks four times a second. Screens use `rememberPlayer()` (no position); only the seek bar and the time text follow the position. Read animated values inside draw or `graphicsLayer`, not while composing.
- The UI test uses the plain Android image (`target: default`). On 26 Dec Google's services in the `google_apis` image overloaded the emulator: even a build that had passed twice then hung. If the tour stops, look at `live_tail.txt` and `host.txt` on `dua-ui-shots`.

## Designs and smooth navigation (26 Dec 2026, evening)

- Removed Veil and Contour (do not bring back). Added Classic crescent (`hilal0`, the first Crescent) and Plain (nothing drawn). The waves in both Crescents must move without the player.
- He noticed that navigation had become less smooth. The background is now kept as a finished picture (offscreen layer), stands still while screens change or a reader covers it (`GlassBackground(hold)`), and moves at half rate on 90/120 Hz. A glass surface has one animation, not five. Settings previews are drawn once, after the page has slid in.
- `dua-perf.yml` measures tab switching against an older commit; run it before and after anything that touches the glass or the background.
