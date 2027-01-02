package com.cucer.redblocks

import androidx.compose.runtime.Composable
import platform.Foundation.NSUserDefaults

/** Keeps the best score in the app's own settings on the iPhone. */
private object DefaultsStore : ScoreStore {
    private val file = NSUserDefaults.standardUserDefaults

    override var best: Int
        get() = file.integerForKey(BEST_KEY).toInt()
        set(value) = file.setInteger(value.toLong(), BEST_KEY)
}

/** The iOS answer to the promise made in the shared code. */
@Composable
actual fun rememberScoreStore(): ScoreStore = DefaultsStore
