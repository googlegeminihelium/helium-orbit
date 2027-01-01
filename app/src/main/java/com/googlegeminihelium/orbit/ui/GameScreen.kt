package com.googlegeminihelium.orbit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.googlegeminihelium.orbit.game.GameEngine
import com.googlegeminihelium.orbit.game.GamePhase
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val BgDeep = Color(0xFF070A12)
private val RingStroke = Color(0xFF1F2A44)
private val AccentBlue = Color(0xFF4F9CFF)
private val AccentGreen = Color(0xFF34D399)
private val AccentGold = Color(0xFFFFD54F)
private val AccentRed = Color(0xFFFF5252)
private val TextPrimary = Color(0xFFF3F6FC)
private val TextMuted = Color(0xFF8B98B5)

@Composable
fun GameScreen(
    initialBestScore: Int,
    onBestScoreChanged: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val engine = remember {
        GameEngine(initialBestScore = initialBestScore).apply {
            onPickup = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            onDash = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
            onFlip = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
            onGameOver = { newBest ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onBestScoreChanged(newBest)
            }
        }
    }

    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                engine.step(dt, innerRadiusNorm = 0.24f, outerRadiusNorm = 0.37f)
                frameTick++
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { engine.switchRing() },
                    onLongPress = { engine.flipDirection() }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = frameTick
            if (tick < 0) return@Canvas

            val shakeX = if (engine.shakeMagnitude > 0f) {
                (Random.nextFloat() - 0.5f) * engine.shakeMagnitude
            } else 0f
            val shakeY = if (engine.shakeMagnitude > 0f) {
                (Random.nextFloat() - 0.5f) * engine.shakeMagnitude
            } else 0f

            val center = Offset(size.width / 2f + shakeX, size.height / 2f + shakeY)
            val base = min(size.width, size.height)
            val innerR = base * 0.24f
            val outerR = base * 0.37f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AccentBlue.copy(alpha = 0.16f + engine.comboFlash * 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR * 1.45f
                ),
                center = center,
                radius = outerR * 1.45f
            )

            drawCircle(
                color = RingStroke,
                radius = innerR,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = RingStroke,
                radius = outerR,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            val corePulse = 26.dp.toPx() + sin(engine.pulseTime * 3.4f) * 3.dp.toPx()
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(AccentRed, AccentGold, AccentGreen, AccentBlue, AccentRed),
                    center = center
                ),
                radius = corePulse,
                center = center
            )
            drawCircle(
                color = BgDeep.copy(alpha = 0.72f),
                radius = corePulse * 0.52f,
                center = center
            )

            for (s in engine.sparks) {
                val r = if (s.ring == 0) innerR else outerR
                val sx = center.x + cos(s.angle) * r
                val sy = center.y + sin(s.angle) * r
                val glow = 12.dp.toPx() + sin(engine.pulseTime * 6f + s.id) * 2.dp.toPx()
                drawCircle(
                    color = AccentGold.copy(alpha = 0.28f),
                    radius = glow,
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = AccentGold,
                    radius = 6.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }

            for (h in engine.hazards) {
                val r = if (h.ring == 0) innerR else outerR
                val startDeg = Math.toDegrees(h.startAngle.toDouble()).toFloat()
                val sweepDeg = Math.toDegrees(h.sweepAngle.toDouble()).toFloat()
                drawArc(
                    color = AccentRed.copy(alpha = 0.25f),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = AccentRed,
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            for (pt in engine.trail) {
                val r = innerR + (outerR - innerR) * pt.ringFraction
                val tx = center.x + cos(pt.angle) * r
                val ty = center.y + sin(pt.angle) * r
                drawCircle(
                    color = AccentBlue.copy(alpha = pt.alpha * 0.45f),
                    radius = (6.dp.toPx() * pt.alpha).coerceAtLeast(1f),
                    center = Offset(tx, ty)
                )
            }

            val playerR = innerR + (outerR - innerR) * engine.ringBlend
            val px = center.x + cos(engine.playerAngle) * playerR
            val py = center.y + sin(engine.playerAngle) * playerR
            drawCircle(
                color = AccentBlue.copy(alpha = 0.32f),
                radius = 18.dp.toPx(),
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = Offset(px, py)
            )
            drawCircle(
                color = AccentBlue,
                radius = 6.dp.toPx(),
                center = Offset(px, py)
            )

            for (p in engine.particles) {
                val ratio = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(p.colorArgb).copy(alpha = ratio),
                    radius = p.radius * ratio,
                    center = Offset(center.x + p.x * base, center.y + p.y * base)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "BEST",
                    color = TextMuted,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${engine.bestScore}",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (engine.phase == GamePhase.PLAYING) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${engine.score}",
                        color = TextPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (engine.combo > 1) {
                        Text(
                            text = "${engine.combo}x COMBO",
                            color = AccentGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF121A2D)
                ) {
                    Text(
                        text = "HELIUM ORBIT",
                        color = AccentBlue,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (engine.phase == GamePhase.PLAYING) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF121A2D).copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { engine.flipDirection() })
                    }
            ) {
                Text(
                    text = "TAP RING  •  HOLD OR TAP HERE TO FLIP",
                    color = TextMuted,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        if (engine.phase == GamePhase.READY || engine.phase == GamePhase.GAME_OVER) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 32.dp, vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (engine.phase == GamePhase.GAME_OVER) {
                    Text(
                        text = "ORBIT BROKEN",
                        color = AccentRed,
                        fontSize = 14.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${engine.score}",
                        color = TextPrimary,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Text(
                        text = "Helium Orbit",
                        color = TextPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap to swap rings • Hold to reverse",
                        color = TextMuted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }

                Button(
                    onClick = { engine.startGame() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .height(52.dp)
                        .fillMaxWidth(0.68f)
                ) {
                    Text(
                        text = if (engine.phase == GamePhase.READY) "PLAY" else "RETRY",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }
    }
}
