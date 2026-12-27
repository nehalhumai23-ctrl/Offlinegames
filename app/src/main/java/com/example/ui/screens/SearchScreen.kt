package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.GameCategory
import com.example.data.GameDefinition
import com.example.ui.HubUiState
import com.example.ui.components.GameGridCard
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SearchScreen(
    state: HubUiState,
    onQueryChange: (String) -> Unit,
    onToggleFilter: (GameCategory?) -> Unit,
    onPlayGame: (GameDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRandomGame: () -> Unit
) {
    val results = remember(state.searchQuery, state.searchCategoryFilter) {
        val q = state.searchQuery.trim().lowercase()
        GameCatalog.allGames.filter { g ->
            val matchCat = state.searchCategoryFilter == null || g.category == state.searchCategoryFilter
            val matchText = q.isEmpty() ||
                g.title.lowercase().contains(q) ||
                g.shortDesc.lowercase().contains(q) ||
                g.category.displayName.lowercase().contains(q) ||
                g.tag.lowercase().contains(q)
            matchCat && matchText
        }
    }
    val pairs = remember(results) { results.chunked(2) }

    Column(Modifier.fillMaxSize().background(MidnightBase)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Search Games", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                Surface(
                    onClick = onRandomGame,
                    shape = RoundedCornerShape(12.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, NeonPurple.copy(0.6f))
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Casino, null, tint = NeonPurple, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Random", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search ${GameCatalog.allGames.size} games...", color = TextSecondary) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = NeonCyan) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, "Clear", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = SlateBorder,
                    focusedContainerColor = SlateCard,
                    unfocusedContainerColor = SlateCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("search_input_field")
            )
            Spacer(Modifier.height(10.dp))
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val allSel = state.searchCategoryFilter == null
                Surface(
                    onClick = { onToggleFilter(null) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (allSel) NeonCyan.copy(0.22f) else SlateCard,
                    border = BorderStroke(1.dp, if (allSel) NeonCyan else SlateBorder)
                ) {
                    Text("All (${GameCatalog.allGames.size})", style = MaterialTheme.typography.labelMedium, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
                }
            }
            items(GameCategory.entries) { cat ->
                val sel = state.searchCategoryFilter == cat
                Surface(
                    onClick = { onToggleFilter(cat) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) cat.accentColor.copy(0.22f) else SlateCard,
                    border = BorderStroke(1.dp, if (sel) cat.accentColor else SlateBorder)
                ) {
                    Text(cat.shortName, style = MaterialTheme.typography.labelMedium, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "${results.size} games found",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
