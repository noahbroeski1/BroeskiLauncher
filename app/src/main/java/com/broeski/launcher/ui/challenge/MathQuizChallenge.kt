package com.broeski.launcher.ui.challenge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.ChallengeDifficulty
import com.broeski.launcher.data.model.ChallengeType
import javax.inject.Inject
import kotlin.random.Random

internal data class MathProblem(
    val prompt: String,
    val expectedAnswer: Int,
)

class MathQuizChallenge(
    private val difficulty: ChallengeDifficulty = ChallengeDifficulty.EASY,
) : LaunchChallenge {

    override val type: ChallengeType = ChallengeType.MATH_QUIZ
    override val title: String = "Quick Math Check"
    override val subtitle: String = "Solve both problems to continue."

    internal val problems: List<MathProblem> = generateProblems(difficulty)

    private var answer1 by mutableStateOf("")
    private var answer2 by mutableStateOf("")
    private var isError1 by mutableStateOf(false)
    private var isError2 by mutableStateOf(false)
    private var errorMessage by mutableStateOf<String?>(null)

    private fun verifyAndSubmit(onSuccess: () -> Unit) {
        val parsed1 = answer1.trim().toIntOrNull()
        val parsed2 = answer2.trim().toIntOrNull()
        val ok1 = parsed1 == problems[0].expectedAnswer
        val ok2 = parsed2 == problems[1].expectedAnswer
        isError1 = !ok1
        isError2 = !ok2
        if (ok1 && ok2) {
            errorMessage = null
            onSuccess()
        } else {
            errorMessage = "Double-check your answer${if (!ok1 && !ok2) "s" else ""}."
        }
    }

    @Composable
    override fun Content(
        onSuccess: () -> Unit,
        onCancel: () -> Unit,
    ) {
        val firstFieldFocusRequester = remember { FocusRequester() }
        val secondFieldFocusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { firstFieldFocusRequester.requestFocus() }
            keyboardController?.show()
        }

        val submitWithKeyboardDismiss: () -> Unit = {
            verifyAndSubmit {
                keyboardController?.hide()
                onSuccess()
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = answer1,
                onValueChange = { input ->
                    answer1 = input.filter { it.isDigit() }
                    isError1 = false
                    errorMessage = null
                },
                label = {
                    Text(
                        text = problems[0].prompt,
                        fontWeight = FontWeight.Medium,
                    )
                },
                placeholder = { Text("Enter answer") },
                isError = isError1,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { secondFieldFocusRequester.requestFocus() },
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(firstFieldFocusRequester),
            )

            OutlinedTextField(
                value = answer2,
                onValueChange = { input ->
                    answer2 = input.filter { it.isDigit() }
                    isError2 = false
                    errorMessage = null
                },
                label = {
                    Text(
                        text = problems[1].prompt,
                        fontWeight = FontWeight.Medium,
                    )
                },
                placeholder = { Text("Enter answer") },
                isError = isError2,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submitWithKeyboardDismiss() },
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(secondFieldFocusRequester),
            )

            errorMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        keyboardController?.hide()
                        onCancel()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = submitWithKeyboardDismiss,
                    enabled = answer1.isNotBlank() && answer2.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Verify & Open")
                }
            }
        }
    }

    internal companion object {
        internal fun generateProblems(difficulty: ChallengeDifficulty): List<MathProblem> =
            when (difficulty) {
                ChallengeDifficulty.EASY -> generateEasyProblems()
                ChallengeDifficulty.MEDIUM -> generateMediumProblems()
                ChallengeDifficulty.HARD -> generateHardProblems()
            }.shuffled()

        private fun generateEasyProblems(): List<MathProblem> {
            val addA = Random.nextInt(10, 36)
            val addB = Random.nextInt(3, 10)
            val addition = MathProblem(
                prompt = "$addA + $addB = ?",
                expectedAnswer = addA + addB,
            )

            val subA = Random.nextInt(12, 36)
            val subB = Random.nextInt(3, 10)
            val subtraction = MathProblem(
                prompt = "$subA - $subB = ?",
                expectedAnswer = subA - subB,
            )

            return listOf(addition, subtraction)
        }

        private fun generateMediumProblems(): List<MathProblem> {
            var mulA = Random.nextInt(3, 10)
            var mulB = Random.nextInt(3, 7)
            if (mulA == 3 && mulB == 3) {
                mulB = 4
            }
            val multiplication = MathProblem(
                prompt = "$mulA × $mulB = ?",
                expectedAnswer = mulA * mulB,
            )

            val addOrSub = if (Random.nextBoolean()) {
                val a = Random.nextInt(12, 56)
                val b = Random.nextInt(11, 46)
                MathProblem(
                    prompt = "$a + $b = ?",
                    expectedAnswer = a + b,
                )
            } else {
                val a = Random.nextInt(30, 90)
                val b = Random.nextInt(11, a - 4)
                MathProblem(
                    prompt = "$a - $b = ?",
                    expectedAnswer = a - b,
                )
            }

            return listOf(multiplication, addOrSub)
        }

        private fun generateHardProblems(): List<MathProblem> {
            val mulA = Random.nextInt(11, 26)
            val mulB = Random.nextInt(11, 20)
            val multiplication = MathProblem(
                prompt = "$mulA × $mulB = ?",
                expectedAnswer = mulA * mulB,
            )

            val m1 = Random.nextInt(6, 15)
            val m2 = Random.nextInt(3, 10)
            val product = m1 * m2
            val multiStep = if (Random.nextBoolean()) {
                val c = Random.nextInt(11, 40)
                MathProblem(
                    prompt = "$m1 × $m2 + $c = ?",
                    expectedAnswer = product + c,
                )
            } else {
                val c = Random.nextInt(5, (product - 1).coerceAtMost(40))
                MathProblem(
                    prompt = "$m1 × $m2 - $c = ?",
                    expectedAnswer = product - c,
                )
            }

            return listOf(multiplication, multiStep)
        }
    }
}

class MathQuizChallengePlugin @Inject constructor() : LaunchChallengePlugin {
    override val type: ChallengeType = ChallengeType.MATH_QUIZ
    override fun create(policy: AppPolicy): LaunchChallenge =
        MathQuizChallenge(difficulty = policy.difficulty)
}
