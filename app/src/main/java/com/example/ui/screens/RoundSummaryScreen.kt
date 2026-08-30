package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameDifficulty
import com.example.data.model.PlayerRank
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.BrandTertiary
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldYellow
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameUiState
import kotlinx.coroutines.delay

@Composable
fun RoundSummaryScreen(
    state: GameUiState,
    onPlayAgain: () -> Unit,
    onPlayNextStage: () -> Unit = {},
    onWatchAdBonus: () -> Unit = {},
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val quizState = state.quizState
    val userStats = state.userStats
    val rank = PlayerRank.getRank(userStats.totalScore)
    val correctCount = quizState.correctCount
    val totalCount = quizState.questions.size.coerceAtLeast(1)
    val isPerfect = correctCount == totalCount

    val currentDifficulty = state.selectedDifficulty
    val nextDifficulty = when (currentDifficulty) {
        GameDifficulty.EASY -> GameDifficulty.MEDIUM
        GameDifficulty.MEDIUM -> GameDifficulty.HARD
        GameDifficulty.HARD -> GameDifficulty.EXPERT
        GameDifficulty.EXPERT -> GameDifficulty.LEGENDARY
        GameDifficulty.LEGENDARY -> GameDifficulty.LEGENDARY
    }

    var autoAdvanceSeconds by remember { mutableIntStateOf(5) }
    var isAutoAdvanceRunning by remember { mutableStateOf(true) }

    LaunchedEffect(isAutoAdvanceRunning) {
        if (isAutoAdvanceRunning) {
            while (autoAdvanceSeconds > 0) {
                delay(1000)
                autoAdvanceSeconds -= 1
            }
            if (isAutoAdvanceRunning) {
                onPlayNextStage()
            }
        }
    }

    val ratingEmoji = when {
        correctCount == totalCount -> "👑 أداء أسطوري عبقري!"
        correctCount >= 5 -> "🌟 أداء ممتاز جداً!"
        correctCount >= 3 -> "👍 أداء جيد وواعد!"
        else -> "💪 حاول مجدداً وستتفوق!"
    }

    val starsCount = when {
        correctCount == totalCount -> 3
        correctCount >= 3 -> 2
        correctCount >= 1 -> 1
        else -> 0
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("round_summary_screen"),
        contentPadding = PaddingValues(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Trophy Hero Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_hero_card")
                    .shadow(12.dp, RoundedCornerShape(28.dp)),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    BrandPrimary.copy(alpha = 0.2f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Stars Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) { index ->
                                val active = index < starsCount
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "نجمة",
                                    tint = if (active) GoldYellow else MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = ratingEmoji,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Score Pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = EmeraldGreen.copy(alpha = 0.2f),
                            border = BorderStroke(1.5.dp, EmeraldGreen)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "⭐", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "+${quizState.roundScore} نقطة جديدة",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = EmeraldGreen
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Round Statistics Breakdown
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_stats_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "📊 تفاصيل الجولة:",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBox(
                            title = "الإجابات الصحيحة",
                            value = "$correctCount / $totalCount",
                            emoji = "🎯",
                            color = EmeraldGreen,
                            modifier = Modifier.weight(1f)
                        )

                        StatBox(
                            title = "أعلى سلسلة متتالية",
                            value = "${quizState.maxStreak} إجابات",
                            emoji = "🔥",
                            color = GoldYellow,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBox(
                            title = "التصنيف والمستوى",
                            value = "${state.selectedCategory.title} (${state.selectedDifficulty.title})",
                            emoji = state.selectedCategory.emoji,
                            color = state.selectedCategory.color,
                            modifier = Modifier.weight(1f)
                        )

                        StatBox(
                            title = "مكافأة التلميحات",
                            value = if (isPerfect) "+60 نقطة" else "+30 نقطة",
                            emoji = "🪙",
                            color = BrandPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Next Rank Progress Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_rank_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = rank.badge, fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "رتبتك: ${rank.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Text(
                            text = "المجموع: ${userStats.totalScore} نقطة",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = BrandPrimary
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val nextDiff = GameDifficulty.entries.firstOrNull { !state.isLevelUnlocked(it) }
                    if (nextDiff != null) {
                        val progress = (userStats.totalScore.toFloat() / nextDiff.requiredScore.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = nextDiff.color,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "متبقي ${nextDiff.requiredScore - userStats.totalScore} نقطة لفتح مستوى (${nextDiff.title} ${nextDiff.emoji})",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            }
        }

        // 3.5 Ad Reward Bonus Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("summary_ad_reward_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = GoldYellow.copy(alpha = 0.12f)),
                border = BorderStroke(1.dp, GoldYellow.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = "🎬", fontSize = 32.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "مكافأة بعد الجولة!",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "شاهد إعلاناً قصيراً واربح +100 🪙 عملة و +50 🌟",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    Button(
                        onClick = onWatchAdBonus,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldYellow),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "مشاهدة 🪙",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        )
                    }
                }
            }
        }

        // 4. Automatic Next Stage Progression Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_next_stage_banner")
                    .shadow(4.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ),
                border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🚀", fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isAutoAdvanceRunning) "الانتقال التلقائي للمرحلة التالية ($autoAdvanceSeconds ث)" else "المرحلة التالية جاهزة!",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                                Text(
                                    text = "المستوى القادم: ${nextDifficulty.title} ${nextDifficulty.emoji} (${nextDifficulty.timeLimitSeconds} ثانية/سؤال)",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    isAutoAdvanceRunning = !isAutoAdvanceRunning
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = if (isAutoAdvanceRunning) "⏸️ إيقاف" else "▶️ استئناف",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (isAutoAdvanceRunning) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { autoAdvanceSeconds / 5f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = BrandPrimary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        // 5. Action Buttons
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        isAutoAdvanceRunning = false
                        onPlayNextStage()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("next_stage_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "⏭️", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ابدأ المرحلة التالية (${nextDifficulty.title} ${nextDifficulty.emoji})",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        )
                    }
                }

                Button(
                    onClick = {
                        isAutoAdvanceRunning = false
                        onPlayAgain()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("play_again_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "جولة جديدة")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إعادة نفس المستوى (${state.selectedDifficulty.title})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isAutoAdvanceRunning = false
                            onNavigate(AppScreen.CATEGORY_SELECT)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("change_category_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("🗂️ التصنيفات")
                    }

                    OutlinedButton(
                        onClick = {
                            isAutoAdvanceRunning = false
                            onNavigate(AppScreen.LEADERBOARD)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("leaderboard_summary_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("🏆 الصدارة")
                    }
                }

                OutlinedButton(
                    onClick = {
                        isAutoAdvanceRunning = false
                        onNavigate(AppScreen.HOME)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("back_home_summary_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.Home, contentDescription = "الرئيسية", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("العودة للشاشة الرئيسية")
                }
            }
        }
    }
}

@Composable
private fun StatBox(
    title: String,
    value: String,
    emoji: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = emoji, fontSize = 20.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = color
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
