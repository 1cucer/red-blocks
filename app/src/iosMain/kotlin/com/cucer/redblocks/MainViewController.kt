package com.cucer.redblocks

import androidx.compose.ui.window.ComposeUIViewController

/** The door on iPhone: wraps the shared game in the kind of screen that iOS can show. */
@Suppress("FunctionName", "unused") // Called from Swift.
fun MainViewController() = ComposeUIViewController { App() }
