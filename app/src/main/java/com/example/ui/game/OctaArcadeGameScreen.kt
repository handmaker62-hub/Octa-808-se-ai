package com.example.ui.game

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudGameScore
import com.example.data.cloud.CloudUiState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private enum class GamePhase {
    TITLE,
    PLAYING,
    PAUSED,
    GAME_OVER
}

private enum class EntityKind {
    ORB,
    SHIELD,
    SPIKE
}

private data class ArenaEntity(
    val id: Long,
    var xRatio: Float,
    var yRatio: Float,
    val speedPerSec: Float,
    val radiusRatio: Float,
    val kind: EntityKind
)

private data class SparkParticle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    var life: Float,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OctaArcadeGameScreen(
    cloudScoresState: CloudUiState<List<CloudGameScore>>,
    onSaveScore: (score: Long, level: Long, durationSec: Long) -> Unit,
    onBack: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val backgroundColor = MaterialTheme.colorScheme.background
    val errorColor = MaterialTheme.colorScheme.error

    val bestCloudScore = (cloudScoresState as? CloudUiState.Success)
        ?.data?.maxOfOrNull { it.score } ?: 0L

    var phase by remember { mutableStateOf(GamePhase.TITLE) }
    var isMuted by remember { mutableStateOf(false) }
    var score by remember { mutableLongStateOf(0L) }
    var level by remember { mutableIntStateOf(1) }
    var shields by remember { mutableIntStateOf(3) }
    var combo by remember { mutableIntStateOf(1) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var playerXRatio by remember { mutableFloatStateOf(0.5f) }
    var playerYRatio by remember { mutableFloatStateOf(0.82f) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var scoreSavedForRun by remember { mutableStateOf(false) }

    val entities = remember { mutableStateListOf<ArenaEntity>() }
    val particles = remember { mutableStateListOf<SparkParticle>() }
    var nextEntityId by remember { mutableLongStateOf(1L) }

    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 45)
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(toneGen) {
        onDispose { toneGen?.release() }
    }

    fun playTone(tone: Int, durationMs: Int) {
        if (!isMuted) {
            try {
                toneGen?.startTone(tone, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    fun startNewRun() {
        entities.clear()
        particles.clear()
        score = 0L
        level = 1
        shields = 3
        combo = 1
        elapsedSec = 0f
        playerXRatio = 0.5f
        playerYRatio = 0.82f
        scoreSavedForRun = false
        phase = GamePhase.PLAYING
        playTone(ToneGenerator.TONE_PROP_BEEP, 80)
    }

    LaunchedEffect(phase) {
        if (phase != GamePhase.PLAYING) return@LaunchedEffect
        var lastNanos = 0L
        var spawnTimer = 0f

        while (phase == GamePhase.PLAYING) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                elapsedSec += dt
                level = (1 + (elapsedSec / 14f).toInt()).coerceAtMost(99)

                spawnTimer -= dt
                if (spawnTimer <= 0f) {
                    val spawnInterval = (0.62f - level * 0.04f).coerceAtLeast(0.22f)
                    spawnTimer = spawnInterval
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.07f -> EntityKind.SHIELD
                        roll < 0.48f -> EntityKind.ORB
                        else -> EntityKind.SPIKE
                    }
                    entities += ArenaEntity(
                        id = nextEntityId++,
                        xRatio = Random.nextFloat() * 0.84f + 0.08f,
                        yRatio = -0.05f,
                        speedPerSec = 0.30f + level * 0.045f + Random.nextFloat() * 0.14f,
                        radiusRatio = if (kind == EntityKind.SPIKE) 0.045f else 0.036f,
                        kind = kind
                    )
                }

                val widthF = canvasSize.width.coerceAtLeast(1).toFloat()
                val heightF = canvasSize.height.coerceAtLeast(1).toFloat()
                val playerRadiusPx = widthF * 0.055f
                val px = playerXRatio * widthF
                val py = playerYRatio * heightF

                val toRemove = mutableListOf<ArenaEntity>()
                entities.forEach { entity ->
                    entity.yRatio += entity.speedPerSec * dt
                    val ex = entity.xRatio * widthF
                    val ey = entity.yRatio * heightF
                    val er = entity.radiusRatio * widthF
                    val dist = hypot(ex - px, ey - py)

                    if (dist < playerRadiusPx + er) {
                        toRemove += entity
                        when (entity.kind) {
                            EntityKind.ORB -> {
                                score += 100L * combo
                                combo = (combo + 1).coerceAtMost(10)
                                playTone(ToneGenerator.TONE_PROP_ACK, 55)
                                repeat(8) { idx ->
                                    val ang = (idx / 8f) * (Math.PI * 2).toFloat()
                                    particles += SparkParticle(
                                        x = ex,
                                        y = ey,
                                        vx = cos(ang) * 240f,
                                        vy = sin(ang) * 240f,
                                        life = 0.45f,
                                        color = secondaryColor
                                    )
                                }
                            }
                            EntityKind.SHIELD -> {
                                shields = (shields + 1).coerceAtMost(5)
                                score += 150L
                                playTone(ToneGenerator.TONE_PROP_BEEP2, 90)
                            }
                            EntityKind.SPIKE -> {
                                shields -= 1
                                combo = 1
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                playTone(ToneGenerator.TONE_PROP_NACK, 120)
                                repeat(12) { idx ->
                                    val ang = (idx / 12f) * (Math.PI * 2).toFloat()
                                    particles += SparkParticle(
                                        x = px,
                                        y = py,
                                        vx = cos(ang) * 320f,
                                        vy = sin(ang) * 320f,
                                        life = 0.55f,
                                        color = errorColor
                                    )
                                }
                                if (shields <= 0) {
                                    phase = GamePhase.GAME_OVER
                                    if (!scoreSavedForRun) {
                                        scoreSavedForRun = true
                                        onSaveScore(
                                            score.coerceIn(0L, 1_000_000L),
                                            level.toLong().coerceIn(1L, 999L),
                                            elapsedSec.toLong().coerceIn(0L, 86_400L)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (entity.yRatio > 1.08f) {
                        toRemove += entity
                    }
                }
                entities.removeAll(toRemove)

                val deadParticles = mutableListOf<SparkParticle>()
                particles.forEach { p ->
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.life -= dt
                    if (p.life <= 0f) deadParticles += p
                }
                particles.removeAll(deadParticles)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = backgroundColor,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("game_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Octa Orbit Pulse",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Rekor Cloud: $bestCloudScore",
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryColor
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Nyalakan suara" else "Bisukan suara"
                        )
                    }
                    if (phase == GamePhase.PLAYING || phase == GamePhase.PAUSED) {
                        IconButton(
                            onClick = {
                                phase = if (phase == GamePhase.PLAYING) GamePhase.PAUSED else GamePhase.PLAYING
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (phase == GamePhase.PLAYING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Jeda atau Lanjut"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                backgroundColor,
                                primaryColor.copy(alpha = 0.08f),
                                backgroundColor
                            )
                        )
                    )
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(phase) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (phase == GamePhase.PLAYING) {
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()
                                playerXRatio = (playerXRatio + dragAmount.x / w).coerceIn(0.08f, 0.92f)
                                playerYRatio = (playerYRatio + dragAmount.y / h).coerceIn(0.22f, 0.90f)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStep = size.width / 8f
                    var x = gridStep
                    while (x < size.width) {
                        drawLine(
                            color = primaryColor.copy(alpha = 0.07f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.5f
                        )
                        x += gridStep
                    }

                    entities.forEach { entity ->
                        val center = Offset(entity.xRatio * size.width, entity.yRatio * size.height)
                        val r = entity.radiusRatio * size.width
                        when (entity.kind) {
                            EntityKind.ORB -> {
                                drawCircle(color = secondaryColor.copy(alpha = 0.25f), radius = r * 1.45f, center = center)
                                drawCircle(color = primaryColor, radius = r, center = center)
                                drawCircle(color = Color.White, radius = r * 0.45f, center = center)
                            }
                            EntityKind.SHIELD -> {
                                drawCircle(color = Color(0xFF00A8FF).copy(alpha = 0.28f), radius = r * 1.5f, center = center)
                                drawCircle(
                                    color = Color(0xFF00A8FF),
                                    radius = r,
                                    center = center,
                                    style = Stroke(width = 5f)
                                )
                            }
                            EntityKind.SPIKE -> {
                                val spikePath = Path().apply {
                                    moveTo(center.x, center.y - r * 1.15f)
                                    lineTo(center.x + r * 1.05f, center.y + r * 0.95f)
                                    lineTo(center.x - r * 1.05f, center.y + r * 0.95f)
                                    close()
                                }
                                drawPath(path = spikePath, color = errorColor)
                            }
                        }
                    }

                    particles.forEach { p ->
                        drawCircle(
                            color = p.color.copy(alpha = (p.life / 0.55f).coerceIn(0f, 1f)),
                            radius = 7f,
                            center = Offset(p.x, p.y)
                        )
                    }

                    val playerCenter = Offset(playerXRatio * size.width, playerYRatio * size.height)
                    val playerR = size.width * 0.055f
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.22f),
                        radius = playerR * 1.55f,
                        center = playerCenter
                    )
                    drawCircle(color = primaryColor, radius = playerR, center = playerCenter)
                    drawCircle(color = Color.White, radius = playerR * 0.52f, center = playerCenter)
                }

                // HUD overlay
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "Skor: $score  •  x$combo  •  Lv.$level",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = primaryColor, modifier = Modifier.size(16.dp))
                            Text(
                                text = "$shields",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (phase != GamePhase.PLAYING) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .padding(24.dp)
                                .widthIn(max = 360.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = when (phase) {
                                        GamePhase.TITLE -> "Octa Orbit Pulse"
                                        GamePhase.PAUSED -> "Permainan Dijeda"
                                        GamePhase.GAME_OVER -> "Sesi Selesai!"
                                        GamePhase.PLAYING -> ""
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = when (phase) {
                                        GamePhase.TITLE -> "Seret inti biru-putih untuk mengumpulkan Orb Data & Perisai, hindari paku gangguan merah."
                                        GamePhase.PAUSED -> "Skor saat ini: $score pada Level $level."
                                        GamePhase.GAME_OVER -> "Skor akhir: $score (Level $level). Skor otomatis tersimpan ke Cloud Firestore!"
                                        GamePhase.PLAYING -> ""
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        if (phase == GamePhase.PAUSED) phase = GamePhase.PLAYING
                                        else startNewRun()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("game_primary_action_btn")
                                ) {
                                    Icon(
                                        imageVector = if (phase == GamePhase.GAME_OVER) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        when (phase) {
                                            GamePhase.TITLE -> "Mulai Bermain"
                                            GamePhase.PAUSED -> "Lanjutkan"
                                            GamePhase.GAME_OVER -> "Main Lagi"
                                            GamePhase.PLAYING -> ""
                                        }
                                    )
                                }
                                if (phase == GamePhase.PAUSED || phase == GamePhase.GAME_OVER) {
                                    OutlinedButton(
                                        onClick = onBack,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                    ) {
                                        Text("Kembali ke Studio")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
