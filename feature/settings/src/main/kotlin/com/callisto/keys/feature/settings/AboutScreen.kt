package com.callisto.keys.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.callisto.keys.core.designsystem.CallistoLogoMark
import com.callisto.keys.core.designsystem.CallistoSectionHeader
import com.callisto.keys.core.designsystem.CallistoSurfaceCard
import com.callisto.keys.core.designsystem.LocalCallistoPalette

@Composable
fun AboutScreen(
    versionName: String,
    versionCode: Long,
    onBack: () -> Unit,
) {
    val palette = LocalCallistoPalette.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                )
            }
            Text(
                text = "About Callisto Keys",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
            )
        }

        CallistoSurfaceCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CallistoLogoMark(size = 52.dp)
                Column {
                    Text(
                        text = "Callisto Keys",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    Text(
                        text = "Version $versionName ($versionCode)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.accent,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Offline-first Sinhala & English Android Input Method Editor. Built with Clean Architecture, Jetpack Compose, Hilt, Room, DataStore, and a low-latency custom View IME surface.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(title = "DEVELOPER & ARCHITECTURE")
            Spacer(modifier = Modifier.height(8.dp))
            InfoPair(label = "Product", value = "Callisto Keys")
            InfoPair(label = "Application ID", value = "com.callisto.keys")
            InfoPair(label = "Minimum Android", value = "Android 8.0 (API 26)")
            InfoPair(label = "Developer", value = "Callisto Keys Engineering")
            InfoPair(label = "Contact", value = "See Play Store listing & Privacy Policy")
        }

        CallistoSurfaceCard {
            CallistoSectionHeader(title = "OPEN-SOURCE LIBRARIES")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "• Jetpack Compose, Material 3, Navigation & DataStore (Apache 2.0)\n" +
                    "• AndroidX Room, Core-KTX & Activity Result Photo Picker (Apache 2.0)\n" +
                    "• Dagger Hilt & Kotlin Coroutines (Apache 2.0)",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }

        CallistoSurfaceCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = palette.success,
                )
                Text(
                    text = "Privacy Principles",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "• Core typing, Sinhala/English dictionaries, themes, clipboard, emoji, and stickers run offline on-device.\n" +
                    "• INTERNET is used strictly for explicit user-initiated GIF search or opt-in remote AI (disabled by default).\n" +
                    "• RECORD_AUDIO is requested at runtime only when you tap the microphone button.\n" +
                    "• Zero keystroke logging, telemetry, or analytics; password, payment, and incognito fields disable prediction, learning, and capture.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
        }
    }
}

@Composable
private fun InfoPair(label: String, value: String) {
    val palette = LocalCallistoPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary,
        )
    }
}
