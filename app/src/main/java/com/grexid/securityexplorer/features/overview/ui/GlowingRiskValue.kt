package com.grexid.securityexplorer.features.overview.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

/** Two glyph-shaped glows follow any displayed value while exposing its text only once. */
@Composable internal fun GlowingRiskValue(value: String, color: Color, fontSize: TextUnit,
    lineHeight: TextUnit = TextUnit.Unspecified, glowColor: Color = color, enabled: Boolean = true) {
    if (!enabled) {
        Text(value, color = color, fontSize = fontSize, fontWeight = FontWeight.Bold, lineHeight = lineHeight)
        return
    }
    val outerRadius = with(LocalDensity.current) { 10.dp.toPx() }
    val innerRadius = with(LocalDensity.current) { 3.dp.toPx() }
    val shadowColor = if (value == "—") Color.Transparent else glowColor
    val style = LocalTextStyle.current
    Box {
        Text(value, color = color, fontSize = fontSize, fontWeight = FontWeight.Bold, lineHeight = lineHeight,
            modifier = Modifier.clearAndSetSemantics { },
            style = style.copy(shadow = Shadow(color = shadowColor, offset = Offset.Zero, blurRadius = outerRadius)))
        Text(value, color = color, fontSize = fontSize, fontWeight = FontWeight.Bold, lineHeight = lineHeight,
            style = style.copy(shadow = Shadow(color = shadowColor.copy(alpha = shadowColor.alpha * .95f),
                offset = Offset.Zero, blurRadius = innerRadius)))
    }
}
