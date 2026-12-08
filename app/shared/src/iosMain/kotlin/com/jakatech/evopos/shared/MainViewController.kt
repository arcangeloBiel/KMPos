package com.jakatech.evopos.shared

import androidx.compose.ui.window.ComposeUIViewController
import com.jakatech.evopos.shared.di.initKoin
import org.koin.core.context.GlobalContext

/** iOS: não há SmartPOS, então o app serve para gestão/consulta, sempre com o simulador. */
fun MainViewController() = ComposeUIViewController {
    if (GlobalContext.getOrNull() == null) initKoin()
    App()
}
