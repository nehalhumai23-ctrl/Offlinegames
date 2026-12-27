package com.example.games.engines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ==================== 1. LANE RACER (CAR / BIKE / TRAFFIC / HIGHWAY / FORMULA / KART) ====================
@Composable
fun LaneRacerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val laneCount = if (game.variant == "traffic") 4 else 3
    var playerLane by remember(runId) { mutableIntStateOf(laneCount / 2) }
    var roadScroll by remember(runId) { mutableFloatStateOf(0f) }
    var tick by remember(runId) { mutableIntStateOf(0) }
    var alive by remember(runId) { mutableStateOf(true) }
    data class Rival(val lane: Int, var y: Float, val color: Color, val isBoost: Boolean = false)
    val rivals = remember(runId) { mutableStateListOf<Rival>() }
    val baseSpd = when (game.variant) {
        "formula" -> 0.022f
        "highway" -> 0.019f
        "bike" -> 0.018f
        else -> 0.015f
    } * session.difficulty.speedMultiplier

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            tick++
            roadScroll = (roadScroll + baseSpd * 3.5f) % 1f
            if (tick % 18 == 0) session.addScore(5)
            val spawnEvery = (32 - (session.score / 80)).coerceAtLeast(16)
            if (tick % spawnEvery == 0) {
                val boost = Random.nextFloat() < 0.18f
                rivals.add(
                    Rival(
                        lane = Random.nextInt(laneCount),
                        y = -0.14f,
                        color = if (boost) NeonAmber else listOf(NeonCoral, NeonPurple, NeonBlue, NeonPink).random(),
                        isBoost = boost
                    )
                )
            }
            val rem = mutableListOf<Int>()
            for (i in rivals.indices) {
                val r = rivals[i]
                rivals[i] = r.copy(y = r.y + baseSpd + (session.score * 0.000015f))
                val nr = rivals[i]
                if (nr.lane == playerLane && nr.y in 0.72f..0.88f) {
                    if (nr.isBoost) {
                        session.addScore(40)
                        session.soundEngine.playCombo()
                        rem += i
                    } else {
                        alive = false
                        session.finishGame("Raced ${session.score}m before crash!")
                        break
                    }
                }
            }
            rem.sortedDescending().forEach { if (it in rivals.indices) rivals.removeAt(it) }
            rivals.removeAll { it.y > 1.15f }
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF090C16))) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(runId) {
                    detectTapGestures { pos ->
                        if (pos.x < size.width / 2f) {
                            playerLane = (playerLane - 1).coerceAtLeast(0)
                        } else {
                            playerLane = (playerLane + 1).coerceAtMost(laneCount - 1)
                        }
                        session.soundEngine.playTap()
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val roadLeft = w * 0.08f
                val roadW = w * 0.84f
                val laneW = roadW / laneCount
                drawRect(Color(0xFF141A2E), Offset(roadLeft, 0f), Size(roadW, h))
                drawRect(game.primaryColor, Offset(roadLeft - 8f, 0f), Size(8f, h))
                drawRect(game.primaryColor, Offset(roadLeft + roadW, 0f), Size(8f, h))

                for (l in 1 until laneCount) {
                    val lx = roadLeft + l * laneW
                    var y = (roadScroll * 120f) - 120f
                    while (y < h) {
                        drawLine(Color.White.copy(alpha = 0.25f), Offset(lx, y), Offset(lx, y + 60f), 5f)
                        y += 120f
                    }
                }

                rivals.forEach { r ->
                    val cx = roadLeft + (r.lane + 0.5f) * laneW
                    if (r.isBoost) {
                        drawCircle(NeonAmber, 26f, Offset(cx, r.y * h))
                    } else {
                        val cw = if (game.variant == "bike") laneW * 0.34f else laneW * 0.56f
                        drawRoundRect(r.color, Offset(cx - cw / 2f, r.y * h - 42f), Size(cw, 84f), CornerRadius(14f, 14f))
                        drawRoundRect(Color(0xFF0A0D18), Offset(cx - cw * 0.35f, r.y * h - 20f), Size(cw * 0.7f, 24f), CornerRadius(6f, 6f))
                    }
                }

                val px = roadLeft + (playerLane + 0.5f) * laneW
                val pw = if (game.variant == "bike") laneW * 0.36f else laneW * 0.58f
                drawRoundRect(game.primaryColor, Offset(px - pw / 2f, h * 0.76f), Size(pw, 92f), CornerRadius(16f, 16f))
                drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(px - pw * 0.32f, h * 0.785f), Size(pw * 0.64f, 22f), CornerRadius(6f, 6f))
            }
        }
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { playerLane = (playerLane - 1).coerceAtLeast(0); session.soundEngine.playTap() },
                modifier = Modifier.weight(1f).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SlateCard)
            ) { Text("◀ LEFT", color = NeonCyan, fontWeight = FontWeight.Bold) }
            Button(
                onClick = { playerLane = (playerLane + 1).coerceAtMost(laneCount - 1); session.soundEngine.playTap() },
                modifier = Modifier.weight(1f).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SlateCard)
            ) { Text("RIGHT ▶", color = NeonCyan, fontWeight = FontWeight.Bold) }
        }
    }
}

// ==================== 2. DRIFT & DRAG SPEED CHALLENGE ====================
@Composable
fun TimingZoneRacerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val isDrift = game.variant == "drift"
    var needle by remember(runId) { mutableFloatStateOf(0f) }
    var dir by remember(runId) { mutableFloatStateOf(1f) }
    var zoneCenter by remember(runId) { mutableFloatStateOf(0.65f) }
    var zoneWidth by remember(runId) { mutableFloatStateOf(0.22f) }
    var round by remember(runId) { mutableIntStateOf(1) }
    var misses by remember(runId) { mutableIntStateOf(0) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused) {
            delay(16L)
            val spd = (0.014f + round * 0.0018f) * session.difficulty.speedMultiplier
            needle += dir * spd
            if (needle >= 1f) { needle = 1f; dir = -1f }
            if (needle <= 0f) { needle = 0f; dir = 1f }
        }
    }

    fun trigger() {
        val hit = abs(needle - zoneCenter) <= zoneWidth / 2f
        if (hit) {
            val perfect = abs(needle - zoneCenter) <= zoneWidth / 6f
            session.addScore(if (perfect) 60 else 30)
            session.soundEngine.playCombo()
            round++
            session.setLevel(round)
            zoneCenter = Random.nextFloat() * 0.56f + 0.22f
            zoneWidth = (0.24f - round * 0.012f).coerceAtLeast(0.11f)
        } else {
            misses++
            session.soundEngine.playFail()
            if (misses >= 3) {
                session.finishGame(if (isDrift) "Spun out at corner $round!" else "Redlined in gear $round!")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(MidnightBase).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isDrift) "CORNER $round • APEX DRIFT" else "GEAR $round • RPM SHIFT",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Spacer(Modifier.height(8.dp))
        Text("Strikes left: ${3 - misses}", color = NeonCoral, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(36.dp))
        Canvas(Modifier.fillMaxWidth().height(64.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(Color(0xFF1A223B), Offset.Zero, Size(w, h), CornerRadius(18f, 18f))
            drawRoundRect(
                NeonEmerald.copy(alpha = 0.75f),
                Offset((zoneCenter - zoneWidth / 2f) * w, 0f),
                Size(zoneWidth * w, h),
                CornerRadius(14f, 14f)
            )
            drawRoundRect(Color.White, Offset(needle * w - 6f, -8f), Size(12f, h + 16f), CornerRadius(6f, 6f))
        }
        Spacer(Modifier.height(40.dp))
        Button(
            onClick = { trigger() },
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = game.primaryColor, contentColor = Color(0xFF070911))
        ) {
            Text(if (isDrift) "DRIFT NOW!" else "SHIFT GEAR!", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ==================== 3. PARKING MASTER ====================
@Composable
fun ParkingMasterGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var carX by remember(runId) { mutableFloatStateOf(0.5f) }
    var carY by remember(runId) { mutableFloatStateOf(0.82f) }
    var bayX by remember(runId) { mutableFloatStateOf(0.5f) }
    var bayY by remember(runId) { mutableFloatStateOf(0.20f) }
    var stage by remember(runId) { mutableIntStateOf(1) }
    var coneX by remember(runId) { mutableFloatStateOf(0.32f) }
    var coneY by remember(runId) { mutableFloatStateOf(0.52f) }

    fun move(dx: Float, dy: Float) {
        val nx = (carX + dx).coerceIn(0.10f, 0.90f)
        val ny = (carY + dy).coerceIn(0.10f, 0.90f)
        if (hypot(nx - coneX, ny - coneY) < 0.10f) {
            session.finishGame("Bumped a cone on stage $stage!")
            return
        }
        carX = nx; carY = ny
        session.soundEngine.playTap()
        if (hypot(carX - bayX, carY - bayY) < 0.085f) {
            session.addScore(100)
            session.soundEngine.playWin()
            stage++
            session.setLevel(stage)
            bayX = Random.nextFloat() * 0.65f + 0.18f
            bayY = 0.18f
            carX = Random.nextFloat() * 0.65f + 0.18f
            carY = 0.84f
            coneX = Random.nextFloat() * 0.6f + 0.2f
            coneY = 0.50f
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0xFF13192D), Offset.Zero, Size(w, h), CornerRadius(24f, 24f))
            // Parking bay
            drawRoundRect(NeonEmerald.copy(alpha = 0.25f), Offset(bayX * w - 50f, bayY * h - 70f), Size(100f, 140f), CornerRadius(12f, 12f))
            drawRoundRect(NeonEmerald, Offset(bayX * w - 50f, bayY * h - 70f), Size(100f, 140f), CornerRadius(12f, 12f), style = Stroke(5f))
            // Cone barrier
            drawCircle(NeonAmber, 32f, Offset(coneX * w, coneY * h))
            drawCircle(Color.White, 12f, Offset(coneX * w, coneY * h))
            // Car
            drawRoundRect(game.primaryColor, Offset(carX * w - 34f, carY * h - 54f), Size(68f, 108f), CornerRadius(16f, 16f))
        }
        Spacer(Modifier.height(10.dp))
        DPadControls(
            onUp = { move(0f, -0.06f) },
            onDown = { move(0f, 0.06f) },
            onLeft = { move(-0.06f, 0f) },
            onRight = { move(0.06f, 0f) }
        )
    }
}

// ==================== 4. MONSTER TRUCK HILL BALANCE ====================
@Composable
fun MonsterTruckGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var tilt by remember(runId) { mutableFloatStateOf(0f) }
    var angVel by remember(runId) { mutableFloatStateOf(0f) }
    var distance by remember(runId) { mutableFloatStateOf(0f) }
    var holdingGas by remember(runId) { mutableStateOf(false) }
    var holdingBrake by remember(runId) { mutableStateOf(false) }
    var alive by remember(runId) { mutableStateOf(true) }

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(18L)
            val bump = sin(distance * 0.14f) * 0.35f
            angVel += bump * 0.05f
            if (holdingGas) { angVel -= 0.06f; distance += 0.35f; session.addScore(2) }
            if (holdingBrake) { angVel += 0.06f; distance += 0.15f }
            tilt += angVel
            angVel *= 0.96f
            if (abs(tilt) > 65f) {
                alive = false
                session.finishGame("Flipped after ${distance.toInt()}m!")
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            val cy = h * 0.65f + sin(distance * 0.15f) * 40f
            drawLine(NeonLime, Offset(0f, cy + 48f), Offset(w, cy + 48f - tilt * 1.4f), 8f)
            val cx = w * 0.5f
            drawCircle(NeonAmber, 38f, Offset(cx - 56f, cy + 28f))
            drawCircle(NeonAmber, 38f, Offset(cx + 56f, cy + 28f))
            drawRoundRect(game.primaryColor, Offset(cx - 80f, cy - 32f - tilt * 0.5f), Size(160f, 54f), CornerRadius(14f, 14f))
        }
        Text("TILT ${tilt.toInt()}° • KEEP IT BALANCED", style = MaterialTheme.typography.labelSmall, color = NeonAmber)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {},
                modifier = Modifier.weight(1f).height(58.dp).pointerInput(Unit) {
                    detectTapGestures(onPress = { holdingBrake = true; tryAwaitRelease(); holdingBrake = false })
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCoral)
            ) { Text("BRAKE", fontWeight = FontWeight.Bold) }
            Button(
                onClick = {},
                modifier = Modifier.weight(1f).height(58.dp).pointerInput(Unit) {
                    detectTapGestures(onPress = { holdingGas = true; tryAwaitRelease(); holdingGas = false })
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color(0xFF070911))
            ) { Text("GAS", fontWeight = FontWeight.Bold) }
        }
    }
}

// ==================== 5. CRICKET CLASH ====================
@Composable
fun CricketGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var ballProgress by remember(runId) { mutableFloatStateOf(0f) }
    var wickets by remember(runId) { mutableIntStateOf(3) }
    var ballsBowled by remember(runId) { mutableIntStateOf(0) }
    var resultText by remember(runId) { mutableStateOf("Wait for the crease zone!") }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && wickets > 0 && ballsBowled < 18) {
            delay(18L)
            ballProgress += 0.015f * session.difficulty.speedMultiplier
            if (ballProgress >= 1.0f) {
                ballProgress = 0f
                ballsBowled++
                wickets--
                resultText = "BOWLED!"
                session.soundEngine.playFail()
            }
        }
        if (wickets <= 0 || ballsBowled >= 18) {
            session.finishGame("Scored ${session.score} runs in $ballsBowled balls!", won = wickets > 0)
        }
    }

    fun swing(loft: Boolean) {
        if (ballProgress in 0.72f..0.93f) {
            val perfect = ballProgress in 0.80f..0.88f
            val runs = when {
                loft && perfect -> 6
                loft && Random.nextFloat() < 0.7f -> 4
                loft -> 0
                perfect -> 4
                else -> listOf(1, 2, 3).random()
            }
            if (runs == 0) {
                wickets--
                resultText = "CAUGHT OUT!"
                session.soundEngine.playFail()
            } else {
                session.addScore(runs * 10)
                resultText = if (runs == 6) "MASSIVE SIX! +60" else if (runs == 4) "BOUNDARY FOUR! +40" else "$runs RUNS!"
                session.soundEngine.playCombo()
            }
        } else {
            resultText = "SWUNG EARLY!"
            session.soundEngine.playTap()
        }
        ballProgress = 0f
        ballsBowled++
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0A1D1B)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("WICKETS: $wickets  •  BALL $ballsBowled/18", style = MaterialTheme.typography.labelLarge, color = NeonEmerald)
        Spacer(Modifier.height(8.dp))
        Text(resultText, style = MaterialTheme.typography.headlineMedium, color = NeonAmber)
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0xFF1F3B2E), Offset(w * 0.25f, h * 0.08f), Size(w * 0.5f, h * 0.84f), CornerRadius(20f, 20f))
            // Crease hit zone
            drawRect(NeonEmerald.copy(alpha = 0.3f), Offset(w * 0.25f, h * 0.72f), Size(w * 0.5f, h * 0.16f))
            // Stumps
            drawLine(NeonAmber, Offset(w * 0.46f, h * 0.88f), Offset(w * 0.46f, h * 0.92f), 8f)
            drawLine(NeonAmber, Offset(w * 0.50f, h * 0.88f), Offset(w * 0.50f, h * 0.92f), 8f)
            drawLine(NeonAmber, Offset(w * 0.54f, h * 0.88f), Offset(w * 0.54f, h * 0.92f), 8f)
            // Ball
            drawCircle(NeonCoral, 20f + ballProgress * 10f, Offset(w * 0.5f, h * (0.12f + ballProgress * 0.74f)))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { swing(false) }, modifier = Modifier.weight(1f).height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color(0xFF070911))) {
                Text("DRIVE", fontWeight = FontWeight.Bold)
            }
            Button(onClick = { swing(true) }, modifier = Modifier.weight(1f).height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color(0xFF070911))) {
                Text("LOFT SIX", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==================== 6. FOOTBALL PENALTY ====================
@Composable
fun FootballPenaltyGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var shots by remember(runId) { mutableIntStateOf(0) }
    var goals by remember(runId) { mutableIntStateOf(0) }
    var keeperLane by remember(runId) { mutableIntStateOf(1) }
    var ballLane by remember(runId) { mutableIntStateOf(-1) }
    var msg by remember(runId) { mutableStateOf("Pick a corner to shoot!") }

    fun shoot(corner: Int) {
        if (shots >= 7) return
        val k = Random.nextInt(3)
        keeperLane = k
        ballLane = corner
        shots++
        if (corner != k) {
            goals++
            session.addScore(50)
            msg = "GOAL!!"
            session.soundEngine.playCombo()
        } else {
            msg = "SAVED!"
            session.soundEngine.playFail()
        }
        if (shots >= 7) {
            session.finishGame("Scored $goals / 7 penalties!", won = goals >= 4)
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF091B18)).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SHOTS $shots/7  •  GOALS $goals", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
        Text(msg, style = MaterialTheme.typography.headlineMedium, color = NeonAmber)
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(w * 0.08f, h * 0.14f), Size(w * 0.84f, h * 0.34f), CornerRadius(12f, 12f), style = Stroke(6f))
            val kx = w * (0.24f + keeperLane * 0.26f)
            drawRoundRect(NeonCoral, Offset(kx - 36f, h * 0.22f), Size(72f, 120f), CornerRadius(18f, 18f))
            if (ballLane >= 0) {
                drawCircle(Color.White, 22f, Offset(w * (0.24f + ballLane * 0.26f), h * 0.26f))
            } else {
                drawCircle(Color.White, 26f, Offset(w * 0.5f, h * 0.82f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("LEFT", "CENTER", "RIGHT").forEachIndexed { i, label ->
                Button(onClick = { shoot(i) }, modifier = Modifier.weight(1f).height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = game.primaryColor, contentColor = Color(0xFF070911))) {
                    Text(label, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==================== 7. BASKETBALL HOOPS ====================
@Composable
fun BasketballHoopsGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var hoopX by remember(runId) { mutableFloatStateOf(0.5f) }
    var hoopDir by remember(runId) { mutableFloatStateOf(1f) }
    var power by remember(runId) { mutableFloatStateOf(0.55f) }
    var shotsLeft by remember(runId) { mutableIntStateOf(10) }
    var msg by remember(runId) { mutableStateOf("Time the hoop & tap SHOOT!") }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && shotsLeft > 0) {
            delay(16L)
            hoopX += hoopDir * 0.008f * session.difficulty.speedMultiplier
            if (hoopX > 0.80f) hoopDir = -1f
            if (hoopX < 0.20f) hoopDir = 1f
        }
    }

    fun shoot() {
        if (shotsLeft <= 0) return
        shotsLeft--
        val accuracy = abs(hoopX - 0.5f)
        val powerErr = abs(power - 0.62f)
        if (accuracy < 0.14f && powerErr < 0.18f) {
            session.addScore(if (accuracy < 0.06f) 60 else 30)
            msg = if (accuracy < 0.06f) "SWISH!! +60" else "BUCKET! +30"
            session.soundEngine.playCombo()
        } else {
            msg = "RIM OUT!"
            session.soundEngine.playFail()
        }
        if (shotsLeft <= 0) {
            session.finishGame("Final hoop score: ${session.score}", won = session.score >= 120)
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("BALLS LEFT: $shotsLeft", style = MaterialTheme.typography.labelLarge, color = NeonAmber)
        Text(msg, style = MaterialTheme.typography.titleLarge, color = NeonCyan)
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(hoopX * w - 65f, h * 0.15f), Size(130f, 80f), CornerRadius(10f, 10f), style = Stroke(4f))
            drawLine(NeonCoral, Offset(hoopX * w - 42f, h * 0.28f), Offset(hoopX * w + 42f, h * 0.28f), 10f, StrokeCap.Round)
            drawCircle(NeonAmber, 34f, Offset(w * 0.5f, h * 0.78f))
            drawCircle(NeonCoral, 34f, Offset(w * 0.5f, h * 0.78f), style = Stroke(4f))
        }
        Text("ARC POWER ${(power * 100).toInt()}% (Ideal ~62%)", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        Slider(value = power, onValueChange = { power = it }, colors = SliderDefaults.colors(thumbColor = NeonAmber, activeTrackColor = NeonAmber))
        Button(onClick = { shoot() }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color(0xFF070911))) {
            Text("SHOOT!", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}

// ==================== 8. BOWLING STRIKE ====================
@Composable
fun BowlingGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var aim by remember(runId) { mutableFloatStateOf(0.5f) }
    var frame by remember(runId) { mutableIntStateOf(1) }
    var msg by remember(runId) { mutableStateOf("Align center pin & bowl!") }

    fun bowl() {
        val err = abs(aim - 0.5f)
        val pins = when {
            err < 0.06f -> 10
            err < 0.14f -> Random.nextInt(7, 10)
            err < 0.24f -> Random.nextInt(4, 7)
            else -> Random.nextInt(1, 4)
        }
        session.addScore(if (pins == 10) 100 else pins * 8)
        msg = if (pins == 10) "STRIKE!! +100" else "Knocked $pins pins!"
        if (pins == 10) session.soundEngine.playCombo() else session.soundEngine.playScore()
        frame++
        session.setLevel(frame)
        if (frame > 5) {
            session.finishGame("5-frame series score: ${session.score}", won = session.score >= 250)
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("FRAME $frame / 5", style = MaterialTheme.typography.labelLarge, color = NeonPurple)
        Text(msg, style = MaterialTheme.typography.headlineMedium, color = NeonAmber)
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0xFF1A223B), Offset(w * 0.2f, h * 0.06f), Size(w * 0.6f, h * 0.88f), CornerRadius(18f, 18f))
            // 10 pins triangle
            var row = 0
            for (r in 0..3) {
                for (c in 0..r) {
                    val px = w * 0.5f + (c - r / 2f) * 44f
                    val py = h * 0.16f + r * 36f
                    drawCircle(Color.White, 13f, Offset(px, py))
                }
                row++
            }
            drawCircle(NeonPurple, 30f, Offset(w * (0.25f + aim * 0.5f), h * 0.80f))
        }
        Slider(value = aim, onValueChange = { aim = it }, colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan))
        Button(onClick = { bowl() }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)) {
            Text("BOWL!", fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ==================== 9. POOL & MINI GOLF ====================
@Composable
fun PoolGolfGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val isGolf = game.variant == "golf"
    var ballX by remember(runId) { mutableFloatStateOf(0.5f) }
    var ballY by remember(runId) { mutableFloatStateOf(0.8f) }
    var targetX by remember(runId) { mutableFloatStateOf(0.5f) }
    var targetY by remember(runId) { mutableFloatStateOf(0.2f) }
    var angleDeg by remember(runId) { mutableFloatStateOf(-90f) }
    var power by remember(runId) { mutableFloatStateOf(0.6f) }
    var strokes by remember(runId) { mutableIntStateOf(0) }
    var vx by remember(runId) { mutableFloatStateOf(0f) }
    var vy by remember(runId) { mutableFloatStateOf(0f) }
    var moving by remember(runId) { mutableStateOf(false) }

    LaunchedEffect(runId, isPaused, moving) {
        while (!isPaused && moving) {
            delay(16L)
            ballX += vx; ballY += vy
            vx *= 0.96f; vy *= 0.96f
            if (ballX < 0.08f || ballX > 0.92f) { vx = -vx; ballX = ballX.coerceIn(0.08f, 0.92f) }
            if (ballY < 0.08f || ballY > 0.92f) { vy = -vy; ballY = ballY.coerceIn(0.08f, 0.92f) }
            if (hypot(ballX - targetX, ballY - targetY) < 0.075f) {
                moving = false
                session.addScore((120 - strokes * 15).coerceAtLeast(25))
                session.setLevel(session.level + 1)
                session.soundEngine.playWin()
                strokes = 0
                targetX = Random.nextFloat() * 0.6f + 0.2f
                targetY = Random.nextFloat() * 0.3f + 0.14f
                ballX = Random.nextFloat() * 0.6f + 0.2f
                ballY = 0.80f
                if (session.level > 5) {
                    session.finishGame("Cleared 5 holes!", won = true)
                }
            } else if (hypot(vx, vy) < 0.002f) {
                moving = false
            }
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0A1D1B)).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${if (isGolf) "HOLE" else "RACK"} ${session.level}/5  •  STROKES: $strokes", style = MaterialTheme.typography.labelLarge, color = NeonEmerald)
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            drawRoundRect(Color(0xFF10322C), Offset(w * 0.04f, h * 0.04f), Size(w * 0.92f, h * 0.92f), CornerRadius(24f, 24f))
            drawRoundRect(NeonEmerald.copy(alpha = 0.5f), Offset(w * 0.04f, h * 0.04f), Size(w * 0.92f, h * 0.92f), CornerRadius(24f, 24f), style = Stroke(8f))
            drawCircle(if (isGolf) Color.Black else NeonCoral, 32f, Offset(targetX * w, targetY * h))
            drawCircle(NeonAmber, 32f, Offset(targetX * w, targetY * h), style = Stroke(4f))
            val rad = Math.toRadians(angleDeg.toDouble())
            if (!moving) {
                drawLine(Color.White.copy(alpha = 0.5f), Offset(ballX * w, ballY * h), Offset(ballX * w + cos(rad).toFloat() * 160f, ballY * h + sin(rad).toFloat() * 160f), 4f)
            }
            drawCircle(Color.White, 22f, Offset(ballX * w, ballY * h))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("AIM", style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.padding(end = 8.dp))
            Slider(value = angleDeg, onValueChange = { angleDeg = it }, valueRange = -170f..-10f, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("PWR", style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.padding(end = 8.dp))
            Slider(value = power, onValueChange = { power = it }, valueRange = 0.2f..1f, modifier = Modifier.weight(1f))
        }
        Button(
            onClick = {
                if (!moving) {
                    val rad = Math.toRadians(angleDeg.toDouble())
                    vx = cos(rad).toFloat() * power * 0.048f
                    vy = sin(rad).toFloat() * power * 0.048f
                    strokes++
                    moving = true
                    session.soundEngine.playTap()
                }
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color(0xFF070911))
        ) { Text(if (isGolf) "PUTT" else "STRIKE CUE", fontWeight = FontWeight.ExtraBold) }
    }
}

// ==================== 10. ARCHERY MASTER ====================
@Composable
fun ArcheryGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var cursor by remember(runId) { mutableFloatStateOf(0.5f) }
    var dir by remember(runId) { mutableFloatStateOf(1f) }
    var wind by remember(runId) { mutableFloatStateOf((Random.nextFloat() - 0.5f) * 0.16f) }
    var arrows by remember(runId) { mutableIntStateOf(6) }
    var msg by remember(runId) { mutableStateOf("Tap LOOSE at bullseye center!") }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && arrows > 0) {
            delay(16L)
            cursor += dir * 0.015f * session.difficulty.speedMultiplier
            if (cursor > 0.92f) dir = -1f
            if (cursor < 0.08f) dir = 1f
        }
    }

    fun loose() {
        if (arrows <= 0) return
        arrows--
        val landed = (cursor + wind).coerceIn(0f, 1f)
        val dist = abs(landed - 0.5f)
        val pts = when {
            dist < 0.05f -> 100
            dist < 0.12f -> 70
            dist < 0.22f -> 40
            else -> 10
        }
        session.addScore(pts)
        msg = if (pts == 100) "BULLSEYE! +100" else "+$pts pts!"
        if (pts >= 70) session.soundEngine.playCombo() else session.soundEngine.playScore()
        wind = (Random.nextFloat() - 0.5f) * 0.18f
        if (arrows <= 0) {
            session.finishGame("Archery score: ${session.score} / 600", won = session.score >= 300)
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("ARROWS: $arrows  •  WIND: ${if (wind > 0) "→" else "←"} ${(abs(wind) * 100).toInt()}", style = MaterialTheme.typography.labelLarge, color = NeonAmber)
        Spacer(Modifier.height(8.dp))
        Text(msg, style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width; val h = size.height
            val cx = w / 2f; val cy = h * 0.45f
            drawCircle(Color.White, 160f, Offset(cx, cy))
            drawCircle(NeonBlue, 120f, Offset(cx, cy))
            drawCircle(NeonCoral, 80f, Offset(cx, cy))
            drawCircle(NeonAmber, 36f, Offset(cx, cy))
            drawLine(NeonCyan, Offset(cursor * w, cy - 190f), Offset(cursor * w, cy + 190f), 6f)
        }
        Button(onClick = { loose() }, modifier = Modifier.fillMaxWidth().height(58.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonCoral)) {
            Text("LOOSE ARROW!", fontWeight = FontWeight.ExtraBold)
        }
    }
}
