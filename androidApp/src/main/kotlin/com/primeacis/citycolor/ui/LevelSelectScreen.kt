package com.primeacis.citycolor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primeacis.citycolor.data.HighScoreManager
import com.primeacis.citycolor.game.Level
import com.primeacis.citycolor.game.Levels
import com.primeacis.citycolor.theme.LocalGameTheme

@Composable
fun LevelSelectScreen(onLevelSelected: (Level) -> Unit, onBack: () -> Unit) {
    val theme = LocalGameTheme.current

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textPrimary)
            }
            Text(text = "Select Level", color = theme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 24.sp)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Levels.CHAPTERS.forEach { chapter ->
                item {
                    Text(
                        text = chapter,
                        color = theme.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                    )
                }
                items(Levels.ALL.filter { it.chapter == chapter }) { level ->
                    LevelRow(level = level, onClick = { onLevelSelected(level) })
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LevelRow(level: Level, onClick: () -> Unit) {
    val theme = LocalGameTheme.current
    val bestMoves = HighScoreManager.bestMoves(level.scoreKey)
    val bestTime = HighScoreManager.bestTimeMillis(level.scoreKey)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(text = "${level.id}. ${level.title}", color = theme.textPrimary, fontSize = 16.sp)
            Text(text = "${level.regionCount} districts", color = theme.textSecondary, fontSize = 13.sp)
        }
        if (bestMoves != null && bestTime != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(text = "Best: $bestMoves moves", color = theme.textSecondary, fontSize = 12.sp)
                Text(text = formatElapsedTime(bestTime), color = theme.textSecondary, fontSize = 12.sp)
            }
        }
    }
}
