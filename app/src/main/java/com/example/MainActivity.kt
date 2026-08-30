package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.OnlineTriviaService
import com.example.data.repository.GameRepository
import com.example.ui.components.CountrySelectDialog
import com.example.ui.components.RewardedAdDialog
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.OnlineDuelScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.RoundSummaryScreen
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.WhoAmITheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = GameRepository(database.gameDao())
        val networkMonitor = NetworkMonitor(applicationContext)
        val onlineService = OnlineTriviaService(networkMonitor)
        val factory = GameViewModel.Factory(repository, onlineService, networkMonitor)

        setContent {
            WhoAmITheme {
                // Ensure RTL layout for Arabic
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val viewModel: GameViewModel = viewModel(factory = factory)
                    WhoAmIApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun WhoAmIApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Handle feedback snackbars
    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
            viewModel.clearFeedback()
        }
    }

    // Rewarded Ad Dialog overlay
    if (state.showRewardedAdDialog) {
        RewardedAdDialog(
            onRewardEarned = { coins, bonusScore ->
                viewModel.claimAdReward(coins, bonusScore)
            },
            onDismiss = {
                viewModel.dismissRewardedAdDialog()
            }
        )
    }

    // Country Selection Dialog overlay
    if (state.showCountrySelectDialog) {
        CountrySelectDialog(
            selectedCountryCode = state.selectedCountry.code,
            onSelectCountry = { country ->
                viewModel.selectCountryFocus(country)
            },
            onDismiss = {
                viewModel.dismissCountrySelectDialog()
            }
        )
    }

    // Android System Back Button Handling
    BackHandler(enabled = state.currentScreen != AppScreen.HOME) {
        when (state.currentScreen) {
            AppScreen.QUIZ -> viewModel.navigateTo(AppScreen.HOME)
            AppScreen.ROUND_SUMMARY -> viewModel.navigateTo(AppScreen.HOME)
            AppScreen.ONLINE_DUEL -> {
                viewModel.cancelMatchmaking()
                viewModel.navigateTo(AppScreen.HOME)
            }
            AppScreen.LEVEL_SELECT -> viewModel.navigateTo(AppScreen.CATEGORY_SELECT)
            AppScreen.CATEGORY_SELECT -> viewModel.navigateTo(AppScreen.HOME)
            AppScreen.LEADERBOARD -> viewModel.navigateTo(AppScreen.HOME)
            AppScreen.PROFILE -> viewModel.navigateTo(AppScreen.HOME)
            AppScreen.HOME -> Unit
        }
    }

    val showBottomBar = state.currentScreen in listOf(
        AppScreen.HOME,
        AppScreen.CATEGORY_SELECT,
        AppScreen.ONLINE_DUEL,
        AppScreen.LEADERBOARD,
        AppScreen.PROFILE
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("main_bottom_nav_bar")
                ) {
                    NavigationBarItem(
                        selected = state.currentScreen == AppScreen.HOME,
                        onClick = { viewModel.navigateTo(AppScreen.HOME) },
                        icon = {
                            Icon(
                                imageVector = if (state.currentScreen == AppScreen.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "الرئيسية"
                            )
                        },
                        label = { Text("الرئيسية") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandPrimary,
                            indicatorColor = BrandPrimary.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_home")
                    )

                    NavigationBarItem(
                        selected = state.currentScreen == AppScreen.CATEGORY_SELECT,
                        onClick = { viewModel.navigateTo(AppScreen.CATEGORY_SELECT) },
                        icon = {
                            Icon(
                                imageVector = if (state.currentScreen == AppScreen.CATEGORY_SELECT) Icons.Filled.GridView else Icons.Outlined.GridView,
                                contentDescription = "التصنيفات"
                            )
                        },
                        label = { Text("التصنيفات") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandPrimary,
                            indicatorColor = BrandPrimary.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_categories")
                    )

                    NavigationBarItem(
                        selected = state.currentScreen == AppScreen.ONLINE_DUEL,
                        onClick = { viewModel.navigateTo(AppScreen.ONLINE_DUEL) },
                        icon = {
                            Icon(
                                imageVector = if (state.currentScreen == AppScreen.ONLINE_DUEL) Icons.Filled.FlashOn else Icons.Outlined.FlashOn,
                                contentDescription = "أونلاين"
                            )
                        },
                        label = { Text("مبارزة ⚔️") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandPrimary,
                            indicatorColor = BrandPrimary.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_online_duel")
                    )

                    NavigationBarItem(
                        selected = state.currentScreen == AppScreen.LEADERBOARD,
                        onClick = { viewModel.navigateTo(AppScreen.LEADERBOARD) },
                        icon = {
                            Icon(
                                imageVector = if (state.currentScreen == AppScreen.LEADERBOARD) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents,
                                contentDescription = "الصدارة"
                            )
                        },
                        label = { Text("الصدارة") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandPrimary,
                            indicatorColor = BrandPrimary.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_leaderboard")
                    )

                    NavigationBarItem(
                        selected = state.currentScreen == AppScreen.PROFILE,
                        onClick = { viewModel.navigateTo(AppScreen.PROFILE) },
                        icon = {
                            Icon(
                                imageVector = if (state.currentScreen == AppScreen.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                                contentDescription = "حسابي"
                            )
                        },
                        label = { Text("حسابي") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandPrimary,
                            indicatorColor = BrandPrimary.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = state.currentScreen,
                label = "screenCrossfade"
            ) { targetScreen ->
                when (targetScreen) {
                    AppScreen.HOME -> {
                        HomeScreen(
                            state = state,
                            onStartQuickPlay = { viewModel.startQuickPlay() },
                            onStartOnlineDuel = { viewModel.navigateTo(AppScreen.ONLINE_DUEL) },
                            onOpenCountrySelect = { viewModel.openCountrySelectDialog() },
                            onNavigate = { viewModel.navigateTo(it) },
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onWatchRewardedAd = { viewModel.openRewardedAdDialog() },
                            onStartDailyOnlineChallenge = { viewModel.startOnlineDailyChallenge() },
                            onSyncOnlineQuestions = { viewModel.syncOnlineQuestions() }
                        )
                    }
                    AppScreen.CATEGORY_SELECT -> {
                        CategoriesScreen(
                            countryFocus = state.selectedCountry,
                            onChangeCountry = { viewModel.openCountrySelectDialog() },
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                    }
                    AppScreen.ONLINE_DUEL -> {
                        OnlineDuelScreen(
                            state = state,
                            onStartQuickMatch = { viewModel.startQuickMatch() },
                            onCreateRoom = { viewModel.createOnlineRoom() },
                            onJoinRoom = { code -> viewModel.joinOnlineRoom(code) },
                            onSelectOption = { option -> viewModel.selectDuelAnswer(option) },
                            onSendReaction = { emoji -> viewModel.sendDuelReaction(emoji) },
                            onNextDuelQuestion = { viewModel.nextDuelQuestion() },
                            onRematch = { viewModel.rematchDuel() },
                            onBackToLobby = {
                                viewModel.cancelMatchmaking()
                                viewModel.navigateTo(AppScreen.HOME)
                            }
                        )
                    }
                    AppScreen.LEVEL_SELECT -> {
                        LevelSelectScreen(
                            state = state,
                            onSelectLevel = { viewModel.selectDifficulty(it) },
                            onBack = { viewModel.navigateTo(AppScreen.CATEGORY_SELECT) }
                        )
                    }
                    AppScreen.QUIZ -> {
                        QuizScreen(
                            state = state,
                            onSelectOption = { viewModel.selectAnswer(it) },
                            onNextQuestion = { viewModel.nextQuestionOrFinish() },
                            onRequestHint = { viewModel.requestHint(it) },
                            onConfirmHint = { viewModel.confirmApplyHint(it) },
                            onDismissHintPrompt = { viewModel.dismissHintPrompt() },
                            onWatchAdForCoins = { viewModel.openRewardedAdDialog() },
                            onBackToHome = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                    }
                    AppScreen.ROUND_SUMMARY -> {
                        RoundSummaryScreen(
                            state = state,
                            onPlayAgain = {
                                viewModel.startNewRound(state.selectedCategory, state.selectedDifficulty)
                            },
                            onPlayNextStage = {
                                viewModel.startNextStage()
                            },
                            onWatchAdBonus = { viewModel.openRewardedAdDialog() },
                            onNavigate = { viewModel.navigateTo(it) }
                        )
                    }
                    AppScreen.LEADERBOARD -> {
                        LeaderboardScreen(
                            state = state,
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                    }
                    AppScreen.PROFILE -> {
                        ProfileScreen(
                            state = state,
                            onSaveProfile = { name, avatar, flag ->
                                viewModel.updateUserProfile(name, avatar, flag)
                            },
                            onWatchAd = { viewModel.openRewardedAdDialog() },
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )
                    }
                }
            }
        }
    }
}
