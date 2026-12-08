package com.jakatech.evopos.core.platform

import java.awt.Toolkit

actual fun createBeeper(): Beeper = object : Beeper {
    override fun beep() = Toolkit.getDefaultToolkit().beep()
}

actual val platformName: String = "Desktop (${System.getProperty("os.name")})"
