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
                override fun onDestroy(owner: LifecycleOwner) {
                    textToSpeechEngine.shutdown()
                }
            },
        )
    }
}
