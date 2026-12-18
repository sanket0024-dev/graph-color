package com.primeacis.citycolor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.primeacis.citycolor.ads.UnityAdsManager
import com.primeacis.citycolor.data.HighScoreManager
import com.primeacis.citycolor.data.Premium
import com.primeacis.citycolor.data.ThemeManager
import com.primeacis.citycolor.game.Daily
import com.primeacis.citycolor.game.Levels
import com.primeacis.citycolor.theme.CityColorTheme
import com.primeacis.citycolor.theme.GameBackground
import com.primeacis.citycolor.theme.LocalGameTheme
import com.primeacis.citycolor.theme.themeByName
import com.primeacis.citycolor.ui.ArchiveScreen
import com.primeacis.citycolor.ui.GameScreen
import com.primeacis.citycolor.ui.PremiumScreen
import com.primeacis.citycolor.ui.HomeScreen
import com.primeacis.citycolor.ui.LevelSelectScreen
import com.primeacis.citycolor.ui.SettingsScreen
import com.primeacis.citycolor.ui.SoundManager
import kotlinx.coroutines.delay

private object Routes {
    const val HOME = "home"
    const val LEVEL_SELECT = "level_select"
    const val SETTINGS = "settings"
    const val GAME = "game/{levelId}"

    fun game(levelId: Int) = "game/$levelId"
    const val DAILY = "daily/{day}"
    fun daily(day: Int) = "daily/$day"
    const val ARCHIVE = "archive"
    const val PREMIUM = "premium"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        HighScoreManager.init(this)
        Premium.init(this)
        ThemeManager.init(this)
        UnityAdsManager.init(this)
        SoundManager.isSoundEnabled = ThemeManager.getSoundEnabled()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideNavigationBar()

        setContent {
            var themeName by remember { mutableStateOf(ThemeManager.getThemeName()) }
            val theme = themeByName(themeName)
            var soundEnabled by remember { mutableStateOf(ThemeManager.getSoundEnabled()) }
            var numbersEnabled by remember { mutableStateOf(ThemeManager.getNumbersEnabled()) }
            var hapticsEnabled by remember { mutableStateOf(ThemeManager.getHapticsEnabled()) }

            CityColorTheme(theme) {
                GameBackground {
                    var showSplash by remember { mutableStateOf(true) }
                    if (showSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        val navController = rememberNavController()
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f)) {
                                CityColorNavHost(
                                    navController = navController,
                                    onThemeChanged = { name ->
                                        themeName = name
                                        ThemeManager.setThemeName(name)
                                    },
                                    soundEnabled = soundEnabled,
                                    onSoundToggled = { enabled ->
                                        soundEnabled = enabled
                                        SoundManager.isSoundEnabled = enabled
                                        ThemeManager.setSoundEnabled(enabled)
                                    },
                                    numbersEnabled = numbersEnabled,
                                    onNumbersToggled = { enabled ->
                                        numbersEnabled = enabled
                                        ThemeManager.setNumbersEnabled(enabled)
                                    },
                                    hapticsEnabled = hapticsEnabled,
                                    onHapticsToggled = { enabled ->
                                        hapticsEnabled = enabled
                                        ThemeManager.setHapticsEnabled(enabled)
                                    }
                                )
                            }
                            UnityAdsManager.Banner(Modifier.navigationBarsPadding())
                        }
                    }
                }
            }
        }
    }

    /**
     * Hides the on-screen navigation bar so it doesn't sit at the bottom of
     * the screen while the app is open. Swiping from the edge still reveals
     * it temporarily (BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE) — it doesn't
     * lock the user out of navigating away from the app. Same convention as
     * knight-circuit.
     */
    private fun hideNavigationBar() {
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.navigationBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onResume() {
        super.onResume()
        Premium.refresh() // picks up renewals, cancellations and purchases made outside the app
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideNavigationBar()
    }
}

@Composable
private fun SplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(true) }
    val alpha by animateFloatAsState(targetValue = if (visible) 1f else 0f, animationSpec = tween(500))

    LaunchedEffect(Unit) {
        delay(1200)
        visible = false
        delay(500)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.primeacis_logo),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun CityColorNavHost(
    navController: NavHostController,
    onThemeChanged: (String) -> Unit,
    soundEnabled: Boolean,
    onSoundToggled: (Boolean) -> Unit,
    numbersEnabled: Boolean,
    onNumbersToggled: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsToggled: (Boolean) -> Unit
) {
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onPlay = { navController.navigate(Routes.LEVEL_SELECT) },
                onDaily = { navController.navigate(Routes.daily(Daily.today())) },
                onArchive = { navController.navigate(Routes.ARCHIVE) },
                onPremium = { navController.navigate(Routes.PREMIUM) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.LEVEL_SELECT) {
            LevelSelectScreen(
                onLevelSelected = { level -> navController.navigate(Routes.game(level.id)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.GAME,
            arguments = listOf(navArgument("levelId") { type = NavType.IntType })
        ) { backStackEntry ->
            val levelId = backStackEntry.arguments?.getInt("levelId") ?: 1
            val level = Levels.byId(levelId) ?: Levels.ALL.first()
            val nextLevel = Levels.ALL.getOrNull(Levels.ALL.indexOf(level) + 1)

            GameScreen(
                level = level,
                onHome = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onNextLevel = nextLevel?.let { next ->
                    { navController.navigate(Routes.game(next.id)) { popUpTo(Routes.game(level.id)) { inclusive = true } } }
                }
            )
        }
        // The day is part of the route, so the puzzle doesn't change under the player at midnight.
        composable(
            route = Routes.DAILY,
            arguments = listOf(navArgument("day") { type = NavType.IntType })
        ) { backStackEntry ->
            GameScreen(
                level = Daily.level(backStackEntry.arguments?.getInt("day") ?: Daily.today()),
                onHome = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onNextLevel = null
            )
        }
        composable(Routes.ARCHIVE) {
            ArchiveScreen(
                onDay = { day -> navController.navigate(Routes.daily(day)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.PREMIUM) {
            PremiumScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                currentThemeName = LocalGameTheme.current.name,
                onThemeSelected = onThemeChanged,
                soundEnabled = soundEnabled,
                onSoundToggled = onSoundToggled,
                numbersEnabled = numbersEnabled,
                onNumbersToggled = onNumbersToggled,
                hapticsEnabled = hapticsEnabled,
                onHapticsToggled = onHapticsToggled,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
