package com.poscmp.shared

import androidx.compose.ui.window.ComposeUIViewController

/**
 * iOS: não há SmartPOS, então o app serve para gestão/consulta com o simulador.
 * O Koin é iniciado antes, no iOSApp.swift.
 */
fun MainViewController() = ComposeUIViewController { App() }
