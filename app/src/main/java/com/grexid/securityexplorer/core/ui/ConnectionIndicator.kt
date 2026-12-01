package com.grexid.securityexplorer.core.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun ConnectionIndicator(connected: Boolean, checking: Boolean, onClick: () -> Unit, label: String = "CONEXIÓN API", disabled: Boolean = false) {
    val color = when { disabled -> Muted; checking -> Orange; connected -> Green; else -> Red }
    val alpha = if (!connected && !checking && !disabled) {
        val animation = rememberInfiniteTransition(label = "connectionWarning")
        val value by animation.animateFloat(initialValue = 1f, targetValue = 0.4f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "connectionAlpha")
        value
    } else 1f
    val description = when {
        disabled -> tr("API desactivada, datos guardados", "API disabled, saved data")
        LocalDataMode.current == "TEST" -> tr("Conexión simulada TEST", "TEST simulated connection")
        checking -> tr("Comprobando conexión API", "Checking API connection")
        connected -> tr("Conexión API correcta", "API connection successful")
        else -> tr("Conexión API con errores, datos posiblemente desactualizados", "API connection error, data may be outdated")
    }
    Surface(onClick = onClick, color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color), modifier = Modifier.testTag("connection-status").alpha(alpha).semantics {
            stateDescription = description
        }) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            if (checking) CircularProgressIndicator(Modifier.size(12.dp), color = color, strokeWidth = 1.5.dp)
            Text(label, color = color, fontSize = 10.sp)
        }
    }
}
