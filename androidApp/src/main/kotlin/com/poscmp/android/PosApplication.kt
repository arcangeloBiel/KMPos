package com.poscmp.android

import android.app.Application
import android.util.Log
import com.poscmp.BuildConfig

/**
 * Inicialização global do processo: logging e, na Fase 5, o SDK da adquirente
 * (que costuma exigir init no Application, antes de qualquer Activity).
 * O Koin é iniciado na MainActivity.
 */
class PosApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "PDV iniciado (terminal real: ${BuildConfig.USE_REAL_TERMINAL})")
        if (BuildConfig.USE_REAL_TERMINAL) {
            // Fase 5: inicializar o SDK da adquirente aqui (ver docs/spec-mvp-pos.md).
        }
    }

    private companion object {
        const val TAG = "PosApplication"
    }
}
