package com.primeacis.citycolor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primeacis.citycolor.data.HighScoreManager
import com.primeacis.citycolor.game.Daily
import com.primeacis.citycolor.theme.LocalGameTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ArchiveScreen(onDay: (Int) -> Unit, onBack: () -> Unit) {
    val theme = LocalGameTheme.current
    val format = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenTitle("Archive", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(Daily.archive(Daily.today())) { day ->
                val solved = HighScoreManager.bestMoves(Daily.level(day).scoreKey) != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.surface)
                        .clickable { onDay(day) }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(format.format(Date(day * 86_400_000L)), color = theme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (solved) Text("✓", color = theme.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
