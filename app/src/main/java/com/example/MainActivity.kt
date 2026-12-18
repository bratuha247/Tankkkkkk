package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.GameRepository
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.localization.LocalStrings
import com.example.localization.stringsForLanguage
import com.example.platform.AdManager
import com.example.platform.HapticHelper
import com.example.platform.MusicTrack
import com.example.platform.SoundEngine
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.DailyRewardsScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.IntroScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.TankBattleTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiEvent

object Routes {
    const val INTRO = "intro"
    const val MENU = "menu"
    const val MISSIONS = "missions"
    const val BATTLE = "battle/{missionId}"
    const val GARAGE = "garage"
    const val SHOP = "shop"
    const val ACHIEVEMENTS = "achievements"
    const val DAILY_REWARDS = "daily_rewards"
    const val SETTINGS = "settings"
    const val STATISTICS = "statistics"

    fun battle(missionId: Int) = "battle/$missionId"
}

class MainActivity : ComponentActivity() {

    private lateinit var soundEngine: SoundEngine
    private lateinit var adManager: AdManager

    private val viewModel: MainViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        val repository = GameRepository(db.gameDao())
        val settings = SettingsDataStore(applicationContext)
        val haptics = HapticHelper(applicationContext)
        MainViewModel.Factory(repository, settings, soundEngine, haptics, adManager)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveLandscape()

        soundEngine = SoundEngine(applicationContext)
        adManager = AdManager(applicationContext)
        adManager.initializeSdk()

        setContent {
            TankBattleTheme {
                TankBattleRoot(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (::soundEngine.isInitialized) {
            soundEngine.pauseAudio()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::soundEngine.isInitialized) {
            soundEngine.resumeAudio()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::soundEngine.isInitialized) soundEngine.release()
        if (::adManager.isInitialized) adManager.release()
    }

    private fun configureImmersiveLandscape() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
fun TankBattleRoot(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val localizedStrings = remember(settings.language) { stringsForLanguage(settings.language) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(localizedStrings) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                UiEvent.InsufficientFunds -> localizedStrings.notEnoughCurrency
                UiEvent.PurchaseSuccess -> localizedStrings.purchaseSuccess
                UiEvent.RewardGranted -> localizedStrings.rewardGranted
                UiEvent.AdNotCompleted -> localizedStrings.adNotReady
                UiEvent.AdUnavailable -> localizedStrings.offlineAdsUnavailable
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    CompositionLocalProvider(LocalStrings provides localizedStrings) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.INTRO,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(Routes.INTRO) {
                    LaunchedEffect(Unit) { viewModel.setMusicTrack(MusicTrack.INTRO) }
                    IntroScreen(
                        onPlayClicked = {
                            viewModel.playClick()
                            navController.navigate(Routes.MENU) {
                                popUpTo(Routes.INTRO) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Routes.MENU) {
                    LaunchedEffect(Unit) { viewModel.setMusicTrack(MusicTrack.MENU) }
                    MainMenuScreen(
                        viewModel = viewModel,
                        onPlayNextMission = { missionId -> navController.navigate(Routes.battle(missionId)) },
                        onOpenMissions = { navController.navigate(Routes.MISSIONS) },
                        onOpenGarage = { navController.navigate(Routes.GARAGE) },
                        onOpenShop = { navController.navigate(Routes.SHOP) },
                        onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                        onOpenDailyRewards = { navController.navigate(Routes.DAILY_REWARDS) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenStatistics = { navController.navigate(Routes.STATISTICS) }
                    )
                }

                composable(Routes.MISSIONS) {
                    LaunchedEffect(Unit) { viewModel.setMusicTrack(MusicTrack.MENU) }
                    MissionsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onLaunchMission = { missionId -> navController.navigate(Routes.battle(missionId)) }
                    )
                }

                composable(
                    route = Routes.BATTLE,
                    arguments = listOf(navArgument("missionId") { type = NavType.IntType })
                ) { backStackEntry ->
                    val missionId = backStackEntry.arguments?.getInt("missionId") ?: 1
                    BattleScreen(
                        missionId = missionId,
                        viewModel = viewModel,
                        onExitToMenu = {
                            navController.popBackStack(Routes.MENU, inclusive = false)
                        },
                        onStartNextMission = { nextId ->
                            navController.navigate(Routes.battle(nextId)) {
                                popUpTo(Routes.MENU) { inclusive = false }
                            }
                        }
                    )
                }

                composable(Routes.GARAGE) {
                    GarageScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable(Routes.SHOP) {
                    ShopScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable(Routes.ACHIEVEMENTS) {
                    AchievementsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable(Routes.DAILY_REWARDS) {
                    DailyRewardsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }

                composable(Routes.STATISTICS) {
                    StatisticsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}
