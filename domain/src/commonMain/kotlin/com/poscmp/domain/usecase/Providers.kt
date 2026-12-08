package com.poscmp.domain.usecase

/** Relógio e gerador de IDs injetáveis: testes ficam determinísticos. */
fun interface TimeProvider {
    fun nowMillis(): Long
}

fun interface IdGenerator {
    fun newId(): String
}
