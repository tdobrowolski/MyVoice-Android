# MyVoice — Android

Text-to-speech app for people who cannot speak or are losing the ability to (aphasia, ALS, etc.):
type or pick a saved phrase → **Speak** → read aloud by the system TTS engine. Standalone Android
app with idiomatic Material 3 UI; it doesn't track any other platform. The code is the source of
truth for behavior; this file covers *how it's built* plus gotchas that cost real time. Update it
when you hit a new one.

## Stack

Kotlin, Jetpack Compose, Material 3, MVVM with `StateFlow`, Hilt, Room (phrases), DataStore
Preferences (settings), Coroutines/Flow, Compose Navigation with type-safe
(`kotlinx.serialization`) routes, and `android.speech.tts.TextToSpeech` directly.

**Don't add:** RxJava, XML layouts (except the splash theme), LiveData, networking libraries, or
the `INTERNET` permission. Network voices speak fine without it (verified on a Pixel 4a): the TTS
engine synthesizes in its own process and the app only hands it text over binder, so the app
collects and transmits nothing itself. `ACCESS_NETWORK_STATE` is declared only so a failed
utterance can be explained as "this voice isn't available offline".

## Build

Needs **JDK 17**; the wrapper doesn't auto-detect it:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 17) ./gradlew :app:assembleDebug
```

**Release:** `:app:bundleRelease` builds the Play bundle with R8 on (`optimization { enable = true }`;
keep it on, it takes the APK from ~15 MB to ~2 MB). It is signed with the upload key only when an
untracked `keystore.properties` exists (template: `keystore.properties.example`); without it the
bundle is unsigned. Never commit a keystore or its passwords. To try the R8 build on a device, run
`:app:installRelease` (signed only with `keystore.properties`; see `docs/manual-verification.md`).

## Layout

Package `com.infinity.MyVoiceApp` (the `namespace`). The `applicationId` is `com.infinity.MyVoice`, the ID the
Play Console app is bound to; it can never change once published. Debug builds add `.debug`
(`com.infinity.MyVoice.debug`), so they install next to the Play version; use the matching ID for
`adb` and `am` commands.

- `core/` — `di` (Hilt modules), `navigation` (typed `MyVoiceRoute`), `theme` (brand palette,
  Poppins), `ui` (shared composables)
- `data/` — `db` (Room), `prefs` (`SettingsRepository`), `tts` (`TextToSpeechEngine`, voice
  mapping and selection)
- `domain/` — `model`, `repository` (interface and impl live together by design; there is no
  pure domain layer free of Android types)
- `feature/` — `main`, `settings`, `voicepicker`, `display`, `help`; each has Screen + ViewModel
  + UiState

## Gotchas

1. **Keep `android.disallowKotlinSourceSets=false` in `gradle.properties`.** AGP 9's built-in
   Kotlin forbids the legacy `kotlin.sourceSets` DSL that KSP still uses; without the flag
   `kspDebugKotlin` fails. Remove it only once KSP fixes this upstream.
2. **`compileSdk` 37 vs `targetSdk` 36 is intentional.** Some libraries (hilt-navigation-compose,
   lifecycle 2.11+) need `compileSdk >= 37`, but the available device/emulator is API 36. A
   `targetSdk` above the device's API level installs fine, then silently won't launch (`am start`:
   `Activity class ... does not exist`, `START_CLASS_NOT_FOUND`) even though `dumpsys package`
   lists the activity correctly. That is not a code bug — don't hunt for a missing class. Keep
   `targetSdk` at or below the test device's API level.
3. **If *every* app on a reused emulator fails with that same error**, even after a reboot, its
   `PackageManager` is corrupted. Cold-boot with a wipe: `emulator -avd <name> -wipe-data`.
4. **`material3` is pinned to `1.5.0-alpha` in `gradle/libs.versions.toml`**, overriding the BOM's
   1.4.0 stable, because `MaterialShapes` (`Pill`, `Slanted`, …) only exists in the alpha.
   `RoundedPolygon.toShape()` is `@Composable`, so resolve it inside a composable, never in a
   top-level `val` (see `ActionButtonType.badgeShape()` in `core/ui/ActionButton.kt`).
5. **Expected warning:** `rememberSwipeToDismissBoxState.confirmValueChange` is soft-deprecated in
   `1.5.0-alpha26` but is still the framework's own pattern. Leave it; revisit if a later alpha
   removes it.
6. **Never judge scroll smoothness on a debug build** (Pixel 4a: ~2.5% janky frames vs. zero in
   release). Measurement recipe: `docs/manual-verification.md`.

## Conventions

- **State and events.** ViewModels expose `StateFlow<UiState>` via `combine(...).stateIn(...)`;
  when the data is already in memory, seed it with a synchronously built initial value, not an
  empty placeholder. One-off events (haptics, navigation, snackbars) go through a `Channel<Event>`
  exposed as `receiveAsFlow()`, not `SharedFlow` (avoids replay-on-recompose). Canonical example:
  `MainViewModel` / `MainEvent`.
- **Singletons that own a `CoroutineScope`** (`SettingsRepository`, `TextToSpeechEngine`) live for
  the process as Hilt singletons; no per-screen lifecycle handling (`MyVoiceApplication` shuts the
  engine down on process death).
- **The Main screen is one outer `LazyColumn`**, not `verticalScroll` + a nested list. Every
  top-level section (text input, action buttons, "Quick access" title, empty state or phrase rows)
  is an item; phrases use `itemsIndexed(phrases, key = { _, p -> p.id })` with
  `Modifier.animateItem()`. The grouped-card look is per item via a computed `RoundedCornerShape`:
  top-only on the first, bottom-only on the last, `RectangleShape` between, full `CardCornerShape`
  for a single phrase.
- **Phrase-row swipe uses M3 `SwipeToDismissBox`** (`SwipeablePhraseItem` in
  `core/ui/SwipeableQuickPhraseRow.kt`), not a hand-built `AnchoredDraggableState` or a
  reveal-and-stay panel. `EndToStart` = delete: `confirmValueChange` returns `true`, the box
  animates off, the ViewModel removes the phrase, `animateItem()` closes the gap. `StartToEnd` =
  edit: returns `false` so the row snaps back, and the callback fills the main text field. Dismiss
  state is created per item inside the `LazyColumn`, so it's keyed by `phrase.id` — that is what
  fixed "swiped state jumps to the next row after delete".
- **No Undo on delete — product decision (2026-11-17); don't add one.** If ever revisited: the
  dismiss state is `rememberSaveable` and `LazyColumn` keeps saved state by key, so a phrase
  restored under its old id comes back still swiped off-screen. Restore it under a new id with the
  original `createdAt`.
- **Set a lazy list's position with `requestScrollToItem` from a `SideEffect`**, not
  `scrollToItem` from a `LaunchedEffect`. `SideEffect` runs before that frame's layout, so the
  first measure already lands on target; a launched coroutine resumes only after the list has
  composed (and discarded) a full screen of rows at the old position, which dropped frames during
  the voice picker's enter transition. See `ListPositionEffect` in `VoicePickerScreen.kt`.
- **Comments are rare** and only explain a non-obvious *why*; never narrate *what* the code does.

## Verification

No CI and no unit tests. Verify by hand on a live emulator/device: install, launch, drive the UI
with `adb shell input tap/swipe`, take screenshots. **Never run `connectedDebugAndroidTest`** — it
uninstalls the app and wipes the phrases saved on the device. Recipes for locale switching,
checking semantics without TalkBack, large-font stress tests and perf measurement:
`docs/manual-verification.md`.

## Localization

`values/strings.xml` and `values-pl/strings.xml` must stay in 1:1 key parity. The long help-topic
bodies are already proofread in both languages — don't paraphrase them. For inline bold (e.g. the
`downloadVoice` help topic) use `AnnotatedString.fromHtml(stringResource(...))` with literal `<b>`
tags in the string resource, so the whole sentence stays one translatable unit.

## More detail (read when relevant)

- `.claude/rules/accessibility.md` — Compose semantics rules and the contrast decision; loads
  automatically when you read `core/ui`, `core/theme` or `feature` files.
- `.claude/rules/tts.md` — voice selection, binder-call and Google TTS behavior; loads
  automatically when you read `data/tts` or `MyVoiceApplication.kt`.
- `docs/manual-verification.md` — on-device verification recipes.

Keep this file short (target: under ~150 lines). New topic-specific knowledge goes in the
narrowest of those files, not here.
