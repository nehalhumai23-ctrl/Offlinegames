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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.GameDefinition
import com.example.ui.HubUiState
import com.example.ui.components.GameGridCard
import com.example.ui.components.GameThumbnailArt
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FavoritesScreen(
    state: HubUiState,
    onPlayGame: (GameDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val favGames = remember(state.favoriteIds) {
        state.favoriteIds.mapNotNull { GameCatalog.byId[it] }
    }
    val favPairs = remember(favGames) { favGames.chunked(2) }
    val bestRecords = remember(state.recordsByGame) {
        state.recordsByGame.values.filter { it.highScore > 0 }.sortedByDescending { it.highScore }.take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MidnightBase),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                Text("Favorites & History", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                Text("${favGames.size} saved • ${state.recordsByGame.size} played", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        if (favGames.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Favorite, null, tint = NeonPink.copy(0.6f), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No favorites yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Tap the heart icon on any mini-game card to pin it here for quick offline access.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        } else {
            item { SectionHeader(title = "Saved Favorites", subtitle = "Quick-launch your top picks") }
            items(favPairs) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { game ->
                        GameGridCard(
                            game = game,
                            highScore = state.recordsByGame[game.id]?.highScore ?: 0,
                            isFavorite = true,
                            onPlay = { onPlayGame(game) },
                            onToggleFavorite = { onToggleFavorite(game.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item { SectionHeader(title = "Personal Best Scores", subtitle = "Top scores stored locally on device") }
        if (bestRecords.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = SlateCard, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, null, tint = NeonCyan)
                        Spacer(Modifier.width(10.dp))
                        Text("Play any game to start tracking your personal bests!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        } else {
            items(bestRecords) { rec ->
                val game = GameCatalog.byId[rec.gameId] ?: return@items
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onPlayGame(game) },
                    color = SlateCard,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        GameThumbnailArt(game = game, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(game.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Played ${rec.playCount}x  •  Best Lvl ${rec.bestLevel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${rec.highScore}", style = MaterialTheme.typography.titleLarge, color = NeonAmber)
                            Text("BEST", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.PlayArrow, null, tint = NeonCyan)
                    }
                }
            }
        }
    }
}
