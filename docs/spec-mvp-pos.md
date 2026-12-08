# Spec: MVP de integração com maquininhas (POS/PDV) em Compose Multiplatform

> Projeto: **EvoPos** (`com.poscmp`)
> Objetivo pessoal: dominar na prática o fluxo de pagamento presencial com cartão e Pix, num código que sirva de portfólio para vagas de "Android/KMP + meios de pagamento".

---

## 1. Análise

### 1.1 O pedido

"Avaliar um MVP de integração com maquininhas de cartão usando a base atual em CMP" envolve três coisas diferentes, que o MVP precisa separar:

1. **O fluxo de pagamento em si**: carrinho → total → escolha do meio → interação com o terminal → aprovado/recusado → comprovante → histórico → cancelamento/estorno. Isso é **regra de negócio pura** e pode (e deve) viver em `commonMain`.
2. **O hardware/SDK da adquirente**: Stone, PagBank, Mercado Pago, Cielo etc. Só existe no **Android** (as SmartPOS rodam Android), muda de fornecedor para fornecedor e exige credenciais/aparelho físico. Precisa ficar **atrás de uma interface**.
3. **A operação de caixa**: UI de alto contraste, teclado numérico, funcionar offline, não cobrar duas vezes, reimprimir comprovante, sincronizar com a retaguarda.

A tese do MVP: **se a lógica de pagamento for 100% testável com um terminal simulado, a troca pela maquininha real vira só um adapter Android.** É exatamente isso que entrevistas de vagas de pagamento costumam investigar.

### 1.2 Conceitos que o MVP precisa exercitar (e que caem em entrevista)

| Conceito | O que é | Onde aparece no código |
|---|---|---|
| **Valores em centavos (`Long`)** | Nunca `Double`/`Float` para dinheiro | `domain/model/Money.kt` |
| **Máquina de estados do pagamento** | Conectando → insira/aproxime → senha → processando → aprovado/recusado/erro | `PaymentStep` em `domain/model/Payment.kt` |
| **Idempotência** | Um retry (timeout, app morto, toque duplo) não pode gerar uma segunda cobrança | `PaymentRequest.idempotencyKey`, `ProcessPaymentUseCase`, `SalesRepository` |
| **Transição atômica (compare-and-set)** | Duas tentativas simultâneas (toque duplo, duas telas) leem `OPEN`; só uma pode travar a venda em `PAYMENT_PENDING` | `SalesRepository.transition`, `SaleDao.updateIfStatus` |
| **NSU / código de autorização** | Identificadores da transação, devolvidos pela adquirente; são a base de cancelamento e conciliação | `PaymentTransaction` |
| **Cancelamento × estorno** | Cancelar uma venda ainda não paga é local; desfazer uma venda paga exige chamar o terminal (estorno/cancelamento da transação) | `CancelSaleUseCase` |
| **Timeout ≠ recusa** | Em timeout o resultado é **desconhecido**: a cobrança pode ter acontecido. Não pode simplesmente deixar tentar de novo | `PaymentStep.Failed(PaymentError.TIMEOUT)`, status `PAYMENT_UNKNOWN` |
| **Parcelamento** | À vista, parcelado lojista, parcelado emissor; só no crédito | `PaymentRequest.installments` |
| **Pix dinâmico** | QR Code com valor gerado por cobrança, confirmação por webhook/polling | `PaymentStep.AwaitingPix`, `core/network` |
| **Comprovante** | Via do estabelecimento e via do cliente; impressora pode estar sem papel | `Receipt`, `ReceiptPrinter` |
| **PCI / segurança** | O app **nunca** vê PAN completo, trilha ou PIN; só o SDK da adquirente vê. O app recebe o PAN mascarado e a bandeira | `PaymentTransaction.maskedPan` |
| **Offline-first** | A venda é gravada localmente antes de cobrar; a sincronização com a retaguarda é assíncrona | `core/database`, `core/repository` |
| **Conciliação** | Bater as vendas do PDV com o extrato da adquirente pelo NSU | Fase 5 |

### 1.3 A base atual (dezembro de 2026)

| Item | Situação | Ação |
|---|---|---|
| Kotlin 2.5.0, CMP 1.13.0, AGP 9.3.1, Ktor 3.6.2 | Atualizados | Manter |
| `app/shared` (UI CMP), `app/androidApp`, `app/iosApp` | Template "Hello World" | Mover para a raiz e substituir pela UI do PDV |
| `core` | Só `GreetingUtil` | Virar a camada de dados |
| `domain`, `designSystem`, `posHardware` | Módulos vazios; `domain` e `designSystem` declaram `expect fun platform()` **sem `actual`** (não compilam) | Remover os placeholders e preencher |
| Target Desktop (JVM) | Foi adicionado e depois **removido** (dez/2026) | Fora do escopo: o produto é só Android + iOS |
| DI | Não existe | Novo módulo `di` com Koin |
| `server` (Ktor) | Template | Mais tarde: retaguarda fake (sincronização de vendas, Pix) |
| Testes | Só exemplos | Testes de use case com terminal fake |

### 1.4 Decisões de arquitetura

0. **Plataformas: só Android e iOS.** Não há app Desktop. O Android é a plataforma principal (as SmartPOS rodam Android e é onde entra o SDK da adquirente); o iOS serve para gestão/consulta e mostra o reaproveitamento do CMP. O simulador da maquininha roda no próprio app Android (emulador ou celular), e a lógica é testada na JVM pelos testes `androidHostTest`, sem emulador.
1. **Pacote e pastas**: a estrutura segue a árvore proposta (pacote `com.poscmp.*`; `shared/`, `androidApp/` e `iosApp/` na raiz). O que mudou em relação ao template original:

   | Antes | Agora |
   |---|---|
   | `app/shared`, `app/androidApp`, `app/iosApp` | `shared/`, `androidApp/`, `iosApp/` |
   | n/a | `di/` |
   | `com.jakatech.evopos.*` | `com.poscmp.*` (o módulo `server` ficou como estava) |
   | Framework iOS gerado por `:app:shared` | Gerado por `:di` (mesmo nome, `Shared`), exportando `:shared` |

   O `PresentationModule.kt` fica em `di/`, como na árvore. Como ele registra os ViewModels de `shared`, **`di` depende de `shared`** (e não o contrário). Consequências:
   - `shared` só fala com o Koin pela API de Compose (`koinViewModel()`, `koinInject()`); não conhece os módulos.
   - Quem inicia o Koin são os pontos de entrada, via `startPosKoin(...)` de `di/AppModules.kt`: `MainActivity` e `iOSApp.swift`.
   - O framework iOS sai de `:di`, que é a raiz do grafo; por isso o build phase do Xcode chama `:di:embedAndSignAppleFrameworkForXcode`.
2. **Fluxo do terminal como `Flow<PaymentStep>`**: os SDKs reais são baseados em callback (mensagens "INSIRA O CARTÃO", "DIGITE A SENHA"…). Um `callbackFlow` no adapter Android transforma isso num `Flow` que a UI MVI consome direto.
3. **Grafo de dependências** (sem ciclos):

   ```
   androidApp / iosApp(framework)
            └── di ──► shared ──► designSystem
                │        ├──► core ──────► domain
                │        └──► posHardware ► domain
                ├──► core
                └──► posHardware
   ```

   `domain` não depende de nada (só coroutines). `posHardware` e `core` só conhecem `domain`. `designSystem` não conhece o domínio (recebe textos já formatados).
4. **DI com Koin** (`4.2.x`): é multiplataforma, simples de explicar e permite trocar `FakePosTerminalGateway` ↔ SDK real em um só lugar (`HardwareModule`).
5. **MVI**: `State` imutável (`StateFlow`), `Intent` (`onIntent`), `Effect` de evento único (`Channel`) para coisas como "imprimir" ou "tocar bip".
6. **Navegação**: rota selada + estado no `App()`. Basta para 4 telas e não adiciona dependência; dá para migrar para Navigation Compose depois.
7. **Persistência**: no MVP, repositórios em memória com a mesma interface. SQLDelight entra na Fase 3, sem tocar em `domain` nem na UI.

---

## 2. Escopo do MVP

### Dentro
- Catálogo fixo (seed local) + busca por código de barras (scanner simulado/teclado).
- Carrinho com quantidade, remoção e total.
- Pagamento: **crédito (à vista e parcelado), débito, Pix**.
- Terminal **simulado** com cenários controláveis por um painel de debug.
- Comprovante (via cliente/estabelecimento) com impressora simulada (inclusive "sem papel").
- Histórico de vendas e cancelamento/estorno.
- Rodar em **Android** (emulador/celular, e depois uma SmartPOS real) e em **iOS** (simulador, para gestão/consulta).

### Fora (por enquanto)
- Emissão fiscal (NFC-e/SAT): mencionar em entrevista, não implementar.
- App Desktop.
- Multi-loja, login de operador, gestão de estoque.
- Integração com TEF de PC (SiTef/PayGo): citar como alternativa à SmartPOS.

---

## 3. Requisitos funcionais (histórias + critérios de aceite)

**RF01: Montar venda**
Como operador, quero adicionar produtos ao carrinho para cobrar o cliente.
- Adicionar o mesmo produto soma a quantidade.
- Total = Σ(preço × quantidade), em centavos, sem arredondamento.
- Carrinho vazio não pode ir para pagamento.

**RF02: Pagar com cartão**
- Escolher crédito/débito; crédito permite 1–12 parcelas (débito sempre 1).
- A UI mostra cada `PaymentStep` emitido pelo terminal.
- Aprovado: a venda fica `PAID` com NSU, código de autorização, bandeira e PAN mascarado.
- Recusado: a venda volta para `OPEN`, o motivo aparece e dá para tentar outro meio.

**RF03: Pagar com Pix**
- Mostra o QR Code (copia e cola) e um contador de expiração.
- Confirmação → `PAID`; expiração → `OPEN` com a mensagem "Pix expirado".

**RF04: Não cobrar duas vezes (idempotência)**
- Cada tentativa de pagamento tem um `idempotencyKey` único.
- Repetir o processamento com a mesma chave de uma venda já `PAID` devolve a transação existente sem chamar o terminal.
- Timeout → a venda fica `PAYMENT_UNKNOWN`; a UI **não** oferece "tentar de novo" direto, e sim "consultar/confirmar com o terminal".

**RF05: Comprovante**
- Ao aprovar, imprime a via do estabelecimento e oferece a via do cliente.
- Sem papel: o pagamento **continua aprovado**; a UI avisa e oferece reimprimir.

**RF06: Cancelar / estornar**
- Venda `OPEN` → `CANCELED`, sem chamar o terminal.
- Venda `PAID` → chama `gateway.refund(transaction)`; sucesso → `REFUNDED`.

**RF07: Histórico**
- Lista as vendas mais recentes primeiro, com status, meio e valor; tocar abre o detalhe e permite reimprimir/estornar.

**RF08: Simulador**
- Painel de debug (só em builds de debug) para escolher o próximo resultado: aprovar, recusar, timeout, erro de rede, cartão removido, sem papel, Pix pago/expirado.

---

## 4. Máquina de estados

### 4.1 Venda (`SaleStatus`)

```
OPEN ──pay──► PAYMENT_PENDING ──approved──► PAID ──refund──► REFUNDED
 ▲  │                │  │
 │  │                │  └──timeout──► PAYMENT_UNKNOWN ──confirm──► PAID | OPEN
 │  └──cancel──► CANCELED
 └───declined/error──┘
```

### 4.2 Pagamento (`PaymentStep`, emitido pelo terminal)

```
Connecting → WaitingCard → (PinEntry) → Processing → Approved
                                                    → Declined(reason)
           → AwaitingPix(qr, expiresAt) ──────────→ Approved | Failed(PIX_EXPIRED)
qualquer passo → Failed(error) | Canceled
```

Regra: `Approved`, `Declined`, `Failed` e `Canceled` são **terminais**; o flow termina depois deles.

---

## 5. Cenários do simulador (`SimulationScenario`)

| Cenário | Passos emitidos | Resultado esperado no app |
|---|---|---|
| `APPROVE` | Connecting → WaitingCard → PinEntry → Processing → Approved | Venda `PAID`, imprime comprovante |
| `DECLINE_INSUFFICIENT_FUNDS` | … → Processing → Declined("Saldo insuficiente", "51") | Volta para `OPEN` |
| `TIMEOUT` | … → Processing → Failed(TIMEOUT) | `PAYMENT_UNKNOWN` |
| `NETWORK_ERROR` | Connecting → Failed(NETWORK) | `OPEN`, pode tentar de novo |
| `CARD_REMOVED` | … → WaitingCard → Failed(CARD_REMOVED) | `OPEN` |
| `PIX_PAID` | Connecting → AwaitingPix → Approved | `PAID` |
| `PIX_EXPIRED` | Connecting → AwaitingPix → Failed(PIX_EXPIRED) | `OPEN` |
| impressora `paperOut = true` | n/a | Pagamento `PAID` + aviso "sem papel" |

---

## 6. Requisitos não funcionais

- **Testabilidade**: todo use case testado em `commonTest` com o terminal fake, rodando na JVM via `testAndroidHostTest` (sem emulador) e no simulador iOS.
- **Segurança**: nada de PAN/PIN no app; não logar payloads do SDK; o `idempotencyKey` é UUID.
- **Desempenho**: cada clique do caixa responde em < 100 ms; o simulador usa atrasos curtos em debug.
- **UX de PDV**: alto contraste, alvos de toque ≥ 56 dp, teclado numérico grande, feedback sonoro (bip).
- **Resiliência**: a venda é persistida **antes** de chamar o terminal; ao reabrir o app com venda em `PAYMENT_PENDING`, ela vira `PAYMENT_UNKNOWN`.

---

## 7. Plano de execução (passos)

Cada fase termina com algo rodando e testado. A marcação ✅ indica o que já está criado neste branch.

### Fase 0: Estrutura ✅
- [x] Apps na raiz (`shared`, `androidApp`, `iosApp`), pacote `com.poscmp`, módulo `di`.
- [x] Targets só Android + iOS (o target Desktop e o `desktopApp` foram removidos).
- [x] Coroutines, Koin, Ktor Client e kotlinx-serialization no `libs.versions.toml`.
- [x] Remoção dos placeholders `expect fun platform()` quebrados.

### Fase 1: Domínio ✅
- [x] `model`: `Money`, `Product`, `CartItem`, `Sale`, `SaleStatus`, `PaymentMethod`, `PaymentRequest`, `PaymentStep`, `PaymentError`, `PaymentTransaction`, `Receipt`.
- [x] `gateway`: `PosTerminalGateway`, `ReceiptPrinter`, `Scanner`.
- [x] `repository`: `SalesRepository`, `CatalogRepository`.
- [x] `usecase`: `CreateSaleUseCase`, `CalculateTotalUseCase`, `ProcessPaymentUseCase`, `CancelSaleUseCase`, `ResolveUnknownPaymentUseCase`, `BuildReceiptUseCase`.
- [x] Testes em `domain/src/commonTest`.

### Fase 2: Hardware simulado + UI do caixa ✅ (primeira versão)
- [x] `posHardware/mock`: `FakePosTerminalGateway`, `FakeReceiptPrinter`, `FakeScanner`.
- [x] `posHardware/simulator`: `SimulatorController` (cenário atual, papel, atrasos).
- [x] `designSystem`: tema de alto contraste, `NumericKeypad`, `ProductCard`, `StatusBadge`, `PaymentDialog`.
- [x] `shared`: rotas, `CheckoutViewModel` e `HistoryViewModel` (MVI), telas de Caixa, Pagamento, Histórico e Configurações, e o overlay do simulador.
- [x] `di`: `CoreModule`, `DomainModule`, `HardwareModule`, `PresentationModule`, `AppModules` (`startPosKoin`).
- [x] `shared` e `androidApp` compilam (ver seção 10).
- [x] Troca `OPEN → PAYMENT_PENDING` atômica (`SalesRepository.transition`), com teste de corrida.
- [x] `CheckoutViewModel` trata exceções do gateway/banco sem derrubar o app.
- [ ] Rodar de verdade: `:androidApp:installDebug` (emulador) e o `iosApp` no Xcode, passando pelos cenários da seção 5.
- [ ] Revalidar o build e os testes depois da remoção do Desktop (seção 10).

### Fase 3: Dados offline-first
- [ ] Trocar os repositórios em memória por **SQLDelight** (drivers Android e Native).
- [ ] Índice único em `payments.idempotency_key`.
- [ ] `updateIfStatus` como `UPDATE … WHERE id = ? AND status = ?` (rowsAffected == 1).
- [ ] Na inicialização, transformar `PAYMENT_PENDING` órfão em `PAYMENT_UNKNOWN`.
- [ ] Fila de sincronização (`sync_status`) e `SyncSalesWorker`.

### Fase 4: Retaguarda e Pix
- [ ] `server` (Ktor): `POST /sales` (idempotente pelo header `Idempotency-Key`), `POST /pix/charges`, `GET /pix/charges/{id}`, e um webhook simulado.
- [ ] `core/network`: `BackofficeApi` + `PixChargeApi` com polling (backoff exponencial, cancelamento por escopo).
- [ ] Opcional: sandbox real de um PSP (Mercado Pago, Efí ou outro) para Pix.

### Fase 5: Maquininha real (Android)
- [ ] Escolher **uma** adquirente que tenha SDK e sandbox acessíveis (ex.: PlugPag/PagBank, Stone SDK Android, Mercado Pago Point). Confirmar na documentação oficial o que exige credenciamento.
- [ ] Implementar `posHardware/androidMain/acquirer/<Adquirente>PosTerminalGateway` com `callbackFlow`.
- [ ] Mapear códigos de retorno do SDK → `PaymentStep`/`PaymentError`.
- [ ] Ligar o adapter no `HardwareModule` (por flavor ou flag de build).
- [ ] Testar na SmartPOS: aprovação, recusa, estorno, reimpressão, desligar a rede no meio.

### Fase 6: Polimento para portfólio
- [ ] Conciliação: relatório do dia por meio de pagamento e NSU.
- [ ] CI (GitHub Actions): `testAndroidHostTest` em Linux e `iosSimulatorArm64Test` em macOS.
- [ ] README com GIF do fluxo e diagrama de estados.
- [ ] ADRs curtos: por que `Flow`, por que centavos, por que idempotência no cliente e no servidor.

---

## 8. Como estudar com este projeto (roteiro de entrevista)

1. **Desenhe a máquina de estados** de memória e explique o caso do timeout.
2. **Explique a idempotência** em três camadas: botão (desabilita), app (`idempotencyKey` + status persistido) e servidor (header `Idempotency-Key`).
3. **Mostre o adapter**: "o domínio não sabe qual adquirente uso; trocar Stone por PagBank é implementar uma interface".
4. **PCI**: por que o app nunca toca no PIN e o que o SDK/terminal certificado resolve.
5. **Cancelamento × estorno**, e por que conciliação depende do NSU.
6. **Testes**: rode a suíte do `domain` ao vivo; cada cenário do simulador vira um teste.

---

## 9. Riscos

| Risco | Mitigação |
|---|---|
| SDK real exige credenciamento/contrato | O MVP inteiro funciona com o simulador; Fase 5 é independente |
| SDKs Android não rodam fora da SmartPOS | Adapter isolado em `androidMain/acquirer`; flag de build escolhe fake × real |
| Versões alpha (AGP 9, Kotlin 2.5) com incompatibilidades | Fixar versões no catálogo; CI compila os targets |
| Overengineering para um MVP | Fases curtas; cada uma entrega algo rodando |

---

## 10. Estado da verificação

| Parte | Como foi verificado | Resultado |
|---|---|---|
| `domain`, `posHardware`, `core`, `di` | `testAndroidHostTest` no Windows (antes da remoção do Desktop) | Passando |
| `designSystem`, `shared` | `:shared:compileAndroidMain` | Compilava antes da remoção do Desktop |
| `androidApp` | `:androidApp:compileDebugKotlin` | Compilava antes da remoção do Desktop |
| Remoção do Desktop (dez/2026) | Só edição dos `build.gradle.kts` | **Revalidar** com os comandos abaixo |
| Execução da UI (Android/iOS) | n/a | Ainda não rodada |
| iOS | n/a | Não compilado (precisa de macOS/Xcode) |

Primeiros comandos a rodar na sua máquina:

```bash
./gradlew :domain:testAndroidHostTest :posHardware:testAndroidHostTest :core:testAndroidHostTest :di:testAndroidHostTest
./gradlew :androidApp:assembleDebug
./gradlew :androidApp:installDebug   # com emulador ou aparelho conectado
```
