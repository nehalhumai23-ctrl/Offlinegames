package com.example.games.engines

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Path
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

// ==================== 1. FLAPPY / JETPACK / WAVE FLYER ====================
@Composable
fun FlyerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val mode = game.variant // default=flappy, jetpack, wave
    var birdY by remember(runId) { mutableFloatStateOf(0.5f) }
    var velY by remember(runId) { mutableFloatStateOf(0f) }
    var holding by remember(runId) { mutableStateOf(false) }
    var tick by remember(runId) { mutableIntStateOf(0) }
    var alive by remember(runId) { mutableStateOf(true) }
    data class Pipe(var x: Float, val gapY: Float, val gapH: Float, var passed: Boolean = false)
    val pipes = remember(runId) { mutableStateListOf(Pipe(1.1f, 0.45f, 0.27f), Pipe(1.65f, 0.58f, 0.26f)) }
    val trail = remember(runId) { mutableStateListOf<Float>() }
    val spd = session.difficulty.speedMultiplier

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            tick++
            when (mode) {
                "jetpack" -> {
                    velY += if (holding) -0.0022f else 0.0018f
                    velY = velY.coerceIn(-0.025f, 0.025f)
                    birdY = (birdY + velY).coerceIn(0.06f, 0.94f)
                }
                "wave" -> {
                    val v = (if (holding) -0.015f else 0.015f) * spd
                    birdY += v
                    if (birdY < 0.05f || birdY > 0.95f) {
                        alive = false
                        session.finishGame("Hit the cavern wall!")
                        break
                    }
                }
                else -> {
                    velY += 0.0013f * spd
                    birdY += velY
                    if (birdY > 0.95f || birdY < 0.03f) {
                        alive = false
                        session.finishGame("Flew out of bounds!")
                        break
                    }
                }
            }
            trail.add(birdY)
            if (trail.size > 18) trail.removeAt(0)

            val pipeSpeed = 0.0085f * spd + (session.score / 80f) * 0.001f
            for (i in pipes.indices) {
                val p = pipes[i]
                pipes[i] = p.copy(x = p.x - pipeSpeed)
                val np = pipes[i]
                if (!np.passed && np.x < 0.22f) {
                    pipes[i] = np.copy(passed = true)
                    session.addScore((10 * session.difficulty.scoreMultiplier).toInt())
                    session.setLevel(1 + session.score / 60)
                    session.soundEngine.playScore()
                    session.soundEngine.vibrateLight()
                }
                if (np.x in 0.16f..0.28f) {
                    if (birdY < np.gapY - np.gapH / 2f || birdY > np.gapY + np.gapH / 2f) {
                        alive = false
                        session.finishGame("Cleared ${session.score / 10} gates!")
                        break
                    }
                }
            }
            pipes.removeAll { it.x < -0.15f }
            if (pipes.isEmpty() || pipes.last().x < 0.56f) {
                val newGapH = (if (mode == "wave") 0.29f else 0.27f - (session.score / 400f)).coerceAtLeast(0.19f)
                pipes.add(Pipe(1.12f, Random.nextFloat() * 0.48f + 0.26f, newGapH))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF070A16), Color(0xFF0E1430), Color(0xFF070A16))))
            .pointerInput(runId, mode) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        if (mode != "jetpack" && mode != "wave") {
                            velY = -0.021f
                            session.soundEngine.playJump()
                            session.soundEngine.vibrateLight()
                        }
                        tryAwaitRelease()
                        holding = false
                    }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Parallax stars
            for (s in 0..24) {
                val sx = ((s * 97f - tick * 1.4f) % w + w) % w
                val sy = (s * 73f) % h
                drawCircle(Color.White.copy(alpha = 0.22f), 2.5f, Offset(sx, sy))
            }
            // Pipes / lasers
            pipes.forEach { p ->
                val px = p.x * w
                val pw = w * 0.11f
                val topH = (p.gapY - p.gapH / 2f) * h
                val botY = (p.gapY + p.gapH / 2f) * h
                drawRoundRect(
                    Brush.horizontalGradient(listOf(game.secondaryColor.copy(alpha = 0.85f), game.primaryColor)),
                    Offset(px - pw / 2f, 0f),
                    Size(pw, topH.coerceAtLeast(0f)),
                    CornerRadius(12f, 12f)
                )
                drawRoundRect(
                    Brush.horizontalGradient(listOf(game.secondaryColor.copy(alpha = 0.85f), game.primaryColor)),
                    Offset(px - pw / 2f, botY),
                    Size(pw, (h - botY).coerceAtLeast(0f)),
                    CornerRadius(12f, 12f)
                )
                drawRect(Color.White.copy(alpha = 0.4f), Offset(px - pw / 2f - 4f, (topH - 12f).coerceAtLeast(0f)), Size(pw + 8f, 12f))
                drawRect(Color.White.copy(alpha = 0.4f), Offset(px - pw / 2f - 4f, botY), Size(pw + 8f, 12f))
            }
            // Trail
            if (trail.size > 1) {
                val path = Path()
                trail.forEachIndexed { idx, ty ->
                    val tx = w * 0.22f - (trail.lastIndex - idx) * 14f
                    if (idx == 0) path.moveTo(tx, ty * h) else path.lineTo(tx, ty * h)
                }
                drawPath(path, game.primaryColor.copy(alpha = 0.55f), style = Stroke(8f, cap = StrokeCap.Round))
            }
            // Player
            val py = birdY * h
            val px = w * 0.22f
            drawCircle(game.primaryColor.copy(alpha = 0.28f), 42f, Offset(px, py))
            drawCircle(game.primaryColor, 22f, Offset(px, py))
            drawCircle(Color.White, 8f, Offset(px + 6f, py - 5f))
        }
        Text(
            text = when (mode) {
                "jetpack" -> "HOLD TO THRUST"
                "wave" -> "HOLD TO CLIMB • RELEASE TO DIVE"
                else -> "TAP ANYWHERE TO FLAP"
            },
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
        )
    }
}

// ==================== 2. NEON SNAKE ====================
@Composable
fun SnakeGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val grid = 16
    var dir by remember(runId) { mutableStateOf(Pair(1, 0)) }
    var pendingDir by remember(runId) { mutableStateOf(Pair(1, 0)) }
    val snake = remember(runId) { mutableStateListOf(Pair(8, 8), Pair(7, 8), Pair(6, 8)) }
    var food by remember(runId) { mutableStateOf(Pair(12, 8)) }
    var alive by remember(runId) { mutableStateOf(true) }

    fun steer(next: Pair<Int, Int>) {
        if (next.first != -dir.first || next.second != -dir.second) {
            pendingDir = next
        }
    }

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            val baseDelay = (185L / session.difficulty.speedMultiplier).toLong()
            val delayMs = (baseDelay - (session.score / 25) * 4L).coerceAtLeast(70L)
            delay(delayMs)
            dir = pendingDir
            val head = snake.first()
            val next = Pair((head.first + dir.first + grid) % grid, (head.second + dir.second + grid) % grid)
            if (snake.contains(next)) {
                alive = false
                session.finishGame("Snake length: ${snake.size}")
                break
            }
            snake.add(0, next)
            if (next == food) {
                session.addScore((15 * session.difficulty.scoreMultiplier).toInt())
                session.setLevel(1 + (snake.size - 3) / 4)
                session.soundEngine.playScore()
                session.soundEngine.vibrateLight()
                val free = buildList {
                    for (x in 0 until grid) for (y in 0 until grid) {
                        val p = Pair(x, y)
                        if (!snake.contains(p)) add(p)
                    }
                }
                if (free.isNotEmpty()) food = free.random()
            } else {
                snake.removeAt(snake.lastIndex)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBase)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(runId) {
                    var dragX = 0f
                    var dragY = 0f
                    detectDragGestures(
                        onDragStart = { dragX = 0f; dragY = 0f },
                        onDrag = { _, d -> dragX += d.x; dragY += d.y },
                        onDragEnd = {
                            if (abs(dragX) > abs(dragY)) {
                                steer(if (dragX > 0) Pair(1, 0) else Pair(-1, 0))
                            } else {
                                steer(if (dragY > 0) Pair(0, 1) else Pair(0, -1))
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boardSize = minOf(size.width, size.height)
                val cell = boardSize / grid
                val ox = (size.width - boardSize) / 2f
                val oy = (size.height - boardSize) / 2f
                drawRoundRect(Color(0xFF0E1326), Offset(ox, oy), Size(boardSize, boardSize), CornerRadius(18f, 18f))
                for (i in 0..grid) {
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(ox + i * cell, oy), Offset(ox + i * cell, oy + boardSize), 1f)
                    drawLine(Color.White.copy(alpha = 0.05f), Offset(ox, oy + i * cell), Offset(ox + boardSize, oy + i * cell), 1f)
                }
                // Food
                drawCircle(
                    NeonCoral,
                    cell * 0.36f,
                    Offset(ox + (food.first + 0.5f) * cell, oy + (food.second + 0.5f) * cell)
                )
                // Snake segments
                snake.forEachIndexed { idx, p ->
                    val ratio = 1f - (idx.toFloat() / snake.size.coerceAtLeast(1)) * 0.45f
                    drawRoundRect(
                        color = if (idx == 0) Color.White else game.primaryColor.copy(alpha = ratio),
                        topLeft = Offset(ox + p.first * cell + 2f, oy + p.second * cell + 2f),
                        size = Size(cell - 4f, cell - 4f),
                        cornerRadius = CornerRadius(cell * 0.25f, cell * 0.25f)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        DPadControls(
            onUp = { steer(Pair(0, -1)) },
            onDown = { steer(Pair(0, 1)) },
            onLeft = { steer(Pair(-1, 0)) },
            onRight = { steer(Pair(1, 0)) }
        )
    }
}

@Composable
fun DPadControls(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        PadBtn(Icons.Rounded.KeyboardArrowUp, "Up", onUp)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            PadBtn(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Left", onLeft)
            Spacer(Modifier.size(44.dp))
            PadBtn(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Right", onRight)
        }
        PadBtn(Icons.Rounded.KeyboardArrowDown, "Down", onDown)
    }
}

@Composable
private fun PadBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SlateCard,
        modifier = Modifier.size(54.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = NeonCyan, modifier = Modifier.size(28.dp))
        }
    }
}

// ==================== 3. SPACE SHOOTER / INVADERS / ASTEROID ====================
@Composable
fun SpaceShooterGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val mode = game.variant // default=shooter, invader, asteroid
    var playerX by remember(runId) { mutableFloatStateOf(0.5f) }
    var lives by remember(runId) { mutableIntStateOf(3) }
    var tick by remember(runId) { mutableIntStateOf(0) }
    var alive by remember(runId) { mutableStateOf(true) }
    data class Bullet(var x: Float, var y: Float)
    data class Enemy(var x: Float, var y: Float, var vx: Float, var vy: Float, var size: Float, var hp: Int, val isStar: Boolean = false)
    val bullets = remember(runId) { mutableStateListOf<Bullet>() }
    val enemies = remember(runId) { mutableStateListOf<Enemy>() }
    val spd = session.difficulty.speedMultiplier

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(18L)
            tick++
            if (mode != "asteroid" && tick % (10 / spd).toInt().coerceAtLeast(6) == 0) {
                bullets.add(Bullet(playerX, 0.84f))
            }
            val spawnRate = (if (mode == "asteroid") 22 else 28)
            if (tick % spawnRate == 0) {
                val isStar = mode == "asteroid" && Random.nextFloat() < 0.28f
                enemies.add(
                    Enemy(
                        x = Random.nextFloat() * 0.8f + 0.1f,
                        y = -0.05f,
                        vx = if (mode == "invader") 0.006f * (if (Random.nextBoolean()) 1f else -1f) else (Random.nextFloat() - 0.5f) * 0.004f,
                        vy = (0.007f + session.score * 0.00001f) * spd,
                        size = if (isStar) 0.032f else Random.nextFloat() * 0.025f + 0.035f,
                        hp = 1,
                        isStar = isStar
                    )
                )
            }
            for (i in bullets.indices) {
                bullets[i] = bullets[i].copy(y = bullets[i].y - 0.028f)
            }
            bullets.removeAll { it.y < -0.05f }

            for (i in enemies.indices) {
                val e = enemies[i]
                var nx = e.x + e.vx
                var nvx = e.vx
                if (nx < 0.07f || nx > 0.93f) nvx = -nvx
                enemies[i] = e.copy(x = nx.coerceIn(0.07f, 0.93f), y = e.y + e.vy, vx = nvx)
            }

            // Bullet hits
            val deadEnemies = mutableSetOf<Int>()
            val deadBullets = mutableSetOf<Int>()
            bullets.forEachIndexed { bi, b ->
                enemies.forEachIndexed { ei, e ->
                    if (!deadEnemies.contains(ei) && hypot(b.x - e.x, b.y - e.y) < e.size + 0.02f) {
                        deadBullets += bi
                        deadEnemies += ei
                        session.addScore((15 * session.difficulty.scoreMultiplier).toInt())
                        session.setLevel(1 + session.score / 120)
                        session.soundEngine.playScore()
                    }
                }
            }
            deadBullets.sortedDescending().forEach { bullets.removeAt(it) }
            deadEnemies.sortedDescending().forEach { enemies.removeAt(it) }

            // Player collisions or breach
            val hitPlayer = mutableListOf<Int>()
            enemies.forEachIndexed { ei, e ->
                if (hypot(e.x - playerX, e.y - 0.87f) < e.size + 0.045f) {
                    hitPlayer += ei
                    if (e.isStar) {
                        session.addScore(25)
                        session.soundEngine.playCombo()
                    } else {
                        lives--
                        session.soundEngine.vibrateMedium()
                    }
                } else if (e.y > 1.03f) {
                    hitPlayer += ei
                    if (mode == "asteroid" && !e.isStar) {
                        session.addScore(5)
                    } else if (mode == "invader") {
                        lives--
                    }
                }
            }
            hitPlayer.sortedDescending().forEach { if (it in enemies.indices) enemies.removeAt(it) }
            if (lives <= 0) {
                alive = false
                session.finishGame("Wave ${session.level} reached!")
                break
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF04060E), Color(0xFF0D1429))))
            .pointerInput(runId) {
                detectDragGestures { change, _ ->
                    change.consume()
                    playerX = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                }
            }
            .pointerInput(runId) {
                detectTapGestures { pos ->
                    playerX = (pos.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (s in 0..32) {
                val sx = (s * 83f) % w
                val sy = ((s * 61f + tick * 2.5f) % h)
                drawCircle(Color.White.copy(alpha = 0.25f), 2f, Offset(sx, sy))
            }
            bullets.forEach { b ->
                drawRoundRect(NeonCyan, Offset(b.x * w - 4f, b.y * h - 18f), Size(8f, 22f), CornerRadius(4f, 4f))
            }
            enemies.forEach { e ->
                val ex = e.x * w
                val ey = e.y * h
                val er = e.size * minOf(w, h)
                if (e.isStar) {
                    drawCircle(NeonAmber, er, Offset(ex, ey))
                    drawCircle(Color.White, er * 0.4f, Offset(ex, ey))
                } else {
                    drawCircle(game.secondaryColor.copy(alpha = 0.28f), er * 1.3f, Offset(ex, ey))
                    drawRoundRect(game.secondaryColor, Offset(ex - er, ey - er * 0.7f), Size(er * 2, er * 1.4f), CornerRadius(12f, 12f))
                    drawCircle(Color.White.copy(alpha = 0.85f), er * 0.25f, Offset(ex, ey))
                }
            }
            // Ship
            val px = playerX * w
            val py = 0.87f * h
            val ship = Path().apply {
                moveTo(px, py - 38f)
                lineTo(px + 28f, py + 24f)
                lineTo(px, py + 8f)
                lineTo(px - 28f, py + 24f)
                close()
            }
            drawPath(ship, game.primaryColor)
            drawPath(ship, Color.White.copy(alpha = 0.7f), style = Stroke(2.5f))
        }
        Text(
            text = "HP: ${"♥ ".repeat(lives.coerceAtLeast(0))}  •  DRAG TO STEER",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCoral,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
        )
    }
}

// ==================== 4. BRICK BREAKER / PADDLE RALLIES (TENNIS, PINGPONG, BADMINTON) ====================
@Composable
fun PaddleBallGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val isSports = game.variant in listOf("tennis", "pingpong", "badminton")
    var paddleX by remember(runId) { mutableFloatStateOf(0.5f) }
    var aiX by remember(runId) { mutableFloatStateOf(0.5f) }
    var ballX by remember(runId) { mutableFloatStateOf(0.5f) }
    var ballY by remember(runId) { mutableFloatStateOf(0.5f) }
    var vx by remember(runId) { mutableFloatStateOf(0.01f) }
    var vy by remember(runId) { mutableFloatStateOf(-0.014f * session.difficulty.speedMultiplier) }
    var lives by remember(runId) { mutableIntStateOf(3) }
    var alive by remember(runId) { mutableStateOf(true) }
    val bricks = remember(runId) {
        mutableStateListOf<Triple<Int, Int, Boolean>>().apply {
            if (!isSports) {
                for (r in 0..4) for (c in 0..5) add(Triple(r, c, true))
            }
        }
    }

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            ballX += vx
            ballY += vy
            if (ballX < 0.03f || ballX > 0.97f) {
                vx = -vx
                ballX = ballX.coerceIn(0.03f, 0.97f)
                session.soundEngine.playCard()
            }
            if (!isSports && ballY < 0.03f) {
                vy = abs(vy)
            }
            if (isSports) {
                val aiSpeed = 0.011f * session.difficulty.speedMultiplier
                aiX += (ballX - aiX).coerceIn(-aiSpeed, aiSpeed)
                if (ballY in 0.08f..0.13f && vy < 0 && abs(ballX - aiX) < 0.14f) {
                    vy = abs(vy) * 1.02f
                    vx = ((ballX - aiX) * 0.12f).coerceIn(-0.025f, 0.025f)
                    session.soundEngine.playCard()
                } else if (ballY < 0.02f) {
                    session.addScore((30 * session.difficulty.scoreMultiplier).toInt())
                    session.soundEngine.playScore()
                    ballX = 0.5f; ballY = 0.5f; vy = 0.013f * session.difficulty.speedMultiplier
                }
            } else {
                // Brick collision
                for (i in bricks.indices) {
                    val b = bricks[i]
                    if (!b.third) continue
                    val bx = (b.second + 0.5f) / 6f
                    val by = 0.10f + b.first * 0.065f
                    if (abs(ballX - bx) < 0.09f && abs(ballY - by) < 0.035f) {
                        bricks[i] = b.copy(third = false)
                        vy = -vy
                        session.addScore((15 * session.difficulty.scoreMultiplier).toInt())
                        session.soundEngine.playScore()
                        session.soundEngine.vibrateLight()
                        break
                    }
                }
                if (bricks.none { it.third }) {
                    session.setLevel(session.level + 1)
                    session.soundEngine.playWin()
                    for (r in 0..4) for (c in 0..5) bricks.add(Triple(r, c, true))
                    vy = abs(vy) * 1.08f
                }
            }
            // Player paddle
            if (ballY in 0.85f..0.90f && vy > 0 && abs(ballX - paddleX) < 0.16f) {
                vy = -abs(vy)
                vx = ((ballX - paddleX) * 0.14f).coerceIn(-0.026f, 0.026f)
                if (isSports) session.addScore(10)
                session.soundEngine.playJump()
                session.soundEngine.vibrateLight()
            }
            if (ballY > 0.99f) {
                lives--
                if (lives <= 0) {
                    alive = false
                    session.finishGame("Rally complete!")
                    break
                } else {
                    ballX = paddleX; ballY = 0.65f; vy = -0.014f * session.difficulty.speedMultiplier
                    session.soundEngine.playFail()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isSports) Color(0xFF0A1D1B) else MidnightBase)
            .pointerInput(runId) {
                detectDragGestures { change, _ ->
                    change.consume()
                    paddleX = (change.position.x / size.width.toFloat()).coerceIn(0.14f, 0.86f)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (isSports) {
                drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, h / 2f), Offset(w, h / 2f), 4f)
                drawRect(Color.White.copy(alpha = 0.18f), Offset(w * 0.04f, h * 0.04f), Size(w * 0.92f, h * 0.92f), style = Stroke(3f))
                drawRoundRect(NeonCoral, Offset(aiX * w - w * 0.12f, h * 0.08f), Size(w * 0.24f, 22f), CornerRadius(11f, 11f))
            } else {
                val colors = listOf(NeonPink, NeonPurple, NeonBlue, NeonCyan, NeonEmerald)
                val bw = w / 6f - 10f
                val bh = h * 0.048f
                bricks.filter { it.third }.forEach { b ->
                    drawRoundRect(
                        colors[b.first % colors.size],
                        Offset(b.second * (w / 6f) + 5f, h * 0.08f + b.first * (bh + 8f)),
                        Size(bw, bh),
                        CornerRadius(8f, 8f)
                    )
                }
            }
            drawRoundRect(game.primaryColor, Offset(paddleX * w - w * 0.13f, h * 0.87f), Size(w * 0.26f, 24f), CornerRadius(12f, 12f))
            drawCircle(Color.White, 16f, Offset(ballX * w, ballY * h))
            drawCircle(game.primaryColor.copy(alpha = 0.45f), 26f, Offset(ballX * w, ballY * h))
        }
        Text(
            text = "BALLS: ${"● ".repeat(lives.coerceAtLeast(0))}  •  DRAG PADDLE",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary.copy(alpha = 0.7f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
        )
    }
}

// ==================== 5. STACK TOWER ====================
@Composable
fun StackTowerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    data class Block(val x: Float, val w: Float, val color: Color)
    val palette = listOf(NeonCyan, NeonBlue, NeonPurple, NeonPink, NeonAmber, NeonEmerald)
    val blocks = remember(runId) { mutableStateListOf(Block(0.25f, 0.50f, palette[0])) }
    var movingX by remember(runId) { mutableFloatStateOf(0.0f) }
    var movingW by remember(runId) { mutableFloatStateOf(0.50f) }
    var dir by remember(runId) { mutableFloatStateOf(1f) }
    var alive by remember(runId) { mutableStateOf(true) }

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            val spd = (0.011f + blocks.size * 0.0005f) * session.difficulty.speedMultiplier
            movingX += dir * spd
            if (movingX + movingW > 0.98f) dir = -1f
            if (movingX < 0.02f) dir = 1f
        }
    }

    fun drop() {
        if (!alive || isPaused) return
        val top = blocks.last()
        val left = maxOf(movingX, top.x)
        val right = minOf(movingX + movingW, top.x + top.w)
        val overlap = right - left
        if (overlap <= 0.02f) {
            alive = false
            session.finishGame("Tower reached ${blocks.size} floors!")
            return
        }
        val perfect = abs(movingX - top.x) < 0.025f
        val nw = if (perfect) top.w else overlap
        val nx = if (perfect) top.x else left
        blocks.add(Block(nx, nw, palette[blocks.size % palette.size]))
        movingW = nw
        movingX = 0.02f
        dir = 1f
        session.addScore(((if (perfect) 30 else 15) * session.difficulty.scoreMultiplier).toInt())
        session.setLevel(1 + blocks.size / 5)
        if (perfect) session.soundEngine.playCombo() else session.soundEngine.playScore()
        session.soundEngine.vibrateLight()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F24), MidnightBase)))
            .pointerInput(runId) { detectTapGestures { drop() } }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bh = 38f
            val baseY = h * 0.86f
            val scrollOffset = ((blocks.size - 10).coerceAtLeast(0)) * bh
            blocks.forEachIndexed { idx, b ->
                val y = baseY - idx * bh + scrollOffset
                if (y < h + 40f && y > -40f) {
                    drawRoundRect(b.color, Offset(b.x * w, y), Size(b.w * w, bh - 3f), CornerRadius(6f, 6f))
                }
            }
            if (alive) {
                val my = baseY - blocks.size * bh + scrollOffset
                drawRoundRect(Color.White, Offset(movingX * w, my), Size(movingW * w, bh - 3f), CornerRadius(6f, 6f))
            }
        }
        Text(
            text = "FLOOR ${blocks.size}  •  TAP TO STACK",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
        )
    }
}

// ==================== 6. ENDLESS RUNNER & PLATFORMERS ====================
@Composable
fun RunnerPlatformerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val mode = game.variant // default/hopper/bounce/lava/wall/gravity/rope
    var playerY by remember(runId) { mutableFloatStateOf(if (mode == "gravity") 0.8f else 0.78f) }
    var velY by remember(runId) { mutableFloatStateOf(0f) }
    var gravityDir by remember(runId) { mutableFloatStateOf(1f) }
    var playerX by remember(runId) { mutableFloatStateOf(if (mode == "wall") 0.14f else 0.22f) }
    var alive by remember(runId) { mutableStateOf(true) }
    var tick by remember(runId) { mutableIntStateOf(0) }
    data class Obstacle(var x: Float, val y: Float, val w: Float, val h: Float, val isCoin: Boolean = false)
    val obstacles = remember(runId) { mutableStateListOf<Obstacle>() }
    val spd = session.difficulty.speedMultiplier

    fun action() {
        if (!alive || isPaused) return
        when (mode) {
            "gravity" -> {
                gravityDir = -gravityDir
                session.soundEngine.playJump()
            }
            "wall" -> {
                playerX = if (playerX < 0.5f) 0.86f else 0.14f
                session.addScore(5)
                session.soundEngine.playJump()
            }
            else -> {
                if (playerY >= 0.74f) {
                    velY = -0.032f
                    session.soundEngine.playJump()
                    session.soundEngine.vibrateLight()
                }
            }
        }
    }

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            tick++
            if (tick % 10 == 0) session.addScore(1)
            when (mode) {
                "gravity" -> {
                    playerY = (playerY + gravityDir * 0.045f * spd).coerceIn(0.16f, 0.82f)
                    if (tick % 40 == 0) {
                        val onTop = Random.nextBoolean()
                        obstacles.add(Obstacle(1.08f, if (onTop) 0.16f else 0.78f, 0.07f, 0.14f))
                    }
                }
                "wall" -> {
                    if (tick % 36 == 0) {
                        val onLeft = Random.nextBoolean()
                        obstacles.add(Obstacle(if (onLeft) 0.08f else 0.86f, -0.06f, 0.10f, 0.06f))
                    }
                }
                else -> {
                    velY += 0.0020f * spd
                    playerY += velY
                    if (playerY > 0.78f) { playerY = 0.78f; velY = 0f }
                    if (tick % 48 == 0) {
                        val coin = Random.nextFloat() < 0.35f
                        obstacles.add(
                            Obstacle(
                                1.1f,
                                if (coin) 0.56f else 0.74f,
                                if (coin) 0.05f else 0.065f,
                                if (coin) 0.05f else 0.10f,
                                isCoin = coin
                            )
                        )
                    }
                }
            }

            val hitList = mutableListOf<Int>()
            for (i in obstacles.indices) {
                val o = obstacles[i]
                obstacles[i] = if (mode == "wall") {
                    o.copy(y = o.y + 0.014f * spd)
                } else {
                    o.copy(x = o.x - (0.013f + session.score * 0.00002f) * spd)
                }
                val no = obstacles[i]
                if (abs(no.x - playerX) < (no.w + 0.05f) && abs(no.y - playerY) < (no.h + 0.05f)) {
                    if (no.isCoin) {
                        session.addScore(20)
                        session.soundEngine.playCombo()
                        hitList += i
                    } else {
                        alive = false
                        session.finishGame("Sprint distance: ${session.score}m")
                        break
                    }
                }
            }
            hitList.sortedDescending().forEach { if (it in obstacles.indices) obstacles.removeAt(it) }
            obstacles.removeAll { it.x < -0.15f || it.y > 1.1f }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F24), MidnightBase)))
            .pointerInput(runId) { detectTapGestures { action() } }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (mode == "wall") {
                drawRect(game.secondaryColor.copy(alpha = 0.5f), Offset(0f, 0f), Size(w * 0.08f, h))
                drawRect(game.secondaryColor.copy(alpha = 0.5f), Offset(w * 0.92f, 0f), Size(w * 0.08f, h))
            } else {
                drawLine(game.primaryColor, Offset(0f, h * 0.84f), Offset(w, h * 0.84f), 6f)
                if (mode == "gravity") {
                    drawLine(game.secondaryColor, Offset(0f, h * 0.12f), Offset(w, h * 0.12f), 6f)
                }
            }
            obstacles.forEach { o ->
                if (o.isCoin) {
                    drawCircle(NeonAmber, o.w * w * 0.5f, Offset(o.x * w, o.y * h))
                } else {
                    drawRoundRect(
                        NeonCoral,
                        Offset((o.x - o.w / 2f) * w, (o.y - o.h / 2f) * h),
                        Size(o.w * w, o.h * h),
                        CornerRadius(8f, 8f)
                    )
                }
            }
            drawCircle(game.primaryColor, 26f, Offset(playerX * w, playerY * h))
            drawCircle(Color.White, 10f, Offset(playerX * w, playerY * h))
        }
        Text(
            text = when (mode) {
                "gravity" -> "TAP TO FLIP GRAVITY"
                "wall" -> "TAP TO JUMP WALLS"
                else -> "TAP TO JUMP"
            },
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
        )
    }
}

// ==================== 7. DOODLE JUMP / CLOUD JUMPER ====================
@Composable
fun DoodleJumpGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    data class Pad(var x: Float, var y: Float, val spring: Boolean)
    var px by remember(runId) { mutableFloatStateOf(0.5f) }
    var py by remember(runId) { mutableFloatStateOf(0.75f) }
    var vy by remember(runId) { mutableFloatStateOf(-0.028f) }
    var alive by remember(runId) { mutableStateOf(true) }
    val pads = remember(runId) {
        mutableStateListOf<Pad>().apply {
            add(Pad(0.5f, 0.85f, false))
            for (i in 1..9) add(Pad(Random.nextFloat() * 0.72f + 0.14f, 0.85f - i * 0.105f, i % 5 == 0))
        }
    }

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            vy += 0.0012f * session.difficulty.speedMultiplier
            py += vy
            if (vy > 0) {
                pads.forEach { pad ->
                    if (abs(px - pad.x) < 0.13f && py in (pad.y - 0.03f)..(pad.y + 0.03f)) {
                        vy = if (pad.spring) -0.041f else -0.029f
                        session.soundEngine.playJump()
                    }
                }
            }
            if (py < 0.42f) {
                val shift = 0.42f - py
                py = 0.42f
                session.addScore((shift * 160).toInt().coerceAtLeast(1))
                for (i in pads.indices) {
                    pads[i] = pads[i].copy(y = pads[i].y + shift)
                }
                pads.removeAll { it.y > 1.04f }
                while (pads.size < 10) {
                    val topY = pads.minOf { it.y }
                    pads.add(Pad(Random.nextFloat() * 0.72f + 0.14f, topY - 0.11f, Random.nextFloat() < 0.2f))
                }
            }
            if (py > 1.02f) {
                alive = false
                session.finishGame("Climbed ${session.score}m!")
                break
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1428), MidnightBase)))
            .pointerInput(runId) {
                detectDragGestures { change, _ ->
                    change.consume()
                    px = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            pads.forEach { p ->
                drawRoundRect(
                    if (p.spring) NeonAmber else game.primaryColor,
                    Offset((p.x - 0.09f) * w, p.y * h - 8f),
                    Size(w * 0.18f, 18f),
                    CornerRadius(9f, 9f)
                )
            }
            drawCircle(NeonLime, 22f, Offset(px * w, py * h))
            drawCircle(Color.White, 8f, Offset(px * w, py * h - 5f))
        }
        Text("DRAG LEFT / RIGHT TO STEER", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.65f), modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

// ==================== 8. BUBBLE SHOOTER ====================
@Composable
fun BubbleShooterGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val palette = listOf(NeonCyan, NeonPink, NeonAmber, NeonEmerald)
    data class Bubble(var x: Float, var y: Float, val colorIdx: Int)
    val board = remember(runId) {
        mutableStateListOf<Bubble>().apply {
            for (r in 0..3) for (c in 0..6) {
                add(Bubble(0.11f + c * 0.13f + (if (r % 2 == 1) 0.05f else 0f), 0.10f + r * 0.07f, Random.nextInt(palette.size)))
            }
        }
    }
    var aimAngle by remember(runId) { mutableFloatStateOf(-90f) }
    var currentColor by remember(runId) { mutableIntStateOf(Random.nextInt(palette.size)) }
    var shot by remember(runId) { mutableStateOf<Triple<Float, Float, Pair<Float, Float>>?>(null) }

    LaunchedEffect(runId, isPaused, shot != null) {
        while (!isPaused && shot != null) {
            delay(16L)
            val s = shot ?: break
            var nx = s.first + s.third.first
            val ny = s.second + s.third.second
            var vx = s.third.first
            if (nx < 0.06f || nx > 0.94f) { vx = -vx; nx = nx.coerceIn(0.06f, 0.94f) }
            val hit = board.firstOrNull { hypot(it.x - nx, it.y - ny) < 0.085f }
            if (hit != null || ny < 0.08f) {
                val landed = Bubble(nx, ny.coerceAtLeast(0.08f), currentColor)
                board.add(landed)
                // Flood match same color
                val queue = mutableListOf(landed)
                val cluster = mutableSetOf(landed)
                while (queue.isNotEmpty()) {
                    val cur = queue.removeAt(0)
                    board.filter { it.colorIdx == cur.colorIdx && !cluster.contains(it) && hypot(it.x - cur.x, it.y - cur.y) < 0.155f }
                        .forEach { cluster.add(it); queue.add(it) }
                }
                if (cluster.size >= 3) {
                    board.removeAll(cluster)
                    session.addScore(cluster.size * 25)
                    session.soundEngine.playCombo()
                } else {
                    session.soundEngine.playCard()
                }
                shot = null
                currentColor = Random.nextInt(palette.size)
                if (board.isEmpty()) {
                    session.addScore(200)
                    session.finishGame("All bubbles cleared!", won = true)
                } else if (board.any { it.y > 0.78f }) {
                    session.finishGame("Bubbles reached the launcher!")
                }
            } else {
                shot = Triple(nx, ny, Pair(vx, s.third.second))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBase)
            .pointerInput(runId) {
                detectTapGestures { pos ->
                    if (shot != null || isPaused) return@detectTapGestures
                    val dx = pos.x - size.width / 2f
                    val dy = pos.y - size.height * 0.88f
                    val ang = atan2(dy, dx).coerceIn(-2.85f, -0.29f)
                    aimAngle = Math.toDegrees(ang.toDouble()).toFloat()
                    shot = Triple(0.5f, 0.86f, Pair(cos(ang) * 0.032f, sin(ang) * 0.032f))
                    session.soundEngine.playJump()
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val rad = minOf(w, h) * 0.055f
            board.forEach { b ->
                drawCircle(palette[b.colorIdx], rad, Offset(b.x * w, b.y * h))
                drawCircle(Color.White.copy(alpha = 0.35f), rad * 0.35f, Offset(b.x * w - rad * 0.28f, b.y * h - rad * 0.28f))
            }
            shot?.let { s ->
                drawCircle(palette[currentColor], rad, Offset(s.first * w, s.second * h))
            }
            // Launcher
            val lx = w * 0.5f
            val ly = h * 0.88f
            val a = Math.toRadians(aimAngle.toDouble())
            drawLine(Color.White.copy(0.4f), Offset(lx, ly), Offset(lx + cos(a).toFloat() * 140f, ly + sin(a).toFloat() * 140f), 4f)
            drawCircle(palette[currentColor], rad * 1.1f, Offset(lx, ly))
        }
        Text("TAP ANYWHERE TO AIM & SHOOT", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.65f), modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp))
    }
}

// ==================== 9. FRUIT SLICER ====================
@Composable
fun FruitSlicerGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    data class Fruit(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Color, val isBomb: Boolean, var sliced: Boolean = false)
    val fruits = remember(runId) { mutableStateListOf<Fruit>() }
    var lives by remember(runId) { mutableIntStateOf(3) }
    var tick by remember(runId) { mutableIntStateOf(0) }
    var alive by remember(runId) { mutableStateOf(true) }
    val sliceTrail = remember(runId) { mutableStateListOf<Offset>() }
    val colors = listOf(NeonCoral, NeonAmber, NeonLime, NeonPink, NeonCyan)

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            tick++
            if (tick % (38 / session.difficulty.speedMultiplier).toInt().coerceAtLeast(18) == 0) {
                val bomb = Random.nextFloat() < 0.22f
                fruits.add(
                    Fruit(
                        x = Random.nextFloat() * 0.72f + 0.14f,
                        y = 1.05f,
                        vx = (Random.nextFloat() - 0.5f) * 0.012f,
                        vy = -(Random.nextFloat() * 0.012f + 0.025f),
                        color = if (bomb) Color(0xFF2B2E3C) else colors.random(),
                        isBomb = bomb
                    )
                )
            }
            for (i in fruits.indices) {
                val f = fruits[i]
                fruits[i] = f.copy(x = f.x + f.vx, y = f.y + f.vy, vy = f.vy + 0.00075f)
            }
            val dropped = fruits.filter { it.y > 1.15f && !it.isBomb && !it.sliced }
            if (dropped.isNotEmpty()) {
                lives -= dropped.size
                if (lives <= 0) {
                    alive = false
                    session.finishGame("Sliced score: ${session.score}!")
                    break
                }
            }
            fruits.removeAll { it.y > 1.15f || it.sliced }
            if (sliceTrail.size > 10) sliceTrail.removeAt(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF140D22), MidnightBase)))
            .pointerInput(runId) {
                detectDragGestures { change, _ ->
                    change.consume()
                    sliceTrail.add(change.position)
                    val nx = change.position.x / size.width.toFloat()
                    val ny = change.position.y / size.height.toFloat()
                    fruits.forEachIndexed { idx, f ->
                        if (!f.sliced && hypot(f.x - nx, f.y - ny) < 0.09f) {
                            if (f.isBomb) {
                                alive = false
                                session.finishGame("Boom! You sliced a bomb!")
                            } else {
                                fruits[idx] = f.copy(sliced = true)
                                session.addScore((20 * session.difficulty.scoreMultiplier).toInt())
                                session.soundEngine.playCombo()
                                session.soundEngine.vibrateLight()
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fruits.forEach { f ->
                val cx = f.x * w
                val cy = f.y * h
                if (f.isBomb) {
                    drawCircle(Color(0xFF1E2232), 42f, Offset(cx, cy))
                    drawCircle(NeonCoral, 42f, Offset(cx, cy), style = Stroke(5f))
                    drawCircle(NeonAmber, 10f, Offset(cx + 18f, cy - 38f))
                } else {
                    drawCircle(f.color.copy(alpha = 0.25f), 54f, Offset(cx, cy))
                    drawCircle(f.color, 38f, Offset(cx, cy))
                    drawCircle(Color.White.copy(alpha = 0.45f), 12f, Offset(cx - 10f, cy - 10f))
                }
            }
            if (sliceTrail.size > 1) {
                val p = Path()
                sliceTrail.forEachIndexed { idx, pt -> if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y) }
                drawPath(p, Color.White, style = Stroke(8f, cap = StrokeCap.Round))
            }
        }
        Text("LIVES: ${"♥ ".repeat(lives.coerceAtLeast(0))}  •  SWIPE TO SLICE", style = MaterialTheme.typography.labelSmall, color = NeonLime, modifier = Modifier.align(Alignment.TopCenter).padding(12.dp))
    }
}

// ==================== 10. NEON PINBALL ====================
@Composable
fun PinballGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var bx by remember(runId) { mutableFloatStateOf(0.5f) }
    var by by remember(runId) { mutableFloatStateOf(0.2f) }
    var vx by remember(runId) { mutableFloatStateOf(0.01f) }
    var vy by remember(runId) { mutableFloatStateOf(0.008f) }
    var leftFlip by remember(runId) { mutableStateOf(false) }
    var rightFlip by remember(runId) { mutableStateOf(false) }
    var ballsLeft by remember(runId) { mutableIntStateOf(3) }
    var alive by remember(runId) { mutableStateOf(true) }
    val bumpers = listOf(Offset(0.32f, 0.28f), Offset(0.68f, 0.28f), Offset(0.5f, 0.44f), Offset(0.28f, 0.56f), Offset(0.72f, 0.56f))

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            vy += 0.00055f * session.difficulty.speedMultiplier
            bx += vx
            by += vy
            if (bx < 0.06f) { bx = 0.06f; vx = abs(vx) * 0.92f }
            if (bx > 0.94f) { bx = 0.94f; vx = -abs(vx) * 0.92f }
            if (by < 0.06f) { by = 0.06f; vy = abs(vy) * 0.92f }
            bumpers.forEach { bp ->
                val dist = hypot(bx - bp.x, by - bp.y)
                if (dist < 0.095f && dist > 0.001f) {
                    val nx = (bx - bp.x) / dist
                    val ny = (by - bp.y) / dist
                    vx = nx * 0.022f
                    vy = ny * 0.022f
                    session.addScore(25)
                    session.soundEngine.playCombo()
                    session.soundEngine.vibrateLight()
                }
            }
            // Flippers
            if (by in 0.80f..0.88f && vy > 0) {
                if (bx in 0.14f..0.46f) {
                    vy = if (leftFlip) -0.029f else -0.015f
                    vx += 0.004f
                    session.soundEngine.playJump()
                } else if (bx in 0.54f..0.86f) {
                    vy = if (rightFlip) -0.029f else -0.015f
                    vx -= 0.004f
                    session.soundEngine.playJump()
                }
            }
            if (by > 0.98f) {
                ballsLeft--
                if (ballsLeft <= 0) {
                    alive = false
                    session.finishGame("Final Pinball score: ${session.score}")
                } else {
                    bx = 0.5f; by = 0.16f; vx = (Random.nextFloat() - 0.5f) * 0.016f; vy = 0.008f
                    session.soundEngine.playFail()
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase)) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val w = size.width
            val h = size.height
            drawRoundRect(Color(0xFF0E142A), Offset(w * 0.03f, h * 0.02f), Size(w * 0.94f, h * 0.96f), CornerRadius(32f, 32f), style = Stroke(6f))
            bumpers.forEachIndexed { idx, bp ->
                val c = if (idx % 2 == 0) NeonPink else NeonCyan
                drawCircle(c.copy(alpha = 0.28f), 58f, Offset(bp.x * w, bp.y * h))
                drawCircle(c, 36f, Offset(bp.x * w, bp.y * h))
                drawCircle(Color.White, 12f, Offset(bp.x * w, bp.y * h))
            }
            // Flippers
            val lyEnd = if (leftFlip) h * 0.77f else h * 0.87f
            val ryEnd = if (rightFlip) h * 0.77f else h * 0.87f
            drawLine(NeonAmber, Offset(w * 0.14f, h * 0.83f), Offset(w * 0.44f, lyEnd), 24f, StrokeCap.Round)
            drawLine(NeonAmber, Offset(w * 0.86f, h * 0.83f), Offset(w * 0.56f, ryEnd), 24f, StrokeCap.Round)
            // Ball
            drawCircle(Color.White, 19f, Offset(bx * w, by * h))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { leftFlip = true; session.soundEngine.playTap() },
                modifier = Modifier.weight(1f).height(58.dp).pointerInput(Unit) {
                    detectTapGestures(onPress = { leftFlip = true; tryAwaitRelease(); leftFlip = false })
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
            ) { Text("LEFT FLIP", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { rightFlip = true; session.soundEngine.playTap() },
                modifier = Modifier.weight(1f).height(58.dp).pointerInput(Unit) {
                    detectTapGestures(onPress = { rightFlip = true; tryAwaitRelease(); rightFlip = false })
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color(0xFF070911))
            ) { Text("RIGHT FLIP", fontWeight = FontWeight.Bold) }
        }
        Text("BALLS: $ballsLeft", style = MaterialTheme.typography.labelSmall, color = NeonAmber, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp))
    }
}

// ==================== 11. CATCH THE FALLING ====================
@Composable
fun CatchFallingGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    data class Drop(var x: Float, var y: Float, val isHazard: Boolean)
    var basketX by remember(runId) { mutableFloatStateOf(0.5f) }
    val drops = remember(runId) { mutableStateListOf<Drop>() }
    var lives by remember(runId) { mutableIntStateOf(3) }
    var tick by remember(runId) { mutableIntStateOf(0) }
    var alive by remember(runId) { mutableStateOf(true) }

    LaunchedEffect(runId, isPaused, alive) {
        while (!isPaused && alive) {
            delay(16L)
            tick++
            if (tick % 24 == 0) {
                drops.add(Drop(Random.nextFloat() * 0.84f + 0.08f, -0.04f, Random.nextFloat() < 0.25f))
            }
            val caught = mutableListOf<Int>()
            for (i in drops.indices) {
                val d = drops[i]
                drops[i] = d.copy(y = d.y + 0.011f * session.difficulty.speedMultiplier)
                val nd = drops[i]
                if (nd.y in 0.82f..0.90f && abs(nd.x - basketX) < 0.12f) {
                    caught += i
                    if (nd.isHazard) {
                        lives--
                        session.soundEngine.vibrateMedium()
                    } else {
                        session.addScore(15)
                        session.soundEngine.playScore()
                    }
                }
            }
            caught.sortedDescending().forEach { if (it in drops.indices) drops.removeAt(it) }
            drops.removeAll { it.y > 1.05f }
            if (lives <= 0) {
                alive = false
                session.finishGame("Caught ${session.score / 15} stars!")
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBase)
            .pointerInput(runId) {
                detectDragGestures { change, _ ->
                    change.consume()
                    basketX = (change.position.x / size.width.toFloat()).coerceIn(0.10f, 0.90f)
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drops.forEach { d ->
                drawCircle(if (d.isHazard) NeonCoral else NeonAmber, 22f, Offset(d.x * w, d.y * h))
            }
            drawRoundRect(game.primaryColor, Offset(basketX * w - w * 0.10f, h * 0.84f), Size(w * 0.20f, 28f), CornerRadius(12f, 12f))
        }
        Text("LIVES: ${"♥ ".repeat(lives.coerceAtLeast(0))}  •  DRAG BASKET", style = MaterialTheme.typography.labelSmall, color = NeonAmber, modifier = Modifier.align(Alignment.TopCenter).padding(12.dp))
    }
}
