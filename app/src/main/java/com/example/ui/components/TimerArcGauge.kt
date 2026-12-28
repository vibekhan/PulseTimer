package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TimerPhase
import com.example.ui.theme.LocalPulsePhaseColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerArcGauge(
    progress: Float,
    timeText: String,
    phase: TimerPhase,
    subtitle: String,
    metaBadge: String? = null,
    isRunning: Boolean = false,
    isFinalCountdown: Boolean = false,
    accentOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val phaseColors = LocalPulsePhaseColors.current
    val targetAccent = accentOverride ?: when (phase) {
        TimerPhase.WORK -> phaseColors.work
        TimerPhase.REST, TimerPhase.CYCLE_REST -> phaseColors.rest
        TimerPhase.PREPARE -> phaseColors.prepare
        TimerPhase.REPEAT_WAIT -> phaseColors.alarm
        TimerPhase.COMPLETE -> phaseColors.rest
        TimerPhase.IDLE -> MaterialTheme.colorScheme.primary
    }

    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(250),
        label = "accentColor"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "arcProgress"
    )

    val pulseTransition = rememberInfiniteTransition(label = "countdownPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = if (isFinalCountdown && isRunning) 0.14f else 0.08f,
        targetValue = if (isFinalCountdown && isRunning) 0.34f else 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(420),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val trackColor = phaseColors.trackBackground
    val tickBaseColor = MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .sizeIn(maxWidth = 300.dp, maxHeight = 300.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val diameter = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidth = diameter * 0.052f
            val outerTickRadius = diameter / 2f - 4f
            val arcRadius = diameter / 2f - strokeWidth - 18f

            // Ambient radial glow behind the active gauge
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isRunning) pulseAlpha else 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = arcRadius * 1.15f
                ),
                radius = arcRadius * 1.15f,
                center = center
            )

            // Precision Holo chronograph tick marks (60 ticks)
            for (i in 0 until 60) {
                val angleDeg = -90.0 + i * 6.0
                val angleRad = angleDeg * PI / 180.0
                val isMajor = i % 5 == 0
                val tickLength = if (isMajor) 14f else 7f
                val startR = outerTickRadius - tickLength
                val start = Offset(
                    center.x + (startR * cos(angleRad)).toFloat(),
                    center.y + (startR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (outerTickRadius * cos(angleRad)).toFloat(),
                    center.y + (outerTickRadius * sin(angleRad)).toFloat()
                )
                val tickActive = (i / 60f) <= animatedProgress && animatedProgress > 0.005f
                drawLine(
                    color = if (tickActive) accentColor.copy(alpha = if (isMajor) 0.95f else 0.55f)
                    else tickBaseColor.copy(alpha = if (isMajor) 0.7f else 0.35f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 3.5f else 2f,
                    cap = StrokeCap.Round
                )
            }

            // Track ring
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Progress arc
            if (animatedProgress > 0.002f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.75f),
                            accentColor,
                            accentColor
                        ),
                        center = center
                    ),
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Leading bright indicator dot
                val dotAngleRad = (-90f + animatedProgress * 360f) * PI / 180.0
                val dotOffset = Offset(
                    center.x + (arcRadius * cos(dotAngleRad)).toFloat(),
                    center.y + (arcRadius * sin(dotAngleRad)).toFloat()
                )
                drawCircle(
                    color = Color.White,
                    radius = strokeWidth * 0.28f,
                    center = dotOffset
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = if (phaseColors.isHoloDark) 0.20f else 0.14f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = phase.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            Text(
                text = timeText,
                style = if (timeText.length > 5) {
                    MaterialTheme.typography.displayMedium
                } else {
                    MaterialTheme.typography.displayLarge
                },
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            if (!metaBadge.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = metaBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}
