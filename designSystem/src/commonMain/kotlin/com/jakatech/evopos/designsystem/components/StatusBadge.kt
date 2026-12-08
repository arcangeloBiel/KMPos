package com.jakatech.evopos.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jakatech.evopos.designsystem.theme.LocalPosStatusColors

enum class StatusTone { SUCCESS, DANGER, WARNING, INFO, NEUTRAL }

@Composable
fun StatusBadge(text: String, tone: StatusTone, modifier: Modifier = Modifier) {
    val c = LocalPosStatusColors.current
    val (bg, fg) = when (tone) {
        StatusTone.SUCCESS -> c.success to c.onSuccess
        StatusTone.DANGER -> c.danger to c.onDanger
        StatusTone.WARNING -> c.warning to c.onWarning
        StatusTone.INFO -> c.info to c.onInfo
        StatusTone.NEUTRAL -> c.neutral to c.onNeutral
    }
    Text(
        text,
        color = fg,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
    )
}
