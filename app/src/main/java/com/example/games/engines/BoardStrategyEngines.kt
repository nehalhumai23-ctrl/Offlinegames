package com.example.games.engines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

// ==================== 1. TIC TAC TOE ====================
@Composable
fun TicTacToeGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val board = remember(runId) { mutableStateListOf(*Array(9) { "" }) }
    var msg by remember(runId) { mutableStateOf("Your turn (X)") }
    var over by remember(runId) { mutableStateOf(false) }

    fun winner(): String? {
        val lines = listOf(listOf(0,1,2), listOf(3,4,5), listOf(6,7,8), listOf(0,3,6), listOf(1,4,7), listOf(2,5,8), listOf(0,4,8), listOf(2,4,6))
        lines.forEach { l -> if (board[l[0]].isNotEmpty() && board[l[0]] == board[l[1]] && board[l[1]] == board[l[2]]) return board[l[0]] }
        return if (board.none { it.isEmpty() }) "DRAW" else null
    }

    fun tap(idx: Int) {
        if (over || board[idx].isNotEmpty()) return
        board[idx] = "X"; session.soundEngine.playTap()
        var w = winner()
        if (w == null) {
            val empties = board.indices.filter { board[it].isEmpty() }
            if (empties.isNotEmpty()) {
                board[empties.random()] = "O"
                w = winner()
            }
        }
        when (w) {
            "X" -> { over = true; session.addScore(120); session.finishGame("You beat the AI!", won = true) }
            "O" -> { over = true; session.finishGame("AI won this round!") }
            "DRAW" -> { over = true; session.addScore(40); session.finishGame("Draw game!", won = true) }
            else -> msg = "Your turn (X)"
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(msg, style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0..2) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val v = board[idx]
                        Surface(
                            onClick = { tap(idx) },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(18.dp),
                            color = SlateCard,
                            border = BorderStroke(1.5.dp, if (v == "X") NeonCyan else if (v == "O") NeonPink else SlateBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(v, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = if (v == "X") NeonCyan else NeonPink)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 2. CONNECT FOUR ====================
@Composable
fun ConnectFourGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val rows = 6; val cols = 7
    val board = remember(runId) { mutableStateListOf(*Array(rows * cols) { 0 }) }
    var over by remember(runId) { mutableStateOf(false) }

    fun hasFour(p: Int): Boolean {
        for (r in 0 until rows) for (c in 0 until cols) {
            if (board[r * cols + c] != p) continue
            listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1).forEach { (dr, dc) ->
                if ((0..3).all { k ->
                        val nr = r + dr * k; val nc = c + dc * k
                        nr in 0 until rows && nc in 0 until cols && board[nr * cols + nc] == p
                    }) return true
            }
        }
        return false
    }

    fun drop(col: Int) {
        if (over) return
        val row = (rows - 1 downTo 0).firstOrNull { board[it * cols + col] == 0 } ?: return
        board[row * cols + col] = 1; session.soundEngine.playTap()
        if (hasFour(1)) { over = true; session.addScore(180); session.finishGame("Connect Four! You win!", won = true); return }
        val openCols = (0 until cols).filter { board[it] == 0 }
        if (openCols.isEmpty()) { over = true; session.addScore(50); session.finishGame("Board full! Draw!"); return }
        val aiCol = openCols.random()
        val aiRow = (rows - 1 downTo 0).first { board[it * cols + aiCol] == 0 }
        board[aiRow * cols + aiCol] = 2
        if (hasFour(2)) { over = true; session.finishGame("AI connected four!") }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Tap a column to drop your CYAN disc", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().background(Color(0xFF151E38), RoundedCornerShape(18.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until cols) {
                        val v = board[r * cols + c]
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f).background(
                                when (v) { 1 -> NeonCyan; 2 -> NeonCoral; else -> Color(0xFF0A0F20) },
                                CircleShape
                            ).clickable { drop(c) }
                        )
                    }
                }
            }
        }
    }
}

// ==================== 3. MINESWEEPER (7x7) ====================
@Composable
fun MinesweeperGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val n = 7; val mineCount = 8
    val mines = remember(runId) { (0 until n * n).shuffled().take(mineCount).toSet() }
    val revealed = remember(runId) { mutableStateListOf(*Array(n * n) { false }) }
    val flagged = remember(runId) { mutableStateListOf(*Array(n * n) { false }) }
    var flagMode by remember(runId) { mutableStateOf(false) }

    fun adjMines(idx: Int): Int {
        val r = idx / n; val c = idx % n
        var cnt = 0
        for (dr in -1..1) for (dc in -1..1) {
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until n && nc in 0 until n && mines.contains(nr * n + nc)) cnt++
        }
        return cnt
    }

    fun reveal(idx: Int) {
        if (revealed[idx] || flagged[idx]) return
        if (mines.contains(idx)) {
            revealed[idx] = true
            session.finishGame("Detonated a mine!")
            return
        }
        revealed[idx] = true
        session.addScore(10)
        if (adjMines(idx) == 0) {
            val r = idx / n; val c = idx % n
            for (dr in -1..1) for (dc in -1..1) {
                val nr = r + dr; val nc = c + dc
                if (nr in 0 until n && nc in 0 until n && !revealed[nr * n + nc]) reveal(nr * n + nc)
            }
        }
        if ((0 until n * n).all { mines.contains(it) || revealed[it] }) {
            session.addScore(200)
            session.finishGame("Minefield cleared safely!", won = true)
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("MINES: $mineCount", color = NeonCoral, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateCard, RoundedCornerShape(14.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val rev = revealed[idx]
                        val fl = flagged[idx]
                        val adj = adjMines(idx)
                        Surface(
                            onClick = {
                                if (flagMode) { flagged[idx] = !flagged[idx]; session.soundEngine.playTap() }
                                else reveal(idx)
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                rev && mines.contains(idx) -> NeonCoral
                                rev -> Color(0xFF0C1223)
                                fl -> NeonAmber.copy(0.28f)
                                else -> Color(0xFF1E2948)
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    rev && mines.contains(idx) -> Text("*", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 20.sp)
                                    rev && adj > 0 -> Text("$adj", fontWeight = FontWeight.Bold, color = NeonCyan)
                                    fl -> Text("⚑", color = NeonAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = { flagMode = !flagMode; session.soundEngine.playTap() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (flagMode) NeonAmber else NeonCyan, contentColor = Color(0xFF070911))
        ) { Text(if (flagMode) "MODE: FLAG ⚑" else "MODE: DIG", fontWeight = FontWeight.Bold) }
    }
}

// ==================== 4. CHESS MINI (8x8 real piece movement) ====================
@Composable
fun ChessMiniGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    // Uppercase = Player White, Lowercase = AI Black
    val init = listOf(
        "r","n","b","q","k","b","n","r",
        "p","p","p","p","p","p","p","p",
        "","","","","","","","",
        "","","","","","","","",
        "","","","","","","","",
        "","","","","","","","",
        "P","P","P","P","P","P","P","P",
        "R","N","B","Q","K","B","N","R"
    )
    val board = remember(runId) { mutableStateListOf(*init.toTypedArray()) }
    var sel by remember(runId) { mutableIntStateOf(-1) }
    var msg by remember(runId) { mutableStateOf("Tap a White piece to move") }

    fun symbol(p: String): String = when (p) {
        "K" -> "♔"; "Q" -> "♕"; "R" -> "♖"; "B" -> "♗"; "N" -> "♘"; "P" -> "♙"
        "k" -> "♚"; "q" -> "♛"; "r" -> "♜"; "b" -> "♝"; "n" -> "♞"; "p" -> "♟"
        else -> ""
    }

    fun isLegal(from: Int, to: Int, white: Boolean): Boolean {
        if (from == to) return false
        val piece = board[from]; val target = board[to]
        if (piece.isEmpty()) return false
        if (white && piece.lowercase() == piece) return false
        if (!white && piece.uppercase() == piece) return false
        if (target.isNotEmpty() && (white == (target.uppercase() == target))) return false
        val r1 = from / 8; val c1 = from % 8; val r2 = to / 8; val c2 = to % 8
        val dr = r2 - r1; val dc = c2 - c1
        val adR = abs(dr); val adC = abs(dc)
        return when (piece.lowercase()) {
            "p" -> {
                val dir = if (white) -1 else 1
                val startRow = if (white) 6 else 1
                (dc == 0 && dr == dir && target.isEmpty()) ||
                    (dc == 0 && r1 == startRow && dr == 2 * dir && target.isEmpty() && board[(r1 + dir) * 8 + c1].isEmpty()) ||
                    (adC == 1 && dr == dir && target.isNotEmpty())
            }
            "n" -> (adR == 2 && adC == 1) || (adR == 1 && adC == 2)
            "k" -> adR <= 1 && adC <= 1
            "r" -> (dr == 0 || dc == 0)
            "b" -> adR == adC
            "q" -> (dr == 0 || dc == 0 || adR == adC)
            else -> false
        }
    }

    fun aiMove() {
        val blackSquares = board.indices.filter { board[it].isNotEmpty() && board[it] == board[it].lowercase() }
        val legalMoves = mutableListOf<Pair<Int, Int>>()
        blackSquares.forEach { from ->
            for (to in 0..63) if (isLegal(from, to, false)) legalMoves.add(from to to)
        }
        val best = legalMoves.firstOrNull { board[it.second].isNotEmpty() } ?: legalMoves.randomOrNull()
        if (best != null) {
            val captured = board[best.second]
            board[best.second] = board[best.first]
            board[best.first] = ""
            if (captured == "K") session.finishGame("Checkmate! AI captured your King.")
        }
    }

    fun tap(idx: Int) {
        if (sel < 0) {
            if (board[idx].isNotEmpty() && board[idx] == board[idx].uppercase()) {
                sel = idx; session.soundEngine.playTap()
            }
        } else {
            if (isLegal(sel, idx, true)) {
                val captured = board[idx]
                board[idx] = board[sel].let { if (it == "P" && idx / 8 == 0) "Q" else it }
                board[sel] = ""; sel = -1
                if (captured.isNotEmpty()) {
                    session.addScore(when (captured) { "q" -> 90; "r" -> 50; "b", "n" -> 30; "k" -> 250; else -> 10 })
                    session.soundEngine.playCombo()
                } else session.soundEngine.playTap()
                if (captured == "k") {
                    session.finishGame("Victory! King captured!", won = true)
                } else {
                    aiMove()
                }
            } else {
                sel = if (board[idx].isNotEmpty() && board[idx] == board[idx].uppercase()) idx else -1
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(msg, color = NeonPurple, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateBorder, RoundedCornerShape(10.dp)).padding(2.dp)) {
            for (r in 0..7) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..7) {
                        val idx = r * 8 + c
                        val dark = (r + c) % 2 == 1
                        val isSel = sel == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(
                                    when {
                                        isSel -> NeonCyan.copy(alpha = 0.5f)
                                        dark -> Color(0xFF1A223D)
                                        else -> Color(0xFF283459)
                                    }
                                )
                                .clickable { tap(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = symbol(board[idx]),
                                fontSize = 24.sp,
                                color = if (board[idx].isNotEmpty() && board[idx] == board[idx].uppercase()) Color.White else NeonAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

// ==================== 5. CHECKERS & REVERSI ====================
@Composable
fun CheckersGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val board = remember(runId) {
        mutableStateListOf(*Array(64) { idx ->
            val r = idx / 8; val c = idx % 8
            if ((r + c) % 2 == 1) when { r < 3 -> 2; r > 4 -> 1; else -> 0 } else 0
        })
    }
    var sel by remember(runId) { mutableIntStateOf(-1) }

    fun tap(idx: Int) {
        if (sel < 0) {
            if (board[idx] == 1) { sel = idx; session.soundEngine.playTap() }
            return
        }
        val r1 = sel / 8; val c1 = sel % 8; val r2 = idx / 8; val c2 = idx % 8
        val dr = r2 - r1; val dc = abs(c2 - c1)
        if (board[idx] == 0 && dr == -1 && dc == 1) {
            board[idx] = 1; board[sel] = 0; sel = -1; session.addScore(10); session.soundEngine.playTap()
        } else if (board[idx] == 0 && dr == -2 && dc == 2) {
            val mid = ((r1 + r2) / 2) * 8 + ((c1 + c2) / 2)
            if (board[mid] == 2) {
                board[idx] = 1; board[mid] = 0; board[sel] = 0; sel = -1
                session.addScore(60); session.soundEngine.playCombo()
            } else sel = -1
        } else sel = if (board[idx] == 1) idx else -1

        if (board.none { it == 2 }) {
            session.addScore(180); session.finishGame("Cleared all enemy checkers!", won = true)
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Tap CYAN piece then diagonal empty square", color = NeonCyan, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f)) {
            for (r in 0..7) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..7) {
                        val idx = r * 8 + c
                        val v = board[idx]
                        Box(
                            Modifier.weight(1f).fillMaxSize().background(
                                if (sel == idx) NeonAmber.copy(0.45f) else if ((r + c) % 2 == 1) Color(0xFF1A223D) else Color(0xFF10162B)
                            ).clickable { tap(idx) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (v != 0) {
                                Box(Modifier.size(28.dp).background(if (v == 1) NeonCyan else NeonCoral, CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 6. LUDO CLASSIC ====================
@Composable
fun LudoGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val goal = 24
    val playerPos = remember(runId) { mutableStateListOf(0, 0) }
    val aiPos = remember(runId) { mutableStateListOf(0, 0) }
    var dice by remember(runId) { mutableIntStateOf(6) }
    var msg by remember(runId) { mutableStateOf("Tap ROLL DICE to race to 24!") }

    fun roll() {
        val d = Random.nextInt(1, 7)
        dice = d
        session.soundEngine.playCard()
        val mover = if (playerPos[0] <= playerPos[1]) 0 else 1
        playerPos[mover] = (playerPos[mover] + d).coerceAtMost(goal)
        session.addScore(d * 5)
        val aiD = Random.nextInt(1, 6)
        val aiM = if (aiPos[0] <= aiPos[1]) 0 else 1
        aiPos[aiM] = (aiPos[aiM] + aiD).coerceAtMost(goal)
        msg = "You rolled $d • Rival rolled $aiD"
        if (playerPos.all { it >= goal }) {
            session.addScore(200); session.finishGame("Both tokens home first!", won = true)
        } else if (aiPos.all { it >= goal }) {
            session.finishGame("Rival reached home first!")
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(msg, style = MaterialTheme.typography.titleLarge, color = NeonAmber)
        Spacer(Modifier.height(16.dp))
        Surface(Modifier.size(84.dp), shape = RoundedCornerShape(20.dp), color = SlateCard, border = BorderStroke(2.dp, NeonAmber)) {
            Box(contentAlignment = Alignment.Center) { Text("$dice", fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, color = NeonAmber) }
        }
        Spacer(Modifier.height(22.dp))
        listOf("Token A" to playerPos[0], "Token B" to playerPos[1]).forEach { (label, pos) ->
            Text("$label: $pos / $goal", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
            Box(Modifier.fillMaxWidth().height(16.dp).background(SlateCard, RoundedCornerShape(8.dp))) {
                Box(Modifier.fillMaxWidth((pos.toFloat() / goal).coerceIn(0f, 1f)).height(16.dp).background(NeonCyan, RoundedCornerShape(8.dp)))
            }
            Spacer(Modifier.height(10.dp))
        }
        listOf("Rival A" to aiPos[0], "Rival B" to aiPos[1]).forEach { (label, pos) ->
            Text("$label: $pos / $goal", color = NeonCoral, style = MaterialTheme.typography.labelMedium)
            Box(Modifier.fillMaxWidth().height(12.dp).background(SlateCard, RoundedCornerShape(6.dp))) {
                Box(Modifier.fillMaxWidth((pos.toFloat() / goal).coerceIn(0f, 1f)).height(12.dp).background(NeonCoral, RoundedCornerShape(6.dp)))
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(20.dp))
        Button(onClick = { roll() }, modifier = Modifier.fillMaxWidth().height(58.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color(0xFF070911))) {
            Text("ROLL DICE", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
    }
}

// ==================== 7. BATTLESHIP (6x6) ====================
@Composable
fun BattleshipGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val n = 6
    val ships = remember(runId) { (0 until n * n).shuffled().take(7).toSet() }
    val fired = remember(runId) { mutableStateListOf(*Array(n * n) { false }) }
    var hits by remember(runId) { mutableIntStateOf(0) }
    var shotsLeft by remember(runId) { mutableIntStateOf(18) }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("HITS: $hits/${ships.size}  •  SALVOS LEFT: $shotsLeft", color = NeonCyan, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val hit = fired[idx] && ships.contains(idx)
                        val miss = fired[idx] && !ships.contains(idx)
                        Surface(
                            onClick = {
                                if (!fired[idx] && shotsLeft > 0) {
                                    fired[idx] = true; shotsLeft--
                                    if (ships.contains(idx)) {
                                        hits++; session.addScore(55); session.soundEngine.playCombo()
                                    } else session.soundEngine.playTap()
                                    if (hits >= ships.size) session.finishGame("Enemy fleet sunk!", won = true)
                                    else if (shotsLeft <= 0) session.finishGame("Out of ammo! Hits: $hits/${ships.size}")
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(10.dp),
                            color = when { hit -> NeonCoral; miss -> Color(0xFF1A223B); else -> Color(0xFF0D203B) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (hit) "X" else if (miss) "•" else "", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 8. TOWER DEFENSE MINI ====================
@Composable
fun TowerDefenseGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var gold by remember(runId) { mutableIntStateOf(60) }
    var baseHp by remember(runId) { mutableIntStateOf(5) }
    val turrets = remember(runId) { mutableStateListOf(*Array(5) { false }) }
    val enemies = remember(runId) { mutableStateListOf<Int>() } // position 0..10
    var tick by remember(runId) { mutableIntStateOf(0) }

    LaunchedEffect(runId, isPaused) {
        while (!isPaused && baseHp > 0) {
            delay(550L)
            tick++
            if (tick % 3 == 0) enemies.add(0)
            for (i in enemies.indices) enemies[i]++
            val turretPower = turrets.count { it }
            if (turretPower > 0 && enemies.isNotEmpty()) {
                repeat(turretPower.coerceAtMost(enemies.size)) {
                    if (enemies.isNotEmpty()) {
                        enemies.removeAt(0)
                        gold += 15
                        session.addScore(20)
                        session.soundEngine.playScore()
                    }
                }
            }
            val breached = enemies.count { it >= 10 }
            if (breached > 0) {
                baseHp -= breached
                enemies.removeAll { it >= 10 }
                session.soundEngine.playFail()
            }
            if (baseHp <= 0) session.finishGame("Base breached after $tick ticks!")
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("BASE HP: $baseHp  •  GOLD: $gold  •  ENEMIES: ${enemies.size}", color = NeonPurple, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            turrets.forEachIndexed { idx, built ->
                Surface(
                    onClick = {
                        if (!built && gold >= 40) {
                            gold -= 40; turrets[idx] = true; session.soundEngine.playCombo()
                        }
                    },
                    modifier = Modifier.weight(1f).height(88.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (built) game.primaryColor else SlateCard,
                    border = BorderStroke(1.5.dp, if (built) Color.White else SlateBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (built) "TOWER\nACTIVE" else "BUILD\n40G", color = if (built) Color(0xFF070911) else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==================== 9. REVERSI / GOMOKU / DOTS / HEX / KNIGHT / NIM ====================
@Composable
fun StrategyGridComboGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    if (game.id == "nim") {
        var sticks by remember(runId) { mutableIntStateOf(17) }
        var msg by remember(runId) { mutableStateOf("Leave your rival with 1 rod!") }
        Column(Modifier.fillMaxSize().background(MidnightBase).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("$sticks", fontSize = 72.sp, fontWeight = FontWeight.ExtraBold, color = NeonAmber)
            Text(msg, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(Modifier.height(28.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                (1..3).forEach { take ->
                    Button(
                        onClick = {
                            if (sticks <= 0) return@Button
                            sticks = (sticks - take).coerceAtLeast(0)
                            session.addScore(take * 10)
                            session.soundEngine.playTap()
                            if (sticks == 0) { session.finishGame("You took the last rod!"); return@Button }
                            val aiTake = ((sticks - 1) % 4).let { if (it == 0) 1 else it }.coerceAtMost(sticks)
                            sticks -= aiTake
                            msg = "AI took $aiTake • $sticks left"
                            if (sticks == 0) { session.addScore(180); session.finishGame("You forced AI to lose!", won = true) }
                        },
                        modifier = Modifier.weight(1f).height(58.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = game.primaryColor, contentColor = Color(0xFF070911))
                    ) { Text("TAKE $take", fontWeight = FontWeight.Bold) }
                }
            }
        }
        return
    }

    val n = if (game.id == "gomoku") 7 else 6
    val cells = remember(runId) { mutableStateListOf(*Array(n * n) { 0 }) }
    var lastTap by remember(runId) { mutableIntStateOf(-1) }

    fun tap(idx: Int) {
        if (cells[idx] != 0) return
        if (game.id == "knight_tour" && lastTap >= 0) {
            val dr = abs(idx / n - lastTap / n); val dc = abs(idx % n - lastTap % n)
            if (!((dr == 2 && dc == 1) || (dr == 1 && dc == 2))) { session.soundEngine.playFail(); return }
        }
        cells[idx] = 1; lastTap = idx; session.addScore(20); session.soundEngine.playScore()
        if (game.id == "reversi" || game.id == "hex_conquest") {
            val r = idx / n; val c = idx % n
            listOf(r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
                .filter { it.first in 0 until n && it.second in 0 until n }
                .forEach { if (cells[it.first * n + it.second] == 2) { cells[it.first * n + it.second] = 1; session.addScore(15) } }
        }
        val empties = cells.indices.filter { cells[it] == 0 }
        if (empties.isEmpty()) {
            val mine = cells.count { it == 1 }
            session.finishGame("Territory: $mine / ${cells.size}", won = mine >= cells.size / 2)
        } else if (game.id != "knight_tour") {
            cells[empties.random()] = 2
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(game.title, style = MaterialTheme.typography.headlineMedium, color = game.primaryColor)
        Text(game.controlsHint, color = TextSecondary, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val v = cells[idx]
                        Surface(
                            onClick = { tap(idx) },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(10.dp),
                            color = when (v) { 1 -> game.primaryColor; 2 -> NeonCoral; else -> SlateCard },
                            border = BorderStroke(1.dp, if (idx == lastTap) Color.White else SlateBorder)
                        ) {}
                    }
                }
            }
        }
    }
}
