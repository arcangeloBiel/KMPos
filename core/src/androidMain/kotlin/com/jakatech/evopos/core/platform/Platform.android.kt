package com.jakatech.evopos.core.platform

import android.media.AudioManager
import android.media.ToneGenerator

private class ToneBeeper : Beeper {
    private val tone by lazy { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80) }
    override fun beep() {
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
    }
}

actual fun createBeeper(): Beeper = ToneBeeper()

actual val platformName: String = "Android ${android.os.Build.VERSION.SDK_INT}"
