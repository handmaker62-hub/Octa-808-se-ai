package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OctaFramedTitle(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(if (compact) 8.dp else 12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (compact) 1.2.dp else 1.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(primary, secondary)
            )
        ),
        tonalElevation = if (compact) 1.dp else 3.dp,
        modifier = modifier.testTag("octa_framed_title")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 20.dp,
                vertical = if (compact) 6.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            OctaPrismBadge(size = if (compact) 20.dp else 26.dp)
            Text(
                text = "Octa 808 SE AI",
                style = if (compact) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OctaPrismBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val outerR = minOf(w, h) * 0.44f
                val innerR = outerR * 0.48f

                val outerPath = Path()
                val innerPath = Path()
                for (i in 0 until 8) {
                    val angle = (PI / 8.0) + i * (PI / 4.0)
                    val ox = cx + (outerR * cos(angle)).toFloat()
                    val oy = cy + (outerR * sin(angle)).toFloat()
                    val ix = cx + (innerR * cos(angle)).toFloat()
                    val iy = cy + (innerR * sin(angle)).toFloat()
                    if (i == 0) {
                        outerPath.moveTo(ox, oy)
                        innerPath.moveTo(ix, iy)
                    } else {
                        outerPath.lineTo(ox, oy)
                        innerPath.lineTo(ix, iy)
                    }
                }
                outerPath.close()
                innerPath.close()

                val outerBrush = Brush.linearGradient(
                    colors = listOf(primary, secondary),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
                val innerBrush = Brush.linearGradient(
                    colors = listOf(secondary, primary),
                    start = Offset(0f, h),
                    end = Offset(w, 0f)
                )
                val outerStroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val innerStroke = Stroke(width = w * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val centerRadius = w * 0.085f
                val centerOffset = Offset(cx, cy)

                onDrawBehind {
                    drawPath(path = outerPath, color = surfaceColor)
                    drawPath(path = outerPath, brush = outerBrush, style = outerStroke)
                    drawPath(path = innerPath, brush = innerBrush, style = innerStroke)
                    drawCircle(color = primary, radius = centerRadius, center = centerOffset)
                }
            }
    )
}

@Composable
fun EntityMonogramBadge(
    entityId: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val (bgBrush, label, textColor) = when (entityId) {
        "octa_808" -> Triple(
            Brush.linearGradient(listOf(Color(0xFF0044CC), Color(0xFF0077FF))),
            "808",
            Color.White
        )
        "google" -> Triple(
            Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF10B981))),
            "G",
            Color.White
        )
        "microsoft" -> Triple(
            Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8))),
            "MS",
            Color.White
        )
        "samsung" -> Triple(
            Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A))),
            "S",
            Color.White
        )
        "chatgpt" -> Triple(
            Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF14B8A6))),
            "GPT",
            Color.White
        )
        else -> Triple(
            Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF334155))),
            "AI",
            Color.White
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = if (label.length >= 3) 12.sp else 16.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall
        )
    }
}
