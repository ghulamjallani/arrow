package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import com.example.data.SettingsEntity
import com.example.ui.theme.LocalGamePalette

@Composable
fun SettingsScreen(
    settings: SettingsEntity,
    onUpdateSettings: ((SettingsEntity) -> SettingsEntity) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRestorePurchases: () -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGamePalette.current
    val context = LocalContext.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.primaryText)
            }
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Audio & Haptics
            SettingsSection("Audio & Feedback") {
                ToggleRow("Sound Effects", "Escape, blocked, and victory cues", settings.sfxEnabled) {
                    onUpdateSettings { s -> s.copy(sfxEnabled = it) }
                }
                HorizontalDivider(color = palette.boardGridDot)
                ToggleRow("Background Music", "Soft ambient chord loop", settings.musicEnabled) {
                    onUpdateSettings { s -> s.copy(musicEnabled = it) }
                }
                HorizontalDivider(color = palette.boardGridDot)
                ToggleRow("Vibration", "Tactile haptic responses", settings.vibrationEnabled) {
                    onUpdateSettings { s -> s.copy(vibrationEnabled = it) }
                }
            }

            // Appearance
            SettingsSection("Appearance") {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Theme Mode", style = MaterialTheme.typography.titleSmall, color = palette.primaryText)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to "System",
                            ThemeMode.LIGHT to "Light",
                            ThemeMode.DARK to "Dark"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.themeModeId == mode.id,
                                onClick = { onUpdateSettings { it.copy(themeModeId = mode.id) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                HorizontalDivider(color = palette.boardGridDot)
                ActionRow(
                    title = "Language",
                    subtitle = AppLanguage.fromCode(settings.languageCode).displayName,
                    onClick = { showLanguageDialog = true }
                )
            }

            // Accessibility
            SettingsSection("Accessibility") {
                ToggleRow("High Contrast", "Sharper board and arrow contrast", settings.highContrast) {
                    onUpdateSettings { s -> s.copy(highContrast = it) }
                }
                HorizontalDivider(color = palette.boardGridDot)
                ToggleRow("Reduced Motion", "Simpler transitions & animations", settings.reducedMotion) {
                    onUpdateSettings { s -> s.copy(reducedMotion = it) }
                }
                HorizontalDivider(color = palette.boardGridDot)
                ToggleRow("Visual Audio Cues", "Subtle flash on blocked move", settings.visualFeedbackForAudio) {
                    onUpdateSettings { s -> s.copy(visualFeedbackForAudio = it) }
                }
            }

            // Data & Backup (Android SAF)
            SettingsSection("Backup & Progress") {
                ActionRow("Backup Progress", "Save JSON to device or Google Drive", onExportBackup)
                HorizontalDivider(color = palette.boardGridDot)
                ActionRow("Restore Progress", "Load a previously saved backup", onImportBackup)
                HorizontalDivider(color = palette.boardGridDot)
                ActionRow("Restore Purchases", "Check Google Play entitlements", onRestorePurchases)
                HorizontalDivider(color = palette.boardGridDot)
                ActionRow("Reset Progress", "Erase local levels, coins, and stats", { showResetDialog = true }, destructive = true)
            }

            // About & Legal
            SettingsSection("About") {
                ActionRow("Share Game", "Invite friends to solve the maze", {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Try Arrow Escape: Mind Maze — a clean offline arrow puzzle game with 15,000 stages!")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Arrow Escape"))
                })
                HorizontalDivider(color = palette.boardGridDot)
                ActionRow("Rate Game", "Support us on Google Play", {
                    infoDialogTitle = "Thank You"
                    infoDialogBody = "Once published on Google Play, this link opens your store listing for player reviews."
                })
                HorizontalDivider(color = palette.boardGridDot)
                ActionRow("Privacy Policy", "Offline-first data disclosure", {
                    infoDialogTitle = "Privacy Policy"
                    infoDialogBody = "Arrow Escape stores all puzzle progress, coins, hints, achievements, and preferences locally on your device in SQLite. Optional AdMob advertising uses test IDs during development and respects user consent. No account or personal data upload is required."
                })
                HorizontalDivider(color = palette.boardGridDot)
                ActionRow("Terms & Conditions", "Usage terms", {
                    infoDialogTitle = "Terms & Conditions"
                    infoDialogBody = "Virtual coins and hints are earned offline for in-game customization and hints only. They hold no monetary value."
                })
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = palette.surface,
            title = { Text("Select Language", color = palette.primaryText) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { it.copy(languageCode = lang.code) }
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lang.displayName, color = palette.primaryText)
                            if (settings.languageCode == lang.code) {
                                Text("Active", color = palette.accent, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("Close") }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = palette.surface,
            title = { Text("Reset All Progress?", color = palette.error) },
            text = { Text("This clears completed levels, saved boards, coins, hints, and achievements on this device.", color = palette.secondaryText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = palette.error),
                    modifier = Modifier.testTag("confirm_reset_button")
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            containerColor = palette.surface,
            title = { Text(infoDialogTitle.orEmpty(), color = palette.primaryText) },
            text = { Text(infoDialogBody, color = palette.secondaryText) },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    val palette = LocalGamePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = palette.accent,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.boardGridDot, RoundedCornerShape(14.dp))
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val palette = LocalGamePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.primaryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
        }
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    destructive: Boolean = false
) {
    val palette = LocalGamePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (destructive) palette.error else palette.primaryText
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
        }
    }
}
