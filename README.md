# EvoPos: PDV com maquininha simulada em Compose Multiplatform

MVP para estudar o fluxo de pagamento presencial (cartão e Pix) com uma POS simulada, pronto para trocar pelo SDK real de uma adquirente.
Spec completa, máquina de estados e plano por fases: [docs/spec-mvp-pos.md](docs/spec-mvp-pos.md).

## Módulos

| Módulo | Papel |
|---|---|
| `domain` | Modelos (`Money` em centavos, `Sale`, `PaymentStep`…), contratos (`PosTerminalGateway`, `ReceiptPrinter`, `Scanner`, repositórios) e use cases. Sem dependências de plataforma. |
| `posHardware` | Terminal, impressora e scanner simulados + `SimulatorController`; em `androidMain/acquirer`, o ponto de encaixe do SDK real. |
| `core` | Ktor Client (retaguarda, Pix), banco local com idempotência, repositórios, mappers, `expect/actual` (bip). |
| `designSystem` | Tema de alto contraste e componentes do caixa. |
| `di` | Módulos Koin; `HardwareModule` escolhe simulador × SDK real. |
| `app/shared` | MVI (`CheckoutViewModel`, `HistoryViewModel`), telas CMP, overlay do simulador. |
| `app/androidApp`, `app/desktopApp`, `app/iosApp` | Pontos de entrada. |
| `server` | Ktor: futura retaguarda fake (Fase 4). |

## Rodando

- Desktop (simulador, mais rápido): `./gradlew :app:desktopApp:run` (F1 caixa, F2 pagar, F3 histórico, F12 simulador)
- Android: `./gradlew :app:androidApp:assembleDebug`
- Testes de domínio/hardware/dados: `./gradlew :domain:allTests :posHardware:allTests :core:allTests :di:allTests`

---

## Template original

This is a Kotlin Multiplatform project targeting Android, iOS, Server.

* [/app/iosApp](./app/iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/app/shared](./app/shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./app/shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./app/shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./app/shared/src/jvmMain/kotlin)
    folder is the appropriate location.

* [/core](./core/src) is for the code that will be shared between all targets in the project.
  The most important subfolder is [commonMain](./core/src/commonMain/kotlin). If preferred, you
  can add code to the platform-specific folders here too.

* [/server](./server/src/main/kotlin) is for the Ktor server application.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :app:androidApp:assembleDebug`
- Server: `./gradlew :server:run`
- iOS app: open the [/app/iosApp](./app/iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :app:shared:testAndroidHostTest`
- Server tests: `./gradlew :server:test`
- iOS tests: `./gradlew :app:shared:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
