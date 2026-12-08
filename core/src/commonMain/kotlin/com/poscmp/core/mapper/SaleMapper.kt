package com.poscmp.core.mapper

import com.poscmp.core.database.PaymentRecord
import com.poscmp.core.database.SaleEntity
import com.poscmp.core.database.SaleItemRecord
import com.poscmp.core.network.SaleDto
import com.poscmp.domain.model.CartItem
import com.poscmp.domain.model.Money
import com.poscmp.domain.model.PaymentMethod
import com.poscmp.domain.model.PaymentTransaction
import com.poscmp.domain.model.Product
import com.poscmp.domain.model.Sale
import com.poscmp.domain.model.SaleStatus
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

fun Sale.toEntity(): SaleEntity = SaleEntity(
    id = id,
    status = status.name,
    createdAtMillis = createdAtMillis,
    itemsJson = json.encodeToString(ListSerializer(SaleItemRecord.serializer()), items.map { it.toRecord() }),
    totalCents = total.cents,
    idempotencyKey = lastIdempotencyKey,
    paymentJson = payment?.let { json.encodeToString(PaymentRecord.serializer(), it.toRecord()) },
)

fun SaleEntity.toDomain(): Sale = Sale(
    id = id,
    items = json.decodeFromString(ListSerializer(SaleItemRecord.serializer()), itemsJson).map { it.toDomain() },
    status = SaleStatus.valueOf(status),
    createdAtMillis = createdAtMillis,
    payment = paymentJson?.let { json.decodeFromString(PaymentRecord.serializer(), it).toDomain() },
    lastIdempotencyKey = idempotencyKey,
)

fun Sale.toDto(): SaleDto = SaleDto(
    id = id,
    status = status.name,
    totalCents = total.cents,
    createdAtMillis = createdAtMillis,
    items = items.map { it.toRecord() },
    payment = payment?.toRecord(),
)

private fun CartItem.toRecord() = SaleItemRecord(
    productId = product.id,
    productName = product.name,
    unitPriceCents = product.price.cents,
    barcode = product.barcode,
    quantity = quantity,
)

private fun SaleItemRecord.toDomain() = CartItem(
    product = Product(id = productId, name = productName, price = Money(unitPriceCents), barcode = barcode),
    quantity = quantity,
)

private fun PaymentTransaction.toRecord() = PaymentRecord(
    idempotencyKey = idempotencyKey,
    method = method.name,
    amountCents = amount.cents,
    installments = installments,
    nsu = nsu,
    authorizationCode = authorizationCode,
    acquirer = acquirer,
    cardBrand = cardBrand,
    maskedPan = maskedPan,
    timestampMillis = timestampMillis,
)

private fun PaymentRecord.toDomain() = PaymentTransaction(
    idempotencyKey = idempotencyKey,
    method = PaymentMethod.valueOf(method),
    amount = Money(amountCents),
    installments = installments,
    nsu = nsu,
    authorizationCode = authorizationCode,
    acquirer = acquirer,
    cardBrand = cardBrand,
    maskedPan = maskedPan,
    timestampMillis = timestampMillis,
)
