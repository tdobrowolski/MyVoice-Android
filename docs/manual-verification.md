# Manual on-device verification

There is no CI and there are no unit tests, so every change is verified by hand on a live
emulator or device.

## Driving the app

Install, launch, drive the UI via `adb shell input tap/swipe`, and spot-check `content-desc` with
`adb shell uiautomator dump`. Screenshots come back at device-pixel resolution; scale preview
coordinates by whatever the image note says before tapping.

## Switching locale

Use the system Settings app: `adb shell am start -a android.settings.LOCALE_SETTINGS`, then drag the
target language to position 1. Don't use `adb shell settings put system_locales` — it didn't take
effect reliably.

## Checking semantics without TalkBack

`uiautomator dump` doesn't show headings, state descriptions, pane titles or `selected`, and its
`clickable`/`class` attributes for Compose nodes don't reflect what TalkBack announces (a known
tooling gap, not a code issue). Trust the semantics API contract (`mergeDescendants`,
`clearAndSetSemantics`, `role`) over that raw dump.

To see the real merged tree, write a throwaway `androidTest` that launches `MainActivity` with
`createAndroidComposeRule`, navigates, and logs `onRoot().printToString(maxDepth = Int.MAX_VALUE)`
per screen. Install it with `adb install -r -t app-debug-androidTest.apk` and run:

```bash
adb shell am instrument -w -e class <TestClass> \
  com.infinity.MyVoice.debug.test/androidx.test.runner.AndroidJUnitRunner
```

**Don't use `connectedDebugAndroidTest`**: it uninstalls the app afterwards and wipes the saved
phrases on the device.

## Large-font stress test

Without touching system settings, temporarily wrap `setContent` in
`CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f))`. That scales
linearly, so it's harsher than Android 14+'s nonlinear 200%. Revert it afterwards.

## Measuring scroll smoothness

Never judge it on a debug build. On a Pixel 4a the Main list stutters in a debuggable build (~2.5%
janky frames, UI-thread stalls) but drops zero frames in a non-debuggable release build with the
same swipes.

1. `./gradlew :app:installRelease`. It's signed with the upload key when `keystore.properties`
   exists; without it, temporarily give `release` `signingConfig = signingConfigs.getByName("debug")`
   (don't commit). A device with the Play version installed needs that uninstalled first.
2. `adb shell cmd package compile -m speed-profile -f com.infinity.MyVoice`.
3. `dumpsys gfxinfo <pkg> reset` → `input swipe` → `dumpsys gfxinfo <pkg>`.

Keep the swipes inside the list: swipes that hit its ends measure the Android 12+ stretch
overscroll (which renders the whole list into an offscreen layer and is GPU-bound), not list
scrolling.
