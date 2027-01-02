package com.cucer.redblocks

import androidx.compose.runtime.Composable
import java.util.prefs.Preferences

/** Keeps the best score in the settings of the computer's user. */
private object PreferencesStore : ScoreStore {
    private val file = Preferences.userRoot().node("com/cucer/redblocks")

    override var best: Int
        get() = file.getInt(BEST_KEY, 0)
        set(value) = file.putInt(BEST_KEY, value)
}

/** The desktop answer to the promise made in the shared code. */
@Composable
actual fun rememberScoreStore(): ScoreStore = PreferencesStore
