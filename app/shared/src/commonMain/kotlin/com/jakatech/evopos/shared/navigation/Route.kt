package com.jakatech.evopos.shared.navigation

/**
 * Rotas do app. O pagamento é um modal sobre o Caixa (o operador não "navega" para longe de
 * uma cobrança em andamento), mas tem tela própria em ui/PaymentScreen.kt.
 */
enum class Route(val label: String) {
    CHECKOUT("Caixa"),
    HISTORY("Histórico"),
    SETTINGS("Configurações"),
}
