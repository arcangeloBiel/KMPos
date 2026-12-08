package com.poscmp.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.poscmp.BuildConfig
import com.poscmp.core.repository.SalesRepositoryImpl
import com.poscmp.di.AppConfig
import com.poscmp.di.HardwareMode
import com.poscmp.di.startPosKoin
import com.poscmp.shared.App
import com.poscmp.shared.enterPosMode
import com.poscmp.shared.navigation.rememberAppState
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // startKoin é idempotente: numa Activity recriada (rotação) reaproveita o grafo.
        val koin = startPosKoin(
            AppConfig(
                // O emulador Android enxerga o localhost da máquina em 10.0.2.2.
                backofficeBaseUrl = "http://10.0.2.2:8080/",
                hardwareMode = if (BuildConfig.USE_REAL_TERMINAL) HardwareMode.ACQUIRER else HardwareMode.SIMULATOR,
            ),
        ) {
            androidLogger()
            androidContext(applicationContext)
        }
        if (savedInstanceState == null) {
            lifecycleScope.launch { koin.get<SalesRepositoryImpl>().recoverInterruptedPayments() }
        }

        enterPosMode()
        setContent {
            App(rememberAppState(showSimulator = !BuildConfig.USE_REAL_TERMINAL))
        }
    }
}
