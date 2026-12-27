package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.data.Difficulty
import com.example.data.GameDefinition
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class PlayPhase { INTRO, PLAYING, PAUSED, GAME_OVER }

class GameSessionController(
    val difficulty: Difficulty,
    val soundEngine: SoundEngine,
    private val onScoreCommit: (score: Int, level: Int) -> Unit,
    private val phaseSetter: (PlayPhase) -> Unit,
    private val scoreGetter: () -> Int,
    private val scoreSetter: (Int) -> Unit,
    private val levelGetter: () -> Int,
    private val levelSetter: (Int) -> Unit,
    private val summarySetter: (String) -> Unit
) {
    val score: Int get() = scoreGetter()
    val level: Int get() = levelGetter()

    fun setScore(value: Int) {
        scoreSetter(value.coerceAtLeast(0))
    }

    fun addScore(delta: Int) {
        if (delta > 0) {
            scoreSetter(scoreGetter() + delta)
        }
    }

    fun setLevel(value: Int) {
        levelSetter(value.coerceAtLeast(1))
    }

    fun finishGame(summary: String = "Run complete!", won: Boolean = false) {
        val finalScore = scoreGetter()
        val finalLevel = levelGetter()
        summarySetter(summary)
        if (won) {
            soundEngine.playWin()
            soundEngine.vibrateMedium()
        } else {
            soundEngine.playFail()
            soundEngine.vibrateHeavy()
        }
        onScoreCommit(finalScore, finalLevel)
        phaseSetter(PlayPhase.GAME_OVER)
    }
}

@Composable
fun GameHostScaffold(
    game: GameDefinition,
    highScore: Int,
    isFavorite: Boolean,
    defaultDifficulty: Difficulty,
    soundEnabled: Boolean,
    soundEngine: SoundEngine,
    onToggleSound: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSubmitScore: (score: Int, difficulty: Difficulty, level: Int) -> Unit,
    onExit: () -> Unit,
    content: @Composable (session: GameSessionController, isPaused: Boolean, runId: Int) -> Unit
) {
    var phase by remember(game.id) { mutableStateOf(PlayPhase.INTRO) }
    var difficulty by remember(game.id) { mutableStateOf(defaultDifficulty) }
    var score by remember(game.id) { mutableIntStateOf(0) }
    var level by remember(game.id) { mutableIntStateOf(1) }
    var runId by remember(game.id) { mutableIntStateOf(0) }
    var summary by remember(game.id) { mutableStateOf("") }
    var recordedBest by remember(game.id, highScore) { mutableIntStateOf(highScore) }

    DisposableEffect(phase) {
        soundEngine.setAmbientLoopActive(phase == PlayPhase.PLAYING)
        onDispose { soundEngine.setAmbientLoopActive(false) }
    }

    BackHandler {
        when (phase) {
            PlayPhase.PLAYING -> phase = PlayPhase.PAUSED
            else -> onExit()
        }
    }

    val controller = remember(game.id, difficulty, runId) {
        GameSessionController(
            difficulty = difficulty,
            soundEngine = soundEngine,
            onScoreCommit = { s, lvl ->
                if (s > recordedBest) recordedBest = s
                onSubmitScore(s, difficulty, lvl)
            },
            phaseSetter = { phase = it },
            scoreGetter = { score },
            scoreSetter = { score = it },
            levelGetter = { level },
            levelSetter = { level = it },
            summarySetter = { summary = it }
        )
    }

    fun startFresh() {
        soundEngine.playTap()
        score = 0
        level = 1
        summary = ""
        runId++
        phase = PlayPhase.PLAYING
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBase)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top HUD bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit, modifier = Modifier.testTag("game_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SCORE $score",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                        Text(
                            text = "BEST $recordedBest",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonAmber
                        )
                        if (level > 1) {
                            Text(
                                text = "LVL $level",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonPurple
                            )
                        }
                    }
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) NeonPink else TextSecondary
                    )
                }

                IconButton(onClick = onToggleSound) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Toggle Sound",
                        tint = if (soundEnabled) NeonCyan else TextSecondary
                    )
                }

                if (phase == PlayPhase.PLAYING || phase == PlayPhase.PAUSED) {
                    IconButton(onClick = { startFresh() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart", tint = TextSecondary)
                    }
                    IconButton(
                        onClick = {
                            phase = if (phase == PlayPhase.PLAYING) PlayPhase.PAUSED else PlayPhase.PLAYING
                        },
                        modifier = Modifier.testTag("game_pause_button")
                    ) {
                        Icon(
                            imageVector = if (phase == PlayPhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = "Pause",
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        // Main playable viewport
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (phase != PlayPhase.INTRO) {
                content(controller, phase != PlayPhase.PLAYING, runId)
            }

            // Intro overlay with instructions & difficulty selector
            androidx.compose.animation.AnimatedVisibility(visible = phase == PlayPhase.INTRO, enter = fadeIn(), exit = fadeOut()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(MidnightBase, Color(0xFF10152B), MidnightBase)
                            )
                        )
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, game.primaryColor.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            ) {
                                GameThumbnailArt(game = game, modifier = Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = game.category.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = game.primaryColor
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = game.instructions,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0E1326),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.SportsEsports, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = game.controlsHint,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "DIFFICULTY",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Difficulty.entries.forEach { diff ->
                                    val selected = difficulty == diff
                                    Surface(
                                        onClick = {
                                            soundEngine.playTap()
                                            difficulty = diff
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) game.primaryColor.copy(alpha = 0.22f) else Color(0xFF0D1224),
                                        border = BorderStroke(
                                            1.5.dp,
                                            if (selected) game.primaryColor else SlateBorder
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = diff.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) TextPrimary else TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = { startFresh() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("start_game_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = game.primaryColor,
                                    contentColor = Color(0xFF070911)
                                )
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PLAY NOW", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            // Pause overlay
            androidx.compose.animation.AnimatedVisibility(visible = phase == PlayPhase.PAUSED, enter = fadeIn(), exit = fadeOut()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC060812))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("PAUSED", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            Text("Score: $score  •  Best: $recordedBest", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = { phase = PlayPhase.PLAYING },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color(0xFF070911))
                            ) {
                                Text("RESUME", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { startFresh() },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("RESTART", color = TextPrimary)
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onExit,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("EXIT TO HUB", color = NeonCoral)
                            }
                        }
                    }
                }
            }

            // Game over overlay
            androidx.compose.animation.AnimatedVisibility(visible = phase == PlayPhase.GAME_OVER, enter = fadeIn(), exit = fadeOut()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xD6060812))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = SlateCard,
                        border = BorderStroke(1.5.dp, if (score >= recordedBest && score > 0) NeonEmerald else NeonPurple)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(game.primaryColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = NeonAmber, modifier = Modifier.size(36.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (score >= recordedBest && score > 0) "NEW BEST!" else "GAME OVER",
                                style = MaterialTheme.typography.displaySmall,
                                color = if (score >= recordedBest && score > 0) NeonEmerald else TextPrimary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = summary.ifBlank { "Great run in ${game.title}!" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF0E1326)
                                ) {
                                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("SCORE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text("$score", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF0E1326)
                                ) {
                                    Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("BEST", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text("$recordedBest", style = MaterialTheme.typography.headlineMedium, color = NeonAmber)
                                    }
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = { startFresh() },
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("replay_game_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = game.primaryColor, contentColor = Color(0xFF070911))
                            ) {
                                Icon(Icons.Rounded.Refresh, null)
                                Spacer(Modifier.width(6.dp))
                                Text("PLAY AGAIN", fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onExit,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("BACK TO HUB", color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}
