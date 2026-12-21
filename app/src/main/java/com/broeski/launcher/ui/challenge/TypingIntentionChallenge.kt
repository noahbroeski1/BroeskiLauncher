package com.broeski.launcher.ui.challenge

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.ChallengeType
import javax.inject.Inject

class TypingIntentionChallenge : LaunchChallenge {

    override val type: ChallengeType = ChallengeType.TYPING_INTENTION
    override val title: String = "State Your Intention"
    override val subtitle: String = "Type the phrase below to open this app."

    private val targetPhrase: String = INTENTION_PHRASES.random()

    private var typedText by mutableStateOf("")
    private var showMismatchError by mutableStateOf(false)

    private fun isMatched(): Boolean =
        typedText.trim().equals(targetPhrase, ignoreCase = true)

    @Composable
    override fun Content(
        onSuccess: () -> Unit,
        onCancel: () -> Unit,
    ) {
        val matched = isMatched()
        val primaryColor = MaterialTheme.colorScheme.primary
        val errorColor = MaterialTheme.colorScheme.error

        val annotatedTarget = buildAnnotatedString {
            for (index in targetPhrase.indices) {
                val targetChar = targetPhrase[index]
                val style = when {
                    index >= typedText.length -> SpanStyle(color = Color.White.copy(alpha = 0.55f))
                    typedText[index].equals(targetChar, ignoreCase = true) -> SpanStyle(
                        color = primaryColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                    else -> SpanStyle(
                        color = errorColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
                withStyle(style) {
                    append(targetChar)
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = annotatedTarget,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }

            OutlinedTextField(
                value = typedText,
                onValueChange = { input ->
                    typedText = input
                    showMismatchError = false
                },
                label = { Text("Type the phrase exactly") },
                singleLine = true,
                isError = showMismatchError,
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (isMatched()) {
                            onSuccess()
                        } else {
                            showMismatchError = true
                        }
                    },
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (showMismatchError) {
                Text(
                    text = "Please match the phrase above before opening.",
                    style = MaterialTheme.typography.bodySmall,
                    color = errorColor,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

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
                    onClick = {
                        if (isMatched()) {
                            onSuccess()
                        } else {
                            showMismatchError = true
                        }
                    },
                    enabled = matched,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Open")
                }
            }
        }
    }

    private companion object {
        val INTENTION_PHRASES = listOf(
            "I am opening this on purpose",
            "I choose to be mindful right now",
            "I will close this when I am done",
        )
    }
}

class TypingIntentionChallengePlugin @Inject constructor() : LaunchChallengePlugin {
    override val type: ChallengeType = ChallengeType.TYPING_INTENTION
    override fun create(policy: AppPolicy): LaunchChallenge = TypingIntentionChallenge()
}
