package com.jakatech.evopos.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.jakatech.evopos.core.repository.SalesRepositoryImpl
import com.jakatech.evopos.di.AppConfig
import com.jakatech.evopos.di.HardwareMode
import com.jakatech.evopos.shared.App
import com.jakatech.evopos.shared.di.initKoin
import com.jakatech.evopos.shared.navigation.rememberAppState
import com.jakatech.evopos.shared.toPosShortcut
import kotlinx.coroutines.runBlocking

/**
 * Caixa no Desktop, sempre com o simulador: o jeito mais rápido de exercitar os fluxos.
 * Atalhos: F1 caixa · F2 pagar · F3 histórico · F12 simulador.
 */
fun main() {
    val koin = initKoin(AppConfig(hardwareMode = HardwareMode.SIMULATOR)).koin
    runBlocking { koin.get<SalesRepositoryImpl>().recoverInterruptedPayments() }

    application {
        val appState = rememberAppState(showSimulator = true)
        Window(
            onCloseRequest = ::exitApplication,
            title = "EvoPos · Caixa (simulador)",
            state = rememberWindowState(width = 1280.dp, height = 800.dp),
            onPreviewKeyEvent = { event -> event.toPosShortcut()?.let(appState::onShortcut) ?: false },
        ) {
            App(appState)
        }
    }
}
