package com.poscmp.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.poscmp.core.repository.SalesRepositoryImpl
import com.poscmp.di.AppConfig
import com.poscmp.di.HardwareMode
import com.poscmp.di.startPosKoin
import com.poscmp.shared.App
import com.poscmp.shared.navigation.rememberAppState
import com.poscmp.shared.toPosShortcut
import kotlinx.coroutines.runBlocking

/**
 * Caixa no Desktop, sempre com o simulador: o jeito mais rápido de exercitar os fluxos.
 * Atalhos: F1 caixa · F2 pagar · F3 histórico · F12 simulador.
 */
fun main() {
    val koin = startPosKoin(AppConfig(hardwareMode = HardwareMode.SIMULATOR))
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
