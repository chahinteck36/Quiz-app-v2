package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HintType
import com.example.ui.components.ClueCard
import com.example.ui.components.HintConfirmationDialog
import com.example.ui.components.HintControls
import com.example.ui.components.OptionButton
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.OrangeFlame
import com.example.ui.viewmodel.GameUiState

@Composable
fun QuizScreen(
    state: GameUiState,
    onSelectOption: (String) -> Unit,
    onNextQuestion: () -> Unit,
    onRequestHint: (HintType) -> Unit,
    onConfirmHint: (HintType) -> Unit,
    onDismissHintPrompt: () -> Unit,
    onWatchAdForCoins: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quizState = state.quizState
    val currentQ = state.currentQuestion
    val totalQuestions = quizState.questions.size.coerceAtLeast(1)
    val progress = ((quizState.currentIndex + 1).toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f)

    if (state.isLoading || currentQ == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("quiz_loading_box"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = BrandPrimary)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (state.isOnlineDailyChallenge) "جاري تحميل تحدي اليوم المباشر عبر الإنترنت... 🌐" else "جاري إعداد الأسئلة والتلميحات العمومية...",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        return
    }

    // Timer calculation & visual cues
    val totalTime = quizState.totalTimeSeconds.coerceAtLeast(1)
    val timeLeft = quizState.remainingSeconds
    val timeFraction = (timeLeft.toFloat() / totalTime.toFloat()).coerceIn(0f, 1f)
    val isTimeCritical = timeLeft <= 4 && !quizState.isAnswerRevealed && !quizState.isTimerFrozen

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isTimeCritical) 1.15f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val timerColor = when {
        quizState.isTimerFrozen -> BrandSecondary
        timeLeft <= 4 -> CrimsonRed
        timeLeft <= (totalTime / 2) -> OrangeFlame
        else -> EmeraldGreen
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("quiz_screen_content"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Quiz Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackToHome,
                        modifier = Modifier.testTag("quiz_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Question counter badge + Online challenge tag
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.isOnlineDailyChallenge) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BrandSecondary.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, BrandSecondary),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text(
                                    text = "🌐 مباشر",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = BrandSecondary
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "السؤال ${quizState.currentIndex + 1} / $totalQuestions",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Score & Streak Pill
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (quizState.currentStreak > 1) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = OrangeFlame.copy(alpha = 0.2f),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = "سلسلة صحيحة",
                                        tint = OrangeFlame,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${quizState.currentStreak}x",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Black,
                                            color = OrangeFlame
                                        )
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldGreen.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "+${quizState.roundScore}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    color = EmeraldGreen
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Dynamic Countdown Timer Bar & Display
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_timer_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isTimeCritical) CrimsonRed.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, timerColor.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = if (isTimeCritical) Modifier.scale(pulseScale) else Modifier
                            ) {
                                Icon(
                                    imageVector = if (quizState.isTimerFrozen) Icons.Default.AcUnit else if (timeLeft <= 4) Icons.Default.HourglassBottom else Icons.Default.Timer,
                                    contentDescription = "المؤقت",
                                    tint = timerColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (quizState.isTimerFrozen) "المؤقت مجمد ❄️" else "الوقت المتبقي:",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (quizState.isTimerFrozen) BrandSecondary else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }

                            // Time Left Badge
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = timerColor.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, timerColor)
                            ) {
                                Text(
                                    text = if (quizState.isTimerFrozen) "متوقف ⏳" else "${timeLeft}ث",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Black,
                                        color = timerColor
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Linear Timer Gauge
                        LinearProgressIndicator(
                            progress = { if (quizState.isTimerFrozen) 1f else timeFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .testTag("quiz_timer_progress"),
                            color = timerColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            // 3. Round Progress Bar
            item {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .testTag("quiz_progress_bar"),
                    color = state.selectedCategory.color,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            // 4. "من أنا؟" Clue Card
            item {
                ClueCard(
                    category = currentQ.category,
                    difficulty = currentQ.difficulty,
                    clues = currentQ.clues,
                    extraClue = currentQ.extraClue,
                    isExtraClueRevealed = quizState.isExtraClueRevealed,
                    firstLetterHint = quizState.revealedFirstLetter
                )
            }

            // 5. Hint Controls & Quick Ad Watch for coins
            item {
                Column {
                    HintControls(
                        hintBalance = state.userStats.hintBalance,
                        isFiftyFiftyUsed = quizState.eliminatedOptions.isNotEmpty(),
                        isFirstLetterUsed = quizState.revealedFirstLetter != null,
                        isExtraClueUsed = quizState.isExtraClueRevealed,
                        isTimerFrozen = quizState.isTimerFrozen,
                        onHintClick = onRequestHint
                    )

                    if (state.userStats.hintBalance < 20) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = BrandPrimary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🪙", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "رصيدك منخفض؟ احصل على 100 🪙",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }

                                OutlinedButton(
                                    onClick = onWatchAdForCoins,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = BrandPrimary
                                    ),
                                    border = BorderStroke(1.dp, BrandPrimary),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Videocam,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "مشاهدة إعلان", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Four Options
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    currentQ.options.forEachIndexed { index, option ->
                        val isSelected = quizState.selectedOption == option
                        val isCorrect = option == currentQ.correctAnswer
                        val isEliminated = quizState.eliminatedOptions.contains(option)

                        OptionButton(
                            optionText = option,
                            optionIndex = index,
                            isSelected = isSelected,
                            isCorrectAnswer = isCorrect,
                            isRevealed = quizState.isAnswerRevealed,
                            isEliminated = isEliminated,
                            onClick = { onSelectOption(option) }
                        )
                    }
                }
            }

            // 7. Answer Explanation & Deep Trivia Dossier (When Answered or Time Out)
            if (quizState.isAnswerRevealed) {
                item {
                    val isCorrect = quizState.isCorrect == true
                    val isTimeOut = quizState.isTimeOut

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("answer_explanation_card")
                            .shadow(8.dp, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                isCorrect -> EmeraldGreen.copy(alpha = 0.15f)
                                isTimeOut -> OrangeFlame.copy(alpha = 0.15f)
                                else -> CrimsonRed.copy(alpha = 0.15f)
                            }
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            when {
                                isCorrect -> EmeraldGreen
                                isTimeOut -> OrangeFlame
                                else -> CrimsonRed
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        isCorrect -> Icons.Default.CheckCircle
                                        isTimeOut -> Icons.Default.HourglassEmpty
                                        else -> Icons.Default.Close
                                    },
                                    contentDescription = "النتيجة",
                                    tint = when {
                                        isCorrect -> EmeraldGreen
                                        isTimeOut -> OrangeFlame
                                        else -> CrimsonRed
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isCorrect -> "إجابة صحيحة وعبقرية! (+${quizState.pointsGainedOnLastQuestion} نقطة)"
                                        isTimeOut -> "انتهى الوقت المحدد! (0 نقطة)"
                                        else -> "إجابة غير موفقة!"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = when {
                                            isCorrect -> EmeraldGreen
                                            isTimeOut -> OrangeFlame
                                            else -> CrimsonRed
                                        }
                                    )
                                )
                            }

                            // Speed bonus tag if any
                            if (isCorrect && quizState.speedBonusGained > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldGreen.copy(alpha = 0.2f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = null,
                                            tint = EmeraldGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "مكافأة سرعة البديهة: +${quizState.speedBonusGained} نقطة ⚡",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = EmeraldGreen,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "الإجابة الصحيحة هي: ${currentQ.correctAnswer}",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                textAlign = TextAlign.Center
                            )

                            if (currentQ.explanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "📖 ملف المعلومة الموسوعية:",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = BrandSecondary
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = currentQ.explanation,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 18.sp
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = onNextQuestion,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("next_question_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCorrect) EmeraldGreen else BrandPrimary
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (state.isLastQuestion) "إنهاء الجولة وعرض النتائج 🏆" else "السؤال التالي (تلقائي ⚡) ➡️",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // Hint Confirmation Dialog Popup
        if (state.activeHintPrompt != null) {
            HintConfirmationDialog(
                hintType = state.activeHintPrompt,
                hintBalance = state.userStats.hintBalance,
                onConfirm = { onConfirmHint(state.activeHintPrompt) },
                onDismiss = onDismissHintPrompt
            )
        }
    }
}
