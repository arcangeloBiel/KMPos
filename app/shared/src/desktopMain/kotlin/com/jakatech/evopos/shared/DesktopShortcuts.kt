package com.jakatech.evopos.shared

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.jakatech.evopos.shared.navigation.Shortcut

/** Atalhos de teclado do caixa: o operador de PDV de mesa quase não usa mouse. */
fun KeyEvent.toPosShortcut(): Shortcut? {
    if (type != KeyEventType.KeyDown) return null
    return when (key) {
        Key.F1 -> Shortcut.GO_CHECKOUT
        Key.F2 -> Shortcut.PAY
        Key.F3 -> Shortcut.GO_HISTORY
        Key.F12 -> Shortcut.TOGGLE_SIMULATOR
        else -> null
    }
}
