package com.cucer.redblocks.game

import kotlin.random.Random
import kotlin.system.measureNanoTime

/**
 * Measures the two things a player can feel: the cost of one quiet frame, and
 * the cost of a whole game. Run it with `./gradlew :game:benchmark`.
 *
 * It only prints. A time limit inside a test would fail on a busy computer and
 * say nothing about the code.
 */
fun main() {
    report("One frame with a falling piece", rounds = 2_000_000) {
        val game = Game(seed = 1)
        // Pausing never happens here, and one millisecond is too short to finish a
        // fall quickly, so this is the work the game does while nothing moves.
        repeat(2_000_000) { game.tick(if (it % 2 == 0) 1 else 0) }
        game.state.score
    }
    report("One move in a full game", rounds = 200 * MOVES) {
        (0L until 200L).sumOf { seed -> playRandomly(seed).score }
    }
}

/** Moves in one measured game. */
private const val MOVES = 1_500

/** Plays without a plan, but always the same way for the same [seed], so two versions of the code do equal work. */
private fun playRandomly(seed: Long): GameState {
    val hand = Random(seed)
    var game = Game(seed)
    repeat(MOVES) {
        when (hand.nextInt(6)) {
            0 -> game.left()
            1 -> game.right()
            2 -> game.turn()
            3 -> game.softDrop()
            4 -> game.hardDrop()
            else -> game.tick(16)
        }
        game.state.ghost
        if (game.state.phase == Phase.Over) game = Game(seed + it)
    }
    return game.state
}

/** Repeats the work until the machine is warm and prints the best of the last runs. */
private fun report(name: String, rounds: Int, work: () -> Int) {
    var sink = 0
    repeat(5) { sink += work() }
    val best = (1..7).minOf { measureNanoTime { sink += work() } }
    println("$name: ${best / rounds} ns  (check $sink)")
}
