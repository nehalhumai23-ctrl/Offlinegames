package com.example.games.engines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameDefinition
import com.example.ui.components.GameSessionController
import com.example.ui.theme.MidnightBase
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ==================== 1. REACTION TIMER ====================
@Composable
fun ReactionTimerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var ready by remember(runId) { mutableStateOf(false) }
    var greenAt by remember(runId) { mutableStateOf(0L) }
    var rounds by remember(runId) { mutableIntStateOf(0) }
    var msg by remember(runId) { mutableStateOf("WAIT FOR GREEN...") }
    var avgMs by remember(runId) { mutableIntStateOf(0) }

    LaunchedEffect(runId, rounds, isPaused) {
        if (rounds >= 5) return@LaunchedEffect
        ready = false; msg = "WAIT FOR GREEN..."
        delay(Random.nextLong(1400L, 3200L))
        if (!isPaused) {
            ready = true
            greenAt = System.currentTimeMillis()
            msg = "TAP NOW!!"
            session.soundEngine.playCombo()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (ready) NeonEmerald else Color(0xFF2B1220))
            .pointerInput(runId, ready, rounds) {
                detectTapGestures {
                    if (!ready) {
                        msg = "TOO EARLY! Wait for green."
                        session.soundEngine.playFail()
                    } else {
                        val ms = (System.currentTimeMillis() - greenAt).toInt().coerceAtLeast(80)
                        avgMs = ((avgMs * rounds) + ms) / (rounds + 1)
                        val pts = (600 - ms).coerceAtLeast(40)
                        session.addScore(pts)
                        rounds++
                        ready = false
                        msg = "${ms}ms!"
                        session.soundEngine.playScore()
                        if (rounds >= 5) session.finishGame("Avg reaction: ${avgMs}ms!", won = avgMs < 350)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(msg, style = MaterialTheme.typography.displaySmall, color = if (ready) Color(0xFF070911) else TextPrimary, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(10.dp))
            Text("Round ${rounds + 1} / 5  •  Avg: ${avgMs}ms", color = if (ready) Color(0xFF070911) else TextSecondary, style = MaterialTheme.typography.titleMedium)
        }
    }
}

// ==================== 2. TAP SPRINT (10s) ====================
@Composable
fun TapSprintGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var timeLeft by remember(runId) { mutableIntStateOf(10) }
    var taps by remember(runId) { mutableIntStateOf(0) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && timeLeft > 0) {
            delay(1000L)
            timeLeft--
        }
        if (timeLeft <= 0) session.finishGame("Taps: $taps (${taps / 10f} CPS)!", won = taps >= 40)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("${timeLeft}s", style = MaterialTheme.typography.displayLarge, color = NeonAmber)
        Spacer(Modifier.height(8.dp))
        Text("$taps TAPS", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
        Spacer(Modifier.height(34.dp))
        Surface(
            onClick = {
                if (timeLeft > 0) {
                    taps++; session.addScore(10); session.soundEngine.playTap(); session.soundEngine.vibrateLight()
                }
            },
            modifier = Modifier.size(210.dp),
            shape = CircleShape,
            color = game.primaryColor,
            border = BorderStroke(6.dp, Color.White.copy(0.6f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("TAP!", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF070911))
            }
        }
    }
}

// ==================== 3. COLOR RUSH (STROOP) ====================
@Composable
fun ColorRushGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val palette = listOf("CYAN" to NeonCyan, "PINK" to NeonPink, "GOLD" to NeonAmber, "GREEN" to NeonEmerald)
    var wordIdx by remember(runId) { mutableIntStateOf(Random.nextInt(4)) }
    var inkIdx by remember(runId) { mutableIntStateOf(Random.nextInt(4)) }
    var timeLeft by remember(runId) { mutableIntStateOf(25) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && timeLeft > 0) { delay(1000L); timeLeft-- }
        if (timeLeft <= 0) session.finishGame("Color Rush finished!", won = session.score >= 120)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("TIME: ${timeLeft}s  •  TAP THE INK COLOR", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        Spacer(Modifier.height(36.dp))
        Text(palette[wordIdx].first, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, color = palette[inkIdx].second)
        Spacer(Modifier.height(44.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.take(2).forEachIndexed { i, (label, col) ->
                Button(onClick = {
                    if (i == inkIdx) { session.addScore(20); session.soundEngine.playCombo() } else { session.soundEngine.playFail() }
                    wordIdx = Random.nextInt(4); inkIdx = Random.nextInt(4)
                }, Modifier.weight(1f).height(60.dp), colors = ButtonDefaults.buttonColors(containerColor = col, contentColor = Color(0xFF070911))) {
                    Text(label, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            palette.drop(2).forEachIndexed { k, (label, col) ->
                val i = k + 2
                Button(onClick = {
                    if (i == inkIdx) { session.addScore(20); session.soundEngine.playCombo() } else { session.soundEngine.playFail() }
                    wordIdx = Random.nextInt(4); inkIdx = Random.nextInt(4)
                }, Modifier.weight(1f).height(60.dp), colors = ButtonDefaults.buttonColors(containerColor = col, contentColor = Color(0xFF070911))) {
                    Text(label, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

// ==================== 4. PIANO TILES ====================
@Composable
fun PianoTilesGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val lanes = remember(runId) { mutableStateListOf(*Array(5) { Random.nextInt(4) }) }
    var timeLeft by remember(runId) { mutableIntStateOf(30) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && timeLeft > 0) { delay(1000L); timeLeft-- }
        if (timeLeft <= 0) session.finishGame("Rhythm set complete!", won = session.score >= 250)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(12.dp)) {
        Text("TIME: ${timeLeft}s  •  Tap the glowing bottom row!", style = MaterialTheme.typography.titleMedium, color = NeonCyan, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            lanes.forEachIndexed { r, activeCol ->
                val isBottom = r == lanes.lastIndex
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..3) {
                        val lit = c == activeCol
                        Surface(
                            onClick = {
                                if (!isBottom) return@Surface
                                if (lit) {
                                    session.addScore(15); session.soundEngine.playScore()
                                    lanes.removeAt(lanes.lastIndex)
                                    lanes.add(0, Random.nextInt(4))
                                } else {
                                    session.finishGame("Missed a beat tile!")
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                lit && isBottom -> game.primaryColor
                                lit -> game.secondaryColor.copy(alpha = 0.65f)
                                else -> Color(0xFF10162B)
                            },
                            border = BorderStroke(if (isBottom) 2.dp else 1.dp, if (isBottom && lit) Color.White else SlateBorder)
                        ) {}
                    }
                }
            }
        }
    }
}

// ==================== 5. AIM TRAINER / METEOR MINER ====================
@Composable
fun AimTrainerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var tx by remember(runId) { mutableFloatStateOf(0.5f) }
    var ty by remember(runId) { mutableFloatStateOf(0.5f) }
    var timeLeft by remember(runId) { mutableIntStateOf(25) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && timeLeft > 0) { delay(1000L); timeLeft-- }
        if (timeLeft <= 0) session.finishGame("Eliminated ${session.score / 20} targets!", won = session.score >= 220)
    }

    Box(Modifier.fillMaxSize().background(MidnightBase)) {
        Text("TIME: ${timeLeft}s", style = MaterialTheme.typography.headlineMedium, color = NeonAmber, modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(runId, tx, ty) {
                    detectTapGestures { pos ->
                        val nx = pos.x / size.width; val ny = pos.y / size.height
                        if (kotlin.math.hypot(nx - tx, ny - ty) < 0.12f) {
                            session.addScore(20); session.soundEngine.playCombo(); session.soundEngine.vibrateLight()
                            tx = Random.nextFloat() * 0.72f + 0.14f
                            ty = Random.nextFloat() * 0.66f + 0.18f
                        } else session.soundEngine.playTap()
                    }
                }
        ) {
            val w = size.width; val h = size.height
            val cx = tx * w; val cy = ty * h
            drawCircle(game.primaryColor.copy(0.28f), 68f, Offset(cx, cy))
            drawCircle(game.primaryColor, 48f, Offset(cx, cy))
            drawCircle(Color.White, 18f, Offset(cx, cy))
        }
    }
}

// ==================== 6. TIMING LOCK ====================
@Composable
fun TimingLockGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var needleDeg by remember(runId) { mutableFloatStateOf(0f) }
    var targetDeg by remember(runId) { mutableFloatStateOf(120f) }
    var dir by remember(runId) { mutableFloatStateOf(1f) }
    var lockCount by remember(runId) { mutableIntStateOf(0) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused) {
            delay(16L)
            val spd = (2.6f + lockCount * 0.18f) * session.difficulty.speedMultiplier
            needleDeg = (needleDeg + dir * spd + 360f) % 360f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBase)
            .pointerInput(runId) {
                detectTapGestures {
                    val d = abs(needleDeg - targetDeg).let { minOf(it, 360f - it) }
                    if (d <= 22f) {
                        lockCount++; dir = -dir; session.addScore(35); session.setLevel(1 + lockCount / 5)
                        targetDeg = (targetDeg + Random.nextFloat() * 180f + 70f) % 360f
                        session.soundEngine.playCombo(); session.soundEngine.vibrateLight()
                    } else {
                        session.finishGame("Unlocked $lockCount pins!")
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(280.dp)) {
            val r = size.minDimension * 0.42f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(SlateCard, r, c, style = Stroke(24f))
            val tr = Math.toRadians(targetDeg.toDouble())
            drawCircle(NeonAmber, 22f, Offset(c.x + cos(tr).toFloat() * r, c.y + sin(tr).toFloat() * r))
            val nr = Math.toRadians(needleDeg.toDouble())
            drawLine(NeonCyan, c, Offset(c.x + cos(nr).toFloat() * (r + 12f), c.y + sin(nr).toFloat() * (r + 12f)), 14f, StrokeCap.Round)
        }
        Text("$lockCount", fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
        Text("TAP WHEN NEEDLE HITS GOLD", style = MaterialTheme.typography.labelSmall, color = NeonCyan, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp))
    }
}

// ==================== 7. ODD ONE OUT / PRIME HUNTER / FLASH NUMBER ====================
@Composable
fun VisualScanGridGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val n = 4
    var round by remember(runId) { mutableIntStateOf(1) }
    var oddIdx by remember(runId) { mutableIntStateOf(Random.nextInt(n * n)) }
    val numbers = remember(runId, round) {
        List(n * n) { Random.nextInt(2, 50) }
    }
    var timeLeft by remember(runId) { mutableIntStateOf(30) }

    fun isPrime(x: Int): Boolean {
        if (x < 2) return false
        for (i in 2..kotlin.math.sqrt(x.toDouble()).toInt()) if (x % i == 0) return false
        return true
    }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && timeLeft > 0) { delay(1000L); timeLeft-- }
        if (timeLeft <= 0) session.finishGame("Completed $round rounds!", won = session.score >= 100)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("TIME: ${timeLeft}s  •  ROUND $round", color = NeonAmber, style = MaterialTheme.typography.titleLarge)
        Text(
            if (game.id == "prime_hunter") "Tap PRIME numbers!" else "Tap the subtly DIFFERENT tile!",
            color = NeonCyan, style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val num = numbers[idx]
                        Surface(
                            onClick = {
                                if (game.id == "prime_hunter") {
                                    if (isPrime(num)) { session.addScore(25); session.soundEngine.playCombo(); round++ }
                                    else session.soundEngine.playFail()
                                } else {
                                    if (idx == oddIdx) { session.addScore(30); session.soundEngine.playCombo(); round++; oddIdx = Random.nextInt(n * n) }
                                    else session.soundEngine.playFail()
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (game.id != "prime_hunter" && idx == oddIdx) game.primaryColor.copy(alpha = 0.62f) else game.primaryColor.copy(alpha = 0.92f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (game.id == "prime_hunter" || game.id == "flash_number") {
                                    Text("$num", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF070911))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 8. SWIPE ARROWS / DUAL DODGE ====================
@Composable
fun SwipeArrowsGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val arrows = listOf("▲ UP", "▼ DOWN", "◀ LEFT", "▶ RIGHT")
    var target by remember(runId) { mutableIntStateOf(Random.nextInt(4)) }
    var timeLeft by remember(runId) { mutableIntStateOf(25) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && timeLeft > 0) { delay(1000L); timeLeft-- }
        if (timeLeft <= 0) session.finishGame("Reacted to ${session.score / 20} arrows!", won = session.score >= 160)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("TIME: ${timeLeft}s", style = MaterialTheme.typography.titleLarge, color = NeonAmber)
        Spacer(Modifier.height(24.dp))
        Text(arrows[target], fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = game.primaryColor)
        Spacer(Modifier.height(32.dp))
        arrows.forEachIndexed { idx, label ->
            Button(
                onClick = {
                    if (idx == target) { session.addScore(20); session.soundEngine.playCombo(); target = Random.nextInt(4) }
                    else session.soundEngine.playFail()
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SlateCard)
            ) { Text(label, color = NeonCyan, fontWeight = FontWeight.Bold) }
        }
    }
}

// ==================== 9. QUIZ / MATH / BRAIN TEST / NUMBER SEQUENCE / ESCAPE ROOM ====================
@Composable
fun QuizChallengeGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    data class Q(val prompt: String, val options: List<String>, val correct: Int)
    val bank = remember(runId, game.id) {
        when (game.id) {
            "brain_test" -> listOf(
                Q("What has keys that open no locks?", listOf("A Piano", "A Map", "A House", "A Car"), 0),
                Q("If you pass 2nd place, what place are you in?", listOf("1st", "2nd", "3rd", "Last"), 1),
                Q("What gets wetter as it dries?", listOf("A Cloud", "A Towel", "Ice", "Sand"), 1),
                Q("How many months have 28 days?", listOf("1", "6", "12", "4"), 2),
                Q("What has hands but can't clap?", listOf("A Clock", "A Robot", "A Glove", "A Statue"), 0)
            )
            "world_quiz" -> listOf(
                Q("Capital of Japan?", listOf("Osaka", "Tokyo", "Kyoto", "Seoul"), 1),
                Q("Largest ocean on Earth?", listOf("Atlantic", "Indian", "Arctic", "Pacific"), 3),
                Q("Country home to the Pyramids of Giza?", listOf("Egypt", "Peru", "Greece", "Mexico"), 0),
                Q("Capital of Brazil?", listOf("Rio", "Sao Paulo", "Brasilia", "Lima"), 2),
                Q("Smallest continent by area?", listOf("Europe", "Australia", "Antarctica", "Asia"), 1)
            )
            "science_trivia" -> listOf(
                Q("Chemical symbol for Gold?", listOf("Ag", "Au", "Gd", "Go"), 1),
                Q("Planet known as the Red Planet?", listOf("Venus", "Mars", "Jupiter", "Saturn"), 1),
                Q("Speed of light is fastest in?", listOf("Water", "Glass", "Vacuum", "Steel"), 2),
                Q("Powerhouse of the cell?", listOf("Nucleus", "Mitochondria", "Ribosome", "Membrane"), 1),
                Q("Gas plants absorb from air?", listOf("Oxygen", "CO₂", "Argon", "Helium"), 1)
            )
            "spelling_bee" -> listOf(
                Q("Pick the correct spelling:", listOf("Recieve", "Receive", "Recive", "Receeve"), 1),
                Q("Pick the correct spelling:", listOf("Definitly", "Definately", "Definitely", "Definatly"), 2),
                Q("Pick the correct spelling:", listOf("Seperate", "Separate", "Separete", "Seprate"), 1),
                Q("Pick the correct spelling:", listOf("Calendar", "Calender", "Calandar", "Callendar"), 0),
                Q("Pick the correct spelling:", listOf("Accommodate", "Acommodate", "Accomodate", "Acomodate"), 0)
            )
            "escape_room" -> listOf(
                Q("Vault Clue: 2, 4, 8, 16, ?", listOf("20", "24", "32", "30"), 2),
                Q("Door Code: 1st digit is 7, next is double minus 5:", listOf("9", "14", "11", "8"), 0),
                Q("Symbol Lock: Circle=3, Square=4, Hexagon=?", listOf("5", "6", "7", "8"), 1),
                Q("Final Keypad: 11 × 11 = ?", listOf("111", "121", "131", "101"), 1)
            )
            "number_puzzle" -> listOf(
                Q("Next number: 3, 6, 12, 24, ?", listOf("36", "48", "42", "30"), 1),
                Q("Next number: 1, 1, 2, 3, 5, 8, ?", listOf("11", "13", "14", "15"), 1),
                Q("Next number: 100, 90, 75, 55, ?", listOf("30", "35", "25", "40"), 0),
                Q("Next number: 2, 5, 10, 17, ?", listOf("24", "26", "28", "30"), 1)
            )
            "fraction_match" -> listOf(
                Q("Which equals 1/2 ?", listOf("2/5", "3/6", "4/9", "1/3"), 1),
                Q("Which equals 25% ?", listOf("1/2", "1/4", "1/5", "3/4"), 1),
                Q("Which equals 0.75 ?", listOf("3/4", "2/3", "4/5", "7/10"), 0),
                Q("Which equals 2/5 ?", listOf("20%", "30%", "40%", "50%"), 2)
            )
            "equation_builder" -> listOf(
                Q("6 _ 7 = 42", listOf("+", "−", "×", "÷"), 2),
                Q("48 _ 6 = 8", listOf("+", "−", "×", "÷"), 3),
                Q("19 _ 14 = 33", listOf("+", "−", "×", "÷"), 0),
                Q("25 _ 9 = 16", listOf("+", "−", "×", "÷"), 1)
            )
            else -> List(8) {
                val a = Random.nextInt(3, 18); val b = Random.nextInt(2, 12)
                val ans = a * b
                Q("$a × $b = ?", listOf("$ans", "${ans + b}", "${ans - a}", "${ans + 10}").shuffled(), 0).let { q ->
                    val correctIdx = q.options.indexOf("$ans")
                    q.copy(correct = correctIdx)
                }
            }
        }
    }
    var idx by remember(runId) { mutableIntStateOf(0) }
    val cur = bank[idx % bank.size]

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("QUESTION ${idx + 1} / ${bank.size}", style = MaterialTheme.typography.labelSmall, color = game.primaryColor)
        Spacer(Modifier.height(14.dp))
        Text(cur.prompt, style = MaterialTheme.typography.headlineMedium, color = TextPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        cur.options.forEachIndexed { i, opt ->
            Button(
                onClick = {
                    if (i == cur.correct) { session.addScore(50); session.soundEngine.playCombo() }
                    else session.soundEngine.playFail()
                    if (idx >= bank.lastIndex) {
                        session.finishGame("Score: ${session.score} / ${bank.size * 50}", won = session.score >= bank.size * 30)
                    } else idx++
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SlateCard)
            ) { Text(opt, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

// ==================== 10. TYPING TURBO ====================
@Composable
fun TypingTurboGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val words = listOf("ARCADE", "NEON", "LASER", "GALAXY", "PIXEL", "TURBO", "COMBO", "QUEST", "MATRIX", "BOOST")
    var target by remember(runId) { mutableStateOf(words.random()) }
    var typed by remember(runId) { mutableStateOf("") }
    var timeLeft by remember(runId) { mutableIntStateOf(30) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && timeLeft > 0) { delay(1000L); timeLeft-- }
        if (timeLeft <= 0) session.finishGame("Typed ${session.score / 50} words!", won = session.score >= 150)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("TIME: ${timeLeft}s", color = NeonAmber, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Text(target, fontSize = 42.sp, fontWeight = FontWeight.ExtraBold, color = NeonCyan)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = typed,
            onValueChange = { next ->
                typed = next.uppercase()
                if (typed.trim() == target) {
                    session.addScore(50); session.soundEngine.playCombo()
                    typed = ""; target = words.random()
                }
            },
            label = { Text("Type word above") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// ==================== 11. TREASURE DIG / SPACE MINING / PIRATE CANNON / ISLAND HOP ====================
@Composable
fun AdventureActionGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    if (game.id == "treasure_dig") {
        val n = 5
        val gems = remember(runId) { (0 until n * n).shuffled().take(5).toSet() }
        val dug = remember(runId) { mutableStateListOf(*Array(n * n) { false }) }
        var found by remember(runId) { mutableIntStateOf(0) }
        var digsLeft by remember(runId) { mutableIntStateOf(12) }
        Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("RELICS: $found/5  •  DIGS LEFT: $digsLeft", color = NeonAmber, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until n) Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val isGem = dug[idx] && gems.contains(idx)
                        Surface(
                            onClick = {
                                if (!dug[idx] && digsLeft > 0) {
                                    dug[idx] = true; digsLeft--
                                    if (gems.contains(idx)) { found++; session.addScore(80); session.soundEngine.playCombo() }
                                    else session.soundEngine.playTap()
                                    if (found >= 5) session.finishGame("All buried relics recovered!", won = true)
                                    else if (digsLeft <= 0) session.finishGame("Found $found / 5 relics!")
                                }
                            },
                            Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(10.dp),
                            color = when { isGem -> NeonAmber; dug[idx] -> Color(0xFF13192D); else -> SlateCard }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (isGem) "◆" else if (dug[idx]) "•" else "", color = Color(0xFF070911), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Pirate Cannon / Island Hop / Space Mining — timing power/angle arcade adventure
    TimingZoneRacerGame(game = game, session = session, isPaused = isPaused, runId = runId)
}
