package com.cucer.redblocks

import androidx.compose.runtime.Composable
import platform.Foundation.NSUserDefaults

private object DefaultsStore : ScoreStore {
    private val file = NSUserDefaults.standardUserDefaults

    override var best: Int
        get() = file.integerForKey(BEST_KEY).toInt()
        set(value) = file.setInteger(value.toLong(), BEST_KEY)
}

@Composable
actual fun rememberScoreStore(): ScoreStore = DefaultsStore
