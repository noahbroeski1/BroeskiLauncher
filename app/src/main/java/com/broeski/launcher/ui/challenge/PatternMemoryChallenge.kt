package com.broeski.launcher.ui.challenge

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.ChallengeType
import javax.inject.Inject
import kotlinx.coroutines.delay

private enum class PatternPhase {
    SHOWING,
    INPUT,
    FAILED,
    PASSED,
}

class PatternMemoryChallenge : LaunchChallenge {

    override val type: ChallengeType = ChallengeType.PATTERN_MEMORY
    override val title: String = "Pattern Memory"
    override val subtitle: String = "Watch the 4 flashed cells, then tap them in order."

    private val pattern: List<Int> = (0 until GRID_CELL_COUNT).shuffled().take(SEQUENCE_LENGTH)

    private var phase by mutableStateOf(PatternPhase.SHOWING)
    private var playbackStep by mutableIntStateOf(0)
    private var highlightedCell by mutableStateOf<Int?>(null)
    private var userInput by mutableStateOf<List<Int>>(emptyList())
    private var wrongCell by mutableStateOf<Int?>(null)
    private var replayNonce by mutableIntStateOf(0)

    private fun replayPattern() {
        userInput = emptyList()
        wrongCell = null
        highlightedCell = null
        playbackStep = 0
        phase = PatternPhase.SHOWING
        replayNonce++
    }

    private fun onCellTapped(cellIndex: Int) {
        if (phase != PatternPhase.INPUT) return
        val expectedCell = pattern.getOrNull(userInput.size) ?: return
        if (cellIndex == expectedCell) {
            val nextInput = userInput + cellIndex
            userInput = nextInput
            if (nextInput.size == pattern.size) {
                phase = PatternPhase.PASSED
            }
        } else {
            wrongCell = cellIndex
            phase = PatternPhase.FAILED
        }
    }

    @Composable
    override fun Content(
        onSuccess: () -> Unit,
        onCancel: () -> Unit,
    ) {
        LaunchedEffect(phase, replayNonce) {
            when (phase) {
                PatternPhase.SHOWING -> {
                    if (playbackStep == 0) {
                        delay(450L)
                    }
                    while (playbackStep < pattern.size) {
                        highlightedCell = pattern[playbackStep]
                        delay(520L)
                        highlightedCell = null
                        delay(200L)
                        playbackStep++
                    }
                    phase = PatternPhase.INPUT
                }

                PatternPhase.FAILED -> {
                    delay(750L)
                    replayPattern()
                }

                PatternPhase.PASSED -> {
                    delay(300L)
                    onSuccess()
                }

                PatternPhase.INPUT -> Unit
            }
        }

        val primaryColor = MaterialTheme.colorScheme.primary
        val errorColor = MaterialTheme.colorScheme.error
        val statusText = when (phase) {
            PatternPhase.SHOWING -> "Watch closely… (${playbackStep.coerceAtMost(pattern.size)}/${pattern.size})"
            PatternPhase.INPUT -> "Tap the sequence (${userInput.size}/${pattern.size})"
            PatternPhase.FAILED -> "Not quite — replaying pattern…"
            PatternPhase.PASSED -> "Matched! Opening…"
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                color = when (phase) {
                    PatternPhase.FAILED -> errorColor
                    PatternPhase.PASSED -> primaryColor
                    else -> Color.White.copy(alpha = 0.85f)
                },
            )

            Column(
                modifier = Modifier.widthIn(max = 264.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (row in 0 until GRID_SIZE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        for (col in 0 until GRID_SIZE) {
                            val cellIndex = row * GRID_SIZE + col
                            val isHighlighted = phase == PatternPhase.SHOWING && highlightedCell == cellIndex
                            val inputOrder = userInput.indexOf(cellIndex)
                            val isMatched = inputOrder >= 0
                            val isWrong = phase == PatternPhase.FAILED && wrongCell == cellIndex

                            val cellColor by animateColorAsState(
                                targetValue = when {
                                    isWrong -> errorColor.copy(alpha = 0.78f)
                                    isHighlighted -> primaryColor
                                    isMatched -> primaryColor.copy(alpha = 0.45f)
                                    else -> Color.White.copy(alpha = 0.08f)
                                },
                                label = "patternCellColor",
                            )
                            val borderColor by animateColorAsState(
                                targetValue = when {
                                    isWrong -> errorColor
                                    isHighlighted || isMatched -> primaryColor
                                    else -> Color.White.copy(alpha = 0.16f)
                                },
                                label = "patternCellBorder",
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (isHighlighted || isWrong) 1.06f else 1f,
                                label = "patternCellScale",
                            )

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .scale(scale)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = phase == PatternPhase.INPUT && !isMatched) {
                                        onCellTapped(cellIndex)
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = cellColor,
                                border = BorderStroke(1.5.dp, borderColor),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isMatched) {
                                        Text(
                                            text = (inputOrder + 1).toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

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
                    onClick = { replayPattern() },
                    enabled = phase == PatternPhase.INPUT,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Replay Pattern")
                }
            }
        }
    }

    private companion object {
        const val GRID_SIZE = 3
        const val GRID_CELL_COUNT = GRID_SIZE * GRID_SIZE
        const val SEQUENCE_LENGTH = 4
    }
}

class PatternMemoryChallengePlugin @Inject constructor() : LaunchChallengePlugin {
    override val type: ChallengeType = ChallengeType.PATTERN_MEMORY
    override fun create(policy: AppPolicy): LaunchChallenge = PatternMemoryChallenge()
}
