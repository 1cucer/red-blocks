package com.cucer.redblocks

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Keeps the best score in a small private file of the app. Android removes it with the app. */
private class PreferencesStore(context: Context) : ScoreStore {
    private val file = context.applicationContext.getSharedPreferences("red-blocks", Context.MODE_PRIVATE)

    override var best: Int
        get() = file.getInt(BEST_KEY, 0)
        set(value) = file.edit().putInt(BEST_KEY, value).apply()
}

/** The Android answer to the promise made in the shared code. Built once for each screen, not for each frame. */
@Composable
actual fun rememberScoreStore(): ScoreStore {
    val context = LocalContext.current
    return remember(context) { PreferencesStore(context) }
}
