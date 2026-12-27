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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameCatalog
import com.example.data.GameCategory
import com.example.data.GameDefinition
import com.example.ui.HubUiState
import com.example.ui.components.GameGridCard
import com.example.ui.components.GameThumbnailArt
import com.example.ui.components.SectionHeader
import com.example.ui.components.iconVector
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    state: HubUiState,
    onPlayGame: (GameDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenCategory: (GameCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onRandomGame: () -> Unit
) {
    val featured = remember { GameCatalog.featuredGames() }
    val trending = remember { GameCatalog.trendingGames() }
    val dailyGame = remember { GameCatalog.dailyFeaturedGame() }
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_arcade_1798356384051) else null
    val dailyPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_daily_challenge_1798356383911) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MidnightBase),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Brand Header + Search bar + Random button
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(NeonPurple, NeonCyan))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SportsEsports, null, tint = Color(0xFF070911), modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("100+ Mini Games", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${GameCatalog.allGames.size} playable games • Instant offline arcade", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                        }
                    }

                    Surface(
                        onClick = onRandomGame,
                        shape = RoundedCornerShape(14.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, NeonPurple.copy(0.65f)),
                        modifier = Modifier.testTag("home_random_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = "Random Game", tint = NeonPurple, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Random", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    onClick = onOpenSearch,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("home_search_bar"),
                    shape = RoundedCornerShape(16.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Search ${GameCatalog.allGames.size} games (Chess, 2048, Snake...)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.8f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onRandomGame() }
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_arcade_1798356384051,
                    contentDescription = "Mini Games Hub Banner",
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            listOf(Color(0xE6070911), Color(0x990B0E1A), Color.Transparent)
                        )
                    )
                )
                Column(
                    modifier = Modifier.align(Alignment.CenterStart).padding(18.dp)
                ) {
                    Surface(
                        color = NeonPurple.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NeonPurple)
                    ) {
                        Text(
                            "ALL-IN-ONE ARCADE",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tap. Play.\nBeat High Scores.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onRandomGame,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color(0xFF070911)),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PLAY RANDOM", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Daily Featured Game
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(title = "Daily Featured", subtitle = "Complete today's spotlight for bonus XP")
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onPlayGame(dailyGame) }
                        .testTag("daily_featured_card")
                ) {
                    AsyncImage(
                        model = R.drawable.img_daily_challenge_1798356383911,
                        contentDescription = "Daily featured game",
                        placeholder = dailyPreview,
                        error = dailyPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(listOf(Color(0xEE070911), Color(0x990A0D1C), Color.Transparent))
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("TODAY'S PICK • +180 XP", style = MaterialTheme.typography.labelSmall, color = NeonAmber)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(dailyGame.title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text(dailyGame.shortDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = NeonPurple,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("PLAY CHALLENGE", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        }

        // Categories strip
        item {
            Column {
                SectionHeader(
                    title = "Categories",
                    subtitle = "11 genres packed with playable games",
                    actionLabel = "All",
                    onAction = { onOpenCategory(GameCategory.PUZZLE) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(GameCategory.entries) { cat ->
                        val count = GameCatalog.gamesInCategory(cat).size
                        Surface(
                            onClick = { onOpenCategory(cat) },
                            shape = RoundedCornerShape(16.dp),
                            color = SlateCard,
                            border = BorderStroke(1.dp, cat.accentColor.copy(0.4f)),
                            modifier = Modifier.width(104.dp).testTag("home_cat_${cat.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(cat.accentColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(cat.iconVector(), null, tint = cat.accentColor, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(cat.shortName, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                                Text("$count games", style = MaterialTheme.typography.bodySmall, color = TextSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // Recently Played (only when present)
        if (state.recentlyPlayedGames.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(
                        title = "Recently Played",
                        subtitle = "Jump right back in",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.recentlyPlayedGames) { game ->
                            val hs = state.recordsByGame[game.id]?.highScore ?: 0
                            GameGridCard(
                                game = game,
                                highScore = hs,
                                isFavorite = state.favoriteIds.contains(game.id),
                                onPlay = { onPlayGame(game) },
                                onToggleFavorite = { onToggleFavorite(game.id) },
                                modifier = Modifier.width(160.dp)
                            )
                        }
                    }
                }
            }
        }

        // Featured Games carousel
        item {
            Column {
                SectionHeader(
                    title = "Featured Hits",
                    subtitle = "Editor's top arcade picks",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(featured) { game ->
                        GameGridCard(
                            game = game,
                            highScore = state.recordsByGame[game.id]?.highScore ?: 0,
                            isFavorite = state.favoriteIds.contains(game.id),
                            onPlay = { onPlayGame(game) },
                            onToggleFavorite = { onToggleFavorite(game.id) },
                            modifier = Modifier.width(166.dp)
                        )
                    }
                }
            }
        }

        // Trending Games grid
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Whatshot, null, tint = NeonPink, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Trending Now", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                val pairs = trending.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    pairs.forEach { rowGames ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rowGames.forEach { game ->
                                GameGridCard(
                                    game = game,
                                    highScore = state.recordsByGame[game.id]?.highScore ?: 0,
                                    isFavorite = state.favoriteIds.contains(game.id),
                                    onPlay = { onPlayGame(game) },
                                    onToggleFavorite = { onToggleFavorite(game.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowGames.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
