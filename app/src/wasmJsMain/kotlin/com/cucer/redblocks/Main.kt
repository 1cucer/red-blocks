package com.cucer.redblocks

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

/** The door in the browser: fills the element called "app" in index.html with the shared game. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() = ComposeViewport(viewportContainerId = "app") { App() }
