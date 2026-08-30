package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CountryFocus
import com.example.data.model.PlayerRank
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.OrangeFlame
import com.example.ui.viewmodel.GameUiState

@Composable
fun ProfileScreen(
    state: GameUiState,
    onSaveProfile: (name: String, avatar: String, flag: String) -> Unit,
    onWatchAd: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userStats = state.userStats
    val rank = PlayerRank.getRank(userStats.totalScore)

    var nameInput by remember(userStats.userName) { mutableStateOf(userStats.userName) }
    var selectedAvatar by remember(userStats.selectedAvatar) { mutableStateOf(userStats.selectedAvatar) }
    var selectedFlag by remember(userStats.countryFlag) { mutableStateOf(userStats.countryFlag) }

    val avatars = listOf("🧠", "🦁", "👑", "⚡", "🚀", "🎯", "🌟", "🏎️", "🐯", "🇩🇿", "🦅", "💡")
    val countryList = CountryFocus.allCountries

    val accuracy = if (userStats.questionsAnswered > 0) {
        ((userStats.correctAnswers.toFloat() / userStats.questionsAnswered.toFloat()) * 100).toInt()
    } else 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen")
    ) {
        // App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_btn")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "الرجوع",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "👤 الملف الشخصي والإحصائيات",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Profile Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Big Avatar Preview
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(BrandPrimary.copy(alpha = 0.2f))
                                .border(3.dp, BrandPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = selectedAvatar, fontSize = 42.sp)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GoldYellow.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = rank.badge, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = rank.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = GoldYellow
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Name Input
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("اسم اللاعب") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_name_input"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Avatar Picker
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "اختر الأيقونة الرمزية:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(avatars) { av ->
                                    val isChosen = selectedAvatar == av
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isChosen) BrandPrimary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                            )
                                            .border(
                                                if (isChosen) 2.dp else 1.dp,
                                                if (isChosen) BrandPrimary else Color.Transparent,
                                                CircleShape
                                            )
                                            .clickable { selectedAvatar = av },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = av, fontSize = 22.sp)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Country Flag Picker
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "اختر العلم والبلد المفضل:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(countryList) { c ->
                                    val isChosen = selectedFlag == c.flag
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedFlag = c.flag },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isChosen) BrandSecondary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        border = BorderStroke(
                                            if (isChosen) 2.dp else 1.dp,
                                            if (isChosen) BrandSecondary else Color.Transparent
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = c.flag, fontSize = 18.sp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = c.name,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isChosen) FontWeight.Black else FontWeight.Normal
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { onSaveProfile(nameInput, selectedAvatar, selectedFlag) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("save_profile_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
                        ) {
                            Icon(imageVector = Icons.Default.Save, contentDescription = "حفظ")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("حفظ التغييرات", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            // Free Coins Ad Reward Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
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
                            Text(text = "🎁", fontSize = 28.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "رصيد تلميحات مجاني",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "شاهد إعلاناً واحصل على +100 🪙 عملة و +50 🌟",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }

                        Button(
                            onClick = onWatchAd,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldYellow)
                        ) {
                            Text("مشاهدة 🎬", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = Color.Black))
                        }
                    }
                }
            }

            // Stats Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "📈 سجل الإنجازات والمسيرة:",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        ProfileStatRow("⚔️ كؤوس المبارزات أونلاين", "${userStats.trophies} 🏆", GoldYellow)
                        ProfileStatRow("👑 انتصارات المنافسة عن بعد", "${userStats.duelWins} فوز", EmeraldGreen)
                        ProfileStatRow("🛡️ هزائم المنافسة عن بعد", "${userStats.duelLosses} خسارة", CrimsonRed)
                        ProfileStatRow("⭐ مجموع النقاط التراكمية", "${userStats.totalScore} نقطة", EmeraldGreen)
                        ProfileStatRow("🏆 أعلى نقاط في جولة واحدة", "${userStats.highestRoundScore} نقطة", GoldYellow)
                        ProfileStatRow("🎮 إجمالي الجولات الملعوبة", "${userStats.roundsPlayed} جولة", BrandPrimary)
                        ProfileStatRow("❓ إجمالي الأسئلة المجابة", "${userStats.questionsAnswered} سؤال", MaterialTheme.colorScheme.onSurface)
                        ProfileStatRow("✅ الإجابات الصحيحة", "${userStats.correctAnswers} إجابة", EmeraldGreen)
                        ProfileStatRow("🎯 نسبة الدقة والتفوق", "$accuracy%", BrandSecondary)
                        ProfileStatRow("🔥 أطول سلسلة صحيحة متتالية", "${userStats.bestStreak} إجابات", GoldYellow)
                        ProfileStatRow("🪙 رصيد نقاط التلميحات", "${userStats.hintBalance} نقطة", BrandPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatRow(
    title: String,
    value: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = color
                )
            )
        }
    }
}
