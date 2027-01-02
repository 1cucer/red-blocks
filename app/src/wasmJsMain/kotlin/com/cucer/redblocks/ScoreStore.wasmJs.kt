@file:OptIn(ExperimentalWasmJsInterop::class)

package com.cucer.redblocks

import androidx.compose.runtime.Composable

// A browser may refuse storage, for example in a private window. The game then plays on without it.
private fun read(key: String): String? =
    js("{ try { return localStorage.getItem('red-blocks.' + key); } catch (e) { return null; } }")

// The same care when saving: a full or forbidden storage must not stop the game.
private fun write(key: String, value: String): Unit =
    js("{ try { localStorage.setItem('red-blocks.' + key, value); } catch (e) {} }")

/** Keeps the best score in the browser. It is only text there, so anything that is not a number counts as 0. */
private object BrowserStore : ScoreStore {
    override var best: Int
        get() = read(BEST_KEY)?.toIntOrNull() ?: 0
        set(value) = write(BEST_KEY, value.toString())
}

/** The browser's answer to the promise made in the shared code. */
@Composable
actual fun rememberScoreStore(): ScoreStore = BrowserStore
