package com.broeski.launcher.ui.challenge

import android.app.Application
import android.content.ComponentName
import android.os.Process
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.broeski.launcher.data.local.LauncherDatabase
import com.broeski.launcher.data.model.AppInfo
import com.broeski.launcher.data.model.AppPolicy
import com.broeski.launcher.data.model.ChallengeDifficulty
import com.broeski.launcher.data.model.ChallengeType
import com.broeski.launcher.data.repository.LaunchDecision
import com.broeski.launcher.data.repository.RoomAppPolicyRepository
import com.broeski.launcher.ui.theme.BroeskiLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h915dp-xxhdpi")
class ChallengeGateTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: LauncherDatabase
    private lateinit var appPolicyRepository: RoomAppPolicyRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        appPolicyRepository = RoomAppPolicyRepository(
            appPolicyDao = database.appPolicyDao(),
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun mathQuizEasy_generatesOnlySimpleAdditionAndSubtractionWithoutMultiplication() {
        val addRegex = Regex("""^(\d+) \+ (\d+) = \?$""")
        val subRegex = Regex("""^(\d+) - (\d+) = \?$""")

        repeat(50) {
            val problems = MathQuizChallenge.generateProblems(ChallengeDifficulty.EASY)
            assertEquals(2, problems.size)

            var addCount = 0
            var subCount = 0
            for (problem in problems) {
                assertFalse("EASY should not include multiplication: ${problem.prompt}", problem.prompt.contains('×'))
                assertFalse("EASY should not include multiplication: ${problem.prompt}", problem.prompt.contains('*'))
                val addMatch = addRegex.matchEntire(problem.prompt)
                val subMatch = subRegex.matchEntire(problem.prompt)
                when {
                    addMatch != null -> {
                        val a = addMatch.groupValues[1].toInt()
                        val b = addMatch.groupValues[2].toInt()
                        assertEquals(a + b, problem.expectedAnswer)
                        assertTrue(problem.expectedAnswer > 0)
                        addCount++
                    }

                    subMatch != null -> {
                        val a = subMatch.groupValues[1].toInt()
                        val b = subMatch.groupValues[2].toInt()
                        assertEquals(a - b, problem.expectedAnswer)
                        assertTrue(problem.expectedAnswer > 0)
                        subCount++
                    }

                    else -> throw AssertionError("Unexpected EASY prompt: ${problem.prompt}")
                }
            }
            assertEquals(1, addCount)
            assertEquals(1, subCount)
        }
    }

    @Test
    fun mathQuizMedium_generatesSingleDigitMultiplicationAndTwoDigitAddOrSub() {
        val mulRegex = Regex("""^(\d+) × (\d+) = \?$""")
        val addSubRegex = Regex("""^(\d+) ([+-]) (\d+) = \?$""")

        repeat(50) {
            val problems = MathQuizChallenge.generateProblems(ChallengeDifficulty.MEDIUM)
            assertEquals(2, problems.size)

            var mulCount = 0
            var addSubCount = 0
            for (problem in problems) {
                val mulMatch = mulRegex.matchEntire(problem.prompt)
                val addSubMatch = addSubRegex.matchEntire(problem.prompt)
                when {
                    mulMatch != null -> {
                        val a = mulMatch.groupValues[1].toInt()
                        val b = mulMatch.groupValues[2].toInt()
                        assertTrue("Expected single-digit operand a=$a", a in 3..9)
                        assertTrue("Expected single-digit operand b=$b", b in 3..9)
                        assertEquals(a * b, problem.expectedAnswer)
                        mulCount++
                    }

                    addSubMatch != null -> {
                        val a = addSubMatch.groupValues[1].toInt()
                        val op = addSubMatch.groupValues[2]
                        val b = addSubMatch.groupValues[3].toInt()
                        assertTrue("Expected two-digit operand a=$a", a >= 10)
                        assertTrue("Expected two-digit operand b=$b", b >= 10)
                        val expected = if (op == "+") a + b else a - b
                        assertEquals(expected, problem.expectedAnswer)
                        assertTrue(problem.expectedAnswer > 0)
                        addSubCount++
                    }

                    else -> throw AssertionError("Unexpected MEDIUM prompt: ${problem.prompt}")
                }
            }
            assertEquals(1, mulCount)
            assertEquals(1, addSubCount)
        }
    }

    @Test
    fun mathQuizHard_generatesTwoDigitMultiplicationAndMultiStepProblems() {
        val mulRegex = Regex("""^(\d+) × (\d+) = \?$""")
        val multiStepRegex = Regex("""^(\d+) × (\d+) ([+-]) (\d+) = \?$""")

        repeat(50) {
            val problems = MathQuizChallenge.generateProblems(ChallengeDifficulty.HARD)
            assertEquals(2, problems.size)

            var mulCount = 0
            var multiStepCount = 0
            for (problem in problems) {
                val mulMatch = mulRegex.matchEntire(problem.prompt)
                val multiStepMatch = multiStepRegex.matchEntire(problem.prompt)
                when {
                    mulMatch != null -> {
                        val a = mulMatch.groupValues[1].toInt()
                        val b = mulMatch.groupValues[2].toInt()
                        assertTrue("Expected two-digit operand a=$a", a >= 11)
                        assertTrue("Expected two-digit operand b=$b", b >= 11)
                        assertEquals(a * b, problem.expectedAnswer)
                        mulCount++
                    }

                    multiStepMatch != null -> {
                        val a = multiStepMatch.groupValues[1].toInt()
                        val b = multiStepMatch.groupValues[2].toInt()
                        val op = multiStepMatch.groupValues[3]
                        val c = multiStepMatch.groupValues[4].toInt()
                        val expected = if (op == "+") a * b + c else a * b - c
                        assertEquals(expected, problem.expectedAnswer)
                        assertTrue(problem.expectedAnswer > 0)
                        multiStepCount++
                    }

                    else -> throw AssertionError("Unexpected HARD prompt: ${problem.prompt}")
                }
            }
            assertEquals(1, mulCount)
            assertEquals(1, multiStepCount)
        }
    }

    @Test
    fun appPolicyCooldown_recordsLastPassedTimestampAllowsImmediateWithinWindowAndRetriggersAfterExpiry() = runBlocking {
        val pkg = "com.example.social"
        val initialPolicy = AppPolicy(
            packageName = pkg,
            isRestricted = true,
            challengeType = ChallengeType.MATH_QUIZ,
            difficulty = ChallengeDifficulty.MEDIUM,
            cooldownMinutes = 15,
            lastPassedTimestamp = 0L,
        )
        appPolicyRepository.savePolicy(initialPolicy)

        val t0 = 1_700_000_000_000L
        assertTrue(appPolicyRepository.evaluateLaunch(pkg, t0) is LaunchDecision.RequireChallenge)

        // Passing the challenge updates lastPassedTimestamp
        appPolicyRepository.recordChallengePassed(pkg, t0)
        val passedPolicy = appPolicyRepository.getPolicy(pkg)
        assertNotNull(passedPolicy)
        assertEquals(t0, passedPolicy!!.lastPassedTimestamp)

        // Within cooldown window -> immediate relaunch allowed
        val oneSecondLater = t0 + 1_000L
        assertFalse(passedPolicy.isCooldownExpired(oneSecondLater))
        assertTrue(passedPolicy.remainingCooldownMillis(oneSecondLater) > 0L)
        assertEquals(LaunchDecision.AllowImmediate, appPolicyRepository.evaluateLaunch(pkg, oneSecondLater))

        val fourteenMinutesLater = t0 + 14 * 60_000L
        assertFalse(passedPolicy.isCooldownExpired(fourteenMinutesLater))
        assertEquals(60_000L, passedPolicy.remainingCooldownMillis(fourteenMinutesLater))
        assertEquals(LaunchDecision.AllowImmediate, appPolicyRepository.evaluateLaunch(pkg, fourteenMinutesLater))

        // At and after cooldown expiry -> gate re-triggers
        val exactExpiry = t0 + 15 * 60_000L
        assertTrue(passedPolicy.isCooldownExpired(exactExpiry))
        assertEquals(0L, passedPolicy.remainingCooldownMillis(exactExpiry))
        assertTrue(appPolicyRepository.evaluateLaunch(pkg, exactExpiry) is LaunchDecision.RequireChallenge)

        val afterExpiry = t0 + 20 * 60_000L
        assertTrue(passedPolicy.isCooldownExpired(afterExpiry))
        assertTrue(appPolicyRepository.evaluateLaunch(pkg, afterExpiry) is LaunchDecision.RequireChallenge)

        // Resetting cooldown clears lastPassedTimestamp and re-triggers gate immediately
        appPolicyRepository.resetCooldown(pkg)
        assertEquals(0L, appPolicyRepository.getPolicy(pkg)!!.lastPassedTimestamp)
        assertTrue(appPolicyRepository.evaluateLaunch(pkg, oneSecondLater) is LaunchDecision.RequireChallenge)
    }

    @Test
    fun mathQuizOverlay_rejectsWrongAnswerAcceptsRightAnswerAndCancelsCleanly() {
        val challenge = MathQuizChallenge(difficulty = ChallengeDifficulty.EASY)
        val policy = AppPolicy(
            packageName = "com.example.social",
            isRestricted = true,
            challengeType = ChallengeType.MATH_QUIZ,
            difficulty = ChallengeDifficulty.EASY,
            cooldownMinutes = 15,
        )
        val app = AppInfo(
            label = "Social",
            packageName = "com.example.social",
            componentName = ComponentName("com.example.social", "com.example.social.MainActivity"),
            userHandle = Process.myUserHandle(),
            icon = null,
        )
        val session = ActiveChallengeSession(
            sessionId = 1L,
            app = app,
            policy = policy,
            challenge = challenge,
        )

        var successCount = 0
        var cancelCount = 0

        composeTestRule.setContent {
            BroeskiLauncherTheme(darkTheme = true, dynamicColor = false) {
                ChallengeGateOverlay(
                    session = session,
                    isExpandedLayout = false,
                    onSuccess = { successCount++ },
                    onCancel = { cancelCount++ },
                )
            }
        }

        val answer1 = challenge.problems[0].expectedAnswer
        val answer2 = challenge.problems[1].expectedAnswer

        val textFields = composeTestRule.onAllNodes(hasSetTextAction())
        // Enter wrong answer for first field and right answer for second field
        textFields[0].performTextInput((answer1 + 1).toString())
        textFields[1].performTextInput(answer2.toString())
        composeTestRule.onNodeWithText("Verify & Open").performClick()

        assertEquals(0, successCount)
        assertEquals(0, cancelCount)
        composeTestRule.onNodeWithText("Double-check your answer.").assertIsDisplayed()

        // Replace first field with the correct answer
        textFields[0].performTextReplacement(answer1.toString())
        composeTestRule.onNodeWithText("Verify & Open").performClick()

        assertEquals(1, successCount)
        assertEquals(0, cancelCount)

        // Verify Cancel invokes onCancel cleanly
        composeTestRule.onNodeWithText("Cancel").performClick()
        assertEquals(1, cancelCount)
    }
}
