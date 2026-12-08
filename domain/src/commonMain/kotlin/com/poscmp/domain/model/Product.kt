package com.poscmp.domain.model

data class Product(
    val id: String,
    val name: String,
    val price: Money,
    val barcode: String? = null,
)
