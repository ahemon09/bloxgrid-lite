package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.game.GameMode
import com.example.game.TOTAL_LEVELS
import com.example.i18n.Strings
import com.example.ui.BloxGridViewModel
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.ToastPill
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.theme.BloxBackground
import com.example.ui.theme.BloxGridTheme
import kotlinx.serialization.Serializable

@Serializable
private object MenuRoute

@Serializable
private object LevelsRoute

@Serializable
private object GameRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            BloxGridTheme {
                BloxGridApp()
            }
        }
    }
}

@Composable
private fun BloxGridApp(viewModel: BloxGridViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = Strings.forLang(state.language)
    val navController = rememberNavController()

    BloxBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = MenuRoute,
                modifier = Modifier.fillMaxSize()
            ) {
                composable<MenuRoute> {
                    MenuScreen(
                        state = state,
                        strings = strings,
                        onToggleLang = { viewModel.toggleLanguage() },
                        onToggleSound = { viewModel.toggleSound() },
                        onOpenLevels = {
                            viewModel.sfx.click()
                            navController.navigate(LevelsRoute)
                        },
                        onStartEndless = {
                            viewModel.sfx.click()
                            viewModel.startGame(GameMode.ENDLESS)
                            navController.navigate(GameRoute)
                        }
                    )
                }

                composable<LevelsRoute> {
                    LevelSelectScreen(
                        state = state,
                        strings = strings,
                        onBack = {
                            viewModel.sfx.click()
                            navController.popBackStack()
                        },
                        onSelectLevel = { levelNum ->
                            viewModel.sfx.click()
                            viewModel.startGame(GameMode.LEVEL, levelNum)
                            navController.navigate(GameRoute)
                        }
                    )
                }

                composable<GameRoute> {
                    GameScreen(
                        state = state,
                        strings = strings,
                        onBackToMenu = {
                            viewModel.sfx.click()
                            viewModel.dismissModal()
                            navController.popBackStack(MenuRoute, inclusive = false)
                        },
                        onToggleSound = { viewModel.toggleSound() },
                        onPlacePiece = { idx, r0, c0 ->
                            viewModel.placePiece(idx, r0, c0)
                        },
                        onInvalidDrop = {
                            viewModel.sfx.invalid()
                        },
                        onNextLevel = {
                            viewModel.sfx.click()
                            val currentLevel = state.levelDef?.number ?: state.level
                            if (currentLevel < TOTAL_LEVELS) {
                                viewModel.startGame(GameMode.LEVEL, currentLevel + 1)
                            } else {
                                viewModel.dismissModal()
                                navController.popBackStack(MenuRoute, inclusive = false)
                                navController.navigate(LevelsRoute)
                            }
                        },
                        onReplayLevel = {
                            viewModel.sfx.click()
                            viewModel.startGame(GameMode.LEVEL, state.level)
                        },
                        onRetryEndless = {
                            viewModel.sfx.click()
                            viewModel.startGame(GameMode.ENDLESS)
                        },
                        onGoMenuFromModal = {
                            viewModel.sfx.click()
                            viewModel.dismissModal()
                            navController.popBackStack(MenuRoute, inclusive = false)
                        }
                    )
                }
            }

            ConfettiOverlay(
                burstId = state.confettiBurstId,
                count = state.confettiCount
            )

            ToastPill(message = state.toastMessage)
        }
    }
}
