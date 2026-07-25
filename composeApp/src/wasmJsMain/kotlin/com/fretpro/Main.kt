package com.fretpro

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.fretpro.ui.FretProApp

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        FretProApp()
    }
}
