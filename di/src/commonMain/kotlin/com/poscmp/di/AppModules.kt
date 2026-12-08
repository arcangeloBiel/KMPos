package com.poscmp.di

import org.koin.core.KoinApplication
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module

enum class HardwareMode { SIMULATOR, ACQUIRER }

data class AppConfig(
    val merchantName: String = "EVOPOS CAFÉ LTDA",
    val backofficeBaseUrl: String = "http://localhost:8080/",
    val hardwareMode: HardwareMode = HardwareMode.SIMULATOR,
)

/** Agregação dos módulos Koin. */
fun appModules(config: AppConfig = AppConfig()): List<Module> =
    listOf(coreModule(config), domainModule(config), hardwareModule(config), presentationModule)

/**
 * Ponto único de inicialização para Android (MainActivity), Desktop (Main.kt) e iOS (iOSApp.swift).
 * Idempotente: se o Koin já estiver de pé (ex.: Activity recriada), devolve o existente.
 */
fun startPosKoin(config: AppConfig = AppConfig(), platform: KoinApplication.() -> Unit = {}): org.koin.core.Koin =
    GlobalContext.getOrNull() ?: startKoin {
        platform()
        modules(appModules(config))
    }.koin
