package com.personalai.app.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.ui.theme.THEMES
import com.personalai.app.ui.theme.themeById

/** Settings — General (Appearance/Theme, Language, Chat Behavior, global
 *  system prompt), Notifications, Privacy & Data, About. */
@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val spec = LocalThemeSpec.current
    var themePicker by remember { mutableStateOf(false) }
    var clearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }

        SectionHeader("General", icon = Icons.Rounded.Tune)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                SettingRow(
                    icon = { Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary) },
                    title = "Appearance",
                    value = themeById(settings.themeId).displayName,
                    onClick = { themePicker = true },
                )
                SettingDivider()
                SettingRow(
                    icon = { Icon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.primary) },
                    title = "Language",
                    value = "System default",
                    onClick = { vm.notify("Language follows your device — every script and RTL layout is supported.") },
                )
                SettingDivider()
                SettingToggleRow(
                    icon = { Icon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.primary) },
                    title = "Auto-save chats",
                    checked = settings.autoSaveChats,
                ) { enabled -> vm.updateSettings { it.copy(autoSaveChats = enabled) } }
            }

            OutlinedTextField(
                value = settings.globalSystemPrompt,
                onValueChange = { prompt -> vm.updateSettings { it.copy(globalSystemPrompt = prompt) } },
                label = { Text("Global system prompt") },
                supportingText = {
                    Text("Prepended before every persona's own prompt — rules for all your AIs.")
                },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionHeader("Notifications", icon = Icons.Rounded.Notifications)
        GlassCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SettingToggleRow(
                icon = { Icon(Icons.Rounded.Notifications, null, tint = MaterialTheme.colorScheme.primary) },
                title = "Notifications",
                checked = settings.notificationsEnabled,
            ) { enabled -> vm.updateSettings { it.copy(notificationsEnabled = enabled) } }
            SettingDivider()
            SettingToggleRow(
                icon = { Icon(Icons.Rounded.Notifications, null, tint = MaterialTheme.colorScheme.primary) },
                title = "Sound",
                checked = settings.soundEnabled,
            ) { enabled -> vm.updateSettings { it.copy(soundEnabled = enabled) } }
            SettingDivider()
            SettingToggleRow(
                icon = { Icon(Icons.Rounded.Notifications, null, tint = MaterialTheme.colorScheme.primary) },
                title = "Vibration",
                checked = settings.vibrationEnabled,
            ) { enabled -> vm.updateSettings { it.copy(vibrationEnabled = enabled) } }
        }

        SectionHeader("Privacy & Data", icon = Icons.Rounded.Security)
        GlassCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SettingToggleRow(
                icon = { Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.primary) },
                title = "Privacy mode",
                subtitle = "Hides message previews on the chats screen.",
                checked = settings.privacyMode,
            ) { enabled -> vm.updateSettings { it.copy(privacyMode = enabled) } }
            SettingDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Clear data", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Remove all chats, personas, models and memories.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { clearConfirm = true }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        SectionHeader("About", icon = Icons.Rounded.Info)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Personal AI · Version 0.1.0\nLocal-first. Models are user-supplied under their own licenses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }

    if (themePicker) {
        AlertDialog(
            onDismissRequest = { themePicker = false },
            title = { Text("Appearance") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.height(340.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(THEMES) { theme ->
                        val selected = theme.id == settings.themeId
                        Surface(
                            onClick = {
                                vm.updateSettings { it.copy(themeId = theme.id) }
                                themePicker = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = if (selected) {
                                androidx.compose.foundation.BorderStroke(2.dp, spec.gold)
                            } else null,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp),
                                ) {
                                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                listOf(theme.gradientStart, theme.gradientEnd)
                                            )
                                        )
                                    }
                                }
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { themePicker = false }) { Text("Done") }
            },
        )
    }

    if (clearConfirm) {
        AlertDialog(
            onDismissRequest = { clearConfirm = false },
            title = { Text("Clear all data?") },
            text = { Text("Every chat, persona, model config and memory on this device will be removed. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    clearConfirm = false
                    vm.clearAllData()
                }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { clearConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingRow(
    icon: @Composable () -> Unit,
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, color = androidx.compose.ui.graphics.Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: @Composable () -> Unit,
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingDivider() {
    androidx.compose.material3.HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
        modifier = Modifier.padding(horizontal = 14.dp),
    )
}
