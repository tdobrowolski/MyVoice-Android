# MyVoice for Android — Implementation Spec (iOS Parity)

This document is the single source of truth for building the Android version of **MyVoice**, a text-to-speech (TTS) assistive app currently shipping on iOS/iPadOS.

It was written by analyzing the iOS repo top-to-bottom. When something here is ambiguous, the iOS source (copied into `ios-reference/` in the Android repo, gitignored) is the fallback.

---

## 1. Product overview

MyVoice is a **TTS speech-assistance app** for users who cannot speak, or are losing the ability to speak (aphasia, ALS, etc.). The interaction is simple:

1. User types (or pastes) a phrase.
2. Taps **Speak** — phrase is spoken through the system TTS engine.
3. Optionally saves the phrase to a **Quick Access** list for one-tap reuse later.
4. Optionally taps **Display** to show the phrase full-screen in huge text (so a nearby person can read it).

Everything else is supporting scaffolding: voice/language selection, speech-rate/pitch controls, settings, help.

The iOS app is stable and well-liked. **The goal for Android is functional 1:1 parity where the platform supports it, using modern idiomatic Android** — not pixel-clone iOS.

**iOS repo location on this machine (Android developer's box):** `ios-reference/` inside the Android repo (gitignored). Consult it when the spec is unclear.

---

## 2. Guiding principles

1. **Parity of feature and flow, idiomatic in look.** Same screens, same navigation, same behaviors. Use Material 3 for controls — do not draw fake iOS chrome. Users who move from iOS should feel at home because the workflow and labels are identical, not because the app looks like UIKit.
2. **Modern, clean architecture.** Kotlin + Compose, MVVM with `StateFlow`, DI (Hilt), coroutines/Flow. **No RxJava**, **no XML layouts** except where unavoidable (splash, small resources). No god-objects, no `!!`, no threading via `Executors.newSingleThreadExecutor()`.
3. **Do better than the iOS code.** The iOS side has some legacy: no DI, VM-holds-services antipattern (`MainViewModel` owns `TextToSpeechService`, `PersonalVoiceService`, `UserDefaultsService` just to pass them to child screens), Rx bridging with SwiftUI via `@ObservedObject` state class, UIKit ⇄ SwiftUI hosting. **Do not port these smells.** Use DI to inject scoped instances into ViewModels that actually need them.
4. **Lightweight & fluid.** Cold-start under 500 ms on a mid-range phone. No RecyclerViews when a `LazyColumn` will do. No re-composition storms.
5. **Skip iOS-only features cleanly** (Section 8). Do not add "Coming soon" or empty placeholders.
6. **Preserve fixed bugs** (Section 12). The iOS repo already contains fixes for real user-facing issues — carry those learnings over, not the bugs.

---

## 3. Target platform & tech stack

**Wizard config already chosen and repo already created:**
- Kotlin, Kotlin DSL (`.kts`), Version Catalog (`libs.versions.toml`)
- Empty Activity (Compose)
- min SDK **26** (Android 8.0), target/compile SDK **35** (or latest stable)
- JDK 17

**Libraries to add (all first-party or de-facto standard):**

| Purpose | Library | Notes |
|---|---|---|
| DI | **Hilt** (`com.google.dagger:hilt-android`) | KSP, not KAPT |
| Async | **Coroutines** + **Flow** / **StateFlow** | Replaces RxSwift entirely |
| Persistence (phrases) | **Room** (`androidx.room`) | Replaces CoreData |
| Persistence (settings) | **DataStore Preferences** (`androidx.datastore:datastore-preferences`) | Replaces UserDefaults |
| UI | **Jetpack Compose** + **Material 3** | `androidx.compose.material3` |
| Navigation | **Compose Navigation** (`androidx.navigation:navigation-compose`) | Type-safe routes (Kotlin serialization) |
| Icons | **Material Symbols** (`androidx.compose.material:material-icons-extended`) or **Compose Material Icons** | SF Symbol names → mapping table in Section 6 |
| Splash | **Core Splash Screen** (`androidx.core:core-splashscreen`) | Standard modern splash |
| Lifecycle | `androidx.lifecycle:lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` | For `collectAsStateWithLifecycle` |
| Immutable collections | `kotlinx-collections-immutable` | For stable Compose params |

**TTS**: `android.speech.tts.TextToSpeech` (framework). No third-party wrapper.

**Do NOT add:** RxJava, LiveData (use StateFlow), MVI frameworks, Retrofit (no networking), Firebase/Analytics (unless the user requests later), Timber (use `Log` or a minimal wrapper), any UI kit besides Compose+M3.

---

## 4. Architecture

Single-Activity + Compose Navigation. Recommended package layout:

```
pl.droidsonroids.myvoice/            (or the package chosen in the wizard)
├── MyVoiceApplication.kt            // @HiltAndroidApp
├── MainActivity.kt                  // sets Content { MyVoiceApp() }
├── MyVoiceApp.kt                    // NavHost + top-level theming
│
├── core/
│   ├── di/                          // Hilt @Module @InstallIn(SingletonComponent)
│   ├── theme/                       // MaterialTheme, Colors, Typography, Shapes
│   ├── ui/                          // Reusable composables (ActionButton, HeaderView, …)
│   └── util/                        // extensions, helpers
│
├── data/
│   ├── db/                          // Room: MyVoiceDatabase, PhraseDao, PhraseEntity
│   ├── prefs/                       // DataStore wrapper (SettingsRepository)
│   └── tts/                         // TextToSpeechEngine (wraps android.speech.tts.TextToSpeech)
│
├── domain/
│   ├── model/                       // QuickPhrase, VoiceOption, SpeechSettings
│   └── repository/                  // PhraseRepository (interface) + impl
│
└── feature/
    ├── main/                        // MainScreen + MainViewModel
    ├── settings/                    // SettingsScreen + SettingsViewModel
    ├── voicepicker/                 // VoicePickerScreen + VoicePickerViewModel
    ├── display/                     // DisplayScreen
    └── help/                        // HelpScreen + HelpViewModel
```

**ViewModels** own state via `StateFlow<UiState>`; screens `collectAsStateWithLifecycle()`. Injections via Hilt (`@HiltViewModel`, constructor). Repositories/engines are `@Singleton`.

**Navigation** is declarative (Compose Navigation), with type-safe routes. All screens are Composables. **No Fragments.**

**Do not** copy the iOS pattern of "root VM holds every service for its children." Each screen VM gets exactly what it needs, injected.

---

## 5. Design system

The iOS app has a distinctive look: warm orange-accent brand color, soft blue-grey chrome, custom Poppins font, generous rounded corners (16pt legacy, 26pt on Liquid Glass). We keep this **brand identity** and layer Material 3 on top.

### 5.1 Colors

All colors are defined light + dark. Use them via a custom `MyVoiceColors` on top of `MaterialTheme` (or map to M3 `ColorScheme` where sensible — `primary` = Orange Main, `secondary`/tertiary = Purple Main, `error` = Red Main, `background`/`surface` = Background/White (custom)).

| Token | Light | Dark | Purpose |
|---|---|---|---|
| `background` | `#EEF4F6` | `#000000` | Screen bg |
| `black` (custom, high-contrast text) | `#17171E` | `#FFFFFF` | Primary text |
| `white` (custom, card/cell bg) | `#FFFFFF` | `#121219` | Card surface |
| `blueLight` | `#EEF4F6` | `#22222D` | Muted chip bg, table cell tint |
| `blueDark` | `#889DAC` | `#8498A6` | Secondary/subtitle text |
| `orangeLight` | `#FFDCC8` | `#41251D` | Speak/save/display button tint bg |
| `orangeMain` | `#FF792E` | `#FF7121` | **Brand primary** — buttons, links, active accents |
| `redLight` | `#FFC9C3` | `#4D1E1E` | Stop button tint bg, destructive muted |
| `redMain` | `#FB422F` | `#FD3C28` | Stop/error/destructive |
| `purpleLight` | `#D5CBF9` | `#1F1741` | Personal Voice affordance bg *(iOS-only feature — see §8)* |
| `purpleMain` | `#7350EA` | `#7050E8` | Personal Voice accent *(iOS-only)* |

(Values converted from `MyVoice/SupportingFiles/Resources/Colors.xcassets/*.colorset/Contents.json`. Purple colors are only needed if Personal Voice affordances are ever added — you can omit them on day one.)

Dark mode support is required (iOS supports it). Follow system.

### 5.2 Typography — Poppins

Ship all four weights: Regular, Medium, SemiBold, Bold. Place TTF files under `app/src/main/res/font/`:

```
res/font/
├── poppins_regular.ttf
├── poppins_medium.ttf
├── poppins_semibold.ttf
└── poppins_bold.ttf
```

Files exist in iOS repo at `MyVoice/SupportingFiles/Fonts/Poppins-*.ttf` — copy over.

Define `Typography` in the theme with Poppins as the `FontFamily` for all styles. Size table used across the iOS app:

| Style (from iOS use) | Weight | Size | Common uses |
|---|---|---|---|
| Display title (Display screen) | SemiBold | 144sp | The one giant word/phrase on Display |
| Screen title / big header | Bold | 20sp | "Quick access", placeholder text |
| Section header | Bold | 18sp | Help card titles |
| Body-emphasis | Bold | 20sp | Main text input |
| Body | Medium | 15sp | Settings row primary text |
| Body-secondary | Regular | 15sp | Settings row secondary text |
| Subheadline | Medium | 14sp | Voice cell primary, help body |
| Footnote / small | Medium | 13sp | Settings section header |
| Caption | Regular | 12sp | Voice cell secondary, section footer |
| Button label | Bold | 15sp | Action buttons ("Speak", "Save"…) |
| Navigation title | Medium/SemiBold | 17sp | Nav-bar button titles |

Support Dynamic Type via `sp` units + Compose auto-scaling; nothing extra needed.

### 5.3 Shapes & spacing

- **Corner radius**: 16.dp is the standard rounded shape (cards, buttons, text input, cells). On iOS a 26pt "Liquid Glass" variant exists for iOS 26 — **do not implement this on Android**, stick with 16.dp.
- **Screen horizontal padding**: 16.dp.
- **Vertical spacing between blocks**: 16.dp (occasional 8.dp between tightly-related items).

### 5.4 Icons

The iOS app uses **SF Symbols**. Map to **Material Symbols / Compose Material Icons**:

| SF Symbol (iOS) | Material equivalent | Used in |
|---|---|---|
| `speaker.fill` | `VolumeOff` (or `VolumeMute`) | Speak btn when muted |
| `speaker.wave.1.fill` | `VolumeDown` | Speak btn low vol |
| `speaker.wave.2.fill` | `VolumeUp` | Speak btn med vol |
| `speaker.wave.3.fill` | `VolumeUp` (same, or largest) | Speak btn high vol |
| `stop.fill` | `Stop` | Speak btn while speaking |
| `arrow.up.left.and.arrow.down.right` | `Fullscreen` | Display button |
| `plus.bubble.fill` | `AddComment` (or `BookmarkAdd`) | Save button |
| `waveform` | `GraphicEq` | Quick-phrase row icon |
| `tortoise.fill` | (custom) — use Material `DirectionsRun` rotated? Recommend simple text or an emoji-free icon; **acceptable to draw a stylized turtle SVG or use a slower/faster analogue like `Speed`** | Rate slider min end |
| `hare.fill` | (custom) — similarly, or `Speed` | Rate slider max end |
| `minus.circle.fill` | `RemoveCircle` | Pitch slider min end |
| `plus.circle.fill` | `AddCircle` | Pitch slider max end |
| `sparkles` | `AutoAwesome` | Personal Voice *(iOS-only)* |
| `questionmark` (nav) | `HelpOutline` | Help button in top bar |
| `gearshape` (nav) | `Settings` | Settings button in top bar |
| `xmark` (nav) | `Close` | Close button on modal top bars |
| `checkmark` | `Check` | Selected voice indicator |
| `keyboard.chevron.compact.down` | `KeyboardHide` | IME toolbar "hide keyboard" |
| `list.clipboard` / `paperclip` | `ContentPaste` | IME toolbar "paste" |
| `pencil.slash` | `Backspace` (or `DeleteSweep`) | IME toolbar "clear" |
| `chevron.right` | `ChevronRight` (rotated for expand) | Help card expand toggle |

For the tortoise/hare on the Rate slider: honestly you can label the ends with icons that read as "slow ↔ fast" — a walking-figure vs running-figure, or just text labels. Judgement call, match the intent not the icon.

---

## 6. Screens

Root nav graph (destinations):

- `main` — start destination
- `settings` — modal (bottom-sheet or full-screen modal — pick full-screen)
- `voicePicker` — modal, opened from settings
- `display/{text}` — full-screen modal, opened from main
- `help` — modal, opened from main or from settings > learn more

Modal presentation in the iOS app is `present(_ vc: animated:)` (sheet). On Android, modal-ness is expressed by opening as a screen with a top-app-bar close button; system back closes them.

### 6.1 Main screen (`main`)

**iOS reference:** `MyVoice/Screens/Main/MainViewController.swift` + `MainViewModel.swift` + `.xib`

**Layout (top → bottom, inside a scrollable column):**

1. **Top app bar**
   - Left: Help button (icon `HelpOutline`, tint = orangeMain)
   - Center title: **"MyVoice"** (Poppins Bold 20, Black-custom)
   - Right: Settings button (icon `Settings`, tint = orangeMain)
2. **Main text input** — a large multi-line text field, min height ~110.dp, corner radius 16.dp, white-custom bg, subtle blueDark shadow (subject to elevation choice on Android — use `shadow(elevation = 4.dp)` or `Card`).
   - Font: Poppins Bold 20sp, black-custom
   - Cursor / selection tint: orangeMain
   - Placeholder text: "What do you want to say?" (iOS: `placeholderTextView`), same font/size, tinted blueDark
   - **IME toolbar** (see 6.1.1)
3. **Three action buttons in a row**, equal-width (`Row` with `weight(1f)` each), 8-14.dp gap
   - **Speak** (color state depends on speaking)
   - **Display**
   - **Save**
   - See 6.1.2 for full button spec
4. **"Quick access" section**
   - Header row: title "Quick access" (Poppins Bold 20) on left, "Edit" text button on right (currently no-op in iOS — just log; leave it out on Android unless we want inline delete UI; recommend hiding until swipe-to-delete is proven insufficient)
   - Empty-state placeholder:
     - Vector image / icon (iOS uses a bespoke asset — you can use a Material `Inbox` / `BookmarkBorder` illustration or omit an image; keep the empty state light)
     - Bold title: "You have no phrases yet!" (Poppins Bold 18)
     - Subtitle (Poppins SemiBold 14): "To add your first phrase tap on\n„Save" button."
   - Populated: a `LazyColumn` of `QuickPhraseRow`s (see 6.1.3), backed by 16.dp rounded card, insets 16.dp, separators between rows (except last).

**Behaviors:**
- **Tap Speak** with non-empty text → start speaking; button changes to "Stop" state (see 6.1.2); haptic (medium impact) fires.
- **Tap Speak** while speaking → stop.
- **Tap Speak** with empty text → warn haptic (`HapticFeedbackConstants.REJECT` or notification-error equivalent) + briefly flash the placeholder with orangeMain to draw attention.
- **Tap Display** with non-empty text → medium haptic, stop any speaking, navigate to Display screen.
- **Tap Save** with non-empty text → medium haptic, insert new phrase at TOP of Quick access list.
- **Tap a phrase in Quick access** → speak it (fires medium haptic, cell icon changes to orange "speaking" style during playback). Tapping while any phrase is already speaking is a no-op.
- **Swipe left on a phrase row** → reveal actions: **Edit** (orange, moves phrase back into main text field, dismisses keyboard first isn't necessary — focus the field) and **Remove** (red, delete + reorder). Standard `SwipeToDismiss` composable.
- **App goes background** → stop any speaking.
- **Placeholder visibility**: shown iff the main text is empty.
- **Empty-state visibility**: shown iff Quick access list is empty.
- Animations: iOS uses a 300ms crossfade between empty-state and list; Android can use `AnimatedVisibility` / `Crossfade`.

**State (Compose UI State):**
```kotlin
data class MainUiState(
    val currentText: String = "",
    val isSpeaking: Boolean = false,
    val phrases: ImmutableList<QuickPhrase> = persistentListOf(),
    val systemVolume: VolumeLevel = VolumeLevel.MEDIUM,  // see 6.1.2
)
```

#### 6.1.1 IME toolbar (main text input)

**iOS reference:** `MyVoice/CustomViews/Views/ToolbarInputAccessoryView.swift`

Above the software keyboard, a 44pt-tall toolbar with three actions (from left to right):

1. **Paste from clipboard** (icon `ContentPaste`, tint orangeMain, `accessibilityLabel = "Paste from clipboard"`)
   - When tapped: if clipboard has non-empty text after trimming, replace text field content with clipboard text + medium haptic. If empty/invalid, fire error haptic and do nothing.
   - **This is a fixed bug in iOS 1.4.1** — pasteboard validation (skip if trimmed content is empty). Preserve it.
2. **Clear** (icon + label "Clear", tint redMain, muted redLight bg on the pill in iOS 26 mode — on Android just use a filled text button style)
   - When tapped: clear text + medium haptic.
3. Flexible space
4. **Hide keyboard** (icon `KeyboardHide`, tint orangeMain)
   - When tapped: dismiss IME focus.

Android's Compose IME accessory is typically implemented via a bottom-anchored `Row` inside a `Column` that consumes IME insets. Wire it up so it appears above the keyboard whenever the main text field is focused.

Localized labels: "Paste from clipboard", "Clear", "Clear text field" (a11y), "Hide keyboard".

#### 6.1.2 Action buttons — Speak / Display / Save

**iOS reference:** `MyVoice/CustomViews/Buttons/ActionButton.swift` + `Enums/ActionButtonType.swift` + `SpeakButtonViewState.swift`

Three visually-identical buttons, differing only in icon, title, and state coloring.

**Structure of each button:**
- Rounded rectangle (16.dp), white-custom bg, subtle shadow (elevation ~4.dp, y-offset 2.dp, blueDark @ 10% opacity — approximate with `shadow(4.dp)`).
- **Top**: a circular icon well (Ø 50.dp) filled with the button's *tint bg* color, containing the icon (tint = *tint fg* color).
- **Bottom**: title text (Poppins Bold 15sp, kerning 0.6, black-custom, min scale 0.6).
- Pressed state: scale down to 0.85 with a bouncy animation (`spring(dampingRatio = 0.6)`).
- Accessibility: mark as media-session starter (Android: `Modifier.semantics { role = Role.Button; contentDescription = "…" }`, no direct equivalent for "startsMediaSession" trait — omit).

**Per-type coloring:**

| Type | Icon (idle) | Icon (speaking, Speak only) | Title (idle) | Title (speaking) | Tint bg (idle) | Tint bg (speaking) | Tint fg (idle) | Tint fg (speaking) |
|---|---|---|---|---|---|---|---|---|
| Speak | volume-N (reflects system volume) | `Stop` | "Speak" | "Stop" | orangeLight | redLight | orangeMain | redMain |
| Display | `Fullscreen` | — | "Display" | — | orangeLight | — | orangeMain | — |
| Save | `AddComment` | — | "Save" | — | orangeLight | — | orangeMain | — |

**System volume reflection on the Speak button icon:**
The Speak button's icon reflects current system media volume when not speaking:
- 0 → `VolumeOff` / speaker.fill
- (0, 0.25] → `VolumeMute`/wave.1
- (0.25, 0.75] → `VolumeDown`/wave.2
- (0.75, 1.0] → `VolumeUp`/wave.3

Observe volume via `AudioManager` + a `ContentObserver` on `Settings.System.CONTENT_URI` (`VOLUME_STREAM_MUSIC`), or the more modern approach: `AudioManager.registerAudioDeviceCallback` + poll on start. Emit as a `Flow<VolumeLevel>` from the TTS engine layer (see Section 7).

When speaking: icon always shows `Stop`, regardless of volume.

#### 6.1.3 Quick-phrase row

**iOS reference:** `MyVoice/CustomViews/Cells/QuickPhraseCell/QuickPhraseTableViewCell.swift`

Row structure (from left → right, 14–16.dp horizontal insets, 12–14.dp vertical):
- Circular icon well (Ø ~36.dp) with `GraphicEq` (waveform) icon
  - Idle: bg blueLight, icon blueDark
  - While that specific row is speaking: bg orangeLight, icon orangeMain
- Column of text:
  - Phrase (Poppins SemiBold 14sp, black-custom, multi-line allowed but often 1 line)
  - **Only for the first cell when there's exactly one saved phrase**: a tip label under it — "Tip: Select text to say it loud." (Poppins Medium 14, blueDark). Once user adds a second phrase, the tip is hidden.
- Bottom separator (1dp, blueLight color) — hidden on the last row.

Row is inside a card (bg white-custom, corner 16.dp, no shadow, single card wrapping all rows).

Swipe actions (left swipe reveals):
- **Edit** (orange) — moves the phrase text back into the main input and focuses it.
- **Remove** (red) — deletes.

Row is accessible: role=Button, contentDescription includes the phrase and hint "Tap to say it loud".

---

### 6.2 Settings screen (`settings`)

**iOS reference:** `MyVoice/Screens/Settings/SettingsViewController.swift` + `SettingsViewModel.swift`

Presented modally (full-screen with Close in top bar). Top app bar: title "Settings" (or leave standard), right-side **"Done"** text button (Poppins SemiBold 17, orangeMain) that dismisses the screen.

Content is a scrollable settings list with **sections**, each having a header, footer text, and 1+ rows.

**Sections (in order):**

1. **Speech settings** — header: `"Speech settings"` — one row **Speech voice**:
   - Primary text: "Speech voice"
   - Secondary text: currently-selected voice, formatted as `"<Localized language name> - <Voice name>"` (e.g. "English (United Kingdom) - Daniel"). If no voice picked yet, show system default.
   - Tap → open Voice picker (6.3).
   - Footer: "Language and voice, which is used for speaking phrases. This will not affect your system language."

2. **Speech rate** — header: `"Speech rate"` — one row:
   - A **slider** (see 6.2.1), tortoise icon on left of the track, hare icon on the right.
   - Value stored as float; range = system TTS min…max. Default at midpoint (rounded to Android TTS default of 1.0).
   - Footer: "Set how fast your phrases should be spoken."

3. **Speech pitch** — header: `"Speech pitch"` — one row:
   - A **slider**, minus-circle icon left, plus-circle icon right.
   - Range 0.0…2.0, default 1.0.
   - Footer: "Voice pitch, used for speaking phrases."

4. **Other** — header: `"Other"` — two rows:
   - Row 1: **"Rate this app"** → opens Play Store (or App Store on iOS). Android intent: `market://details?id=<pkg>` with fallback to browser URL. Handle the "can't open" error gracefully (see iOS `openAppStoreForReview`) with a dialog and same copy adapted for Play Store.
   - Row 2: **"Send feedback"** → opens email client with a pre-filled subject.
     - Subject: `"MyVoice App (1.4.1) [OS Android 15] - Feedback"` — i.e. `"MyVoice App ($appVersion) [OS Android $osVersion] - Feedback"`. Get `appVersion` from `BuildConfig.VERSION_NAME`, OS version from `Build.VERSION.RELEASE`.
     - Recipient: **`infinity.tobiasz.dobrowolski@gmail.com`** (same as iOS).
     - If no mail client available: show dialog "No mail account" / "It looks like there's no mail account, that the system can use to send feedback." (iOS uses `mailto:` fallback and `MFMailCompose`; on Android just fire `Intent.ACTION_SENDTO` with `mailto:` URI, and catch `ActivityNotFoundException`).
   - Footer: `"Version: <appVersion>"`

**Sections NOT to include** (see §8): `Personal Voice`, `Speak during calls` (accessibility "App Audio for Calls").

#### 6.2.1 Slider row

**iOS reference:** `MyVoice/CustomViews/Cells/SliderCell/SliderTableViewCell.swift`

- White-custom bg card row.
- Small icon on either side of the slider track (SF Symbols on iOS — see mapping table §5.4).
- Track: minimum side orangeMain, maximum side blueLight.
- Thumb: orangeMain.
- **Center-snap behavior** (important — this is a **fixed bug from iOS 1.4.1**):
  - Rate slider default = Android `TextToSpeech.setSpeechRate(1.0f)`. Pitch slider default = `1.0f`.
  - Both sliders snap to the default value when the user releases within ±4% of it.
  - On snap: fire a **light** haptic to signal the snap.
- **Emit value on release only**, not continuously (Compose: track drag end via `Slider(onValueChange = …, onValueChangeFinished = { … })`). This matches iOS's `isContinuous = false`.
- On release, if not in the snap range, persist the new value to DataStore.

Store as `Float` in DataStore.

**Rate range on Android:** `TextToSpeech.setSpeechRate` accepts positive floats; sensible slider bounds are 0.1f–2.0f (default 1.0f). Use 0.5f–2.0f to match iOS's tighter usability. Confirm before shipping by testing on device.

**Pitch range on Android:** `TextToSpeech.setPitch` — 0.0f (silent) to 2.0f+. Match iOS exactly: 0.0f–2.0f, default 1.0f.

### 6.3 Voice picker screen (`voicePicker`)

**iOS reference:** `MyVoice/Screens/LanguagePicker/LanguagePickerViewController.swift` + `LanguagePickerViewModel.swift` + `MyVoice/CustomViews/Cells/VoiceCell/VoiceTableViewCell.swift`

Presented modally from Settings > "Speech voice".

Top app bar:
- Title: "Select voice"
- Right: "Done" (dismiss)
- Search field in the title area or as its own row below the app bar — debounced 300ms — filters voices by name / identifier / localized language name.

Body: a `LazyColumn` of **grouped voices**, grouped by localized language name (e.g. "English (United Kingdom)", "Polish (Poland)"). Each group has a header (Poppins Medium 13, blueDark, height 32.dp).

**Voice row** structure:
- Primary text: voice `name` (Poppins SemiBold 14, black-custom)
- Secondary text (`Row`, dot-separated):
  - Left half: **gender** — "Male" / "Female" / "Unspecified"
  - Right half: **quality** — "Default quality" / "Enhanced quality" / "Premium quality"
    - Colored orangeMain when quality is enhanced/premium, blueDark otherwise
- Trailing: a checkmark icon (only visible if this voice is currently selected)
- Bottom 1dp separator (blueLight), hidden on last-in-section
- Full row tap: select this voice + trigger the settings screen's `refreshSelectedVoiceLabel()` behavior (i.e. observably update the Speech voice row's secondary text) + persist voice identifier to DataStore.

**Gender & quality on Android:**
Android's `Voice` class has:
- `quality: Int` — `Voice.QUALITY_VERY_LOW/LOW/NORMAL/HIGH/VERY_HIGH` — map:
  - `VERY_LOW`, `LOW` → "Default quality"
  - `NORMAL` → "Default quality"
  - `HIGH` → "Enhanced quality"
  - `VERY_HIGH` → "Premium quality"
- `features: Set<String>` — presence of `TextToSpeech.Engine.KEY_FEATURE_NETWORK_TTS` means the voice needs network — you may want to show "(Network)" or otherwise not surface it.
- `isNetworkConnectionRequired: Boolean` — same info.
- **Gender is NOT directly available.** Some engines encode gender in the voice's `name` or `locale` variant, but there is no reliable API. **Recommendation:** show only quality; drop the gender label. If you want to keep parity, show "Unspecified" for all — but that adds noise. Better to just show `"<Quality>"` on the second line.

**Initial scroll**: on first display, scroll the currently-selected voice into view (centered).

**Voice list refresh**: on Android, listen for `TextToSpeech.OnInitListener` and use `getVoices()` after the engine is initialized. There is no direct equivalent to `AVSpeechSynthesizer.availableVoicesDidChangeNotification` — voices are enumerated once at engine init. On process resume, re-init or re-query cheaply.

**Personal Voice bottom sheet** — iOS-only, DO NOT port (see §8).

### 6.4 Display screen (`display/{text}`)

**iOS reference:** `MyVoice/Screens/Display/DisplayViewController.swift`

Presented full-screen (crossDissolve modal transition on iOS — on Android a simple push/fade nav-animation is fine).

- Top app bar: right-side close button (icon `Close`, tint orangeMain).
- Full-bleed white/background body.
- One giant, centered, multi-line `Text`:
  - Poppins SemiBold, initial 144sp
  - Auto-shrink to fit (Compose: use `androidx.compose.foundation.text.BasicText` with `TextAutoSize`, or manual `onTextLayout` + font-size reduce loop; min ~24sp)
  - Text color: black-custom
  - Multi-line, center-aligned
- **On enter**: on iOS this locks landscape on phone (`.allButUpsideDown`). On Android, do the equivalent: `activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE` on phones only, and back to `SCREEN_ORIENTATION_UNSPECIFIED` on close. On tablets, allow all orientations. Detect tablet via smallest-width qualifier or `resources.configuration.smallestScreenWidthDp >= 600`.
- No TTS interaction on this screen — it just displays the text.

### 6.5 Help screen (`help`)

**iOS reference:** `MyVoice/Screens/Help/HelpView.swift` + `HelpViewModel.swift` + `Subviews/CollapsableHelpComponentView.swift` + `Enums/HelpContentType.swift`

Presented modally from Main or from Settings > Personal Voice > "Learn more".

Top app bar: title "Help", right "Done" button (dismiss).

Body: a vertically-scrolling list of expandable cards, one per help topic. Each card:
- White-custom bg, 16.dp corner
- Header row: primary title (Poppins Bold 18, black-custom) + trailing chevron button (bg blueLight, 40.dp circle, chevron rotates 90° when expanded)
- Tap anywhere on header toggles expand/collapse (with smooth animation — Compose: `AnimatedVisibility` + `expandVertically` / `shrinkVertically`)
- Only one card open at a time (iOS uses a `@State` singleton — same on Android; store `expandedType` in ViewModel or `remember`)
- When a card opens, scroll it into view (Compose: `LazyListState.animateScrollToItem`)

**Help topics (all cases; drop `personalVoice` — iOS-only):**

| Key | Localized title |
|---|---|
| `speakPhrases` | "How to make my phrases be spoken out loud?" |
| `customizeSpeak` | "How to customize the way my phrases are spoken?" |
| `changeVoice` | "How to change speaking voice and its language?" |
| `downloadVoice` | "How to download more voices?" |
| ~~`personalVoice`~~ | ~~"How to use Personal Voice?"~~ (drop) |
| `quickAccess` | "What is Quick access?" |

**Body content:** the iOS app uses `NSAttributedString` with mixed weights. On Android, use Compose's `AnnotatedString` with per-span `SpanStyle`. Content is largely a direct paragraph per topic, sometimes with numbered steps.

⚠️ The **`downloadVoice`** topic on iOS instructs users to go to `Settings > Accessibility > VoiceOver > Speech > Add New Language`. That path is **iOS-specific**. On Android, the equivalent is:

> "Open the system **Settings** app, go to **System > Languages & input > On-screen keyboard > (or Accessibility > Text-to-speech output)**. Under **Preferred engine**, tap the settings icon next to your TTS engine (usually **Speech Services by Google**). Then **Install voice data** → pick the language you want."

Wording will vary by OEM (Samsung, Xiaomi, etc. change these paths). Consider a simpler version:

> "Open the system Settings app and search for **Text-to-speech**. Open your preferred engine's settings and choose **Install voice data**, then pick the language you want. Return to MyVoice — the new voice appears on the Select voice screen."

At the end of the topic body, include a link (link color orangeMain, semibold) to **the official Android docs** or leave the "Go to the official Apple tutorial." link only if user is coming from iOS — best to drop it and replace with a Google doc link. TBD; ship without it if unsure.

The **iOS-focused steps for `downloadVoice`** are otherwise reasonable to keep in spirit (a numbered guide with **bold** for interactive labels).

### 6.6 Personal Voice bottom sheet — DO NOT IMPLEMENT

See §8.

---

## 7. Text-to-speech engine (Android)

**iOS reference:** `MyVoice/Services/TextToSpeechService.swift`

Wrap `android.speech.tts.TextToSpeech` in a `TextToSpeechEngine` `@Singleton` class. Public API (Kotlin sketch):

```kotlin
@Singleton
class TextToSpeechEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val audioManager: AudioManager,
) {
    val isSpeaking: StateFlow<Boolean>
    val systemVolumeLevel: StateFlow<VolumeLevel>
    val availableVoices: StateFlow<List<VoiceOption>>
    val isReady: StateFlow<Boolean>

    fun start(text: String)
    fun stop()

    fun setVoice(voice: VoiceOption)
    fun currentLanguageTag(): String   // BCP-47 language of selected voice
}
```

**Init:**
```kotlin
private val tts = TextToSpeech(context) { status ->
    // set utteranceListener, initial audio attributes
    tts.setAudioAttributes(AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)   // best fit for AAC
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build())
    // load persisted voice/rate/pitch from SettingsRepository
    tts.setOnUtteranceProgressListener(...)
    _isReady.value = status == TextToSpeech.SUCCESS
}
```

**Speaking:**
```kotlin
fun start(text: String) {
    if (!isReady.value) return
    val rate = settingsRepository.rate.value          // Float
    val pitch = settingsRepository.pitch.value        // Float
    val voiceId = settingsRepository.voiceId.value    // String?

    tts.setSpeechRate(rate)
    tts.setPitch(pitch)
    voiceId?.let { id -> tts.voices?.find { it.name == id }?.let(tts::setVoice) }

    requestAudioFocus()
    val utteranceId = UUID.randomUUID().toString()
    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
}
```

**Audio focus (ducking equivalent):**
```kotlin
private var focusRequest: AudioFocusRequest? = null
private fun requestAudioFocus() {
    focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build())
        .setOnAudioFocusChangeListener { /* pause/stop on LOSS */ }
        .build()
    audioManager.requestAudioFocus(focusRequest!!)
}
private fun abandonAudioFocus() {
    focusRequest?.let(audioManager::abandonAudioFocusRequest)
    focusRequest = null
}
```

Abandon focus on `UTTERANCE_COMPLETED`, `INTERRUPTED`, or `ERROR` (see progress listener). Also stop TTS on `AUDIOFOCUS_LOSS`.

**Volume observation:**
```kotlin
// Simple approach: ContentObserver on Settings.System (deprecated but still works),
// or: on every foreground resume + on utterance events, read audioManager.getStreamVolume/getStreamMaxVolume.
val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
val ratio = currentVolume.toFloat() / maxVolume
```

Bucket by `VolumeLevel`:
- ratio == 0 → `NONE`
- ratio in (0, 0.25] → `LOW`
- ratio in (0.25, 0.75] → `MEDIUM`
- else → `HIGH`

Recommended: register a `ContentObserver` on `Settings.System.CONTENT_URI` in the engine's lifecycle. Update `systemVolumeLevel` StateFlow on change.

**Progress listener:**
```kotlin
tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
    override fun onStart(utteranceId: String) { _isSpeaking.value = true }
    override fun onDone(utteranceId: String) {
        _isSpeaking.value = false
        abandonAudioFocus()
    }
    override fun onError(utteranceId: String, errorCode: Int) {
        _isSpeaking.value = false
        abandonAudioFocus()
    }
    @Deprecated("…") override fun onError(utteranceId: String) = onError(utteranceId, -1)
})
```

**Voice enumeration:**
```kotlin
val availableVoices: List<VoiceOption>
    get() = tts.voices.orEmpty()
        .filterNot { it.name.isNullOrBlank() }
        .filterNot { it.isNetworkConnectionRequired }        // optional: hide network voices
        .map { it.toDomain() }
```

`VoiceOption` domain model:
```kotlin
data class VoiceOption(
    val id: String,                 // Voice.name — unique identifier used by setVoice()
    val displayName: String,        // human-readable — often same as id, or Locale.getDisplayName()
    val locale: Locale,             // Voice.locale
    val quality: VoiceQuality,      // enum matching iOS's semantics
    val requiresNetwork: Boolean,
) {
    val languageDisplay: String get() = locale.displayName        // e.g. "English (United Kingdom)"
}

enum class VoiceQuality { DEFAULT, ENHANCED, PREMIUM }
```

**Cleanup:** shut down the TTS engine when the app process is killed (`onCleared` on a scope, or `TextToSpeech.shutdown()` in `Application.onTerminate` — but `onTerminate` is not reliably called; a `ProcessLifecycleOwner` observer works better).

---

## 8. iOS features to explicitly NOT port

These have no Android equivalent (or too little value to port). Do not create empty settings entries for them.

1. **Personal Voice** (iOS 17+) — Apple's synthesized-from-user's-voice feature. Android has nothing equivalent. Skip:
   - `PersonalVoiceService`, `PersonalVoiceAuthorizationStatus` enum, `PersonalVoiceBottomSheet*`
   - Settings section
   - Help topic
   - Voice cell's `isPersonalVoice` variant
   - All "sparkles" iconography and purple color palette (unless you want to keep it around for future use)
   - String keys referencing Personal Voice
2. **App Audio for Calls** (iOS 18.2+) — microphone injection during calls, an accessibility feature. No Android equivalent (calls are handled by the dialer, not injectable by third-party apps in this way). Skip:
   - `AppAudioForCallsError`, `AVAudioSession.MicrophoneInjectionMode` extension
   - Settings "Accessibility" section
   - The `Speak during calls` switch
   - `NSMicrophoneInjectionUsageDescription` (iOS Info.plist only)
3. **Liquid Glass UI treatment** (iOS 26) — Apple's translucent material. Do not attempt to replicate. Use standard Material 3 Card + Surface.
4. **iPad-specific orientation rules** (`System.defaultOrientation`, `System.displayTextOrientation`) — on Android, use the tablet detection mentioned in 6.4, but otherwise don't overthink it.
5. **`UIImpactFeedbackGenerator` styles** — Android has `HapticFeedbackConstants` (`KEYBOARD_TAP`, `LONG_PRESS`, `CONTEXT_CLICK`, `REJECT`) and `Vibrator` for custom patterns. Map iOS `.medium` → `HapticFeedbackConstants.CONFIRM` / `LONG_PRESS`; `.light` → `KEYBOARD_TAP`; error → `HapticFeedbackConstants.REJECT`. Use `View.performHapticFeedback()` or `HapticFeedback` in Compose.

---

## 9. Data layer

### 9.1 Phrases (Room)

Single table. **iOS CoreData model:** entity `Phrase` with fields `id: UUID, phrase: String, createdAt: Date, prefferedLanguage: String?` (yes, the typo in "prefferedLanguage" is present in the iOS repo — spell it correctly on Android as `preferredLanguage`).

```kotlin
@Entity(tableName = "phrases")
data class PhraseEntity(
    @PrimaryKey val id: String,           // UUID, stored as String
    val phrase: String,
    val createdAt: Long,                  // epoch millis
    val preferredLanguage: String?,       // BCP-47 language tag of the voice at save-time
)

@Dao
interface PhraseDao {
    @Query("SELECT * FROM phrases ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PhraseEntity>>

    @Insert fun insert(phrase: PhraseEntity)
    @Delete fun delete(phrase: PhraseEntity)
}
```

**Ordering:** iOS reverses fetched order to place newest at the top (`.reversed()` in `PhraseDatabaseService.fetchAllPhrases`). Achieve the same with `ORDER BY createdAt DESC`.

**Repository** exposes `Flow<ImmutableList<QuickPhrase>>` (`toPersistentList()` at boundary).

No migrations needed for v1. Room database version 1.

### 9.2 Settings (DataStore Preferences)

**iOS reference:** `UserDefaultsService.swift`

Keys (Android names in `Preferences.Key`):

| iOS key (`Keys` enum) | Android `PreferencesKey<T>` | Default |
|---|---|---|
| `SpeechRate` | `floatPreferencesKey("speech_rate")` | 1.0f (Android TTS default) |
| `SpeechPitch` | `floatPreferencesKey("speech_pitch")` | 1.0f |
| `SpeechLanguage` (actually a voice identifier) | `stringPreferencesKey("speech_voice_id")` | null (system default) |
| `PersonalVoiceInfo` (iOS-only) | *(skip)* | — |
| `AppAudioForCalls` (iOS-only) | *(skip)* | — |

**Repository sketch:**

```kotlin
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val rate: StateFlow<Float>       // hot, mapped from data.map { it[KEY_RATE] ?: 1f }
    val pitch: StateFlow<Float>
    val voiceId: StateFlow<String?>

    suspend fun setRate(value: Float)
    suspend fun setPitch(value: Float)
    suspend fun setVoiceId(id: String?)
}
```

---

## 10. Localization

**Supported languages: English (default) + Polish.** (iOS ships both.)

Place strings in `app/src/main/res/values/strings.xml` and `values-pl/strings.xml`.

**Full string table** — every user-facing string in the iOS app (source = `MyVoice/SupportingFiles/Translations/Localizable.xcstrings`). Keys are proposed Android resource names; keep them short and semantic. **Strings in bold below are iOS-only — do not translate/include.**

| Android key | English | Polish |
|---|---|---|
| `app_name` | "MyVoice" | "MyVoice" |
| `main_placeholder` | "What do you want to say?" | "Co chcesz powiedzieć?" |
| `main_quick_access` | "Quick access" | "Szybki dostęp" |
| `main_edit` | "Edit" | "Edytuj" |
| `main_no_phrases_title` | "You have no phrases yet!" | "Nie masz zapisanych fraz!" |
| `main_no_phrases_subtitle` | "To add your first phrase tap on \n„Save" button." | "Dodaj swoją pierwszą frazę \nprzyciskiem „Zapisz"" |
| `main_tip_select_text` | "Tip: Select text to say it loud." | "Porada: Wybierz frazę aby ją wypowiedzieć." |
| `action_speak` | "Speak" | "Powiedz" |
| `action_stop` | "Stop" | "Stop" |
| `action_display` | "Display" | "Wyświetl" |
| `action_save` | "Save" | "Zapisz" |
| `action_done` | "Done" | "Gotowe" |
| `action_close` | "Close" | "Zamknij" |
| `action_ok` | "OK" | "OK" |
| `action_remove` | "Remove" | "Usuń" |
| `action_learn_more` | "Learn more" | "Dowiedz się więcej" |
| `action_open_settings` | "Open Settings" | "Otwórz ustawienia" |
| `ime_paste` | "Paste from clipboard" | "Wklej ze schowka" |
| `ime_clear` | "Clear" | "Wyczyść" |
| `ime_clear_a11y` | "Clear text field" | "Wyczyść pole tekstowe" |
| `ime_hide_keyboard` | "Hide keyboard" | "Schowaj klawiaturę" |
| `a11y_phrase` | "Phrase" | "Tekst" |
| `a11y_tap_enter_phrase` | "Tap here to enter phrase." | "Naciśnij aby wprowadzić tekst." |
| `a11y_tap_say_loud` | "Tap to say it loud" | "Naciśnij aby wypowiedzieć tekst na głos." |
| `a11y_tap_expand` | "Tap to expand description" | "Naciśnij aby rozwinąć treść." |
| `a11y_open_help` | "Open Help" | "Otwórz samouczek" |
| `a11y_open_settings` | "Open Settings" | "Otwórz ustawienia" |
| `a11y_close_help` | "Close help" | "Zamknij samouczek" |
| `a11y_close_settings` | "Close settings" | "Zamknij ustawienia" |
| `a11y_close_language_picker` | "Close language picker" | "Zamknij listę głosów" |
| `a11y_close_display` | "Close display screen" | "Zamknij ekran funkcji Wyświetl" |
| `nav_title_settings` | "Settings" | "Ustawienia" |
| `nav_title_help` | "Help" | "Samouczek" |
| `nav_title_select_voice` | "Select voice" | "Wybierz głos" |
| `settings_section_speech` | "Speech settings" | "Ustawienia mowy" |
| `settings_section_rate` | "Speech rate" | "Tempo mowy" |
| `settings_section_pitch` | "Speech pitch" | "Ton mowy" |
| `settings_section_other` | "Other" | "Inne" |
| `settings_row_speech_voice` | "Speech voice" | "Głos" |
| `settings_row_rate_this_app` | "Rate this app" | "Oceń aplikację" |
| `settings_row_send_feedback` | "Send feedback" | "Wyślij feedback" |
| `settings_footer_speech` | "Language and voice, which is used for speaking phrases. This will not affect your system language." | "Język i głos, używany do wymawiania tekstu. Twój wybór nie wpłynie na ustawienia języka systemu." |
| `settings_footer_rate` | "Set how fast your phrases should be spoken." | "Ustaw jak szybko tekst powinien być wypowiadany." |
| `settings_footer_pitch` | "Voice pitch, used for speaking phrases." | "Wysokość głosu, używana do wymawiania tekstu." |
| `settings_footer_version` | "Version:" | "Wersja:" |
| `settings_default_voice` | "Default" | "Domyślny" |
| `settings_unknown_language` | "Unknown" | "Brak" |
| `voice_gender_male` | "Male" | "Mężczyzna" |
| `voice_gender_female` | "Female" | "Kobieta" |
| `voice_gender_unspecified` | "Unspecified" | "Nieokreślono" |
| `voice_quality_default` | "Default quality" | "Domyślna jakość" |
| `voice_quality_enhanced` | "Enhanced quality" | "Rozszerzona jakość" |
| `voice_quality_premium` | "Premium quality" | "Premium" |
| `voice_quality_unknown` | "Unknown quality" | "Nieznana jakość" |
| `voice_search_hint` | "Search" | "Szukaj" |
| `feedback_no_mail_title` | "No mail account" | "Brak konta mailowego" |
| `feedback_no_mail_body` | "It looks like there's no mail account, that the system can use to send feedback." | "Wygląda na to, że system nie może znaleźć odpowiedniego konta mailowego, który posłużyłby do wysłania feedbacku." |
| `rate_cant_open_store_title` | "Can't open App Store" | "Nie można otworzyć App Store" (Android: change to "Can't open Play Store" / "Nie można otworzyć Sklepu Play") |
| `rate_cant_open_store_body` | "Looks like we have some problems with opening the App Store. …" | "Wygląda na to, że mamy problem z przejściem do App Store. …" |
| `help_topic_speak_phrases_title` | "How to make my phrases be spoken out loud?" | "Jak wypowiedzieć moje frazy na głos?" |
| `help_topic_customize_speak_title` | "How to customize the way my phrases are spoken?" | "Jak spersonalizować wypowiadane kwestie?" |
| `help_topic_change_voice_title` | "How to change speaking voice and its language?" | "Jak zmienić głos i jego język?" |
| `help_topic_download_voice_title` | "How to download more voices?" | "Jak pobrać więcej głosów?" |
| `help_topic_quick_access_title` | "What is Quick access?" | "Czym jest Szybki dostęp?" |
| `help_topic_speak_phrases_body` | *(long body — see iOS `HelpContentType.getSpeakPhrasesContentText`)* | *(long body)* |
| `help_topic_customize_speak_body` | *(long body)* | *(long body)* |
| `help_topic_change_voice_body` | *(long body)* | *(long body)* |
| `help_topic_download_voice_body` | *(rewrite for Android — see §6.5)* | *(rewrite for Android)* |
| `help_topic_quick_access_body` | *(long body)* | *(long body)* |

For long help bodies with mixed weights, use `<annotation>` spans in `strings.xml` or store them as `<string>` and parse to `AnnotatedString` at runtime. For simplicity, store plain text and wrap key phrases in Compose using `AnnotatedString` builder.

**Long help body strings — verbatim from iOS:** the exact text (both EN and PL) lives in `MyVoice/SupportingFiles/Translations/Localizable.xcstrings`. Copy them out during implementation. Do not paraphrase — this is user-visible content that has been proofread already.

**Do not include** the following iOS-only strings (Personal Voice, App Audio for Calls, mail composer failure specifics that don't apply):
- "Personal Voice", "Personal Voice access…", all "Access denied/granted/…" variants that are Personal-Voice-specific
- "Speak during calls", "Spoken phrases will be audible during a call.", "Permission required to send audio to call", etc.
- "Access to Personal Voice…" strings
- "Personal Voice now available", "You can use Personal Voice…", "You can now use your generated Personal Voice…"
- "Allow Apps to Request to Use", "Allow in Settings", "Allow access", "Learn more about Personal Voice"
- "Accessibility > Personal Voice…" paths
- "How to use Personal Voice?" and its body
- iOS instructions referring to `Accessibility > VoiceOver > Speech` — replace with Android equivalent (§6.5)

---

## 11. Manifest, permissions, and packaging

**Permissions**: none required for TTS. `INTERNET` is only needed if you allow network-backed voices — recommend **excluding** network voices from the picker to avoid needing internet permission and to keep the app fully offline. If you keep network voices, you'll need `<uses-permission android:name="android.permission.INTERNET"/>` in the manifest and offer graceful handling on `isNetworkConnectionRequired && !connected`.

**No microphone permission needed.** iOS declares `NSMicrophoneInjectionUsageDescription` for App Audio for Calls; Android has no analogue and we're not porting it.

**Queries block** (Android 11+) so the mail feedback intent resolves:
```xml
<queries>
    <intent>
        <action android:name="android.intent.action.SENDTO" />
        <data android:scheme="mailto" />
    </intent>
    <intent>
        <action android:name="android.intent.action.VIEW" />
        <data android:scheme="market" />
    </intent>
</queries>
```

**Splash**: use `androidx.core:core-splashscreen` with the same icon. Simple, no animation.

**Adaptive icon**: 108dp foreground + 108dp background. Use the same warm orange as brand color (`#FF792E`) for background, phrase-bubble / speaker glyph in white for foreground. iOS ships an `AppIcon.icon` file — use it as artwork reference only, don't try to embed the iOS icon 1:1 (iOS icons don't adapt well to Android's adaptive-icon system).

---

## 12. Bugs & quirks — what to preserve vs fix

The iOS repo has these documented fixes worth carrying over:

1. **Slider fix** (iOS commit `6a230c6`): sliders should emit their value only on release (`touchUpInside`/`touchUpOutside`) and snap to default within ±4% band with a haptic. **Port this.** Compose Slider has `onValueChangeFinished` — use it.
2. **Pasteboard validation** (iOS commit `a9b94ba`): validate clipboard content is non-empty after trimming before pasting; fire error haptic otherwise. **Port this.**
3. **OS version in feedback mail subject** (iOS commit `f00ec59`): include OS version in subject line. **Port this — with Android OS version.**

The iOS repo has these documented known issues (not yet fixed):
- **FIXME in `LanguagePickerViewModel`**: "Personal Voice not on list after granting access (must restart app to see it)". Not applicable — Personal Voice is not ported.
- **FIXME in `MainViewController.swift:125`**: "Fix memory leak, cells are not deinitialised". This is a RxSwift disposal issue that doesn't apply to Compose.
- Comment in `MainViewModel.swift`: "TextToSpeechService & PersonalVoiceService is needed in this ViewModel only to pass to other, child views/modals. This is dictated by wrong architecture pick at the start of the development and should be fixed in the future. CompositionRoot should be used." — **Do NOT replicate this on Android.** Use proper DI.

---

## 13. Accessibility

The iOS app has thoughtful a11y that must survive:

- All action buttons have `contentDescription` (see the `a11y_*` string keys in §10).
- Quick-phrase rows advertise themselves with `accessibilityHint = "Tap to say it loud"` and role Button. The inner tap-handler button is hidden from a11y (traversal treats the whole row as the target). Same on Android: apply `Modifier.semantics(mergeDescendants = true)` on the row, hide inner children with `Modifier.clearAndSetSemantics {}`.
- The main text input has `accessibilityLabel = "Phrase"` and `accessibilityHint = "Tap here to enter phrase."`.
- IME toolbar buttons all carry a11y labels.
- Font sizes support Dynamic Type — Compose's `sp` respects the system font scale by default.
- Do not set `accessibilityHidden` on decorative-only elements without checking; iOS is careful about which text views/icons are announced (e.g. cell tip label is hidden from a11y). Match that.
- TalkBack test the whole app before shipping.

---

## 14. Implementation order (suggested)

Sized to be reviewable milestones. Ship each behind a build variant if you want, but a single main branch is fine.

1. **Foundation** — theme (colors, typography), Hilt setup, Application class, MainActivity, empty Main screen.
2. **TTS engine** — the `TextToSpeechEngine` wrapper with speak/stop and `isSpeaking` state. Hard-code text, no persistence.
3. **Main screen — Speak** — text input + Speak button (both states) + volume observer.
4. **Save + Quick access list** — Room DB, repository, LazyColumn, empty state, tap-to-speak.
5. **Swipe actions** — remove + edit for Quick access rows.
6. **Display screen** — full-screen text, orientation lock on phone.
7. **Settings screen** — sliders (rate + pitch), row for voice, other section (rate/feedback).
8. **Voice picker screen** — grouped list of TTS voices, search, initial scroll to selected.
9. **Help screen** — collapsable cards, all topics except Personal Voice, scroll-into-view.
10. **IME toolbar** — paste/clear/hide keyboard actions.
11. **Localization** — English + Polish complete.
12. **Adaptive icon + splash**.
13. **Accessibility pass** — TalkBack, contentDescriptions everywhere, focus order, dynamic type.
14. **Play Store prep** — screenshots, description, privacy policy stub.

Do NOT gate a milestone on the next; each should be independently testable.

---

## 15. Reference points in iOS repo

When something in this doc is unclear, these are the canonical files (in `ios-reference/`):

| Topic | File |
|---|---|
| App entry / DI hint (what services exist) | `MyVoice/AppDelegate.swift`, `SceneDelegate.swift` |
| Main screen structure | `MyVoice/Screens/Main/MainViewController.swift`, `MainViewModel.swift`, `.xib` |
| Speak/Display/Save buttons | `MyVoice/CustomViews/Buttons/ActionButton.swift`, `MyVoice/Enums/ActionButtonType.swift` |
| Quick-phrase row | `MyVoice/CustomViews/Cells/QuickPhraseCell/QuickPhraseTableViewCell.swift` |
| Settings sections/layout | `MyVoice/Screens/Settings/SettingsViewController.swift`, `SettingsViewModel.swift` |
| Voice picker | `MyVoice/Screens/LanguagePicker/*` |
| Voice cell (gender/quality display) | `MyVoice/CustomViews/Cells/VoiceCell/VoiceTableViewCell.swift` |
| Display screen | `MyVoice/Screens/Display/DisplayViewController.swift` |
| Help topics + content | `MyVoice/Screens/Help/*`, `MyVoice/Enums/HelpContentType.swift` |
| TTS wrapping | `MyVoice/Services/TextToSpeechService.swift` |
| Persistence (settings) | `MyVoice/Services/UserDefaultsService.swift` |
| Persistence (phrases) | `MyVoice/Services/PhraseDatabaseService.swift`, `DatabaseService.swift`, `CoreData/*` |
| Color palette | `MyVoice/SupportingFiles/Resources/Colors.xcassets/*` |
| Fonts | `MyVoice/SupportingFiles/Fonts/Poppins-*.ttf` |
| Full localization source | `MyVoice/SupportingFiles/Translations/Localizable.xcstrings` |
| Slider snap behavior | `MyVoice/CustomViews/Cells/SliderCell/SliderTableViewCell.swift` |
| IME toolbar | `MyVoice/CustomViews/Views/ToolbarInputAccessoryView.swift` |
| Main text input | `MyVoice/CustomViews/TextViews/MainTextView.swift` |

---

## 16. What to check in with your first Android PR

Not a demand, but a helpful checklist:

- Hilt wired, Application + MainActivity minimal.
- Compose Navigation with all 5 destinations (blank stubs OK).
- Theme (colors + typography) matching §5.
- Room DB + DataStore skeletons.
- `TextToSpeechEngine` wrapper that can `start(text)` and `stop()` and expose `isSpeaking`.
- README with a one-paragraph project overview and build instructions.

This gives future turns a scaffold to fill in feature-by-feature per §14, without any risky guessing about architecture.

---

## 17. Package naming, versioning, and release

- App name: **MyVoice** (both languages, no translation).
- Package: chosen in Android Studio wizard.
- `versionName = "1.0.0"` for the first Android release. Don't try to match the iOS versioning (`1.4.1`) — different apps, different histories.
- Target Play Store category: **Communication** or **Accessibility** (Accessibility is a better fit, but Play Store's category taxonomy shifts — check current options).
- Consider an internal-testing track for early builds before promoting to production.

---

*End of spec. When in doubt, prefer the iOS source over this document, and update this document when you find a gap.*
