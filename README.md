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
| `di` | Módulos Koin (`Core`, `Domain`, `Hardware`, `Presentation`) e `startPosKoin`; `HardwareModule` escolhe simulador × SDK real. Gera o framework iOS. |
| `shared` | MVI (`CheckoutViewModel`, `HistoryViewModel`), telas CMP, overlay do simulador. |
| `androidApp`, `desktopApp`, `iosApp` | Pontos de entrada (iniciam o Koin e chamam `App()`). |
| `server` | Ktor: futura retaguarda fake (Fase 4). |

## Rodando

- Desktop (simulador, mais rápido): `./gradlew :desktopApp:run` (F1 caixa, F2 pagar, F3 histórico, F12 simulador)
- Android: `./gradlew :androidApp:assembleDebug`
- Testes de domínio/hardware/dados: `./gradlew :domain:allTests :posHardware:allTests :core:allTests :di:allTests`
- iOS: abra `iosApp/` no Xcode e rode (o build phase chama `./gradlew :di:embedAndSignAppleFrameworkForXcode`).
