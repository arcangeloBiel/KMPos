package com.jakatech.evopos.core.platform

import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.UIKit.UIDevice

actual fun createBeeper(): Beeper = object : Beeper {
    override fun beep() = AudioServicesPlaySystemSound(1057u)
}

actual val platformName: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
