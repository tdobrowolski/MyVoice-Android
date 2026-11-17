# MyVoice — Android

MyVoice is a text-to-speech assistive app for people who cannot speak or are losing the ability to
speak (aphasia, ALS, etc.). Type or pick a saved phrase → tap **Speak** → it's read aloud through
the system TTS engine. This is a standalone Android app with idiomatic Material 3 UI; it evolves on
its own and doesn't track any other platform's implementation.

All 5 screens, localization, accessibility and packaging are implemented and verified end-to-end
on a live emulator.

## Source of truth

- **The code itself** is the source of truth for intended behavior.
- This file (`CLAUDE.md`) — *how the code is built*, plus environment gotchas that cost real time
  to discover. Update it when you hit a new one.

## Tech stack

Kotlin + Jetpack Compose, Material 3, MVVM with `StateFlow`. Hilt for DI, Room for the phrase
list, DataStore Preferences for settings, Coroutines/Flow throughout, Compose Navigation with
type-safe (`kotlinx.serialization`) routes. `android.speech.tts.TextToSpeech` directly — no
third-party TTS wrapper.

Deliberately **not** used: RxJava, XML layouts (except the unavoidable splash theme resource),
LiveData, any networking library. The app declares **no `INTERNET` permission** (verified on a
Pixel 4a: network voices speak the same without it): the TTS engine synthesizes them in its own
process under its own permissions — the app only hands text to the engine over binder.
`ACCESS_NETWORK_STATE` is declared only so a failed utterance can be explained as "this voice
isn't available offline".

## Package layout

```
com.infinity.MyVoiceApp/
├── MyVoiceApplication.kt        @HiltAndroidApp; shuts down TextToSpeechEngine on process death
├── MainActivity.kt              @AndroidEntryPoint, installs splash screen
├── MyVoiceApp.kt                NavHost, wires the 5 routes
├── core/
│   ├── di/                      Hilt modules (Database, Preferences, Repository, SystemServices)
│   ├── navigation/              MyVoiceRoute sealed interface (typed nav args)
│   ├── theme/                   Color/Type/Shape/Theme — brand palette + Poppins type scale
│   └── ui/                      Reusable composables: ActionButton, SliderRow, QuickPhraseRow,
│                                 SwipeableQuickPhraseRow, ModalTopBar
├── data/
│   ├── db/                      Room: MyVoiceDatabase, PhraseDao, PhraseEntity
│   ├── prefs/                   SettingsRepository (DataStore-backed, exposes StateFlow)
│   └── tts/                     TextToSpeechEngine, VoiceMapper, TtsError
├── domain/
│   ├── model/                   QuickPhrase, VoiceOption, VoiceQuality, VolumeLevel
│   └── repository/               PhraseRepository (interface + impl — both live here by design;
│                                 this project doesn't keep a pure domain layer free of Android
│                                 types)
└── feature/                     main/, settings/, voicepicker/, display/, help/ — one package
                                  per screen, each with Screen + ViewModel + UiState
```

## Build & run

Requires **JDK 17** — the wrapper doesn't auto-detect it, so point `JAVA_HOME` explicitly:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 17) ./gradlew :app:assembleDebug
```

### Environment gotchas (all cost real debugging time — don't re-discover them)

1. **`android.disallowKotlinSourceSets=false` in `gradle.properties` is required.** AGP 9's
   built-in Kotlin support forbids the legacy `kotlin.sourceSets` DSL, but KSP (Room/Hilt
   annotation processing) still registers its generated dirs that way. Without this flag,
   `kspDebugKotlin` fails outright. Remove it only once a KSP release fixes this upstream.
2. **`compileSdk` (37) and `targetSdk` (36) are intentionally different.** Some library artifacts
   (Hilt-navigation-compose, lifecycle 2.11+) require `compileSdk >= 37` at build time, but the
   actual emulator/device API level available in this environment is 36. If `targetSdk` exceeds
   the real device API level, the app **installs successfully but silently fails to launch** —
   `am start` reports `Error: Activity class ... does not exist` (`START_CLASS_NOT_FOUND`) even
   though `dumpsys package` shows the activity correctly registered. This is *not* a code bug —
   don't go looking for a missing class. Keep `targetSdk` at or below whatever API level your
   test device actually runs.
3. **A shared/reused emulator can get its `PackageManager` into a corrupted state** where *every*
   app — not just this one — fails to launch with the same `START_CLASS_NOT_FOUND` error,
   surviving even a plain reboot. If you see this and a completely unrelated pre-installed app
   fails identically, it's the emulator, not your build. Fix: cold-boot with a wipe —
   `emulator -avd <name> -wipe-data`.
4. **`uiautomator dump` under-reports Compose's merged accessibility semantics.** It reliably
   shows `content-desc` values, but its `clickable`/`class` attributes for Compose nodes don't
   trustworthily reflect what TalkBack actually announces (known tooling gap, not a code issue).
   Trust the semantics API contract (`mergeDescendants`, `clearAndSetSemantics`, `role`) over this
   tool's raw attribute dump. A real TalkBack pass by a human is still the definitive check
   before shipping.
5. **`composeBom` pins `material3` to 1.4.0 stable, which does *not* include `MaterialShapes`**
   (the M3 Expressive shape catalog — `Pill`, `Slanted`, `Boom`, etc.). Those only exist starting
   in `material3:1.5.0-alpha`. `gradle/libs.versions.toml` explicitly overrides the BOM's
   `material3` version (a directly declared version wins over a BOM constraint) to pull in an
   alpha build for this — see the `material3` version entry there. Also:
   `RoundedPolygon.toShape()` is itself `@Composable` (it `remember`s the generated path), so it
   can't be assigned to a top-level `val`; resolve it inside a composable function instead (see
   `ActionButtonType.badgeShape()` in `core/ui/ActionButton.kt`).
6. **Never judge scroll smoothness on a debug build.** On a Pixel 4a the Main list stutters in a
   debuggable build (~2.5% janky frames, UI-thread stalls) but drops zero frames in a
   non-debuggable release build with the same swipes. To measure: temporarily give `release`
   `signingConfig = signingConfigs.getByName("debug")` (don't commit), install, then
   `adb shell cmd package compile -m speed-profile -f com.infinity.MyVoiceApp`, then
   `dumpsys gfxinfo <pkg> reset` → `input swipe` → `dumpsys gfxinfo <pkg>`. Keep swipes inside
   the list: swipes that hit its ends measure the Android 12+ stretch overscroll (which renders the
   whole list into an offscreen layer and is GPU-bound), not list scrolling.

### Manual on-device verification

There's no CI and no unit tests yet (see **Known gaps** below) — every milestone in this build was
verified by hand on a live emulator: install, launch, drive the UI via `adb shell input tap/swipe`
(screenshots come back at device-pixel resolution; scale preview coordinates by whatever the
image note says before tapping), and `adb shell uiautomator dump` for spot-checking
`content-desc`. Locale switching was verified live via the system Settings app's language
reordering (not `adb shell settings put system_locales`, which didn't take effect reliably —
use `adb shell am start -a android.settings.LOCALE_SETTINGS` and drag the target language to
position 1).

**Checking semantics without TalkBack** (`uiautomator dump` doesn't show headings, state
descriptions, pane titles or `selected`): write a throwaway `androidTest` that launches
`MainActivity` with `createAndroidComposeRule`, navigates, and logs
`onRoot().printToString(maxDepth = Int.MAX_VALUE)` per screen. Install it with
`adb install -r -t app-debug-androidTest.apk` and run `adb shell am instrument -w -e class …
com.infinity.MyVoiceApp.test/androidx.test.runner.AndroidJUnitRunner`. **Don't use
`connectedDebugAndroidTest`**: it uninstalls the app afterwards and wipes the saved phrases on
the device. To stress-test large fonts without touching system settings, temporarily wrap
`setContent` in `CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f))`.
That scales linearly, so it's harsher than Android 14+'s nonlinear 200%. Revert it afterwards.

## Code conventions established in this codebase

- **ViewModel → UI**: persistent state as `StateFlow<UiState>` via `combine(...).stateIn(...)`.
  One-off UI events (haptics, navigation triggers, snackbar messages) go through a
  `Channel<Event>` exposed as `receiveAsFlow()` — not `SharedFlow`, to avoid replay-on-recompose
  surprises. See `MainViewModel` / `MainEvent` for the canonical example.
- **Quick Access row swipe uses Material 3 `SwipeToDismissBox`, not a hand-built
  `AnchoredDraggableState`.** Two-direction pattern per row (`SwipeablePhraseItem` in
  `core/ui/SwipeableQuickPhraseRow.kt`): `EndToStart` = delete (returns `true` from
  `confirmValueChange`, the box animates off-screen, the ViewModel removes the phrase, and
  `LazyColumn`'s `Modifier.animateItem()` collapses the gap); `StartToEnd` = edit (returns `false`
  so the row snaps back to rest, and the edit callback populates the main text field). This is
  the pattern in Google's Compose swipe-to-dismiss article — prefer it over a custom
  "reveal-and-stay" action panel. Per-row dismiss state is created inside the LazyColumn item, so it's naturally
  keyed by `phrase.id`, which is what stops the "swiped state jumps to the next row after delete"
  bug an earlier `Column.forEachIndexed` version had. Removal has **no Undo, by product decision**
  (2026-11-17); don't add one. If that's ever revisited: the dismiss state is `rememberSaveable`
  and LazyColumn keeps saved item state by key, so a phrase restored under its old id comes back
  still swiped off-screen. Restore it under a new id with the original `createdAt`.
- **Compile warning on `rememberSwipeToDismissBoxState.confirmValueChange` is expected.** In
  `material3:1.5.0-alpha26` the callback is soft-deprecated in favor of dynamic anchors, but
  it's still the pattern the framework's own samples and Google's article use. Leave it; revisit
  if a later alpha removes it.
- **The Main screen uses one outer `LazyColumn`, not `verticalScroll` + a nested list.** All
  top-level sections (text input, action buttons row, "Quick access" title, empty state or
  phrase rows) are LazyColumn items. Phrases are `itemsIndexed(phrases, key = { _, p -> p.id })`
  with `Modifier.animateItem()`. The grouped-card look (one white surface with dividers) is
  reproduced per-item via a computed `RoundedCornerShape` — top-only rounded on the first item,
  bottom-only on the last, `RectangleShape` in the middle, full `CardCornerShape` when there's a
  single phrase.
- **Accessibility**: Material 3's `Card(onClick = ...)` / `Surface(onClick = ...)` set **no
  semantic role by default** ("No semantic role is set by default" is in the M3 KDoc) — every
  clickable surface in this codebase explicitly adds `role = Role.Button`. When a row's
  children should announce as one clean unit:
  - If the merged text is exactly what's already visible (e.g. `SettingsRow`, `VoiceRow`): wrap
    with `Modifier.semantics(mergeDescendants = true) {}` as the *outer* modifier, with
    `.clickable(role = Role.Button)` nested inside it.
  - If the announcement must differ from the visible text (e.g. `QuickPhraseRow`, `VoiceRow`):
    `Modifier.clearAndSetSemantics { contentDescription = …; role = Role.Button }`. Apply it to
    the clickable row only, never to a container that also holds content that should stay
    independently readable. An early `HelpCard` put it on the whole `Card` and silently hid the
    expanded body text from TalkBack.
  - **Don't put "Tap to …" hints in `contentDescription`.** TalkBack users double-tap and Switch
    Access users select, so "tap" is wrong for both. Pass `onClickLabel` (`clickable(onClickLabel
    = …)`) instead: TalkBack reads it as "Double-tap to <label>", so labels are lowercase verb
    phrases ("say it out loud"; Polish infinitives, "wypowiedzieć na głos"). State goes in
    `stateDescription` (`HelpCard`'s Expanded/Collapsed, a phrase row's "Speaking"), and
    selection in `selected` (`VoiceRow`), which TalkBack announces in its own language.
  - **Never set `contentDescription` or `stateDescription` on a text field.** Compose's
    accessibility delegate overwrites a text field's `stateDescription`. A `contentDescription`
    replaces the placeholder that TalkBack otherwise reads as the hint, and switches off reading
    the typed text by line or page. The placeholder (merged into the field) is the label.
  - **`heading()` goes on the `Text`, not a wrapping `Box`.** TalkBack focuses the text node and
    never lands on a non-focusable parent, so a heading flag set there is never announced.
    Headings: top-bar titles, "Quick access", Settings section titles, voice-picker language
    groups.
  - Every screen root sets `semantics { paneTitle = … }`, so TalkBack announces the screen on
    navigation; Compose Navigation doesn't do this by itself.
  - Sliders (`SliderRow`) carry a `label` and announce their value as a percentage of the default
    ("100%" = normal). Material's own announcement is the raw "1.0", or 50% of the range.
  - Text containers use `heightIn(min = …)`, never a fixed `height`, or text clips at large font
    sizes. Touch targets are ≥ 48dp.
- **Set a lazy list's position with `requestScrollToItem` from a `SideEffect`, not
  `scrollToItem` from a `LaunchedEffect`.** A `SideEffect` runs after composition but before
  that frame's layout, so the list's first measure already lands on the target; a launched
  coroutine resumes only after the list has composed (and then discards) a full screen of rows
  at the old position. On the voice picker that wasted pass, plus an empty initial `UiState`,
  dropped frames throughout the enter transition — see `ListPositionEffect` in
  `VoicePickerScreen.kt`. Relatedly, seed a screen's `stateIn` with a synchronously built
  initial value when the data is already in memory, instead of an empty placeholder.
- **Binder calls into the TTS service (`getVoices()`, `getDefaultVoice()`) cost tens of ms** —
  keep them off the main thread (`TextToSpeechEngine.refresh()` runs on `Dispatchers.Default`).
  Voice re-enumeration is triggered from the process `onResume` in `MyVoiceApplication`, never
  from a screen's lifecycle: a nav destination reaches `RESUMED` exactly when its enter
  transition ends.
- **Voice selection — the selected voice is always the one that speaks.** `selectedVoice` = the
  saved pick if it's still listed, else the automatic choice (`pickAutomaticVoice` in
  `data/tts/VoiceSelection.kt`): the engine's default voice if it works offline, otherwise the
  best voice ranked offline-first, then device language. The automatic choice is never persisted
  (it follows the system until the user picks) and is recomputed on every refresh, because
  `getDefaultVoice()` returns `null` whenever the system TTS language has no installed data — the
  original "Default, nothing checked, Speak errors" bug on Samsung. `start()` calls `setVoice` with
  the resolved voice on *every* utterance: the `TextToSpeech` client otherwise keeps the voice it
  picked at connect time without checking it's installed. Compare voice locales by ISO-3 code —
  Samsung reports `rus_RUS`-style locales. `onInit` fires only once per `TextToSpeech` instance,
  so a failed connection is retried by creating a new one (`reconnectIfFailed()`).
- **Google TTS doesn't wait for a voice download, and its error codes don't say "offline" or
  "downloading".** Until a voice's data is on the device, Google TTS synthesizes it on its servers
  — for both the `-local` and the `-network` variant — and a failed server request is reported as
  `ERROR_SERVICE` (-4), never `ERROR_NETWORK` / `ERROR_NOT_INSTALLED_YET` (verified on an API 36
  emulator with airplane mode). Voices with no server version (only a `-language` voice, e.g.
  Sindhi and Dogri on a Pixel 4a) are the exception: the first utterance starts the download and
  fails within milliseconds with `ERROR_SYNTHESIS` (-3); the download takes a few seconds online,
  then the voice speaks. So `TextToSpeechEngine.classifyError` explains a failure from the voice
  that was applied (`Voice.needsNetwork()` / `isNotInstalled()`) plus the device's validated
  connectivity and the code — `UNAVAILABLE_OFFLINE` when offline, `VOICE_DOWNLOADING` for a
  not-installed voice failing with `ERROR_SYNTHESIS`. It never blocks speaking up front: the
  not-installed flag can be stale, since Google finishes downloads in the background.
- **Long-lived singletons that own a `CoroutineScope` internally** (`SettingsRepository`,
  `TextToSpeechEngine`) — no explicit lifecycle teardown needed, they live for the process
  lifetime as Hilt singletons.
- Comments are rare and only explain non-obvious *why* (see the two examples above); don't add
  narration comments describing *what* the code does.

## Localization

`values/strings.xml` and `values-pl/strings.xml` must stay in 1:1 key parity. The long help-topic
bodies are already proofread in both languages — don't paraphrase them. Where a string needs
inline bold (e.g. the `downloadVoice` help topic), use
`AnnotatedString.fromHtml(stringResource(...))` with literal `<b>` tags in the string resource —
this keeps the whole sentence translatable as one natural unit instead of fragmenting it into
separate bold/non-bold string pieces.

## Known gaps / good next steps

- **No automated tests yet.** Room DAO and `SettingsRepository` are straightforward to unit-test
  (in-memory Room DB, temp-file DataStore) but this hasn't been done — everything so far was
  verified manually on-device per milestone.
- **A full manual TalkBack pass** hasn't been done by a human yet. The accessibility work was
  verified from the merged semantics tree of every screen (see "Checking semantics without
  TalkBack"), `uiautomator dump`, and a 2× font-scale layout check on a Pixel 4a (2026-11-17).
  That's a strong first pass, but no substitute for listening to TalkBack and trying Switch
  Access.
- **Light-mode contrast fails WCAG AA, kept on purpose for now (2026-11-17 decision).** Secondary
  text `blueDark` #889DAC is 2.5–2.8:1 (needs 4.5:1). Orange `orangeMain` #FF792E icons and text
  are 2.0–2.6:1 (icons need 3:1, small text 4.5:1). That includes the Speak badge icon, which
  shows the volume level. Dark mode passes. If revisited, these keep the hues: #5B7282 (5.0:1),
  #E05100 for icons (≥3:1, including on `orangeLight`), and #CF4A00 for small orange text (4.5:1).
- **Accessibility follow-ups that were offered but not built:**
  - A long-press Edit/Remove menu on phrases. Today, users without TalkBack or Switch Access can
    edit or remove only by swiping (WCAG 2.5.1).
  - Letting the Display screen follow device rotation instead of forcing landscape on phones.
    Forced landscape shows the text sideways on a wheelchair-mounted phone (WCAG 1.3.4).
  - A text or announced message for "type a phrase first" and "saved". Today these are only a
    placeholder flash and a haptic, so TalkBack users hear nothing (WCAG 4.1.3).
- **Play Store packaging** (screenshots, listing copy, privacy policy, data-safety form — the app
  collects and transmits nothing itself) is not started. First release is
  `versionName = "1.0.0"`; Play has no Accessibility category, so use Communication, and consider
  an internal-testing track before production.
