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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ALL_ACHIEVEMENTS
import com.example.data.Difficulty
import com.example.data.GameCatalog
import com.example.data.GameDefinition
import com.example.ui.HubUiState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    state: HubUiState,
    onRegister: (username: String, email: String, password: String) -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onGuestMode: () -> Unit,
    onPlayGame: (GameDefinition) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onMusicChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onDifficultyChange: (Difficulty) -> Unit
) {
    val profile = state.activeProfile
    val avatarPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_profile_avatar_1798356384448) else null
    var showAuthForm by remember { mutableStateOf(false) }
    var isRegisterMode by remember { mutableStateOf(true) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val totalPlays = state.recordsByGame.values.sumOf { it.playCount }
    val uniqueGames = state.recordsByGame.size
    val level = 1 + ((profile?.xp ?: 0) / 200)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MidnightBase),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Player card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, NeonPurple.copy(0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = R.drawable.img_profile_avatar_1798356384448,
                            contentDescription = "Player avatar",
                            placeholder = avatarPreview,
                            error = avatarPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(profile?.username ?: "Guest Player", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text(
                                if (profile?.isGuest != false) "Guest Mode • Local Profile" else "${profile.email} • Level $level",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan
                            )
                            Text("${profile?.xp ?: 0} XP  •  Lvl $level", style = MaterialTheme.typography.labelSmall, color = NeonAmber)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatMini("Games", "$uniqueGames/${GameCatalog.allGames.size}", NeonCyan, Modifier.weight(1f))
                        StatMini("Sessions", "$totalPlays", NeonPurple, Modifier.weight(1f))
                        StatMini("Badges", "${state.unlockedAchievementIds.size}/${ALL_ACHIEVEMENTS.size}", NeonAmber, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAuthForm = !showAuthForm },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                        ) {
                            Icon(Icons.Rounded.Person, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (showAuthForm) "Close" else "Sign In / Register", fontWeight = FontWeight.Bold)
                        }
                        if (profile?.isGuest == false) {
                            OutlinedButton(
                                onClick = onGuestMode,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Guest", color = TextPrimary) }
                        }
                    }

                    if (state.authMessage != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(state.authMessage, color = NeonEmerald, style = MaterialTheme.typography.bodySmall)
                    }
                    if (state.authError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(state.authError, color = NeonCoral, style = MaterialTheme.typography.bodySmall)
                    }

                    if (showAuthForm) {
                        Spacer(Modifier.height(14.dp))
                        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF0E1326)) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        onClick = { isRegisterMode = true },
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isRegisterMode) NeonCyan.copy(0.22f) else SlateCard
                                    ) { Box(contentAlignment = Alignment.Center) { Text("Register", color = TextPrimary) } }
                                    Surface(
                                        onClick = { isRegisterMode = false },
                                        modifier = Modifier.weight(1f).height(42.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (!isRegisterMode) NeonCyan.copy(0.22f) else SlateCard
                                    ) { Box(contentAlignment = Alignment.Center) { Text("Login", color = TextPrimary) } }
                                }
                                if (isRegisterMode) {
                                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Gamer Tag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                }
                                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(
                                    value = password, onValueChange = { password = it },
                                    label = { Text("Password") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        if (isRegisterMode) onRegister(username, email, password)
                                        else onLogin(email, password)
                                        password = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color(0xFF070911))
                                ) {
                                    Text(if (isRegisterMode) "CREATE LOCAL PROFILE" else "SIGN IN", fontWeight = FontWeight.ExtraBold)
                                }
                                Text(
                                    "Profiles are stored securely on this device (offline mode). Cloud sync & global online leaderboard require Firebase.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Challenges
        item {
            SectionHeader(title = "Daily Challenges", subtitle = "Refresh every day for bonus XP")
        }
        items(state.dailyChallenges) { ch ->
            val progress = state.dailyProgressMap[ch.id]
            val done = progress?.completed == true
            val game = GameCatalog.byId[ch.gameId]
            Surface(
                onClick = { game?.let(onPlayGame) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, if (done) NeonEmerald else SlateBorder)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (done) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                        null,
                        tint = if (done) NeonEmerald else NeonAmber,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ch.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("${ch.subtitle}  •  +${ch.xpReward} XP", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Icon(Icons.Rounded.PlayArrow, null, tint = NeonCyan)
                }
            }
        }

        // Settings
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = SlateCard, border = BorderStroke(1.dp, SlateBorder)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Game Preferences", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    SettingRow("Sound Effects", state.preferences.soundEnabled, onSoundChange)
                    SettingRow("Background Synth Music", state.preferences.musicEnabled, onMusicChange)
                    SettingRow("Haptic Vibration", state.preferences.hapticsEnabled, onHapticsChange)
                    Spacer(Modifier.height(4.dp))
                    Text("Default Difficulty", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Difficulty.entries.forEach { d ->
                            val sel = state.preferences.defaultDifficulty == d
                            Surface(
                                onClick = { onDifficultyChange(d) },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) NeonCyan.copy(0.22f) else Color(0xFF0E1326),
                                border = BorderStroke(1.dp, if (sel) NeonCyan else SlateBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(d.label, color = if (sel) NeonCyan else TextSecondary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Achievements
        item { SectionHeader(title = "Achievement Badges", subtitle = "${state.unlockedAchievementIds.size} of ${ALL_ACHIEVEMENTS.size} unlocked") }
        items(ALL_ACHIEVEMENTS.chunked(2)) { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { ach ->
                    val unlocked = state.unlockedAchievementIds.contains(ach.id)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, if (unlocked) ach.accent else SlateBorder)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Icon(
                                if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                null,
                                tint = if (unlocked) ach.accent else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(ach.title, style = MaterialTheme.typography.titleSmall, color = if (unlocked) TextPrimary else TextSecondary)
                            Text(ach.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        // Leaderboard
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Leaderboard, null, tint = NeonCyan)
                    Spacer(Modifier.width(6.dp))
                    Text("Arcade Leaderboard", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudOff, null, tint = NeonAmber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Offline local rankings • Cloud global sync requires Firebase", style = MaterialTheme.typography.bodySmall, color = NeonAmber)
                }
            }
        }
        items(state.leaderboard.take(12)) { entry ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (entry.isCurrentPlayer) NeonCyan.copy(0.14f) else SlateCard,
                border = BorderStroke(1.dp, if (entry.isCurrentPlayer) NeonCyan else SlateBorder)
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("#${entry.rank}", style = MaterialTheme.typography.titleMedium, color = if (entry.rank <= 3) NeonAmber else TextSecondary, modifier = Modifier.width(36.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.playerName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(entry.gameTitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Text("${entry.score}", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = Color(0xFF0E1326)) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun SettingRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF070911), checkedTrackColor = NeonCyan)
        )
    }
}
