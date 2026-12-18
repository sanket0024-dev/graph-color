package com.primeacis.citycolor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primeacis.citycolor.data.HighScoreManager
import com.primeacis.citycolor.data.Premium
import com.primeacis.citycolor.game.Daily
import com.primeacis.citycolor.theme.GameTheme
import com.primeacis.citycolor.theme.LocalGameTheme

@Composable
fun HomeScreen(
    onPlay: () -> Unit,
    onDaily: () -> Unit,
    onArchive: () -> Unit,
    onPremium: () -> Unit,
    onSettings: () -> Unit
) {
    val theme = LocalGameTheme.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onSettings) {
                Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = theme.textSecondary)
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            CityMark(theme)
            Spacer(Modifier.height(12.dp))
            Text("CITY", color = theme.textPrimary, fontWeight = FontWeight.Black, fontSize = 44.sp, letterSpacing = 4.sp)
            Text("COLOR", color = theme.accent, fontWeight = FontWeight.Black, fontSize = 44.sp, letterSpacing = 4.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Color every district. No two neighbors can match.",
                color = theme.textSecondary,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.surface)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "How to play", color = theme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                HowToRow("≠", theme.regionPalette[0], "No two neighboring districts share a color")
                HowToRow("4", theme.regionPalette[1], "Always exactly enough colors to solve the map — never more, never fewer")
            }

            Spacer(Modifier.height(32.dp))

            Button(
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
            ) {
                Text("Play", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(12.dp))

            val today = Daily.today()
            val streak = Daily.liveStreak(HighScoreManager.dailyLastDone, HighScoreManager.dailyStreak, today)
            val solved = HighScoreManager.dailyLastDone == today
            OutlinedButton(onClick = onDaily, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(
                    text = "Daily Puzzle" + (if (solved) " ✓" else "") + (if (streak > 0) " · $streak-day streak" else ""),
                    color = theme.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TextButton(onClick = if (Premium.active) onArchive else onPremium) {
                    Text(if (Premium.active) "Archive" else "Archive 🔒", color = theme.textSecondary)
                }
                TextButton(onClick = onPremium) {
                    Text(if (Premium.active) "Premium ✓" else "Remove ads", color = theme.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

/** A small four-color mosaic standing in for a logo — literally the game's own rule: exactly four colors, never more. */
@Composable
private fun CityMark(theme: GameTheme) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(10.dp)),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (row in 0 until 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (col in 0 until 2) {
                    Box(modifier = Modifier.size(22.dp).background(theme.regionPalette[row * 2 + col]))
                }
            }
        }
    }
}

@Composable
private fun HowToRow(badge: String, badgeColor: Color, text: String) {
    val theme = LocalGameTheme.current
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(badgeColor.copy(alpha = 0.18f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(badge, color = badgeColor, fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
        Text(text, color = theme.textSecondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}
