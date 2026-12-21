package com.broeski.launcher.ui.challenge

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.ChallengeType
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlinx.coroutines.delay

class DelayBreatheChallenge(
    delaySeconds: Int,
) : LaunchChallenge {

    override val type: ChallengeType = ChallengeType.DELAY_BREATHE
    override val title: String = "Take a Breath"
    override val subtitle: String = "Pause for a moment before opening this app."

    private val totalDurationMillis: Long =
        delaySeconds.coerceIn(AppPolicy.MIN_DELAY_SECONDS, AppPolicy.MAX_DELAY_SECONDS) * 1000L

    private var remainingMillis by mutableLongStateOf(totalDurationMillis)

    @Composable
    override fun Content(
        onSuccess: () -> Unit,
        onCancel: () -> Unit,
    ) {
        LaunchedEffect(this) {
            if (remainingMillis <= 0L) return@LaunchedEffect
            val targetElapsed = SystemClock.elapsedRealtime() + remainingMillis
            while (true) {
                val left = (targetElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                remainingMillis = left
                if (left == 0L) break
                delay(32L)
            }
        }

        val isReady = remainingMillis <= 0L
        val elapsedMillis = (totalDurationMillis - remainingMillis).coerceIn(0L, totalDurationMillis)
        val progress = if (totalDurationMillis > 0L) {
            elapsedMillis.toFloat() / totalDurationMillis.toFloat()
        } else {
            1f
        }
        val secondsRemaining = ceil(remainingMillis / 1000.0).toInt().coerceAtLeast(0)

        // Smooth 4-second inhale / 4-second exhale cycle
        val cycleDurationMs = 8000f
        val cyclePhase = (elapsedMillis % cycleDurationMs.toLong()) / cycleDurationMs
        val breathAmount = if (isReady) {
            0.5f
        } else {
            ((1f - cos(cyclePhase * 2f * PI.toFloat())) / 2f).coerceIn(0f, 1f)
        }
        val breathLabel = when {
            isReady -> "Ready"
            cyclePhase < 0.5f -> "Breathe in…"
            else -> "Breathe out…"
        }

        val primaryColor = MaterialTheme.colorScheme.primary
        val trackColor = Color.White.copy(alpha = 0.14f)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 10.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(
                        x = (size.width - diameter) / 2f,
                        y = (size.height - diameter) / 2f,
                    )
                    val arcSize = Size(diameter, diameter)

                    // Calm breathing halo inside the ring
                    val minHaloRadius = size.minDimension * 0.22f
                    val maxHaloRadius = size.minDimension * 0.40f
                    val haloRadius = minHaloRadius + (maxHaloRadius - minHaloRadius) * breathAmount
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.12f + 0.14f * breathAmount),
                        radius = haloRadius,
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.22f + 0.18f * breathAmount),
                        radius = haloRadius * 0.68f,
                    )

                    // Track ring
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    // Countdown progress arc
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isReady) "0" else secondsRemaining.toString(),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                    )
                    Text(
                        text = breathLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isReady) primaryColor else Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onSuccess,
                    enabled = isReady,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (isReady) "Open" else "Wait ${secondsRemaining}s")
                }
            }
        }
    }
}

class DelayBreatheChallengePlugin @Inject constructor() : LaunchChallengePlugin {
    override val type: ChallengeType = ChallengeType.DELAY_BREATHE
    override fun create(policy: AppPolicy): LaunchChallenge =
        DelayBreatheChallenge(delaySeconds = policy.delaySeconds)
}
