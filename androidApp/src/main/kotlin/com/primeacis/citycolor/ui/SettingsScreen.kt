package com.primeacis.citycolor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
    hapticsEnabled: Boolean,
    onHapticsToggled: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val theme = LocalGameTheme.current
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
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
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AllThemes.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { candidate ->
                        ThemeCard(
                            candidate = candidate,
                            selected = candidate.name == currentThemeName,
                            onClick = { onThemeSelected(candidate.name) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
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

        Spacer(Modifier.height(22.dp))
        SettingToggleRow(
            label = "Haptics",
            checked = hapticsEnabled,
            onCheckedChange = onHapticsToggled,
            theme = theme
        )

        Spacer(Modifier.height(24.dp))
        TextButton(
            // A device with no browser throws; the link must not crash the app.
            onClick = { runCatching { uriHandler.openUri("https://primeacis.github.io/privacy-policy-citycolor.html") } },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Privacy Policy", color = theme.accent, fontSize = 16.sp)
        }
        TextButton(
            onClick = { runCatching { uriHandler.openUri("https://play.google.com/store/apps/developer?id=Primeacis") } },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("More from Primeacis", color = theme.accent, fontSize = 16.sp)
        }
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

/** Theme preview: the game's own four-color mosaic, drawn in the theme's own colors. */
@Composable
private fun ThemeCard(candidate: GameTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(candidate.background)
            .border(2.dp, if (selected) candidate.accent else candidate.textSecondary.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.clip(RoundedCornerShape(6.dp)), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (row in 0 until 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (col in 0 until 2) {
                        Box(modifier = Modifier.size(22.dp).background(candidate.regionPalette[row * 2 + col]))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (selected) "✓ ${candidate.name}" else candidate.name,
            color = candidate.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
