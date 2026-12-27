package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.GameCategory
import com.example.data.GameDefinition
import com.example.ui.HubUiState
import com.example.ui.components.GameGridCard
import com.example.ui.components.iconVector
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CategoriesScreen(
    state: HubUiState,
    onSelectCategory: (GameCategory?) -> Unit,
    onPlayGame: (GameDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRandomInCategory: (GameCategory) -> Unit
) {
    val selected = state.selectedCategory

    if (selected == null) {
        val catPairs = remember { GameCategory.entries.chunked(2) }
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MidnightBase),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(Modifier.padding(bottom = 6.dp)) {
                    Text("All Categories", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                    Text("${GameCatalog.allGames.size} playable mini-games across 11 genres", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            items(catPairs) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { cat ->
                        val count = GameCatalog.gamesInCategory(cat).size
                        Surface(
                            onClick = { onSelectCategory(cat) },
                            modifier = Modifier.weight(1f).height(132.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = SlateCard,
                            border = BorderStroke(1.dp, cat.accentColor.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(42.dp).clip(CircleShape).background(cat.accentColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(cat.iconVector(), null, tint = cat.accentColor, modifier = Modifier.size(24.dp))
                                    }
                                    Surface(color = cat.accentColor.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                        Text("$count", style = MaterialTheme.typography.labelSmall, color = cat.accentColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Column {
                                    Text(cat.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(cat.tagline, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        val games = remember(selected) { GameCatalog.gamesInCategory(selected) }
        val pairs = remember(games) { games.chunked(2) }
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MidnightBase),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { onSelectCategory(null) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "All categories", tint = TextPrimary)
                        }
                        Column {
                            Text(selected.displayName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text("${games.size} playable games", style = MaterialTheme.typography.bodySmall, color = selected.accentColor)
                        }
                    }
                    Surface(
                        onClick = { onRandomInCategory(selected) },
                        shape = RoundedCornerShape(12.dp),
                        color = selected.accentColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, selected.accentColor)
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Casino, null, tint = selected.accentColor, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Shuffle", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            items(pairs) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { game ->
                        GameGridCard(
                            game = game,
                            highScore = state.recordsByGame[game.id]?.highScore ?: 0,
                            isFavorite = state.favoriteIds.contains(game.id),
                            onPlay = { onPlayGame(game) },
                            onToggleFavorite = { onToggleFavorite(game.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
