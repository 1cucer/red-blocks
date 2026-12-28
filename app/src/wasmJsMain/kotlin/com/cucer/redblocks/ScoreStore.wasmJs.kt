@file:OptIn(ExperimentalWasmJsInterop::class)

package com.cucer.redblocks

import androidx.compose.runtime.Composable

// A browser may refuse storage, for example in a private window. The game then plays on without it.
private fun read(key: String): String? =
    js("{ try { return localStorage.getItem('red-blocks.' + key); } catch (e) { return null; } }")

private fun write(key: String, value: String): Unit =
    js("{ try { localStorage.setItem('red-blocks.' + key, value); } catch (e) {} }")

private object BrowserStore : ScoreStore {
    override var best: Int
        get() = read(BEST_KEY)?.toIntOrNull() ?: 0
        set(value) = write(BEST_KEY, value.toString())
}

@Composable
actual fun rememberScoreStore(): ScoreStore = BrowserStore
