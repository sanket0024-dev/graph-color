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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primeacis.citycolor.theme.AllThemes
import com.primeacis.citycolor.theme.GameTheme
import com.primeacis.citycolor.theme.LocalGameTheme

@Composable
fun SettingsScreen(
    currentThemeName: String,
    onThemeSelected: (String) -> Unit,
    soundEnabled: Boolean,
    onSoundToggled: (Boolean) -> Unit,
    numbersEnabled: Boolean,
    onNumbersToggled: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val theme = LocalGameTheme.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textPrimary)
            }
            Text(text = "Settings", color = theme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 24.sp)
        }

        Spacer(Modifier.height(24.dp))
        Text(text = "Theme", color = theme.textPrimary, fontSize = 20.sp)
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AllThemes.forEach { candidate ->
                val selected = candidate.name == currentThemeName
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) theme.accent else theme.surface)
                        .clickable { onThemeSelected(candidate.name) }
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row {
                        candidate.regionPalette.take(4).forEach { ColorSwatch(it) }
                    }
                    Text(text = candidate.name, fontSize = 16.sp, color = if (selected) theme.background else theme.textPrimary)
                }
            }
        }

        Spacer(Modifier.height(32.dp))
        SettingToggleRow(
            label = "Sound effects",
            checked = soundEnabled,
            onCheckedChange = onSoundToggled,
            theme = theme
        )

        Spacer(Modifier.height(22.dp))
        SettingToggleRow(
            label = "Show move numbers",
            checked = numbersEnabled,
            onCheckedChange = onNumbersToggled,
            theme = theme
        )

        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    theme: GameTheme
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = theme.textPrimary, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = theme.accent)
        )
    }
}

@Composable
private fun ColorSwatch(color: Color) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .width(14.dp)
            .height(14.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
    )
}
