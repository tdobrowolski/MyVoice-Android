# MyVoice for Android

A text-to-speech app for people who cannot speak or are losing the ability to.
Type a message or pick a saved phrase, tap **Speak**, and it's read aloud by the system TTS engine.

<p align="center">
  <img src="docs/screenshot.webp" alt="MyVoice main screen in dark mode" width="420" />
</p>

## Features

- **Speak** what you type, and stop it at any time
- **Quick access**: save phrases, tap one to say it, swipe to edit or remove
- **Display**: show your message full-screen in large text
- Choose any voice installed on the device, and adjust speech rate and pitch
- Works with TalkBack and Switch Access, and holds up at large font sizes
- Light and dark themes, in English and Polish
- No account, no ads, and no tracking

## Tech stack

Kotlin, Jetpack Compose (Material 3), MVVM with `StateFlow`, Hilt, Room, DataStore, and type-safe
Navigation. Speech uses `android.speech.tts.TextToSpeech` directly.

## Build

Requires JDK 17. The app runs on Android 8.0 (API 26) and newer.

```bash
./gradlew :app:installDebug
```

If your default JDK isn't 17, point `JAVA_HOME` at one first. On macOS:
`export JAVA_HOME=$(/usr/libexec/java_home -v 17)`
