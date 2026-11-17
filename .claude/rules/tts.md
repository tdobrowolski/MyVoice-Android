---
paths:
  - "app/src/main/java/**/data/tts/**"
  - "app/src/main/java/**/MyVoiceApplication.kt"
---

# TTS engine

- **Binder calls into the TTS service (`getVoices()`, `getDefaultVoice()`) cost tens of ms** — keep
  them off the main thread (`TextToSpeechEngine.refresh()` runs on `Dispatchers.Default`). Voice
  re-enumeration is triggered from the process `onResume` in `MyVoiceApplication`, never from a
  screen's lifecycle: a nav destination reaches `RESUMED` exactly when its enter transition ends.
- **The selected voice is always the one that speaks.** `selectedVoice` = the saved pick if it's
  still listed, else the automatic choice (`pickAutomaticVoice` in `data/tts/VoiceSelection.kt`):
  the engine's default voice if it works offline, otherwise the best voice ranked offline-first,
  then device language. The automatic choice is never persisted (it follows the system until the
  user picks) and is recomputed on every refresh, because `getDefaultVoice()` returns `null`
  whenever the system TTS language has no installed data — the original "Default, nothing checked,
  Speak errors" bug on Samsung.
- **`start()` calls `setVoice` with the resolved voice on *every* utterance.** The `TextToSpeech`
  client otherwise keeps the voice it picked at connect time without checking it's installed.
- **Compare voice locales by ISO-3 code** — Samsung reports `rus_RUS`-style locales.
- **`onInit` fires only once per `TextToSpeech` instance**, so a failed connection is retried by
  creating a new one (`reconnectIfFailed()`).
- **Google TTS doesn't wait for a voice download, and its error codes don't say "offline" or
  "downloading".** Until a voice's data is on the device, Google TTS synthesizes it on its
  servers — for both the `-local` and the `-network` variant — and a failed server request is
  reported as `ERROR_SERVICE` (-4), never `ERROR_NETWORK` / `ERROR_NOT_INSTALLED_YET` (verified on
  an API 36 emulator with airplane mode). Voices with no server version (only a `-language` voice,
  e.g. Sindhi and Dogri on a Pixel 4a) are the exception: the first utterance starts the download
  and fails within milliseconds with `ERROR_SYNTHESIS` (-3); the download takes a few seconds
  online, then the voice speaks.
- **So `TextToSpeechEngine.classifyError` explains a failure** from the voice that was applied
  (`Voice.needsNetwork()` / `isNotInstalled()`) plus the device's validated connectivity and the
  code: `UNAVAILABLE_OFFLINE` when offline, `VOICE_DOWNLOADING` for a not-installed voice failing
  with `ERROR_SYNTHESIS`. It never blocks speaking up front: the not-installed flag can be stale,
  since Google finishes downloads in the background.
