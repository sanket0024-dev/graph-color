package com.primeacis.citycolor.ui

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primeacis.citycolor.ads.UnityAdsManager
import com.primeacis.citycolor.data.HighScoreManager
import com.primeacis.citycolor.data.ThemeManager
import com.primeacis.citycolor.game.ChromaticSolver
import com.primeacis.citycolor.game.CityColorGameState
import com.primeacis.citycolor.game.CityMapGenerator
import com.primeacis.citycolor.game.Level
import com.primeacis.citycolor.game.Point
import com.primeacis.citycolor.game.Region
import com.primeacis.citycolor.theme.GameTheme
import com.primeacis.citycolor.theme.LocalGameTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

private fun newGameState(level: Level): CityColorGameState {
    val map = level.buildMap()
    return CityColorGameState(level, map, colorCount = ChromaticSolver.chromaticNumber(map.adjacency))
}

@Composable
fun GameScreen(level: Level, onHome: () -> Unit, onNextLevel: (() -> Unit)?) {
    val theme = LocalGameTheme.current
    val activity = LocalContext.current as? Activity
    val haptics = LocalHapticFeedback.current

    // gameState is plain Kotlin (mirrored 1:1 in simulate.py via the JSON
    // CityMapGeneratorTest exports — see PLAN.md §4), so mutating its
    // internal IntArray doesn't trigger recomposition on its own.
    // displayColors is a Compose-observable mirror, kept in sync via
    // syncDisplay() after every mutation; the board only ever reads
    // displayColors, never gameState.colorOf directly (Pipe Rush hit this
    // exact bug first — see its PLAN.md §4).
    var gameState by remember(level) { mutableStateOf(newGameState(level)) }
    val displayColors = remember(level) { mutableStateListOf(*gameState.colorOf.toTypedArray()) }
    // Same mirror pattern for the on-screen numbers (0 = uncolored, no number shown).
    val displayLabels = remember(level) { mutableStateListOf(*gameState.labels().toTypedArray()) }
    val showNumbers = remember { ThemeManager.getNumbersEnabled() }
    var moves by remember(level) { mutableIntStateOf(0) }
    var bestMoves by remember(level) { mutableStateOf(HighScoreManager.bestMoves(level.scoreKey)) }
    var startTimeMillis by remember(level) { mutableStateOf(System.currentTimeMillis()) }
    var elapsedMillis by remember(level) { mutableLongStateOf(0L) }
    var bestTimeMillis by remember(level) { mutableStateOf(HighScoreManager.bestTimeMillis(level.scoreKey)) }
    var won by remember(level) { mutableStateOf(false) }
    var boardSizePx by remember { mutableIntStateOf(0) }

    LaunchedEffect(startTimeMillis, won) {
        while (!won) {
            elapsedMillis = System.currentTimeMillis() - startTimeMillis
            delay(200)
        }
    }

    fun syncDisplay() {
        val labels = gameState.labels()
        for (i in gameState.colorOf.indices) {
            displayColors[i] = gameState.colorOf[i]
            displayLabels[i] = labels[i]
        }
        moves = gameState.moves
    }

    fun resetRound() {
        gameState = newGameState(level)
        syncDisplay()
        startTimeMillis = System.currentTimeMillis()
        elapsedMillis = 0L
        won = false
    }

    fun scale() = if (boardSizePx == 0) 0f else boardSizePx.toFloat() / CityMapGenerator.SIZE

    fun regionAt(offset: Offset): Int? {
        val s = scale()
        if (s <= 0f) return null
        val mapPoint = Point(offset.x / s, offset.y / s)
        return gameState.map.regions.firstOrNull { pointInPolygon(it.polygon, mapPoint) }?.id
    }

    fun onWin() {
        won = true
        SoundManager.playWin()
        elapsedMillis = System.currentTimeMillis() - startTimeMillis
        HighScoreManager.reportMoves(level.scoreKey, gameState.moves)
        bestMoves = HighScoreManager.bestMoves(level.scoreKey)
        HighScoreManager.reportTimeMillis(level.scoreKey, elapsedMillis)
        bestTimeMillis = HighScoreManager.bestTimeMillis(level.scoreKey)
    }

    fun handleTap(regionId: Int) {
        if (won) return
        val didWin = gameState.tapRegion(regionId)
        syncDisplay()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        SoundManager.playTap()
        if (didWin) onWin()
    }

    fun handleHint() {
        if (won) return
        val didWin = gameState.applyHint()
        syncDisplay()
        if (didWin) onWin()
    }

    fun handleUndo() {
        if (gameState.undo()) {
            syncDisplay()
            SoundManager.playTap()
        }
    }

    val canUndo = !won && displayLabels.any { it > 0 }

    // "Find conflicts": highlights every district currently clashing with a
    // same-colored neighbor with a soft pulsing glow — user-requested aid for
    // spotting a clash by eye once many districts are colored. conflictPulse
    // is an animated 0f..1f intensity (eased, not a hard on/off flash) so the
    // district's real color stays visible underneath a gentle accent-tinted
    // glow + breathing border, rather than being blanked out each blink.
    // checkRun is an incrementing trigger key: changing it restarts the
    // LaunchedEffect below cleanly (Compose cancels the in-flight coroutine
    // and starts a fresh one), so mashing the button mid-pulse just restarts
    // it rather than stacking animations.
    var blinkingRegions by remember(level) { mutableStateOf<Set<Int>>(emptySet()) }
    val conflictPulse = remember(level) { Animatable(0f) }
    var checkRun by remember(level) { mutableIntStateOf(0) }
    var showNoConflicts by remember(level) { mutableStateOf(false) }
    var noConflictsRun by remember(level) { mutableIntStateOf(0) }

    fun handleCheckConflicts() {
        val conflicts = gameState.conflictingRegions()
        if (conflicts.isEmpty()) {
            noConflictsRun++
            return
        }
        blinkingRegions = conflicts
        checkRun++
    }

    LaunchedEffect(checkRun) {
        if (checkRun == 0) return@LaunchedEffect
        repeat(3) {
            conflictPulse.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            conflictPulse.animateTo(0.15f, tween(380, easing = FastOutSlowInEasing))
        }
        conflictPulse.animateTo(0f, tween(250))
        blinkingRegions = emptySet()
    }

    LaunchedEffect(noConflictsRun) {
        if (noConflictsRun == 0) return@LaunchedEffect
        showNoConflicts = true
        delay(1200)
        showNoConflicts = false
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onHome, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textPrimary)
                }
                Text(
                    text = "${level.id}. ${level.title}",
                    color = theme.textPrimary,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                )
                IconButton(onClick = { handleUndo() }, enabled = canUndo, modifier = Modifier.size(40.dp)) {
                    Text(
                        text = "↶",
                        fontSize = 22.sp,
                        color = if (canUndo) theme.textPrimary else theme.textSecondary.copy(alpha = 0.4f)
                    )
                }
                IconButton(onClick = { resetRound() }, modifier = Modifier.size(40.dp)) {
                    Text(text = "↺", fontSize = 22.sp, color = theme.textSecondary)
                }
                IconButton(onClick = { handleCheckConflicts() }, enabled = !won, modifier = Modifier.size(40.dp)) {
                    Text(text = "⚠️", fontSize = 18.sp)
                }
                IconButton(onClick = { handleHint() }, enabled = !won, modifier = Modifier.size(40.dp)) {
                    Text(text = "💡", fontSize = 20.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(label = "Colors", value = "${gameState.colorCount}", theme = theme)
                StatChip(label = "Moves", value = "$moves", theme = theme)
                StatChip(label = "Time", value = formatElapsedTime(elapsedMillis), theme = theme)
                if (showNoConflicts) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.surface)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(text = "No conflicts", color = theme.accent, fontSize = 15.sp)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 24.dp, bottom = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .onSizeChanged { boardSizePx = it.width }
                    .pointerInput(level) {
                        detectTapGestures { offset ->
                            regionAt(offset)?.let { handleTap(it) }
                        }
                    }
            ) {
                CityBoard(
                    regions = gameState.map.regions,
                    colors = displayColors,
                    labels = displayLabels,
                    showNumbers = showNumbers,
                    conflictRegions = blinkingRegions,
                    conflictPulse = conflictPulse.value,
                    scale = scale(),
                    theme = theme
                )
            }
        }

        if (won) {
            WinOverlay(
                moves = moves,
                bestMoves = bestMoves,
                elapsedMillis = elapsedMillis,
                bestTimeMillis = bestTimeMillis,
                theme = theme,
                showNextLevel = onNextLevel != null,
                onPlayAgain = { resetRound() },
                onNextLevel = onNextLevel,
                onHome = {
                    if (activity != null) {
                        UnityAdsManager.showInterstitial(activity, onDismissed = onHome)
                    } else {
                        onHome()
                    }
                }
            )
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, theme: GameTheme) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(theme.surface)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text = "$label: $value", color = theme.textSecondary, fontSize = 15.sp)
    }
}

@Composable
private fun CityBoard(
    regions: List<Region>,
    colors: List<Int>,
    labels: List<Int>,
    showNumbers: Boolean,
    conflictRegions: Set<Int>,
    conflictPulse: Float,
    scale: Float,
    theme: GameTheme
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (scale <= 0f) return@Canvas
        val labelPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
        regions.forEach { region ->
            if (region.polygon.size < 3) return@forEach
            val path = Path().apply {
                region.polygon.forEachIndexed { idx, p ->
                    val offset = Offset(p.x * scale, p.y * scale)
                    if (idx == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                }
                close()
            }
            val colorIndex = colors.getOrElse(region.id) { -1 }
            val fill = if (colorIndex >= 0) theme.regionPalette[colorIndex % theme.regionPalette.size] else theme.regionUncolored
            drawPath(path, color = fill)
            // "Find conflicts": a clashing district keeps its real color underneath
            // and gets a pulsing glow + breathing border, alpha/width riding
            // conflictPulse (0f..1f, eased) for a smooth pulse rather than a hard
            // flash. The glow color is chosen by contrast against the district's
            // own fill (not the theme's accent) — accent happens to equal
            // regionPalette[0] in every theme, so an accent-tinted glow on an
            // accent-colored district was invisible; a luminance-based black/white
            // glow is always visible no matter which color the district has.
            val isConflicting = region.id in conflictRegions
            if (isConflicting) {
                val glow = if (fill.luminance() > 0.5f) Color.Black else Color.White
                drawPath(path, color = glow.copy(alpha = 0.2f + 0.45f * conflictPulse))
                drawPath(
                    path,
                    color = glow.copy(alpha = 0.7f + 0.3f * conflictPulse),
                    style = Stroke(width = 4f + 5f * conflictPulse)
                )
            } else {
                drawPath(path, color = theme.regionBorder, style = Stroke(width = 4f))
            }

            val label = labels.getOrElse(region.id) { 0 }
            if (showNumbers && label > 0) {
                // Size the number to the district: text height ~ 80% of its equivalent-circle radius,
                // capped so big districts don't get giant digits, and skipped when too small to read.
                val radiusPx = sqrt(polygonArea(region.polygon).toDouble() / PI).toFloat() * scale
                val textSizePx = (radiusPx * 0.8f).coerceAtMost(48f)
                if (textSizePx >= MIN_LABEL_TEXT_PX) {
                    labelPaint.textSize = textSizePx
                    labelPaint.color = if (fill.luminance() > 0.5f) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    val baselineY = region.centroid.y * scale - (labelPaint.descent() + labelPaint.ascent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText(label.toString(), region.centroid.x * scale, baselineY, labelPaint)
                }
            }
        }
    }
}

private const val MIN_LABEL_TEXT_PX = 16f

/** Shoelace-formula area of a simple polygon, in map units squared. */
private fun polygonArea(polygon: List<Point>): Float {
    var twiceArea = 0f
    for (i in polygon.indices) {
        val a = polygon[i]
        val b = polygon[(i + 1) % polygon.size]
        twiceArea += a.x * b.y - b.x * a.y
    }
    return abs(twiceArea) / 2f
}

private fun pointInPolygon(polygon: List<Point>, point: Point): Boolean {
    var inside = false
    var j = polygon.size - 1
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        if ((yi > point.y) != (yj > point.y) &&
            point.x < (xj - xi) * (point.y - yi) / (yj - yi) + xi
        ) {
            inside = !inside
        }
        j = i
    }
    return inside
}

@Composable
private fun WinOverlay(
    moves: Int,
    bestMoves: Int?,
    elapsedMillis: Long,
    bestTimeMillis: Long?,
    theme: GameTheme,
    showNextLevel: Boolean,
    onPlayAgain: () -> Unit,
    onNextLevel: (() -> Unit)?,
    onHome: () -> Unit
) {
    val isNewBestMoves = bestMoves != null && moves <= bestMoves
    val isNewBestTime = bestTimeMillis != null && elapsedMillis <= bestTimeMillis
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(theme.surface).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "City solved!", color = theme.textPrimary, fontSize = 22.sp)
            Spacer(Modifier.height(8.dp))
            Text(text = "Moves: $moves", color = theme.textSecondary, fontSize = 16.sp)
            Text(
                text = if (isNewBestMoves) "New best!" else if (bestMoves != null) "Best: $bestMoves" else "",
                color = theme.accent,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(text = "Time: ${formatElapsedTime(elapsedMillis)}", color = theme.textSecondary, fontSize = 16.sp)
            Text(
                text = if (isNewBestTime) "New best!" else if (bestTimeMillis != null) "Best: ${formatElapsedTime(bestTimeMillis)}" else "",
                color = theme.accent,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            if (showNextLevel && onNextLevel != null) {
                Button(onClick = onNextLevel, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                    Text("Next Level")
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(onClick = onPlayAgain, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                Text("Play Again")
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = onHome, colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                Text("Home")
            }
        }
    }
}
