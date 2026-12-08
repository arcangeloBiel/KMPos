package com.jakatech.evopos.shared

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Ícone simples de "maquininha" (evita depender de material-icons). */
internal val SimIcon: ImageVector = ImageVector.Builder("Sim", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        moveTo(7f, 2f); lineTo(17f, 2f); quadTo(19f, 2f, 19f, 4f); lineTo(19f, 20f); quadTo(19f, 22f, 17f, 22f)
        lineTo(7f, 22f); quadTo(5f, 22f, 5f, 20f); lineTo(5f, 4f); quadTo(5f, 2f, 7f, 2f); close()
        moveTo(7f, 4f); lineTo(7f, 10f); lineTo(17f, 10f); lineTo(17f, 4f); close()
    }
}.build()
