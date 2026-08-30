package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameDifficulty
import com.example.data.model.OnlineDuelMatchState
import com.example.data.model.OnlineDuelStatus
import com.example.data.model.OnlineOpponent
import com.example.ui.components.ClueCard
import com.example.ui.components.OptionButton
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryLight
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.BrandTertiary
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkCardBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.OrangeFlame
import com.example.ui.viewmodel.GameUiState

@Composable
fun OnlineDuelScreen(
    state: GameUiState,
    onStartQuickMatch: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onSelectOption: (String) -> Unit,
    onSendReaction: (String) -> Unit,
    onNextDuelQuestion: () -> Unit,
    onRematch: () -> Unit,
    onBackToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val duelState = state.onlineDuelState

    when (duelState.status) {
        OnlineDuelStatus.IDLE -> {
            OnlineDuelLobbyView(
                state = state,
                onStartQuickMatch = onStartQuickMatch,
                onCreateRoom = onCreateRoom,
                onJoinRoom = onJoinRoom,
                onBack = onBackToLobby,
                modifier = modifier
            )
        }
        OnlineDuelStatus.SEARCHING -> {
            MatchmakingRadarView(
                duelState = duelState,
                onCancel = onBackToLobby,
                modifier = modifier
            )
        }
        OnlineDuelStatus.OPPONENT_FOUND -> {
            OpponentFoundView(
                duelState = duelState,
                modifier = modifier
            )
        }
        OnlineDuelStatus.IN_PROGRESS, OnlineDuelStatus.ROUND_TRANSITION -> {
            LiveDuelMatchView(
                state = state,
                duelState = duelState,
                onSelectOption = onSelectOption,
                onSendReaction = onSendReaction,
                onNextQuestion = onNextDuelQuestion,
                modifier = modifier
            )
        }
        OnlineDuelStatus.MATCH_FINISHED -> {
            DuelResultPodiumView(
                state = state,
                duelState = duelState,
                onRematch = onRematch,
                onBackToHome = onBackToLobby,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun OnlineDuelLobbyView(
    state: GameUiState,
    onStartQuickMatch: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var roomInput by remember { mutableStateOf("") }
    val userStats = state.userStats
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("online_duel_lobby_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("online_duel_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(EmeraldGreen.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(EmeraldGreen)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "🟢 1,840 لاعب متصل",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = EmeraldGreen,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Hero Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, BrandPrimary.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "⚔️", fontSize = 42.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "المنافسة عن بعد أونلاين 1 ضد 1",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "تحدَّ لاعبين من جميع أنحاء الوطن العربي في مواجهات حية ومباشرة!",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // User Duel Stats Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandPrimary.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${userStats.trophies} 🏆",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = GoldYellow
                            )
                        )
                        Text(
                            text = "الكؤوس",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }

                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.outlineVariant))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${userStats.duelWins} 👑",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = EmeraldGreen
                            )
                        )
                        Text(
                            text = "الانتصارات",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }

                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.colorScheme.outlineVariant))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${userStats.duelLosses} 🛡️",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "الهزائم",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Matchmaking Button
        Button(
            onClick = onStartQuickMatch,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .shadow(8.dp, RoundedCornerShape(18.dp))
                .testTag("quick_match_btn"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandPrimary
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FlashOn,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "⚡ بحث سريع عن منافس أونلاين",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Private Room Creation & Joining Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = BrandSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مبارزة خاصة مع صديق",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Create Room Button
                Button(
                    onClick = onCreateRoom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("create_room_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandSecondary.copy(alpha = 0.15f),
                        contentColor = BrandSecondary
                    )
                ) {
                    Icon(imageVector = Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "🔑 إنشاء غرفة برمز ومشاركتها مع صديق", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "أو أدخل رمز غرفة للمنافسة:",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = roomInput,
                        onValueChange = { if (it.length <= 6) roomInput = it.uppercase() },
                        placeholder = { Text("مثال: 8492") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("room_code_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            if (roomInput.isNotBlank()) {
                                onJoinRoom(roomInput)
                            }
                        },
                        enabled = roomInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("join_room_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                    ) {
                        Text("انضمام 🚀", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchmakingRadarView(
    duelState: OnlineDuelMatchState,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedCode by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val isHosting = duelState.isHost && duelState.roomCode.isNotBlank() && duelState.matchmakingMode == com.example.data.model.MatchmakingMode.CREATE_ROOM
    val isJoining = duelState.matchmakingMode == com.example.data.model.MatchmakingMode.JOIN_ROOM

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("matchmaking_radar_view"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            // Pulse rings
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(BrandPrimary.copy(alpha = 0.15f))
            )
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .scale(pulseScale * 0.9f)
                    .clip(CircleShape)
                    .background(BrandPrimary.copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(BrandPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isHosting) Icons.Default.MeetingRoom else Icons.Default.Wifi,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (isHosting) {
            Text(
                text = "🚪 غرفة التحدي المباشر",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "شارك رمز الغرفة مع صديقك ليدخل معك في مبارزة حقيقية مباشرة:",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Big Room Code Badge with Copy
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.dp, BrandPrimary),
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        clipboardManager.setText(AnnotatedString(duelState.roomCode))
                        copiedCode = true
                    }
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "# ${duelState.roomCode}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = BrandPrimary,
                        letterSpacing = 4.sp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Icon(
                        imageVector = if (copiedCode) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = "نسخ الرمز",
                        tint = if (copiedCode) EmeraldGreen else BrandPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (copiedCode) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "تم نسخ رمز الغرفة بنجاح! أرسله لصديقك 📋",
                    style = MaterialTheme.typography.labelSmall.copy(color = EmeraldGreen, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "⏳ في انتظار انضمام المنافس لبدء المواجهة فوراً...",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        } else if (isJoining) {
            Text(
                text = "⏳ جاري الاتصال بالغرفة #${duelState.roomCode}...",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "جاري مزامنة الأسئلة مع مضيف الغرفة وبدء المباراة",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                text = "🔍 جاري البحث عن منافس مباشر...",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "يتم البحث في خوادم المنافسات الحية المباشرة",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onCancel,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.testTag("cancel_search_btn")
        ) {
            Text("إلغاء والعودة", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OpponentFoundView(
    duelState: OnlineDuelMatchState,
    modifier: Modifier = Modifier
) {
    val opponent = duelState.opponent ?: return

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("opponent_found_view"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "⚡ تم العثور على منافس! ⚡",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                color = BrandPrimary
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .shadow(12.dp, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, BrandPrimary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(BrandPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = opponent.avatar, fontSize = 42.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = opponent.countryFlag, fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = opponent.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${opponent.rankTitle} • ${opponent.countryName}",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldYellow.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${opponent.trophies} 🏆 كؤوس",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldYellow
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldGreen.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "📶 ${opponent.pingMs}ms",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGreen
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "🎮 تبدأ المواجهة خلال ثوانٍ...",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
private fun LiveDuelMatchView(
    state: GameUiState,
    duelState: OnlineDuelMatchState,
    onSelectOption: (String) -> Unit,
    onSendReaction: (String) -> Unit,
    onNextQuestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentQ = duelState.currentQuestion ?: return
    val userStats = state.userStats
    val opponent = duelState.opponent

    val timeProgress by animateFloatAsState(
        targetValue = duelState.remainingSeconds.toFloat() / duelState.totalTimeSeconds.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "duelTimerAnim"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
            .testTag("live_duel_match_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Dual Player HUD Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                // Top: Player vs Opponent Heads
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Player Left/Right (RTL)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BrandPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = userStats.selectedAvatar, fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = userStats.countryFlag, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "أنت",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                                )
                            }
                            Text(
                                text = "${duelState.playerScore} نقطة",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BrandPrimary
                                )
                            )
                        }
                    }

                    // VS in Center
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = OrangeFlame.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "⚔️ VS ⚔️",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    color = OrangeFlame
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "سؤال ${duelState.currentQuestionIndex + 1}/5",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }

                    // Opponent
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = opponent?.name?.take(8) ?: "المنافس",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = opponent?.countryFlag ?: "🌍", fontSize = 14.sp)
                            }
                            Text(
                                text = "${duelState.opponentScore} نقطة",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonRed
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CrimsonRed.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = opponent?.avatar ?: "🦁", fontSize = 22.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Opponent live action bubble
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = duelState.opponentStatusText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )

                        Text(
                            text = "⏱️ ${duelState.remainingSeconds}ث",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                color = if (duelState.remainingSeconds <= 4) CrimsonRed else BrandPrimary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Timer Bar
                LinearProgressIndicator(
                    progress = { timeProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (duelState.remainingSeconds <= 4) CrimsonRed else BrandPrimary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Clue Card
        ClueCard(
            category = currentQ.category,
            difficulty = GameDifficulty.MEDIUM,
            clues = currentQ.clues,
            extraClue = currentQ.extraClue,
            isExtraClueRevealed = true,
            firstLetterHint = null,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Options Grid (2x2)
        val isRevealed = duelState.status == OnlineDuelStatus.ROUND_TRANSITION
        val selectedOption = duelState.playerSelectedOption

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            currentQ.options.chunked(2).forEachIndexed { rowIndex, rowOptions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowOptions.forEachIndexed { colIndex, option ->
                        val optionIndex = (rowIndex * 2) + colIndex
                        val isEliminated = duelState.playerEliminatedOptions.contains(option)
                        OptionButton(
                            optionText = option,
                            optionIndex = optionIndex,
                            isSelected = selectedOption == option,
                            isCorrectAnswer = option == currentQ.correctAnswer,
                            isRevealed = isRevealed,
                            isEliminated = isEliminated,
                            onClick = {
                                if (!isRevealed && selectedOption == null) {
                                    onSelectOption(option)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Live Floating Reaction Emojis
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val reactions = listOf("🔥", "👏", "🧠", "⚡", "🤯", "😂", "🏆")
            reactions.forEach { emoji ->
                Text(
                    text = emoji,
                    fontSize = 22.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSendReaction(emoji) }
                        .padding(4.dp)
                )
            }
        }

        if (isRevealed) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onNextQuestion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("next_duel_q_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
            ) {
                Text(
                    text = if (duelState.isLastQuestion) "🏁 عرض النتائج النهائية" else "السؤال التالي ➡️",
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun DuelResultPodiumView(
    state: GameUiState,
    duelState: OnlineDuelMatchState,
    onRematch: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWin = duelState.isWin
    val isDraw = duelState.isDraw
    val userStats = state.userStats
    val opponent = duelState.opponent

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("duel_result_podium_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Result Icon & Banner
        Text(
            text = when {
                isWin -> "🏆"
                isDraw -> "🤝"
                else -> "💔"
            },
            fontSize = 58.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = when {
                isWin -> "انتصار ساحق ومستحق! 🎉"
                isDraw -> "تعادل بطولي ومثير!"
                else -> "هزيمة مشرفة، حظاً أوفر!"
            },
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Black,
                color = when {
                    isWin -> EmeraldGreen
                    isDraw -> GoldYellow
                    else -> CrimsonRed
                }
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Dual Scores Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, BrandPrimary.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // You
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(BrandPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = userStats.selectedAvatar, fontSize = 32.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = userStats.userName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${duelState.playerScore} نقطة",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = BrandPrimary
                            )
                        )
                    }

                    Text(text = "ضد", style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))

                    // Opponent
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(CrimsonRed.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = opponent?.avatar ?: "🦁", fontSize = 32.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = opponent?.name ?: "المنافس",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${duelState.opponentScore} نقطة",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = CrimsonRed
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Rewards / Trophy change
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val trophyDelta = duelState.earnedTrophies
                        Text(
                            text = if (trophyDelta >= 0) "+$trophyDelta 🏆" else "$trophyDelta 🏆",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = if (trophyDelta >= 0) GoldYellow else CrimsonRed
                            )
                        )
                        Text(text = "تغيير الكؤوس", style = MaterialTheme.typography.labelSmall)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "+${duelState.earnedCoins} 🪙",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = BrandSecondary
                            )
                        )
                        Text(text = "عملات تلميح", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Buttons
        Button(
            onClick = onRematch,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("duel_rematch_btn"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
        ) {
            Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("🔄 طلب جولة ثانية ومنافس جديد", fontWeight = FontWeight.Black)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onBackToHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("duel_back_home_btn"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text("🏠 العودة للرئيسية", fontWeight = FontWeight.Bold)
        }
    }
}
