package com.example.games

import androidx.compose.runtime.Composable
import com.example.data.GameDefinition
import com.example.games.engines.AdventureActionGame
import com.example.games.engines.AimTrainerGame
import com.example.games.engines.ArcheryGame
import com.example.games.engines.BasketballHoopsGame
import com.example.games.engines.BattleshipGame
import com.example.games.engines.BlackjackGame
import com.example.games.engines.BlockPuzzleGame
import com.example.games.engines.BowlingGame
import com.example.games.engines.BubbleShooterGame
import com.example.games.engines.CardArenaGame
import com.example.games.engines.CatchFallingGame
import com.example.games.engines.CheckersGame
import com.example.games.engines.ChessMiniGame
import com.example.games.engines.ColorRushGame
import com.example.games.engines.ConnectFourGame
import com.example.games.engines.CricketGame
import com.example.games.engines.CrosswordMiniGame
import com.example.games.engines.DoodleJumpGame
import com.example.games.engines.FlyerGame
import com.example.games.engines.FootballPenaltyGame
import com.example.games.engines.FruitSlicerGame
import com.example.games.engines.Game2048
import com.example.games.engines.LaneRacerGame
import com.example.games.engines.LightsOutGame
import com.example.games.engines.LudoGame
import com.example.games.engines.MazeGridGame
import com.example.games.engines.MemoryMatchGame
import com.example.games.engines.MinesweeperGame
import com.example.games.engines.MonsterTruckGame
import com.example.games.engines.NonogramGame
import com.example.games.engines.PaddleBallGame
import com.example.games.engines.ParkingMasterGame
import com.example.games.engines.PianoTilesGame
import com.example.games.engines.PinballGame
import com.example.games.engines.PipeConnectGame
import com.example.games.engines.PoolGolfGame
import com.example.games.engines.QuizChallengeGame
import com.example.games.engines.ReactionTimerGame
import com.example.games.engines.RpsGame
import com.example.games.engines.RunnerPlatformerGame
import com.example.games.engines.SimonSaysGame
import com.example.games.engines.SlidingJigsawGame
import com.example.games.engines.SnakeGame
import com.example.games.engines.SpaceShooterGame
import com.example.games.engines.StackTowerGame
import com.example.games.engines.StrategyGridComboGame
import com.example.games.engines.SudokuGame
import com.example.games.engines.SwipeArrowsGame
import com.example.games.engines.TapSprintGame
import com.example.games.engines.TicTacToeGame
import com.example.games.engines.TimingLockGame
import com.example.games.engines.TimingZoneRacerGame
import com.example.games.engines.TowerDefenseGame
import com.example.games.engines.TypingTurboGame
import com.example.games.engines.UnblockMeGame
import com.example.games.engines.VisualScanGridGame
import com.example.games.engines.WhackAMoleGame
import com.example.games.engines.WordSearchGame
import com.example.ui.components.GameSessionController

@Composable
fun PlayableGameScreen(
    game: GameDefinition,
    session: GameSessionController,
    isPaused: Boolean,
    runId: Int
) {
    when (game.id) {
        // Puzzle (12)
        "sudoku" -> SudokuGame(game, session, isPaused, runId)
        "game_2048" -> Game2048(game, session, isPaused, runId)
        "word_search" -> WordSearchGame(game, session, isPaused, runId)
        "crossword" -> CrosswordMiniGame(game, session, isPaused, runId)
        "memory_match" -> MemoryMatchGame(game, session, isPaused, runId)
        "block_puzzle" -> BlockPuzzleGame(game, session, isPaused, runId)
        "jigsaw_puzzle" -> SlidingJigsawGame(game, session, isPaused, runId)
        "unblock_me" -> UnblockMeGame(game, session, isPaused, runId)
        "number_puzzle", "brain_test" -> QuizChallengeGame(game, session, isPaused, runId)
        "lights_out" -> LightsOutGame(game, session, isPaused, runId)
        "nonogram" -> NonogramGame(game, session, isPaused, runId)

        // Arcade (12)
        "flappy_bird" -> FlyerGame(game, session, isPaused, runId)
        "snake" -> SnakeGame(game, session, isPaused, runId)
        "space_shooter", "asteroid_dodge", "invader_defense" -> SpaceShooterGame(game, session, isPaused, runId)
        "brick_breaker" -> PaddleBallGame(game, session, isPaused, runId)
        "bubble_shooter" -> BubbleShooterGame(game, session, isPaused, runId)
        "fruit_slicer" -> FruitSlicerGame(game, session, isPaused, runId)
        "stack_tower" -> StackTowerGame(game, session, isPaused, runId)
        "endless_runner" -> RunnerPlatformerGame(game, session, isPaused, runId)
        "pinball" -> PinballGame(game, session, isPaused, runId)
        "doodle_jump" -> DoodleJumpGame(game, session, isPaused, runId)

        // Racing (10)
        "car_racing", "bike_racing", "traffic_racer", "highway_racer", "formula_racing", "kart_racing" ->
            LaneRacerGame(game, session, isPaused, runId)
        "drift_challenge", "speed_challenge" -> TimingZoneRacerGame(game, session, isPaused, runId)
        "parking_master" -> ParkingMasterGame(game, session, isPaused, runId)
        "monster_truck" -> MonsterTruckGame(game, session, isPaused, runId)

        // Sports (10)
        "cricket" -> CricketGame(game, session, isPaused, runId)
        "football" -> FootballPenaltyGame(game, session, isPaused, runId)
        "basketball" -> BasketballHoopsGame(game, session, isPaused, runId)
        "tennis", "table_tennis", "badminton" -> PaddleBallGame(game, session, isPaused, runId)
        "bowling" -> BowlingGame(game, session, isPaused, runId)
        "pool", "golf" -> PoolGolfGame(game, session, isPaused, runId)
        "archery" -> ArcheryGame(game, session, isPaused, runId)

        // Casual (12)
        "tic_tac_toe" -> TicTacToeGame(game, session, isPaused, runId)
        "rps" -> RpsGame(game, session, isPaused, runId)
        "chess" -> ChessMiniGame(game, session, isPaused, runId)
        "checkers" -> CheckersGame(game, session, isPaused, runId)
        "ludo" -> LudoGame(game, session, isPaused, runId)
        "solitaire" -> CardArenaGame(game, session, isPaused, runId)
        "minesweeper" -> MinesweeperGame(game, session, isPaused, runId)
        "connect_four" -> ConnectFourGame(game, session, isPaused, runId)
        "dots_and_boxes" -> StrategyGridComboGame(game, session, isPaused, runId)
        "whack_a_mole" -> WhackAMoleGame(game, session, isPaused, runId)
        "simon_says" -> SimonSaysGame(game, session, isPaused, runId)
        "catch_falling" -> CatchFallingGame(game, session, isPaused, runId)

        // Strategy (10)
        "battleship" -> BattleshipGame(game, session, isPaused, runId)
        "reversi", "gomoku", "hex_conquest", "nim", "knight_tour" ->
            StrategyGridComboGame(game, session, isPaused, runId)
        "tower_defense" -> TowerDefenseGame(game, session, isPaused, runId)
        "maze_escape", "sokoban" -> MazeGridGame(game, session, isPaused, runId)
        "pipe_connect" -> PipeConnectGame(game, session, isPaused, runId)

        // Card (10)
        "blackjack" -> BlackjackGame(game, session, isPaused, runId)
        "high_low", "card_war", "spider_solitaire", "freecell", "go_fish", "crazy_eights", "video_poker", "snap_match", "card_counting" ->
            CardArenaGame(game, session, isPaused, runId)

        // Reflex (10)
        "reaction_timer" -> ReactionTimerGame(game, session, isPaused, runId)
        "tap_sprint" -> TapSprintGame(game, session, isPaused, runId)
        "color_rush" -> ColorRushGame(game, session, isPaused, runId)
        "piano_tiles" -> PianoTilesGame(game, session, isPaused, runId)
        "aim_trainer" -> AimTrainerGame(game, session, isPaused, runId)
        "timing_lock" -> TimingLockGame(game, session, isPaused, runId)
        "swipe_arrows", "dual_dodge" -> SwipeArrowsGame(game, session, isPaused, runId)
        "odd_one_out", "flash_number" -> VisualScanGridGame(game, session, isPaused, runId)

        // Platformers (8)
        "sky_hopper", "wall_jumper", "gravity_flip", "bounce_ball", "lava_escape", "rope_swing" ->
            RunnerPlatformerGame(game, session, isPaused, runId)
        "jetpack_dash", "cave_glide" -> FlyerGame(game, session, isPaused, runId)

        // Adventure (8)
        "dungeon_dash" -> MazeGridGame(game, session, isPaused, runId)
        "treasure_dig", "space_mining", "pirate_cannon", "island_hop" ->
            AdventureActionGame(game, session, isPaused, runId)
        "laser_reflect" -> PipeConnectGame(game, session, isPaused, runId)
        "escape_room" -> QuizChallengeGame(game, session, isPaused, runId)
        "meteor_miner" -> AimTrainerGame(game, session, isPaused, runId)

        // Educational (8)
        "math_blitz", "equation_builder", "fraction_match", "world_quiz", "science_trivia", "spelling_bee" ->
            QuizChallengeGame(game, session, isPaused, runId)
        "prime_hunter" -> VisualScanGridGame(game, session, isPaused, runId)
        "typing_turbo" -> TypingTurboGame(game, session, isPaused, runId)

        else -> TapSprintGame(game, session, isPaused, runId)
    }
}
