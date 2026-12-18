package com.primeacis.citycolor.ui

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primeacis.citycolor.data.Premium
import com.primeacis.citycolor.theme.LocalGameTheme

@Composable
fun ScreenTitle(title: String, onBack: () -> Unit) {
    val theme = LocalGameTheme.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textPrimary)
        }
        Text(text = title, color = theme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 24.sp)
    }
}

@Composable
fun PremiumScreen(onBack: () -> Unit) {
    val theme = LocalGameTheme.current
    val activity = LocalContext.current as? Activity
    val uriHandler = LocalUriHandler.current
    fun open(url: String) { runCatching { uriHandler.openUri(url) } }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenTitle("Premium", onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("No ads", color = theme.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Every past daily puzzle", color = theme.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)

            if (Premium.active) {
                Text("You're subscribed. Thank you!", color = theme.accent, fontSize = 16.sp)
            } else {
                val price = Premium.priceText
                Text(
                    text = price ?: "Price unavailable. Check your connection and try again.",
                    color = theme.textSecondary, fontSize = 15.sp, textAlign = TextAlign.Center
                )
                Button(
                    onClick = { activity?.let { Premium.subscribe(it) } },
                    enabled = price != null,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
                ) { Text("Subscribe", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            }
            Text(
                text = "Renews automatically every month until cancelled. Cancel any time in Google Play.",
                color = theme.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            TextButton(onClick = { Premium.refresh() }) { Text("Restore purchases", color = theme.textPrimary) }
            TextButton(onClick = { open("https://play.google.com/store/account/subscriptions") }) {
                Text("Manage subscription", color = theme.textPrimary)
            }
            TextButton(onClick = { open("https://primeacis.github.io/privacy-policy-citycolor.html") }) {
                Text("Privacy Policy", color = theme.textPrimary)
            }
        }
    }
}
