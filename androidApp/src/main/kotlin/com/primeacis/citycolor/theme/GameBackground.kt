package com.primeacis.citycolor.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val ORBS = listOf(
    Triple(0.15f, 0.2f, 1), Triple(0.8f, 0.15f, 2), Triple(0.5f, 0.6f, 1),
    Triple(0.1f, 0.75f, 2), Triple(0.9f, 0.5f, 1), Triple(0.4f, 0.35f, 3)
)

private data class Star(val x: Float, val y: Float, val radius: Float, val phase: Float)

/** Wraps every screen: solid fill, slow floating orbs, and twinkling stars on starry themes (ported from pipe-rush). */
@Composable
fun GameBackground(content: @Composable () -> Unit) {
    val theme = LocalGameTheme.current
    val stars = remember {
        List(120) { Star(Random.nextFloat(), Random.nextFloat(), 0.5f + Random.nextFloat() * 1.5f, Random.nextFloat() * 6.28f) }
    }
    // Whole-number speeds so every orbit closes cleanly when the 28s loop restarts.
    val t by rememberInfiniteTransition(label = "background").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(28_000, easing = LinearEasing)),
        label = "t"
    )

    Box(modifier = Modifier.fillMaxSize().background(theme.background)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.28f
            ORBS.forEachIndexed { i, (x, y, speed) ->
                drawCircle(
                    color = theme.orbColors[i % theme.orbColors.size].copy(alpha = 0.07f),
                    radius = radius,
                    center = Offset(
                        size.width * x + sin(t * speed + i) * size.width * 0.08f,
                        size.height * y + cos(t * speed + i) * size.height * 0.06f
                    )
                )
            }
            if (theme.isStarry) {
                stars.forEach { star ->
                    val alpha = 0.3f + 0.7f * ((sin(t * 6 + star.phase) + 1f) / 2f)
                    drawCircle(Color.White.copy(alpha = alpha), star.radius * density, Offset(size.width * star.x, size.height * star.y))
                }
            }
        }
        content()
    }
}
