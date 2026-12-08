package com.jakatech.evopos.shared.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Atalhos que a plataforma (teclado do Desktop, botões físicos da POS) pode disparar. */
enum class Shortcut { PAY, TOGGLE_SIMULATOR, GO_CHECKOUT, GO_HISTORY }

@Stable
class AppState(showSimulator: Boolean) {
    var route by mutableStateOf(Route.CHECKOUT)
    var simulatorVisible by mutableStateOf(false)
    val simulatorAvailable = showSimulator

    private val _shortcuts = MutableSharedFlow<Shortcut>(extraBufferCapacity = 4)
    val shortcuts: SharedFlow<Shortcut> = _shortcuts

    /** Retorna true se o atalho foi consumido. */
    fun onShortcut(shortcut: Shortcut): Boolean {
        when (shortcut) {
            Shortcut.TOGGLE_SIMULATOR -> if (simulatorAvailable) simulatorVisible = !simulatorVisible else return false
            Shortcut.GO_CHECKOUT -> route = Route.CHECKOUT
            Shortcut.GO_HISTORY -> route = Route.HISTORY
            Shortcut.PAY -> _shortcuts.tryEmit(shortcut)
        }
        return true
    }
}

@Composable
fun rememberAppState(showSimulator: Boolean = true) = remember { AppState(showSimulator) }
