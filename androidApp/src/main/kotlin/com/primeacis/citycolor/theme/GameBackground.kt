package com.primeacis.citycolor.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Wraps every screen — solid background fill, room for a per-theme animated canvas later. */
@Composable
fun GameBackground(content: @Composable () -> Unit) {
    val theme = LocalGameTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background)
    ) {
        content()
    }
}
