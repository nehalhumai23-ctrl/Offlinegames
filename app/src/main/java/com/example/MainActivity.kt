package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.HubTab
import com.example.games.PlayableGameScreen
import com.example.ui.HubViewModel
import com.example.ui.components.GameHostScaffold
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.MiniGamesHubTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiniGamesHubTheme {
                MiniGamesHubApp()
            }
        }
    }
}

@Composable
fun MiniGamesHubApp(vm: HubViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.toastBanner) {
        if (state.toastBanner != null) {
            delay(2800L)
            vm.clearToast()
        }
    }

    val activeGame = state.activeGame
    if (activeGame != null) {
        GameHostScaffold(
            game = activeGame,
            highScore = state.recordsByGame[activeGame.id]?.highScore ?: 0,
            isFavorite = state.favoriteIds.contains(activeGame.id),
            defaultDifficulty = state.preferences.defaultDifficulty,
            soundEnabled = state.preferences.soundEnabled,
            soundEngine = vm.soundEngine,
            onToggleSound = { vm.setSoundEnabled(!state.preferences.soundEnabled) },
            onToggleFavorite = { vm.toggleFavorite(activeGame.id) },
            onSubmitScore = { score, diff, lvl -> vm.submitGameScore(activeGame.id, score, diff, lvl) },
            onExit = { vm.closeActiveGame() }
        ) { session, isPaused, runId ->
            PlayableGameScreen(
                game = activeGame,
                session = session,
                isPaused = isPaused,
                runId = runId
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MidnightBase)) {
        val useRail = maxWidth >= 600.dp
        val tabs = HubTab.entries
        val iconFor: (HubTab) -> androidx.compose.ui.graphics.vector.ImageVector = { tab ->
            when (tab) {
                HubTab.HOME -> Icons.Rounded.Home
                HubTab.CATEGORIES -> Icons.Rounded.GridView
                HubTab.SEARCH -> Icons.Rounded.Search
                HubTab.FAVORITES -> Icons.Rounded.Favorite
                HubTab.PROFILE -> Icons.Rounded.Person
            }
        }

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(containerColor = ObsidianSurface) {
                    tabs.forEach { tab ->
                        val selected = state.activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { vm.selectTab(tab) },
                            icon = { Icon(iconFor(tab), contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color(0xFF070911),
                                selectedTextColor = NeonCyan,
                                indicatorColor = NeonCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxSize()) {
                    HubTabContent(state, vm)
                }
            }
        } else {
            Scaffold(
                containerColor = MidnightBase,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        tabs.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectTab(tab) },
                                icon = { Icon(iconFor(tab), contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF070911),
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(Modifier.padding(innerPadding).fillMaxSize()) {
                    HubTabContent(state, vm)
                }
            }
        }

        // Achievement toast banner
        AnimatedVisibility(
            visible = state.toastBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.5.dp, NeonPurple)
            ) {
                Text(
                    text = state.toastBanner ?: "",
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun HubTabContent(state: com.example.ui.HubUiState, vm: HubViewModel) {
    when (state.activeTab) {
        HubTab.HOME -> HomeScreen(
            state = state,
            onPlayGame = vm::launchGame,
            onToggleFavorite = vm::toggleFavorite,
            onOpenCategory = vm::openCategory,
            onOpenSearch = { vm.selectTab(HubTab.SEARCH) },
            onRandomGame = { vm.launchRandomGame() }
        )
        HubTab.CATEGORIES -> CategoriesScreen(
            state = state,
            onSelectCategory = vm::openCategory,
            onPlayGame = vm::launchGame,
            onToggleFavorite = vm::toggleFavorite,
            onRandomInCategory = { vm.launchRandomGame(it) }
        )
        HubTab.SEARCH -> SearchScreen(
            state = state,
            onQueryChange = vm::updateSearchQuery,
            onToggleFilter = vm::setSearchCategoryFilter,
            onPlayGame = vm::launchGame,
            onToggleFavorite = vm::toggleFavorite,
            onRandomGame = { vm.launchRandomGame() }
        )
        HubTab.FAVORITES -> FavoritesScreen(
            state = state,
            onPlayGame = vm::launchGame,
            onToggleFavorite = vm::toggleFavorite
        )
        HubTab.PROFILE -> ProfileScreen(
            state = state,
            onRegister = vm::registerLocalProfile,
            onLogin = vm::loginLocalProfile,
            onGuestMode = vm::continueAsGuest,
            onPlayGame = vm::launchGame,
            onSoundChange = vm::setSoundEnabled,
            onMusicChange = vm::setMusicEnabled,
            onHapticsChange = vm::setHapticsEnabled,
            onDifficultyChange = vm::setDefaultDifficulty
        )
    }
}
