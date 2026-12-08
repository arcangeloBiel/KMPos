package com.poscmp.shared

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.poscmp.core.platform.Beeper
import com.poscmp.designsystem.theme.EvoPosTheme
import com.poscmp.shared.navigation.AppState
import com.poscmp.shared.navigation.Route
import com.poscmp.shared.navigation.Shortcut
import com.poscmp.shared.navigation.rememberAppState
import com.poscmp.shared.presentation.checkout.CheckoutEffect
import com.poscmp.shared.presentation.checkout.CheckoutIntent
import com.poscmp.shared.presentation.checkout.CheckoutViewModel
import com.poscmp.shared.presentation.history.HistoryViewModel
import com.poscmp.shared.ui.CheckoutScreen
import com.poscmp.shared.ui.HistoryScreen
import com.poscmp.shared.ui.PaymentOptionsDialog
import com.poscmp.shared.ui.PaymentScreen
import com.poscmp.shared.ui.SettingsScreen
import com.poscmp.shared.ui.SimulatorOverlay
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Raiz da UI compartilhada + host do painel de simulação. Koin já deve estar iniciado. */
@Composable
fun App(appState: AppState = rememberAppState()) {
    EvoPosTheme {
        val checkoutVm = koinViewModel<CheckoutViewModel>()
        val historyVm = koinViewModel<HistoryViewModel>()
        val checkout by checkoutVm.state.collectAsStateWithLifecycle()
        val history by historyVm.state.collectAsStateWithLifecycle()
        val snackbar = remember { SnackbarHostState() }
        val beeper = koinInject<Beeper>()

        LaunchedEffect(Unit) {
            checkoutVm.effects.collect { effect ->
                when (effect) {
                    CheckoutEffect.Beep -> beeper.beep()
                    is CheckoutEffect.Message -> snackbar.showSnackbar(effect.text)
                }
            }
        }
        LaunchedEffect(Unit) { historyVm.messages.collect { snackbar.showSnackbar(it) } }
        LaunchedEffect(Unit) {
            appState.shortcuts.collect { if (it == Shortcut.PAY) checkoutVm.onIntent(CheckoutIntent.OpenPaymentOptions) }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar {
                    Route.entries.forEach { route ->
                        NavigationBarItem(
                            selected = appState.route == route,
                            onClick = { appState.route = route },
                            icon = { Text(route.label.take(1)) },
                            label = { Text(route.label) },
                        )
                    }
                }
            },
            floatingActionButton = {
                if (appState.simulatorAvailable && !appState.simulatorVisible) {
                    SmallFloatingActionButton(onClick = { appState.simulatorVisible = true }) { Icon(SimIcon, "Simulador") }
                }
            },
        ) { padding ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(padding).safeContentPadding()) {
                val compact = maxWidth < 700.dp
                when (appState.route) {
                    Route.CHECKOUT -> CheckoutScreen(checkout, checkoutVm::onIntent, compact)
                    Route.HISTORY -> HistoryScreen(history, historyVm::onIntent)
                    Route.SETTINGS -> SettingsScreen(
                        onOpenSimulator = if (appState.simulatorAvailable) ({ appState.simulatorVisible = true }) else null,
                    )
                }
                if (appState.simulatorVisible) {
                    Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.TopEnd) {
                        SimulatorOverlay(onClose = { appState.simulatorVisible = false })
                    }
                }
            }
        }

        if (checkout.choosingPayment) PaymentOptionsDialog(checkout.total, checkoutVm::onIntent)
        checkout.payment?.let { PaymentScreen(it, checkoutVm::onIntent) }
    }
}
