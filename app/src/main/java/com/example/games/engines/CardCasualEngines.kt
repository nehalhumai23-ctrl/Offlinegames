package com.example.games.engines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import kotlin.random.Random

private val SUITS = listOf("♠", "♥", "♦", "♣")
private val RANKS = listOf("A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K")

private fun cardLabel(rankIdx: Int, suitIdx: Int): String = "${RANKS[rankIdx]}${SUITS[suitIdx]}"
private fun isRedSuit(suitIdx: Int): Boolean = suitIdx == 1 || suitIdx == 2

@Composable
private fun PlayingCardView(rankIdx: Int, suitIdx: Int, held: Boolean = false, onClick: (() -> Unit)? = null) {
    val red = isRedSuit(suitIdx)
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = Modifier.size(width = 62.dp, height = 88.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(if (held) 3.dp else 1.dp, if (held) NeonAmber else SlateBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                cardLabel(rankIdx, suitIdx),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (red) Color(0xFFDC2626) else Color(0xFF0F172A)
            )
        }
    }
}

// ==================== 1. BLACKJACK 21 ====================
@Composable
fun BlackjackGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    fun draw() = Random.nextInt(13) to Random.nextInt(4)
    fun handVal(cards: List<Pair<Int, Int>>): Int {
        var sum = cards.sumOf { (r, _) -> when (r) { 0 -> 11; in 10..12 -> 10; else -> r + 1 } }
        var aces = cards.count { it.first == 0 }
        while (sum > 21 && aces > 0) { sum -= 10; aces-- }
        return sum
    }

    val player = remember(runId) { mutableStateListOf(draw(), draw()) }
    val dealer = remember(runId) { mutableStateListOf(draw(), draw()) }
    var chips by remember(runId) { mutableIntStateOf(200) }
    var msg by remember(runId) { mutableStateOf("Hit or Stand to beat the dealer!") }

    fun newHand() {
        player.clear(); dealer.clear()
        player.add(draw()); player.add(draw())
        dealer.add(draw()); dealer.add(draw())
    }

    fun stand() {
        while (handVal(dealer) < 17) dealer.add(draw())
        val pv = handVal(player); val dv = handVal(dealer)
        when {
            dv > 21 || pv > dv -> { chips += 50; session.addScore(50); msg = "WIN! ($pv vs $dv)"; session.soundEngine.playCombo() }
            pv == dv -> { msg = "PUSH ($pv vs $dv)"; session.soundEngine.playTap() }
            else -> { chips -= 40; msg = "DEALER WINS ($dv vs $pv)"; session.soundEngine.playFail() }
        }
        if (chips <= 0) session.finishGame("Out of chips!") else newHand()
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF0A1D1B)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("CHIPS: $chips", style = MaterialTheme.typography.titleLarge, color = NeonAmber)
        Text(msg, style = MaterialTheme.typography.bodyLarge, color = NeonCyan)
        Spacer(Modifier.height(18.dp))
        Text("DEALER (${handVal(dealer.take(1))}+)", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayingCardView(dealer[0].first, dealer[0].second)
            Surface(Modifier.size(62.dp, 88.dp), shape = RoundedCornerShape(12.dp), color = NeonPurple.copy(0.4f), border = BorderStroke(1.5.dp, NeonPurple)) {
                Box(contentAlignment = Alignment.Center) { Text("?", fontSize = 24.sp, color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("YOUR HAND (${handVal(player)})", color = NeonEmerald, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            player.forEach { PlayingCardView(it.first, it.second) }
        }
        Spacer(Modifier.height(28.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    player.add(draw()); session.soundEngine.playCard()
                    if (handVal(player) > 21) {
                        chips -= 40; msg = "BUST! (${handVal(player)})"; session.soundEngine.playFail()
                        if (chips <= 0) session.finishGame("Busted out of chips!") else newHand()
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color(0xFF070911))
            ) { Text("HIT", fontWeight = FontWeight.ExtraBold) }
            Button(
                onClick = { stand() },
                modifier = Modifier.weight(1f).height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color(0xFF070911))
            ) { Text("STAND", fontWeight = FontWeight.ExtraBold) }
        }
    }
}

// ==================== 2. HIGH-LOW / WAR / SNAP / GO FISH / CRAZY EIGHTS / VIDEO POKER / SOLITAIRE ====================
@Composable
fun CardArenaGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    fun draw() = Random.nextInt(13) to Random.nextInt(4)
    var current by remember(runId) { mutableStateOf(draw()) }
    var rival by remember(runId) { mutableStateOf(draw()) }
    var streak by remember(runId) { mutableIntStateOf(0) }
    var rounds by remember(runId) { mutableIntStateOf(0) }
    var msg by remember(runId) { mutableStateOf(game.controlsHint) }

    if (game.id == "video_poker") {
        val hand = remember(runId) { mutableStateListOf(*Array(5) { draw() }) }
        val held = remember(runId) { mutableStateListOf(*Array(5) { false }) }
        var drawsLeft by remember(runId) { mutableIntStateOf(6) }
        Column(Modifier.fillMaxSize().background(Color(0xFF0D142A)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("HANDS LEFT: $drawsLeft", color = NeonAmber, style = MaterialTheme.typography.titleMedium)
            Text(msg, color = NeonCyan, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                hand.forEachIndexed { idx, c ->
                    PlayingCardView(c.first, c.second, held = held[idx], onClick = { held[idx] = !held[idx]; session.soundEngine.playCard() })
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    for (i in 0..4) if (!held[i]) hand[i] = draw()
                    val groups = hand.groupBy { it.first }.values.map { it.size }.sortedDescending()
                    val pts = when {
                        groups.firstOrNull() == 4 -> 250
                        groups == listOf(3, 2) -> 150
                        groups.firstOrNull() == 3 -> 90
                        groups == listOf(2, 2) -> 60
                        groups.firstOrNull() == 2 -> 30
                        else -> 0
                    }
                    session.addScore(pts)
                    msg = if (pts > 0) "Won +$pts pts!" else "No pair this draw"
                    if (pts > 0) session.soundEngine.playCombo() else session.soundEngine.playTap()
                    held.indices.forEach { held[it] = false }
                    drawsLeft--
                    if (drawsLeft <= 0) session.finishGame("Poker run complete!", won = session.score >= 120)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color(0xFF070911))
            ) { Text("DRAW REPLACEMENT", fontWeight = FontWeight.ExtraBold) }
        }
        return
    }

    if (game.id in listOf("solitaire", "spider_solitaire", "freecell")) {
        val piles = remember(runId) { mutableStateListOf(*Array(12) { Random.nextInt(13) to Random.nextInt(4) }) }
        var cleared by remember(runId) { mutableIntStateOf(0) }
        Column(Modifier.fillMaxSize().background(Color(0xFF0A1D1B)).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Tap cards matching color or ±1 rank!", color = NeonEmerald, style = MaterialTheme.typography.titleMedium)
            Text("Foundation top: ${cardLabel(current.first, current.second)}  •  Cleared: $cleared", color = NeonAmber, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                PlayingCardView(current.first, current.second, held = true)
            }
            Spacer(Modifier.height(16.dp))
            for (r in 0..2) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (c in 0..3) {
                        val idx = r * 4 + c
                        val card = piles[idx]
                        PlayingCardView(card.first, card.second) {
                            val diff = kotlin.math.abs(card.first - current.first)
                            if (diff <= 1 || diff == 12 || card.second == current.second) {
                                current = card
                                piles[idx] = draw()
                                cleared++; session.addScore(25); session.soundEngine.playCombo()
                                if (cleared >= 18) session.finishGame("Cleared the deck run!", won = true)
                            } else session.soundEngine.playFail()
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { current = draw(); session.soundEngine.playCard() }, Modifier.fillMaxWidth().height(48.dp)) {
                Text("DRAW STOCK CARD", color = NeonCyan)
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("STREAK: $streak  •  ROUND ${rounds + 1}/12", color = NeonAmber, style = MaterialTheme.typography.titleMedium)
        Text(msg, color = NeonCyan, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            PlayingCardView(current.first, current.second)
            PlayingCardView(rival.first, rival.second)
        }
        Spacer(Modifier.height(28.dp))
        if (game.id == "high_low") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = {
                    val next = draw()
                    val ok = next.first >= current.first
                    current = next; rounds++
                    if (ok) { streak++; session.addScore(20 + streak * 5); msg = "Correct! Higher!"; session.soundEngine.playCombo() }
                    else { streak = 0; msg = "Missed! It was lower."; session.soundEngine.playFail() }
                    if (rounds >= 12) session.finishGame("Final streak score: ${session.score}", won = session.score >= 120)
                }, Modifier.weight(1f).height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = Color(0xFF070911))) { Text("HIGHER ▲", fontWeight = FontWeight.Bold) }
                Button(onClick = {
                    val next = draw()
                    val ok = next.first <= current.first
                    current = next; rounds++
                    if (ok) { streak++; session.addScore(20 + streak * 5); msg = "Correct! Lower!"; session.soundEngine.playCombo() }
                    else { streak = 0; msg = "Missed! It was higher."; session.soundEngine.playFail() }
                    if (rounds >= 12) session.finishGame("Final streak score: ${session.score}", won = session.score >= 120)
                }, Modifier.weight(1f).height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = NeonCoral)) { Text("LOWER ▼", fontWeight = FontWeight.Bold) }
            }
        } else {
            Button(
                onClick = {
                    val c1 = draw(); val c2 = draw()
                    current = c1; rival = c2; rounds++
                    if (c1.first >= c2.first) {
                        streak++; session.addScore(30 + streak * 5); msg = "You won the hand!"; session.soundEngine.playCombo()
                    } else { streak = 0; msg = "Rival took the pot!"; session.soundEngine.playFail() }
                    if (rounds >= 12) session.finishGame("Card duel complete!", won = session.score >= 150)
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = game.primaryColor, contentColor = Color(0xFF070911))
            ) { Text(if (game.id == "snap_match") "SNAP / DEAL" else "PLAY CARD", fontWeight = FontWeight.ExtraBold) }
        }
    }
}

// ==================== 3. WHACK-A-MOLE ====================
@Composable
fun WhackAMoleGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    var activeHole by remember(runId) { mutableIntStateOf(Random.nextInt(9)) }
    var isGold by remember(runId) { mutableStateOf(false) }
    var isBomb by remember(runId) { mutableStateOf(false) }
    var timeLeft by remember(runId) { mutableIntStateOf(30) }

    LaunchedEffect(runId, isPaused) {
        var ms = 0
        while (!isPaused && timeLeft > 0) {
            delay(100L)
            ms += 100
            if (ms % 1000 == 0) timeLeft--
            if (ms % (750 / session.difficulty.speedMultiplier).toInt().coerceAtLeast(380) == 0) {
                activeHole = Random.nextInt(9)
                isBomb = Random.nextFloat() < 0.2f
                isGold = !isBomb && Random.nextFloat() < 0.25f
            }
        }
        if (timeLeft <= 0) session.finishGame("Time's up! Moles whacked!", won = session.score >= 100)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("TIME: ${timeLeft}s", style = MaterialTheme.typography.displaySmall, color = NeonAmber)
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (r in 0..2) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val active = idx == activeHole
                        Surface(
                            onClick = {
                                if (active) {
                                    if (isBomb) {
                                        session.finishGame("Whacked a bomb!")
                                    } else {
                                        session.addScore(if (isGold) 40 else 15)
                                        session.soundEngine.playCombo()
                                        session.soundEngine.vibrateLight()
                                        activeHole = Random.nextInt(9)
                                        isBomb = false; isGold = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = CircleShape,
                            color = when {
                                active && isBomb -> NeonCoral
                                active && isGold -> NeonAmber
                                active -> NeonCyan
                                else -> SlateCard
                            },
                            border = BorderStroke(2.dp, SlateBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    if (active && isBomb) "BOMB" else if (active && isGold) "GOLD" else if (active) "HIT!" else "",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF070911)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 4. SIMON SAYS ====================
@Composable
fun SimonSaysGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val pads = listOf(NeonCyan, NeonPink, NeonAmber, NeonEmerald)
    val sequence = remember(runId) { mutableStateListOf(Random.nextInt(4)) }
    var userStep by remember(runId) { mutableIntStateOf(0) }
    var litPad by remember(runId) { mutableIntStateOf(-1) }
    var showing by remember(runId) { mutableStateOf(true) }

    LaunchedEffect(runId, sequence.size, showing) {
        if (showing) {
            delay(450L)
            for (p in sequence) {
                litPad = p; session.soundEngine.playTap()
                delay(420L)
                litPad = -1
                delay(180L)
            }
            showing = false
        }
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(if (showing) "WATCH SEQUENCE..." else "REPEAT (${userStep}/${sequence.size})", style = MaterialTheme.typography.headlineMedium, color = NeonCyan)
        Spacer(Modifier.height(22.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for (r in 0..1) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    for (c in 0..1) {
                        val idx = r * 2 + c
                        val lit = litPad == idx
                        Surface(
                            onClick = {
                                if (showing) return@Surface
                                session.soundEngine.playTap()
                                if (idx == sequence[userStep]) {
                                    userStep++
                                    if (userStep >= sequence.size) {
                                        session.addScore(sequence.size * 25)
                                        session.setLevel(sequence.size)
                                        session.soundEngine.playCombo()
                                        sequence.add(Random.nextInt(4))
                                        userStep = 0; showing = true
                                    }
                                } else {
                                    session.finishGame("Reached sequence length ${sequence.size}!")
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            shape = RoundedCornerShape(26.dp),
                            color = if (lit) Color.White else pads[idx].copy(alpha = 0.65f),
                            border = BorderStroke(3.dp, pads[idx])
                        ) {}
                    }
                }
            }
        }
    }
}

// ==================== 5. ROCK PAPER SCISSORS ====================
@Composable
fun RpsGame(game: GameDefinition, session: GameSessionController, isPaused: Boolean, runId: Int) {
    val opts = listOf("ROCK", "PAPER", "SCISSORS")
    var rounds by remember(runId) { mutableIntStateOf(0) }
    var wins by remember(runId) { mutableIntStateOf(0) }
    var status by remember(runId) { mutableStateOf("Pick your move!") }

    fun play(pick: Int) {
        val ai = Random.nextInt(3)
        rounds++
        val outcome = (pick - ai + 3) % 3
        when (outcome) {
            1 -> { wins++; session.addScore(40); status = "You WIN! (${opts[pick]} beats ${opts[ai]})"; session.soundEngine.playCombo() }
            0 -> { session.addScore(10); status = "DRAW! Both picked ${opts[pick]}"; session.soundEngine.playTap() }
            else -> { status = "AI WINS! (${opts[ai]} beats ${opts[pick]})"; session.soundEngine.playFail() }
        }
        if (rounds >= 7) session.finishGame("Won $wins / 7 rounds!", won = wins >= 4)
    }

    Column(Modifier.fillMaxSize().background(MidnightBase).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("ROUND $rounds / 7  •  WINS: $wins", color = NeonAmber, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(14.dp))
        Text(status, color = NeonCyan, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(34.dp))
        opts.forEachIndexed { idx, label ->
            Button(
                onClick = { play(idx) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp).height(60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = listOf(NeonCyan, NeonPurple, NeonPink)[idx], contentColor = Color(0xFF070911))
            ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
        }
    }
}
