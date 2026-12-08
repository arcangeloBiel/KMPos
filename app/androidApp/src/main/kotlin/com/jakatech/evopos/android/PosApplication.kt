package com.jakatech.evopos.android

import com.jakatech.evopos.BuildConfig
import android.app.Application
import com.jakatech.evopos.core.repository.SalesRepositoryImpl
import com.jakatech.evopos.di.AppConfig
import com.jakatech.evopos.di.HardwareMode
import com.jakatech.evopos.shared.di.initKoin
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext

/** Inicialização global: Koin e, na Fase 5, o SDK da adquirente. */
class PosApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val config = AppConfig(
            // Emulador Android enxerga o localhost da máquina em 10.0.2.2.
            backofficeBaseUrl = "http://10.0.2.2:8080/",
            hardwareMode = if (BuildConfig.USE_REAL_TERMINAL) HardwareMode.ACQUIRER else HardwareMode.SIMULATOR,
        )
        initKoin(config) {
            androidLogger()
            androidContext(this@PosApplication)
        }
        MainScope().launch { GlobalContext.get().get<SalesRepositoryImpl>().recoverInterruptedPayments() }
    }
}
