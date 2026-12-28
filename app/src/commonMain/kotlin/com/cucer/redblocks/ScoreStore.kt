package com.cucer.redblocks

import androidx.compose.runtime.Composable

/** Where the best score lives between two openings of the app. */
interface ScoreStore {
    var best: Int
}

/** Forgets everything when it goes. For tests and previews. */
class InMemoryScoreStore(override var best: Int = 0) : ScoreStore

/** The name the score is kept under, the same on every platform. */
internal const val BEST_KEY = "best"

/** The device's own small storage. Nothing leaves the device. */
@Composable
expect fun rememberScoreStore(): ScoreStore
