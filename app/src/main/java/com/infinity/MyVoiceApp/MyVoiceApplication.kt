package com.infinity.MyVoiceApp

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.infinity.MyVoiceApp.data.tts.TextToSpeechEngine
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MyVoiceApplication : Application() {

    @Inject lateinit var textToSpeechEngine: TextToSpeechEngine

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                // Installed voices only change while the user is outside the app (e.g. downloading
                // one in the system TTS settings). onResume rather than onStart: an external screen
                // shown as a dialog only pauses the app, it never stops it.
                override fun onResume(owner: LifecycleOwner) {
                    textToSpeechEngine.refreshVoices()
                }

                override fun onDestroy(owner: LifecycleOwner) {
                    textToSpeechEngine.shutdown()
                }
            },
        )
    }
}
