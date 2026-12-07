package com.example.ui.closing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.components.OctaFramedTitle
import com.example.ui.components.OctaSpectrumVisualizer
import com.example.ui.theme.LocalAppStrings
import kotlin.math.ceil

private const val CLOSING_DURATION_MS = 7_000

@Composable
fun ClosingScreen() {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainerHigh
    val background = MaterialTheme.colorScheme.background

    // Prevent back navigation while closing animation runs
    BackHandler(enabled = true) { }

    val progress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "closing_spinner")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "closing_spin_angle"
    )
    val counterSpinAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "closing_counter_spin_angle"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "closing_pulse"
    )

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = CLOSING_DURATION_MS, easing = LinearEasing)
        )
        context.findActivity()?.let { activity ->
            activity.finishAffinity()
        }
    }

    val currentProgress = progress.value.coerceIn(0f, 1f)
    val remainingSeconds = ceil((1f - currentProgress) * 7f).toInt().coerceIn(0, 7)
    val percent = (currentProgress * 100).toInt().coerceIn(0, 100)

    val phaseText = when {
        currentProgress < 0.35f -> strings.closingPhase1
        currentProgress < 0.72f -> strings.closingPhase2
        currentProgress < 0.96f -> strings.closingPhase3
        else -> strings.closingPhase4
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .testTag("closing_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Blue-white ambient backdrop (cached gradient per size/theme)
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val center = Offset(size.width * 0.5f, size.height * 0.42f)
                    val baseRadius = maxOf(size.width, size.height) * 0.55f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.14f),
                            primary.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = glowBrush,
                            radius = baseRadius * pulse,
                            center = center
                        )
                    }
                }
        )

        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            OctaFramedTitle(compact = false)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Orbital Blue-White Loading Ring around the Octa 808 Logo
                Box(
                    modifier = Modifier.size(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val strokeOuter = 5.dp.toPx()
                                val strokeInner = 3.dp.toPx()
                                val padOuter = strokeOuter
                                val padInner = 16.dp.toPx()
                                val sweepBrush = Brush.sweepGradient(
                                    colors = listOf(primary, secondary, primary)
                                )
                                val spinBrush = Brush.linearGradient(
                                    colors = listOf(secondary, Color.Transparent)
                                )
                                val outerTopLeft = Offset(padOuter, padOuter)
                                val outerArcSize = Size(
                                    size.width - padOuter * 2f,
                                    size.height - padOuter * 2f
                                )
                                val innerTopLeft = Offset(padInner, padInner)
                                val innerArcSize = Size(
                                    size.width - padInner * 2f,
                                    size.height - padInner * 2f
                                )
                                val baseRadius = (size.minDimension - padOuter * 2f) / 2f
                                val outerStrokeStyle = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                                val innerStrokeStyle = Stroke(width = strokeInner, cap = StrokeCap.Round)

                                onDrawBehind {
                                    // Subtle base ring
                                    drawCircle(
                                        color = surfaceContainer,
                                        radius = baseRadius,
                                        style = Stroke(width = strokeOuter)
                                    )

                                    // Progress completion ring
                                    drawArc(
                                        brush = sweepBrush,
                                        startAngle = -90f,
                                        sweepAngle = 360f * currentProgress,
                                        useCenter = false,
                                        topLeft = outerTopLeft,
                                        size = outerArcSize,
                                        style = outerStrokeStyle
                                    )

                                    // Spinning electric blue arc
                                    rotate(degrees = spinAngle) {
                                        drawArc(
                                            brush = spinBrush,
                                            startAngle = 0f,
                                            sweepAngle = 115f,
                                            useCenter = false,
                                            topLeft = innerTopLeft,
                                            size = innerArcSize,
                                            style = innerStrokeStyle
                                        )
                                    }

                                    // Counter-spinning cobalt accent arc
                                    rotate(degrees = counterSpinAngle) {
                                        drawArc(
                                            color = primary.copy(alpha = 0.65f),
                                            startAngle = 180f,
                                            sweepAngle = 80f,
                                            useCenter = false,
                                            topLeft = innerTopLeft,
                                            size = innerArcSize,
                                            style = innerStrokeStyle
                                        )
                                    }
                                }
                            }
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(136.dp)
                    ) {
                        val closingLogoRequest = remember(context) {
                            ImageRequest.Builder(context)
                                .data(R.drawable.octa_808_developer_logo)
                                .size(512)
                                .build()
                        }
                        AsyncImage(
                            model = closingLogoRequest,
                            contentDescription = stringResource(R.string.welcome_developer_logo_desc),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.closingTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.closingThankYou,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Active animated Blue-White energy wave
                OctaSpectrumVisualizer(
                    isActive = true,
                    height = 56.dp,
                    barCount = 25,
                    interactive = false,
                    modifier = Modifier.fillMaxWidth(0.75f)
                )

                // 7-second Progress Bar + Countdown Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = phaseText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${remainingSeconds}d • $percent%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("closing_countdown_label")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(currentProgress.coerceAtLeast(0.02f))
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(primary, secondary)
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
