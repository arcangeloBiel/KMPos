package com.jakatech.evopos.di

import org.koin.core.module.Module

enum class HardwareMode { SIMULATOR, ACQUIRER }

data class AppConfig(
    val merchantName: String = "EVOPOS CAFÉ LTDA",
    val backofficeBaseUrl: String = "http://localhost:8080/",
    val hardwareMode: HardwareMode = HardwareMode.SIMULATOR,
)

/**
 * Agrega os módulos Koin. O PresentationModule (ViewModels) fica em app:shared, onde os
 * ViewModels vivem, e entra aqui por [extra]: assim `di` não depende da UI (sem ciclo).
 */
fun appModules(config: AppConfig = AppConfig(), vararg extra: Module): List<Module> =
    listOf(coreModule(config), domainModule(config), hardwareModule(config)) + extra
