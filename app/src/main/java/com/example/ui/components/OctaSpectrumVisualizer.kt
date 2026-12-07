package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

private val AngryOrange = Color(0xFFF97316)
private val AngryCrimson = Color(0xFFEF4444)
private val AngryCoreRed = Color(0xFFDC2626)
private const val DISTURBANCE_DURATION_MS = 15_000L

@Composable
fun OctaSpectrumVisualizer(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    barCount: Int = 33,
    interactive: Boolean = true,
    fillParent: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "octa_spectrum")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spectrum_phase"
    )
    val secondaryPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spectrum_secondary_phase"
    )
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spectrum_breath_phase"
    )

    val touchStrength = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(1f) }

    var activeTouchPos by remember { mutableStateOf<Offset?>(null) }
    var lastTouchPos by remember { mutableStateOf(Offset.Zero) }

    var agitationTarget by remember { mutableFloatStateOf(0f) }
    var lastInteractionMs by remember { mutableLongStateOf(0L) }
    var disturbanceEndMs by remember { mutableLongStateOf(0L) }
    var remainingDisturbanceSeconds by remember { mutableIntStateOf(0) }

    val agitation by animateFloatAsState(
        targetValue = agitationTarget,
        animationSpec = tween(durationMillis = 320),
        label = "spectrum_agitation"
    )

    val anger = if (interactive) ((agitation - 0.45f) / 0.55f).coerceIn(0f, 1f) else 0f

    // Hold disturbance state for 15 seconds, then cool down smoothly once timer expires
    LaunchedEffect(interactive) {
        if (!interactive) return@LaunchedEffect
        while (true) {
            delay(180L)
            val now = System.currentTimeMillis()
            if (now < disturbanceEndMs) {
                remainingDisturbanceSeconds =
                    ((disturbanceEndMs - now + 999L) / 1000L).toInt().coerceIn(1, 15)
            } else {
                remainingDisturbanceSeconds = 0
                if (activeTouchPos == null && agitationTarget > 0f && now - lastInteractionMs > 1800L) {
                    agitationTarget = (agitationTarget - 0.05f).coerceAtLeast(0f)
                }
            }
        }
    }

    val baseEnergy by animateFloatAsState(
        targetValue = if (isActive) 1f else 0.34f,
        animationSpec = tween(durationMillis = 450),
        label = "spectrum_energy"
    )

    val gestureModifier = if (interactive) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                val now = System.currentTimeMillis()
                activeTouchPos = down.position
                lastTouchPos = down.position
                lastInteractionMs = now
                agitationTarget = (agitationTarget + 0.22f).coerceAtMost(1f)
                if (agitationTarget >= 0.45f) {
                    disturbanceEndMs = now + DISTURBANCE_DURATION_MS
                    remainingDisturbanceSeconds = 15
                }

                if (agitationTarget >= 0.72f) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                coroutineScope.launch {
                    touchStrength.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                coroutineScope.launch {
                    rippleProgress.snapTo(0f)
                    rippleProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = if (agitationTarget >= 0.65f) 650 else 950)
                    )
                }

                var lastDragPosition = down.position
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed) break
                    change.consume()

                    val dragNow = System.currentTimeMillis()
                    val moveDist = (change.position - lastDragPosition).getDistance()
                    if (moveDist > 8f) {
                        agitationTarget = (agitationTarget + (moveDist / 650f).coerceAtMost(0.06f))
                            .coerceAtMost(1f)
                        lastDragPosition = change.position
                        if (agitationTarget >= 0.45f) {
                            disturbanceEndMs = dragNow + DISTURBANCE_DURATION_MS
                            remainingDisturbanceSeconds = 15
                        }
                    }
                    lastInteractionMs = dragNow
                    activeTouchPos = change.position
                    lastTouchPos = change.position
                }

                activeTouchPos = null
                coroutineScope.launch {
                    touchStrength.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                }
            }
        }
    } else {
        Modifier
    }

    val timerSuffix = if (remainingDisturbanceSeconds > 0) " (${remainingDisturbanceSeconds}d)" else ""
    val calmMessage = when {
        anger > 0.75f -> "GRRR! Jangan mainkan terus!$timerSuffix"
        anger > 0.35f -> "Hei, aku mulai kesal...$timerSuffix"
        else -> null
    }

    val topRibbonPath = remember { Path() }
    val bottomRibbonPath = remember { Path() }
    val bodyFillPath = remember { Path() }
    val topPoints = remember(barCount) { MutableList(barCount) { Offset.Zero } }
    val bottomPoints = remember(barCount) { MutableList(barCount) { Offset.Zero } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (fillParent) Modifier else Modifier.height(height))
            .then(gestureModifier)
            .testTag("octa_spectrum_visualizer"),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = (if (fillParent) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(height)
            }).drawWithCache {
                val totalWidth = size.width
                val totalHeight = size.height
                val centerX = totalWidth / 2f
                val centerY = totalHeight / 2f

                val usableWidth = totalWidth * 0.86f
                val startX = (totalWidth - usableWidth) / 2f
                val slotWidth = usableWidth / barCount
                val barWidth = (slotWidth * 0.48f).coerceIn(3.dp.toPx(), 8.dp.toPx())
                val maxBarHeight = minOf(totalHeight * 0.78f, 240.dp.toPx())
                val minBarHeight = 10.dp.toPx()

                val calmBarBrush = Brush.horizontalGradient(
                    colors = listOf(secondary, primary, tertiary, primary, secondary),
                    startX = startX,
                    endX = startX + usableWidth
                )
                val angryBarBrush = Brush.horizontalGradient(
                    colors = listOf(AngryCoreRed, AngryCrimson, AngryOrange, AngryCrimson, AngryCoreRed),
                    startX = startX,
                    endX = startX + usableWidth
                )
                val calmBodyFillBrush = Brush.verticalGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.08f),
                        secondary.copy(alpha = 0.15f),
                        primary.copy(alpha = 0.08f)
                    )
                )
                val angryBodyFillBrush = Brush.verticalGradient(
                    colors = listOf(
                        AngryCrimson.copy(alpha = 0.16f),
                        AngryCoreRed.copy(alpha = 0.27f),
                        AngryCrimson.copy(alpha = 0.16f)
                    )
                )
                val ribbonStrokeStyle = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                val midIndex = (barCount - 1) / 2f

                onDrawBehind {
                    if (totalWidth <= 0f || totalHeight <= 0f) return@onDrawBehind

                    val livePrimary = if (anger > 0.01f) lerp(primary, AngryCrimson, anger) else primary
                    val liveSecondary = if (anger > 0.01f) lerp(secondary, AngryCoreRed, anger) else secondary
                    val liveTertiary = if (anger > 0.01f) lerp(tertiary, AngryOrange, anger) else tertiary

                    val tStrength = touchStrength.value
                    val rProg = rippleProgress.value
                    val currentFocus = activeTouchPos
                        ?: if (tStrength > 0.01f) lastTouchPos else Offset(centerX, centerY)

                    // Organic breathing + heartbeat rhythm
                    val breath = (sin(breathPhase) + 1f) * 0.5f
                    val heartCycle = ((secondaryPhase / (2f * PI.toFloat())) * (1f + anger * 0.9f)) % 1f
                    val beat1 = exp(-((heartCycle - 0.14f) / 0.055f).pow(2))
                    val beat2 = exp(-((heartCycle - 0.29f) / 0.065f).pow(2)) * 0.65f
                    val heartbeat = (beat1 + beat2) * (0.28f + anger * 0.45f)

                    val combinedEnergy = (baseEnergy + tStrength * 0.65f + anger * 0.55f + breath * 0.12f + heartbeat * 0.25f)
                        .coerceIn(0.25f, 1.55f)

                    // Derive rapid tremor directly from secondaryPhase only when angry
                    val tremorPhase = if (anger > 0.02f) secondaryPhase * 4f else 0f
                    val floatY = sin(breathPhase) * 4.dp.toPx() * (1f - anger * 0.7f)
                    val shakeX = if (anger > 0.02f) sin(tremorPhase * 3f) * anger * 5.dp.toPx() else 0f
                    val shakeY = if (anger > 0.02f) cos(tremorPhase * 4f) * anger * 3.5.dp.toPx() else 0f

                    val leanSign = if (anger > 0.6f) -0.25f else 0.72f
                    val bodyCenter = Offset(
                        x = centerX + (currentFocus.x - centerX) * tStrength * leanSign * 0.25f + shakeX,
                        y = centerY + floatY + (currentFocus.y - centerY) * tStrength * leanSign * 0.2f + shakeY
                    )

                    // Lightweight soft ambient living aura without per-frame shader creation
                    val auraCenter = Offset(
                        x = centerX + (currentFocus.x - centerX) * tStrength * 0.72f + shakeX,
                        y = bodyCenter.y + (currentFocus.y - centerY) * tStrength * 0.35f
                    )
                    val auraRadius = minOf(totalWidth, totalHeight) * (0.56f + breath * 0.06f + heartbeat * 0.08f + tStrength * 0.2f + anger * 0.14f)
                    drawCircle(
                        color = liveSecondary,
                        radius = auraRadius,
                        center = auraCenter,
                        alpha = (0.045f * combinedEnergy).coerceAtMost(0.14f)
                    )
                    drawCircle(
                        color = livePrimary,
                        radius = auraRadius * 0.62f,
                        center = auraCenter,
                        alpha = (0.07f * combinedEnergy + 0.02f).coerceAtMost(0.18f)
                    )

                    // Expanding ripple ring from touch origin
                    if (rProg < 0.99f) {
                        val rippleRadius = 16.dp.toPx() + maxOf(totalWidth, totalHeight) * 0.55f * rProg
                        val rippleAlpha = (1f - rProg) * (0.42f + anger * 0.35f)
                        drawCircle(
                            color = livePrimary,
                            radius = rippleRadius,
                            center = lastTouchPos,
                            alpha = rippleAlpha.coerceIn(0f, 1f),
                            style = Stroke(width = 2.5.dp.toPx() * (1f - rProg * 0.5f) + anger * 1.5.dp.toPx())
                        )
                    }

                    val activeBarBrush = if (anger > 0.45f) angryBarBrush else calmBarBrush
                    val touchNormX = ((currentFocus.x - startX) / usableWidth).coerceIn(-0.15f, 1.15f)
                    val touchVerticalBoost = ((centerY - currentFocus.y) / (totalHeight * 0.5f)).coerceIn(-0.6f, 0.8f)

                    // Floating bioluminescent sparks inside the organism
                    val sparkCount = 16
                    for (s in 0 until sparkCount) {
                        val baseAngle = phase + s * (2.0 * PI / sparkCount).toFloat()
                        val normPos = s.toFloat() / (sparkCount - 1)
                        val jitter = if (anger > 0.02f) sin(tremorPhase * 2f + s * 1.7f) * anger * 14.dp.toPx() else 0f
                        val baseX = startX + usableWidth * normPos + sin(baseAngle * 0.9f) * 8.dp.toPx() + jitter
                        val baseY = bodyCenter.y + cos(secondaryPhase + s * 0.85f) * (maxBarHeight * 0.36f) +
                            (if (anger > 0.02f) cos(tremorPhase * 2.5f + s) * anger * 10.dp.toPx() else 0f)

                        val pullFactor = tStrength * exp(-abs(normPos - touchNormX) * 4.5f)
                        val sparkX = baseX + (currentFocus.x - baseX) * pullFactor * 0.45f
                        val sparkY = baseY + (currentFocus.y - baseY) * pullFactor * 0.45f

                        val sparkAlpha = (0.18f + 0.45f * pullFactor + anger * 0.3f + if (isActive) 0.18f else 0f)
                            .coerceAtMost(0.92f)
                        val sparkRadius = (1.6f + 2.2f * pullFactor + anger * 1.2f + heartbeat * 0.8f).dp.toPx()

                        drawCircle(
                            color = if (s % 2 == 0) livePrimary else liveTertiary,
                            radius = sparkRadius,
                            center = Offset(sparkX, sparkY),
                            alpha = sparkAlpha
                        )
                    }

                    // Calculate bar coordinates & fluid living membrane ribbon
                    topRibbonPath.reset()
                    bottomRibbonPath.reset()
                    bodyFillPath.reset()

                    for (i in 0 until barCount) {
                        val normI = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                        val distFromCenter = abs(i - midIndex) / midIndex.coerceAtLeast(1f)
                        val envelope = 1f - (distFromCenter * distFromCenter * 0.70f)

                        val wave1 = sin(phase + i * 0.42f)
                        val wave2 = sin(secondaryPhase * 1.5f - i * 0.68f)
                        val angrySpike = if (anger > 0.02f) abs(sin(tremorPhase * 2.2f + i * 1.35f)) * anger * 0.58f else 0f
                        val harmonic = ((wave1 * 0.6f + wave2 * 0.4f) + 1f) * 0.5f

                        val distFromTouch = abs(normI - touchNormX)
                        val touchResonance = if (tStrength > 0.005f) {
                            exp(-(distFromTouch * distFromTouch) / 0.022f) * tStrength
                        } else {
                            0f
                        }

                        val rippleOriginNorm = ((lastTouchPos.x - startX) / usableWidth).coerceIn(0f, 1f)
                        val rippleWaveDist = abs(normI - rippleOriginNorm)
                        val rippleWave = if (rProg < 0.99f) {
                            val waveFront = rProg * 1.15f
                            val frontProximity = exp(-abs(rippleWaveDist - waveFront) * 18f)
                            frontProximity * (1f - rProg) * (0.65f + anger * 0.35f)
                        } else {
                            0f
                        }

                        val breathBoost = breath * 0.14f * envelope + heartbeat * 0.22f * envelope
                        val baseRatio = (0.16f + harmonic * 0.74f) * envelope * baseEnergy + breathBoost
                        val interactiveRatio = touchResonance * (0.68f + touchVerticalBoost * 0.35f) + rippleWave + angrySpike
                        val totalRatio = (baseRatio + interactiveRatio).coerceIn(0.10f, 1.15f)

                        val barH = (minBarHeight + maxBarHeight * totalRatio).coerceAtMost(maxBarHeight)
                        val x = startX + i * slotWidth + (slotWidth - barWidth) / 2f + shakeX * 0.5f
                        val yShift = (currentFocus.y - centerY) * touchResonance * 0.16f + shakeY + floatY
                        val y = (centerY - barH / 2f + yShift).coerceIn(0f, (totalHeight - barH).coerceAtLeast(0f))

                        topPoints[i] = Offset(x + barWidth / 2f, y)
                        bottomPoints[i] = Offset(x + barWidth / 2f, y + barH)

                        drawRoundRect(
                            brush = activeBarBrush,
                            topLeft = Offset(x, y),
                            size = Size(width = barWidth, height = barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            alpha = (0.40f + 0.45f * envelope + 0.35f * touchResonance + rippleWave * 0.3f + anger * 0.25f)
                                .coerceAtMost(1f)
                        )
                    }

                    // Smooth fluid energy membrane connecting the living organism
                    if (barCount >= 2) {
                        topRibbonPath.moveTo(topPoints[0].x, topPoints[0].y)
                        bottomRibbonPath.moveTo(bottomPoints[0].x, bottomPoints[0].y)
                        for (i in 1 until barCount) {
                            val prevTop = topPoints[i - 1]
                            val currTop = topPoints[i]
                            val midTopX = (prevTop.x + currTop.x) / 2f
                            val midTopY = (prevTop.y + currTop.y) / 2f
                            topRibbonPath.quadraticTo(prevTop.x, prevTop.y, midTopX, midTopY)

                            val prevBot = bottomPoints[i - 1]
                            val currBot = bottomPoints[i]
                            val midBotX = (prevBot.x + currBot.x) / 2f
                            val midBotY = (prevBot.y + currBot.y) / 2f
                            bottomRibbonPath.quadraticTo(prevBot.x, prevBot.y, midBotX, midBotY)
                        }
                        topRibbonPath.lineTo(topPoints[barCount - 1].x, topPoints[barCount - 1].y)
                        bottomRibbonPath.lineTo(bottomPoints[barCount - 1].x, bottomPoints[barCount - 1].y)

                        bodyFillPath.addPath(topRibbonPath)
                        for (i in (barCount - 1) downTo 0) {
                            bodyFillPath.lineTo(bottomPoints[i].x, bottomPoints[i].y)
                        }
                        bodyFillPath.close()

                        drawPath(
                            path = bodyFillPath,
                            brush = if (anger > 0.45f) angryBodyFillBrush else calmBodyFillBrush
                        )
                        drawPath(
                            path = topRibbonPath,
                            brush = activeBarBrush,
                            style = ribbonStrokeStyle,
                            alpha = 0.55f + anger * 0.35f
                        )
                        drawPath(
                            path = bottomRibbonPath,
                            brush = activeBarBrush,
                            style = ribbonStrokeStyle,
                            alpha = 0.55f + anger * 0.35f
                        )
                    }
                }
            }
        )

        AnimatedVisibility(
            visible = calmMessage != null,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(400)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = calmMessage.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = lerp(AngryOrange, AngryCrimson, anger),
                modifier = Modifier.testTag("spectrum_angry_label")
            )
        }
    }
}
