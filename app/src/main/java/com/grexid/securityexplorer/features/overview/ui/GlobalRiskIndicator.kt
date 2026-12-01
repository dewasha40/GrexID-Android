package com.grexid.securityexplorer.features.overview.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grexid.securityexplorer.core.ui.*
import java.util.Locale

/** Presentation only: the preview value is supplied explicitly, never inferred from alerts. */
@Composable internal fun GlobalRiskIndicator(score: Double, preview: Boolean, modifier: Modifier = Modifier,
    haloColor: Color = Color(0xFFFF314E), haloPulsing: Boolean = true, halosEnabled: Boolean = true,
    individual: Boolean = false, scoreText: String? = null, valueColor: Color = Color(0xFFFF4D57)) {
    require(score.isFinite() && score in 0.0..100.0)
    val innerColor=if(individual) Panel else Color(0xFF242238)
    val captionColor=if(individual) MainText else Color.White
    val red = valueColor
    val sweep = (score * 3.6).toFloat()
    val animation = rememberInfiniteTransition(label = "riskFlow")
    val stripePhase by animation.animateFloat(0f, 1f,
        infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "riskStripes")
    val pulse by animation.animateFloat(0f, 1f,
        infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "riskRedPulse")
    val formatted = scoreText ?: String.format(Locale.ROOT, "%.1f", score)
    val description = if (preview) tr("Ejemplo visual de riesgo: $formatted. Pendiente de API.",
        "Risk visual preview: $formatted. Awaiting API.") else if(individual) tr("Riesgo de esta identidad: $formatted sobre 100", "Identity risk: $formatted out of 100") else tr("Índice global de riesgo: $formatted", "Global risk index: $formatted")
    Column(modifier = modifier.testTag("global-risk-indicator").semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val thickness = 12.dp.toPx()
                val haloSpace = 24.dp.toPx()
                val inset = haloSpace + thickness / 2
                val arcSize = androidx.compose.ui.geometry.Size(size.width - thickness - haloSpace*2, size.height - thickness - haloSpace*2)
                val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                // A soft halo surrounds both edges of the filled ring segment.
                if (halosEnabled) {
                val haloStrength = if (haloPulsing) ((pulse - 0.30f) / 0.70f).coerceIn(0f, 1f) else 1f
                var accumulatedOpacity = 0f
                for (distance in 24 downTo 1) {
                    // Gaussian opacity at each distance, corrected for overlapping strokes.
                    val falloff = kotlin.math.exp(-distance*distance / (2f*8.5f*8.5f))
                    val targetOpacity = 0.94f * falloff * haloStrength
                    val layerAlpha = ((targetOpacity - accumulatedOpacity) / (1f - accumulatedOpacity)).coerceIn(0f, 1f)
                    drawArc(haloColor.copy(alpha = layerAlpha), -90f, sweep, false, topLeft, arcSize,
                        style = Stroke(thickness + (distance*2).dp.toPx()))
                    accumulatedOpacity = targetOpacity
                }
                }
                drawCircle(innerColor, radius = (size.minDimension - haloSpace*2 - thickness*2) / 2)
                drawArc(Color(0xFF33415D), -90f, 360f, false, topLeft, arcSize, style = Stroke(thickness))
                val pulsingRed = if (haloPulsing) lerp(if(individual) red.copy(red=red.red*.65f,green=red.green*.65f,blue=red.blue*.65f) else Color(0xFFC71036), red, pulse) else red
                drawArc(pulsingRed, -90f, sweep, false, topLeft, arcSize, style = Stroke(thickness))
                // Clip the moving stripes to the exact filled ring segment, preserving the gap.
                val filledRing = Path().apply {
                    arcTo(Rect(haloSpace, haloSpace, size.width - haloSpace, size.height - haloSpace), -90f, sweep, false)
                    arcTo(Rect(haloSpace + thickness, haloSpace + thickness, size.width - haloSpace - thickness, size.height - haloSpace - thickness),
                        -90f + sweep, -sweep, false)
                    close()
                }
                clipPath(filledRing) {
                    val spacing = 19.dp.toPx()
                    var x = -size.height - spacing + stripePhase * spacing
                    while (x < size.width) {
                        drawLine(Color(0xFFFFE1B5), Offset(x, 0f), Offset(x + size.height, size.height),
                            strokeWidth = 4.dp.toPx())
                        x += spacing
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(tr("RIESGO", "RISK"), color = if(individual) valueColor else Color(0xFFB9B9CD), fontSize = 9.sp, letterSpacing = 2.sp)
                GlowingRiskValue(formatted, color = red, fontSize = 23.sp, glowColor = haloColor, enabled = halosEnabled)
                Text(if(individual) tr("Riesgo individual", "Identity risk") else tr("Índice global", "Global index"), color = captionColor, fontSize = if(individual) 9.sp else 10.sp)
            }
        }
        if (preview) Text(tr("EJEMPLO · SIN API", "PREVIEW · NO API"), color = Muted, fontSize = 9.sp)
    }
}

/** Draws outside the card bounds; the card background keeps its contents crisp. */
@Composable internal fun Modifier.riskPreviewHalo(color: Color = Color(0xFFFF314E), pulsing: Boolean = true, enabled: Boolean = true): Modifier {
    if (!enabled) return this
    val animation = rememberInfiniteTransition(label = "riskCardHalo")
    val animatedPulse by animation.animateFloat(0.12f, 1f,
        infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "riskCardHaloPulse")
    val pulse = if (pulsing) animatedPulse else 1f
    return this.drawBehind {
        val corner = CornerRadius(20.dp.toPx())
        // Soft, layered falloff without a blur filter or an offscreen rendering layer.
        for (width in 24 downTo 4 step 2) {
            drawRoundRect(color.copy(alpha = (0.012f + (24-width)*0.0015f) * pulse),
                cornerRadius = corner, style = Stroke(width.dp.toPx()))
        }
        drawRoundRect(color.copy(alpha = 0.60f * pulse),
            cornerRadius = corner, style = Stroke(1.4.dp.toPx()))
    }
}
