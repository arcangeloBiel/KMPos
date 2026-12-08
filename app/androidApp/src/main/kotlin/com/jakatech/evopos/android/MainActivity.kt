package com.jakatech.evopos.android

import com.jakatech.evopos.BuildConfig
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jakatech.evopos.shared.App
import com.jakatech.evopos.shared.enterPosMode
import com.jakatech.evopos.shared.navigation.rememberAppState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        enterPosMode()
        setContent {
            App(rememberAppState(showSimulator = !BuildConfig.USE_REAL_TERMINAL))
        }
    }
}
