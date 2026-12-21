package com.primeacis.citycolor.ui

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primeacis.citycolor.R
import com.primeacis.citycolor.ads.UnityAdsManager
import com.primeacis.citycolor.data.Haptic
import com.primeacis.citycolor.data.HighScoreManager
import com.primeacis.citycolor.data.RatingPrompt
import com.primeacis.citycolor.data.ThemeManager
import com.primeacis.citycolor.data.haptic
import com.primeacis.citycolor.game.ChromaticSolver
import com.primeacis.citycolor.game.CityColorGameState
import com.primeacis.citycolor.game.CityMapGenerator
import com.primeacis.citycolor.game.Level
import com.primeacis.citycolor.game.Levels
import com.primeacis.citycolor.game.Point
import com.primeacis.citycolor.game.Region
import com.primeacis.citycolor.theme.GameTheme
import com.primeacis.citycolor.theme.LocalGameTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.random.Random

private fun newGameState(level: Level): CityColorGameState {
    val map = level.buildMap()
    return CityColorGameState(level, map, colorCount = ChromaticSolver.chromaticNumber(map.adjacency))
}

@Composable
fun GameScreen(level: Level, onHome: () -> Unit, onNextLevel: (() -> Unit)?) {
    val theme = LocalGameTheme.current
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    // Android's system-wide "Remove animations" setting; the win celebration gets a static
    // equivalent (instant overlay, no confetti) instead of silently ignoring it.
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }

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
    // Kept through Reset and Play Again, so restarting does not buy more free hints.
    var hintsGiven by remember(level) { mutableIntStateOf(0) }
    var offerAd by remember(level) { mutableStateOf(false) }

    LaunchedEffect(startTimeMillis, won) {
        while (!won) {
            elapsedMillis = System.currentTimeMillis() - startTimeMillis
            delay(200)
        }
    }

    // Rating request on about half the levels, once the win overlay has settled.
    LaunchedEffect(won) {
        if (won && activity != null && RatingPrompt.due(level.id)) {
            delay(1500)
            RatingPrompt.ask(activity)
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
        view.haptic(Haptic.WIN)
        elapsedMillis = System.currentTimeMillis() - startTimeMillis
        HighScoreManager.reportMoves(level.scoreKey, gameState.moves)
        bestMoves = HighScoreManager.bestMoves(level.scoreKey)
        HighScoreManager.reportTimeMillis(level.scoreKey, elapsedMillis)
        bestTimeMillis = HighScoreManager.bestTimeMillis(level.scoreKey)
        if (level.id < 0) HighScoreManager.reportDaily(-level.id)
    }

    // The daily puzzle counts as a late level for ad pacing.
    fun leaveWin(onDone: () -> Unit) {
        val levelIndex = if (level.id < 0) Levels.ALL.lastIndex else level.id - 1
        if (activity != null) UnityAdsManager.afterWin(activity, levelIndex, onDone) else onDone()
    }

    fun handleTap(regionId: Int) {
        if (won) return
        val didWin = gameState.tapRegion(regionId)
        syncDisplay()
        if (!didWin) {
            view.haptic(Haptic.TICK)
            SoundManager.playTap()
        }
        if (didWin) onWin()
    }

    fun giveHint() {
        if (won) return
        hintsGiven++
        val didWin = gameState.applyHint()
        syncDisplay()
        if (!didWin) {
            view.haptic(Haptic.HINT)
            SoundManager.playHint()
        }
        if (didWin) onWin()
    }

    fun handleHint() {
        if (won) return
        if (activity != null && UnityAdsManager.hintNeedsAd(hintsGiven)) offerAd = true else giveHint()
    }

    fun watchAdForHint() {
        offerAd = false
        val host = activity ?: return
        val askedAt = System.currentTimeMillis()
        UnityAdsManager.showRewarded(host) {
            // Time spent watching the ad does not count against the player.
            startTimeMillis += System.currentTimeMillis() - askedAt
            giveHint()
        }
    }

    fun handleUndo() {
        if (gameState.undo()) {
            syncDisplay()
            view.haptic(Haptic.UNDO)
            SoundManager.playUndo()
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
            view.haptic(Haptic.TICK)
            SoundManager.playTap()
            noConflictsRun++
            return
        }
        view.haptic(Haptic.CONFLICT)
        SoundManager.playConflictFound()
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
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
                IconButton(onClick = onHome) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textPrimary)
                }
                Text(
                    text = if (level.id < 0) level.title else "${level.id}. ${level.title}",
                    color = theme.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(label = "Colors", value = "${gameState.colorCount}", theme = theme, modifier = Modifier.weight(1f))
                    StatTile(label = "Moves", value = "$moves", theme = theme, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(label = "Optimal", value = "${level.regionCount}", theme = theme, modifier = Modifier.weight(1f))
                    StatTile(label = "Time", value = formatElapsedTime(elapsedMillis), theme = theme, modifier = Modifier.weight(1f))
                }
            }
            // Fixed height whether or not a message is showing, so transient feedback
            // never shifts the board underneath it (matches pipe-rush's banner pattern).
            Box(modifier = Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                if (showNoConflicts) {
                    Text(text = "No conflicts", color = theme.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionButton("Undo", painterResource(R.drawable.ic_undo), canUndo, theme, Modifier.weight(1f)) { handleUndo() }
            ActionButton("Reset", rememberVectorPainter(Icons.Filled.Refresh), !won, theme, Modifier.weight(1f)) { resetRound() }
            ActionButton("Check", rememberVectorPainter(Icons.Filled.Warning), !won, theme, Modifier.weight(1f)) { handleCheckConflicts() }
            ActionButton("Hint", painterResource(R.drawable.ic_hint), !won, theme, Modifier.weight(1f)) { handleHint() }
        }

        }

        if (offerAd) {
            AlertDialog(
                onDismissRequest = { offerAd = false },
                containerColor = theme.surface,
                title = { Text("Get a hint", color = theme.textPrimary) },
                text = { Text("Watch a short ad to get this hint.", color = theme.textSecondary, fontSize = 14.sp) },
                confirmButton = { TextButton(onClick = { watchAdForHint() }) { Text("Watch ad", color = theme.accent) } },
                dismissButton = {
                    TextButton(onClick = { offerAd = false }) { Text("No thanks", color = theme.textSecondary) }
                }
            )
        }

        AnimatedVisibility(
            visible = won,
            enter = fadeIn(tween(if (reduceMotion) 0 else 250)) +
                scaleIn(tween(if (reduceMotion) 0 else 350, easing = FastOutSlowInEasing), initialScale = if (reduceMotion) 1f else 0.92f),
            exit = fadeOut(tween(if (reduceMotion) 0 else 150))
        ) {
            WinOverlay(
                moves = moves,
                bestMoves = bestMoves,
                elapsedMillis = elapsedMillis,
                bestTimeMillis = bestTimeMillis,
                theme = theme,
                showNextLevel = onNextLevel != null,
                onPlayAgain = { resetRound() },
                onNextLevel = onNextLevel?.let { next -> { leaveWin(next) } },
                onHome = {
                    leaveWin(onHome)
                }
            )
        }
        if (won && !reduceMotion) Confetti(theme.regionPalette, count = 120)
    }
}

private class ConfettiPiece(val x: Float, val speed: Float, val drift: Float, val color: Int, val spin: Float)

/** Win-only celebration burst — ported from pipe-rush's Confetti. */
@Composable
private fun Confetti(colors: List<Color>, count: Int) {
    val pieces = remember(count) {
        List(count) {
            ConfettiPiece(Random.nextFloat(), 0.7f + Random.nextFloat() * 0.8f, Random.nextFloat() - 0.5f, Random.nextInt(1000), Random.nextFloat() * 20f)
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2200, easing = LinearEasing)) }
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (t.value >= 1f) return@Canvas
        val s = size.width * 0.018f
        pieces.forEach { p ->
            val at = Offset(
                size.width * (p.x + p.drift * 0.25f * t.value),
                -s + size.height * 1.4f * p.speed * t.value
            )
            val flip = abs(cos(p.spin * t.value * 2f))
            drawRect(colors[p.color % colors.size], at, Size(s, s * 1.6f * flip + 1f))
        }
    }
}

@Composable
private fun ActionButton(label: String, icon: Painter, enabled: Boolean, theme: GameTheme, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(16.dp))
            .background(theme.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(painter = icon, contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(24.dp))
        Text(text = label, color = theme.textPrimary, fontSize = 14.sp)
    }
}

/** Equal-weight stat tile — ported from pipe-rush's StatTile so the panel reads as one deliberate grid instead of growing chips. */
@Composable
private fun StatTile(label: String, value: String, theme: GameTheme, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(theme.surface)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = value, color = theme.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(text = label, color = theme.textSecondary, fontSize = 13.sp)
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
            modifier = Modifier
                .padding(horizontal = 40.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(theme.surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "City solved!", color = theme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 26.sp)
            Spacer(Modifier.height(8.dp))
            Text(text = "Moves: $moves", color = theme.textSecondary, fontSize = 16.sp)
            if (isNewBestMoves || bestMoves != null) {
                Text(
                    text = if (isNewBestMoves) "New best!" else "Best: $bestMoves",
                    color = theme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(text = "Time: ${formatElapsedTime(elapsedMillis)}", color = theme.textSecondary, fontSize = 16.sp)
            if (isNewBestTime || bestTimeMillis != null) {
                Text(
                    text = if (isNewBestTime) "New best!" else "Best: ${formatElapsedTime(bestTimeMillis)}",
                    color = theme.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(20.dp))
            if (showNextLevel && onNextLevel != null) {
                Button(
                    onClick = onNextLevel,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                ) {
                    Text("Next Level", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    TextButton(onClick = onPlayAgain) { Text("Play Again", color = theme.textPrimary) }
                    TextButton(onClick = onHome) { Text("Home", color = theme.textPrimary) }
                }
            } else {
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                ) {
                    Text("Play Again", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) {
                    Text("Home", color = theme.textPrimary)
                }
            }
        }
    }
}
