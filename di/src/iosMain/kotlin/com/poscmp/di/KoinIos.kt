package com.poscmp.di

/** Chamado pelo iOSApp.swift (`KoinIosKt.startPosKoinIos()`): iOS sempre usa o simulador. */
fun startPosKoinIos() {
    startPosKoin(AppConfig(hardwareMode = HardwareMode.SIMULATOR))
}
