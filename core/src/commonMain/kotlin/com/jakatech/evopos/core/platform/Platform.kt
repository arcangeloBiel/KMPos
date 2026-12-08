package com.jakatech.evopos.core.platform

/** Bip de confirmação do caixa (item lido, pagamento aprovado). */
interface Beeper {
    fun beep()
}

expect fun createBeeper(): Beeper

expect val platformName: String
