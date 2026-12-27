package com.example.games.engines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Difficulty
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
import com.example.ui.theme.SlateCardHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

// ==================== 1. SUDOKU (9x9) ====================
@Composable
fun SudokuGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val solution = remember(runId) {
        intArrayOf(
            5,3,4,6,7,8,9,1,2,
            6,7,2,1,9,5,3,4,8,
            1,9,8,3,4,2,5,6,7,
            8,5,9,7,6,1,4,2,3,
            4,2,6,8,5,3,7,9,1,
            7,1,3,9,2,4,8,5,6,
            9,6,1,5,3,7,2,8,4,
            2,8,7,4,1,9,6,3,5,
            3,4,5,2,8,6,1,7,9
        )
    }
    val givens = remember(runId) {
        val blanks = when (session.difficulty) {
            Difficulty.EASY -> 24
            Difficulty.MEDIUM -> 36
            Difficulty.HARD -> 46
        }
        val mask = BooleanArray(81) { true }
        (0 until 81).shuffled().take(blanks).forEach { mask[it] = false }
        mask
    }
    val board = remember(runId) {
        mutableStateListOf<Int>().apply {
            for (i in 0 until 81) add(if (givens[i]) solution[i] else 0)
        }
    }
    var selected by remember(runId) { mutableIntStateOf(-1) }
    var mistakes by remember(runId) { mutableIntStateOf(0) }
    var hints by remember(runId) { mutableIntStateOf(3) }

    fun place(num: Int) {
        if (selected !in 0..80 || givens[selected]) return
        if (solution[selected] == num) {
            board[selected] = num
            session.addScore(15)
            session.soundEngine.playScore()
            if ((0 until 81).all { board[it] == solution[it] }) {
                session.addScore(180)
                session.finishGame("Sudoku solved cleanly!", won = true)
            }
        } else {
            mistakes++
            session.soundEngine.playFail()
            session.soundEngine.vibrateMedium()
            if (mistakes >= 4) session.finishGame("Too many mistakes!")
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Mistakes: $mistakes/4", color = NeonCoral, style = MaterialTheme.typography.labelLarge)
            Text("Hints: $hints", color = NeonAmber, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateBorder, RoundedCornerShape(10.dp)).padding(3.dp)) {
            for (r in 0 until 9) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until 9) {
                        val idx = r * 9 + c
                        val v = board[idx]
                        val isSel = selected == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .padding(
                                    start = if (c % 3 == 0 && c > 0) 2.5.dp else 0.8.dp,
                                    top = if (r % 3 == 0 && r > 0) 2.5.dp else 0.8.dp
                                )
                                .background(
                                    when {
                                        isSel -> game.primaryColor.copy(alpha = 0.42f)
                                        givens[idx] -> Color(0xFF141B31)
                                        else -> Color(0xFF0E1326)
                                    }
                                )
                                .clickable { selected = idx; session.soundEngine.playTap() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (v != 0) {
                                Text(
                                    text = "$v",
                                    fontSize = 15.sp,
                                    fontWeight = if (givens[idx]) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (givens[idx]) TextPrimary else NeonCyan
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (n in 1..9) {
                Surface(
                    onClick = { place(n) },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, game.primaryColor.copy(alpha = 0.5f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("$n", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                if (hints > 0) {
                    val emptyIdx = (0 until 81).firstOrNull { board[it] == 0 }
                    if (emptyIdx != null) {
                        hints--
                        board[emptyIdx] = solution[emptyIdx]
                        session.soundEngine.playCombo()
                        if ((0 until 81).all { board[it] == solution[it] }) {
                            session.finishGame("Sudoku solved!", won = true)
                        }
                    }
                }
            },
            enabled = hints > 0,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("USE HINT ($hints left)", color = NeonAmber) }
    }
}

// ==================== 2. 2048 ====================
@Composable
fun Game2048(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val grid = remember(runId) {
        mutableStateListOf(*Array(16) { 0 }).also { g ->
            g[Random.nextInt(16)] = 2
            var b = Random.nextInt(16); while (g[b] != 0) b = Random.nextInt(16); g[b] = 2
        }
    }

    fun slideLine(line: IntArray): Pair<IntArray, Int> {
        val compact = line.filter { it != 0 }.toMutableList()
        var gain = 0
        var i = 0
        while (i < compact.lastIndex) {
            if (compact[i] == compact[i + 1]) {
                compact[i] *= 2
                gain += compact[i]
                compact.removeAt(i + 1)
            }
            i++
        }
        while (compact.size < 4) compact.add(0)
        return Pair(compact.toIntArray(), gain)
    }

    fun move(dir: String) {
        val before = grid.toList()
        var gained = 0
        for (i in 0..3) {
            val line = when (dir) {
                "L" -> IntArray(4) { grid[i * 4 + it] }
                "R" -> IntArray(4) { grid[i * 4 + (3 - it)] }
                "U" -> IntArray(4) { grid[it * 4 + i] }
                else -> IntArray(4) { grid[(3 - it) * 4 + i] }
            }
            val (out, pts) = slideLine(line)
            gained += pts
            for (k in 0..3) {
                val idx = when (dir) {
                    "L" -> i * 4 + k
                    "R" -> i * 4 + (3 - k)
                    "U" -> k * 4 + i
                    else -> (3 - k) * 4 + i
                }
                grid[idx] = out[k]
            }
        }
        if (grid.toList() != before) {
            if (gained > 0) {
                session.addScore(gained)
                session.soundEngine.playCombo()
            } else session.soundEngine.playTap()
            val empties = grid.indices.filter { grid[it] == 0 }
            if (empties.isNotEmpty()) grid[empties.random()] = if (Random.nextFloat() < 0.85f) 2 else 4
            if (grid.contains(2048)) session.soundEngine.playWin()
            val canMove = grid.contains(0) || (0..3).any { r -> (0..2).any { c -> grid[r * 4 + c] == grid[r * 4 + c + 1] || grid[c * 4 + r] == grid[(c + 1) * 4 + r] } }
            if (!canMove) session.finishGame("Max tile reached: ${grid.maxOrNull() ?: 0}")
        }
    }

    fun tileColor(v: Int): Color = when (v) {
        0 -> Color(0xFF10162B)
        2 -> Color(0xFF1E294A)
        4 -> Color(0xFF283A6B)
        8 -> NeonBlue
        16 -> NeonCyan
        32 -> NeonPurple
        64 -> NeonPink
        128 -> NeonAmber
        256 -> NeonCoral
        else -> NeonEmerald
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(SlateCard, RoundedCornerShape(18.dp))
                .padding(8.dp)
                .pointerInput(runId) {
                    var dx = 0f; var dy = 0f
                    detectDragGestures(
                        onDragStart = { dx = 0f; dy = 0f },
                        onDrag = { _, d -> dx += d.x; dy += d.y },
                        onDragEnd = {
                            if (abs(dx) > abs(dy)) move(if (dx > 0) "R" else "L")
                            else move(if (dy > 0) "D" else "U")
                        }
                    )
                }
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0..3) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0..3) {
                            val v = grid[r * 4 + c]
                            Surface(
                                modifier = Modifier.weight(1f).fillMaxSize(),
                                shape = RoundedCornerShape(12.dp),
                                color = tileColor(v)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (v > 0) {
                                        Text(
                                            "$v",
                                            fontSize = if (v >= 1024) 20.sp else 26.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (v <= 4) TextPrimary else Color(0xFF070911)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        DPadControls(onUp = { move("U") }, onDown = { move("D") }, onLeft = { move("L") }, onRight = { move("R") })
    }
}

// ==================== 3. MEMORY MATCH ====================
@Composable
fun MemoryMatchGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val icons = listOf(
        Icons.Rounded.Star, Icons.Rounded.Favorite, Icons.Rounded.Bolt, Icons.Rounded.RocketLaunch,
        Icons.Rounded.Diamond, Icons.Rounded.Pets, Icons.Rounded.LocalFireDepartment, Icons.Rounded.Casino
    )
    val deck = remember(runId) { (icons.indices.toList() + icons.indices.toList()).shuffled() }
    val matched = remember(runId) { mutableStateListOf(*Array(16) { false }) }
    var firstIdx by remember(runId) { mutableIntStateOf(-1) }
    var secondIdx by remember(runId) { mutableIntStateOf(-1) }
    var moves by remember(runId) { mutableIntStateOf(0) }
    var lock by remember(runId) { mutableStateOf(false) }

    LaunchedEffect(secondIdx) {
        if (firstIdx >= 0 && secondIdx >= 0) {
            lock = true
            delay(520L)
            if (deck[firstIdx] == deck[secondIdx]) {
                matched[firstIdx] = true
                matched[secondIdx] = true
                session.addScore(45)
                session.soundEngine.playCombo()
                if (matched.all { it }) {
                    session.addScore((200 - moves * 4).coerceAtLeast(30))
                    session.finishGame("All pairs matched in $moves moves!", won = true)
                }
            } else {
                session.soundEngine.playTap()
            }
            firstIdx = -1; secondIdx = -1; lock = false
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("MOVES: $moves", style = MaterialTheme.typography.titleLarge, color = NeonPink)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0..3) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (c in 0..3) {
                        val idx = r * 4 + c
                        val shown = matched[idx] || idx == firstIdx || idx == secondIdx
                        Surface(
                            onClick = {
                                if (!lock && !shown) {
                                    session.soundEngine.playCard()
                                    if (firstIdx < 0) firstIdx = idx
                                    else { secondIdx = idx; moves++ }
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (matched[idx]) NeonEmerald.copy(alpha = 0.25f) else if (shown) game.primaryColor else SlateCard,
                            border = BorderStroke(1.5.dp, if (shown) Color.White.copy(0.6f) else SlateBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (shown) {
                                    Icon(icons[deck[idx]], null, tint = if (matched[idx]) NeonEmerald else Color(0xFF070911), modifier = Modifier.size(34.dp))
                                } else {
                                    Text("?", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 4. SLIDING JIGSAW (3x3 / 4x4) ====================
@Composable
fun SlidingJigsawGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val n = if (session.difficulty == Difficulty.EASY) 3 else 4
    val tiles = remember(runId) {
        val list = MutableList(n * n) { (it + 1) % (n * n) }
        repeat(80) {
            val z = list.indexOf(0)
            val zr = z / n; val zc = z % n
            val neigh = listOf(Pair(zr - 1, zc), Pair(zr + 1, zc), Pair(zr, zc - 1), Pair(zr, zc + 1))
                .filter { it.first in 0 until n && it.second in 0 until n }
            val pick = neigh.random()
            val pi = pick.first * n + pick.second
            list[z] = list[pi]; list[pi] = 0
        }
        mutableStateListOf(*list.toTypedArray())
    }
    var moves by remember(runId) { mutableIntStateOf(0) }

    fun tap(idx: Int) {
        val z = tiles.indexOf(0)
        val r = idx / n; val c = idx % n
        val zr = z / n; val zc = z % n
        if (abs(r - zr) + abs(c - zc) == 1) {
            tiles[z] = tiles[idx]; tiles[idx] = 0
            moves++
            session.soundEngine.playTap()
            val solved = (0 until n * n - 1).all { tiles[it] == it + 1 }
            if (solved) {
                session.addScore((350 - moves * 2).coerceAtLeast(80))
                session.finishGame("Solved in $moves slides!", won = true)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("MOVES: $moves", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateCard, RoundedCornerShape(18.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val v = tiles[idx]
                        Surface(
                            onClick = { tap(idx) },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (v == 0) Color(0xFF0A0F20) else if (v == idx + 1) NeonEmerald.copy(0.75f) else game.primaryColor
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (v != 0) Text("$v", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF070911))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 5. LIGHTS OUT ====================
@Composable
fun LightsOutGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val n = 5
    val grid = remember(runId) {
        val arr = BooleanArray(n * n)
        repeat(5 + session.level * 2) {
            val idx = Random.nextInt(n * n)
            val r = idx / n; val c = idx % n
            listOf(Pair(r, c), Pair(r - 1, c), Pair(r + 1, c), Pair(r, c - 1), Pair(r, c + 1))
                .filter { it.first in 0 until n && it.second in 0 until n }
                .forEach { arr[it.first * n + it.second] = !arr[it.first * n + it.second] }
        }
        mutableStateListOf(*arr.toTypedArray())
    }
    var taps by remember(runId) { mutableIntStateOf(0) }

    fun toggle(r: Int, c: Int) {
        listOf(Pair(r, c), Pair(r - 1, c), Pair(r + 1, c), Pair(r, c - 1), Pair(r, c + 1))
            .filter { it.first in 0 until n && it.second in 0 until n }
            .forEach { grid[it.first * n + it.second] = !grid[it.first * n + it.second] }
        taps++
        session.soundEngine.playTap()
        if (grid.none { it }) {
            session.addScore((220 - taps * 5).coerceAtLeast(60))
            session.finishGame("Grid extinguished in $taps taps!", won = true)
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Turn OFF all glowing tiles  •  Taps: $taps", color = NeonAmber, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(18.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until n) {
                        val on = grid[r * n + c]
                        Surface(
                            onClick = { toggle(r, c) },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (on) NeonAmber else Color(0xFF131A2F),
                            border = BorderStroke(1.dp, if (on) Color.White else SlateBorder)
                        ) {}
                    }
                }
            }
        }
    }
}

// ==================== 6. BLOCK PUZZLE (8x8) ====================
@Composable
fun BlockPuzzleGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val n = 8
    val board = remember(runId) { mutableStateListOf(*Array(n * n) { false }) }
    val shapes = listOf(
        listOf(0 to 0, 0 to 1, 0 to 2),
        listOf(0 to 0, 1 to 0, 2 to 0),
        listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1),
        listOf(0 to 0, 0 to 1, 1 to 0),
        listOf(0 to 0, 0 to 1)
    )
    var tray by remember(runId) { mutableStateOf(List(3) { shapes.random() }) }
    var selectedPiece by remember(runId) { mutableIntStateOf(0) }

    fun canPlace(shape: List<Pair<Int, Int>>, sr: Int, sc: Int): Boolean =
        shape.all { (dr, dc) ->
            val r = sr + dr; val c = sc + dc
            r in 0 until n && c in 0 until n && !board[r * n + c]
        }

    fun placeAt(sr: Int, sc: Int) {
        val shape = tray.getOrNull(selectedPiece) ?: return
        if (!canPlace(shape, sr, sc)) { session.soundEngine.playFail(); return }
        shape.forEach { (dr, dc) -> board[(sr + dr) * n + (sc + dc)] = true }
        session.addScore(shape.size * 5)
        session.soundEngine.playScore()
        val fullRows = (0 until n).filter { r -> (0 until n).all { c -> board[r * n + c] } }
        val fullCols = (0 until n).filter { c -> (0 until n).all { r -> board[r * n + c] } }
        fullRows.forEach { r -> for (c in 0 until n) board[r * n + c] = false }
        fullCols.forEach { c -> for (r in 0 until n) board[r * n + c] = false }
        val cleared = fullRows.size + fullCols.size
        if (cleared > 0) {
            session.addScore(cleared * 80)
            session.soundEngine.playCombo()
        }
        val nextTray = tray.toMutableList()
        nextTray[selectedPiece] = shapes.random()
        tray = nextTray
        val anyFit = tray.any { p -> (0 until n).any { r -> (0 until n).any { c -> canPlace(p, r, c) } } }
        if (!anyFit) session.finishGame("No more space! Final score: ${session.score}")
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateCard, RoundedCornerShape(14.dp)).padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (c in 0 until n) {
                        val filled = board[r * n + c]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(if (filled) game.primaryColor else Color(0xFF0E1326), RoundedCornerShape(5.dp))
                                .clickable { placeAt(r, c) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("TAP A PIECE, THEN TAP THE BOARD", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            tray.forEachIndexed { idx, p ->
                val sel = selectedPiece == idx
                Surface(
                    onClick = { selectedPiece = idx; session.soundEngine.playTap() },
                    modifier = Modifier.weight(1f).height(68.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (sel) game.primaryColor.copy(0.22f) else SlateCard,
                    border = BorderStroke(1.5.dp, if (sel) game.primaryColor else SlateBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${p.size}-Tile", color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ==================== 7. WORD SEARCH ====================
@Composable
fun WordSearchGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val words = remember(runId) { listOf("NEON", "GAME", "STAR", "CODE", "PLAY") }
    val grid = remember(runId) {
        val arr = Array(6) { CharArray(6) { ('A'..'Z').random() } }
        words.forEachIndexed { idx, w ->
            w.forEachIndexed { ci, ch -> arr[idx][ci] = ch }
        }
        arr
    }
    var found by remember(runId) { mutableStateOf(setOf<String>()) }
    var typed by remember(runId) { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            words.forEach { w ->
                Text(
                    w,
                    color = if (found.contains(w)) NeonEmerald else TextPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Selected: ${typed.ifBlank { "Tap letters in sequence" }}", color = NeonCyan, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0 until 6) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0 until 6) {
                        val ch = grid[r][c]
                        Surface(
                            onClick = {
                                val next = (typed + ch).take(6)
                                typed = next
                                session.soundEngine.playTap()
                                val match = words.firstOrNull { !found.contains(it) && next.endsWith(it) }
                                if (match != null) {
                                    found = found + match
                                    typed = ""
                                    session.addScore(60)
                                    session.soundEngine.playCombo()
                                    if (found.size == words.size) {
                                        session.finishGame("Found all ${words.size} hidden words!", won = true)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(10.dp),
                            color = SlateCard
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$ch", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { typed = "" }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("CLEAR SELECTION", color = TextSecondary)
        }
    }
}

// ==================== 8. CROSSWORD MINI ====================
@Composable
fun CrosswordMiniGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val clues = listOf(
        Triple("Space agency in the US", "NASA", listOf("NASA", "NARA", "NATO", "NOVA")),
        Triple("Red planet next to Earth", "MARS", listOf("MARS", "MOON", "JOVE", "STAR")),
        Triple("Binary digits 0 and 1", "BITS", listOf("BITS", "BYTE", "DATA", "CODE")),
        Triple("Classic block-stacking game", "TETRIS", listOf("TETRIS", "TENNIS", "TARGET", "TOKENS"))
    )
    var idx by remember(runId) { mutableIntStateOf(0) }
    val cur = clues[idx % clues.size]

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("CLUE ${idx + 1} / ${clues.size}", style = MaterialTheme.typography.labelSmall, color = NeonPurple)
        Spacer(Modifier.height(10.dp))
        Text(cur.first, style = MaterialTheme.typography.headlineMedium, color = TextPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(cur.second.length) {
                Surface(Modifier.size(44.dp), shape = RoundedCornerShape(10.dp), color = SlateCard, border = BorderStroke(1.5.dp, NeonCyan)) {
                    Box(contentAlignment = Alignment.Center) { Text("?", color = NeonCyan, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        cur.third.shuffled(Random(runId + idx)).forEach { opt ->
            Button(
                onClick = {
                    if (opt == cur.second) {
                        session.addScore(75)
                        session.soundEngine.playCombo()
                    } else session.soundEngine.playFail()
                    if (idx >= clues.lastIndex) {
                        session.finishGame("Crossword complete!", won = session.score >= 150)
                    } else idx++
                },
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SlateCard)
            ) { Text(opt, color = TextPrimary, fontWeight = FontWeight.Bold) }
        }
    }
}

// ==================== 9. UNBLOCK ME ====================
@Composable
fun UnblockMeGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var heroCol by remember(runId) { mutableIntStateOf(0) }
    var blockerRow by remember(runId) { mutableIntStateOf(1) }
    var blocker2Row by remember(runId) { mutableIntStateOf(2) }
    var moves by remember(runId) { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Free the CYAN block out right →  •  Moves: $moves", color = NeonCyan, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateCard, RoundedCornerShape(16.dp)).padding(8.dp)) {
            for (r in 0..4) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..4) {
                        val isHero = r == 2 && (c == heroCol || c == heroCol + 1)
                        val isB1 = c == 2 && (r == blockerRow || r == blockerRow + 1)
                        val isB2 = c == 4 && (r == blocker2Row || r == blocker2Row + 1)
                        Box(
                            Modifier.weight(1f).fillMaxSize().padding(3.dp).background(
                                when {
                                    isHero -> NeonCyan
                                    isB1 -> NeonCoral
                                    isB2 -> NeonAmber
                                    else -> Color(0xFF0E1326)
                                },
                                RoundedCornerShape(10.dp)
                            )
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { blockerRow = (blockerRow + 1) % 4; moves++; session.soundEngine.playTap() }, Modifier.weight(1f).height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonCoral)) { Text("Slide Red") }
            Button(onClick = { blocker2Row = (blocker2Row + 1) % 4; moves++; session.soundEngine.playTap() }, Modifier.weight(1f).height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color(0xFF070911))) { Text("Slide Gold") }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                val next = heroCol + 1
                val hitB1 = 2 in next..(next + 1) && 2 in blockerRow..(blockerRow + 1)
                val hitB2 = 4 in next..(next + 1) && 2 in blocker2Row..(blocker2Row + 1)
                if (!hitB1 && !hitB2) {
                    heroCol = next; moves++; session.soundEngine.playScore()
                    if (heroCol >= 3) {
                        session.addScore((250 - moves * 10).coerceAtLeast(50))
                        session.finishGame("Escaped in $moves moves!", won = true)
                    }
                } else session.soundEngine.playFail()
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color(0xFF070911))
        ) { Text("PUSH CYAN RIGHT →", fontWeight = FontWeight.ExtraBold) }
    }
}

// ==================== 10. NONOGRAM MINI (5x5) ====================
@Composable
fun NonogramGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val target = remember(runId) {
        listOf(
            0,1,0,1,0,
            1,1,1,1,1,
            1,1,1,1,1,
            0,1,1,1,0,
            0,0,1,0,0
        )
    }
    val user = remember(runId) { mutableStateListOf(*Array(25) { 0 }) }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Reveal the hidden heart pattern!", style = MaterialTheme.typography.titleLarge, color = NeonPink)
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateCard, RoundedCornerShape(16.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0..4) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (c in 0..4) {
                        val idx = r * 5 + c
                        Surface(
                            onClick = {
                                user[idx] = 1 - user[idx]
                                session.soundEngine.playTap()
                                if ((0 until 25).all { user[it] == target[it] }) {
                                    session.addScore(250)
                                    session.finishGame("Nonogram solved!", won = true)
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (user[idx] == 1) NeonPink else Color(0xFF0E1326)
                        ) {
                            if (target[idx] == 1 && user[idx] == 0) {
                                Box(contentAlignment = Alignment.Center) { Text("•", color = TextSecondary.copy(0.35f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 11. PIPE CONNECT & LASER REFLECT ====================
@Composable
fun PipeConnectGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val rot = remember(runId) { mutableStateListOf(*Array(16) { Random.nextInt(1, 4) * 90 }) }
    val target = remember(runId) { listOf(0, 0, 90, 90, 0, 90, 0, 90, 90, 0, 90, 0, 90, 90, 0, 0) }
    var taps by remember(runId) { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Align all glowing pipes to 0° / Horizontal!", color = NeonCyan, style = MaterialTheme.typography.titleMedium)
        Text("Rotations: $taps", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).background(SlateCard, RoundedCornerShape(16.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0..3) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0..3) {
                        val idx = r * 4 + c
                        val aligned = rot[idx] % 180 == 0
                        Surface(
                            onClick = {
                                rot[idx] = (rot[idx] + 90) % 360
                                taps++
                                session.soundEngine.playTap()
                                if (rot.all { it % 180 == 0 }) {
                                    session.addScore((260 - taps * 6).coerceAtLeast(80))
                                    session.finishGame("Circuit powered in $taps turns!", won = true)
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (aligned) game.primaryColor.copy(0.28f) else Color(0xFF0E1326),
                            border = BorderStroke(1.5.dp, if (aligned) game.primaryColor else SlateBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(if (aligned) "━━" else "┃", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = if (aligned) NeonCyan else TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 12. MAZE / SOKOBAN / DUNGEON ====================
@Composable
fun MazeGridGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val n = 7
    var pr by remember(runId) { mutableIntStateOf(0) }
    var pc by remember(runId) { mutableIntStateOf(0) }
    var goal by remember(runId) { mutableStateOf(Pair(6, 6)) }
    var hasKey by remember(runId) { mutableStateOf(game.id != "dungeon_dash") }
    val keyPos = remember(runId) { Pair(1, 5) }
    val walls = remember(runId) {
        setOf(Pair(0,2), Pair(1,2), Pair(2,2), Pair(2,4), Pair(3,4), Pair(4,1), Pair(4,2), Pair(4,4), Pair(5,4), Pair(3,1))
    }

    fun move(dr: Int, dc: Int) {
        val nr = pr + dr; val nc = pc + dc
        if (nr !in 0 until n || nc !in 0 until n || walls.contains(Pair(nr, nc))) {
            session.soundEngine.playFail(); return
        }
        pr = nr; pc = nc
        session.soundEngine.playTap()
        if (!hasKey && Pair(pr, pc) == keyPos) {
            hasKey = true; session.addScore(50); session.soundEngine.playCombo()
        }
        if (hasKey && Pair(pr, pc) == goal) {
            session.addScore(160)
            session.setLevel(session.level + 1)
            session.soundEngine.playWin()
            pr = 0; pc = 0
            if (session.level > 3) session.finishGame("Cleared all 3 stages!", won = true)
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            if (hasKey) "Reach the GREEN exit!" else "Grab the GOLD key first!",
            style = MaterialTheme.typography.titleMedium,
            color = if (hasKey) NeonEmerald else NeonAmber
        )
        Spacer(Modifier.height(10.dp))
        Column(Modifier.weight(1f).fillMaxWidth().aspectRatio(1f).background(SlateCard, RoundedCornerShape(14.dp)).padding(6.dp)) {
            for (r in 0 until n) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0 until n) {
                        val pos = Pair(r, c)
                        Box(
                            Modifier.weight(1f).fillMaxSize().padding(2.dp).background(
                                when {
                                    pos == Pair(pr, pc) -> game.primaryColor
                                    pos == goal -> NeonEmerald
                                    !hasKey && pos == keyPos -> NeonAmber
                                    walls.contains(pos) -> Color(0xFF283459)
                                    else -> Color(0xFF0E1326)
                                },
                                RoundedCornerShape(7.dp)
                            )
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        DPadControls(onUp = { move(-1, 0) }, onDown = { move(1, 0) }, onLeft = { move(0, -1) }, onRight = { move(0, 1) })
    }
}
