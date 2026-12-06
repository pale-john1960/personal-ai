package com.personalai.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.ui.theme.THEMES
import com.personalai.app.ui.theme.themeById

/**
 * Settings — everything here is wired to real behaviour: the theme picker
 * switches the whole app, the global prompt is injected into every chat,
 * Sound/Vibration play on completed replies, Privacy mode hides message
 * previews on the chats list, Clear data wipes the local database.
 */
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
            .navigationBarsPadding()
            .imePadding()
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

        // --- General ---------------------------------------------------------
        SectionHeader("General", icon = Icons.Rounded.Palette)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                SettingNavRow(
                    icon = Icons.Rounded.Palette,
                    title = "Appearance",
                    value = themeById(settings.themeId).displayName,
                    onClick = { themePicker = true },
                )
                SettingDivider()
                SettingInfoRow(
                    icon = Icons.Rounded.Language,
                    title = "Language",
                    value = "System default",
                )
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

        // --- Reply feedback ----------------------------------------------------
        SectionHeader("Reply feedback", icon = Icons.Rounded.VolumeUp)
        GlassCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SettingToggleRow(
                icon = Icons.Rounded.VolumeUp,
                title = "Sound",
                subtitle = "A short beep when a reply finishes.",
                checked = settings.soundEnabled,
            ) { enabled -> vm.updateSettings { it.copy(soundEnabled = enabled) } }
            SettingDivider()
            SettingToggleRow(
                icon = Icons.Rounded.Vibration,
                title = "Vibration",
                subtitle = "A gentle pulse when a reply finishes.",
                checked = settings.vibrationEnabled,
            ) { enabled -> vm.updateSettings { it.copy(vibrationEnabled = enabled) } }
        }

        // --- Privacy & data -----------------------------------------------------
        SectionHeader("Privacy & Data", icon = Icons.Rounded.Security)
        GlassCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SettingToggleRow(
                icon = Icons.Rounded.Security,
                title = "Privacy mode",
                subtitle = "Hides message previews on the chats list.",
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

        // --- Diagnostics ---------------------------------------------------------
        SectionHeader("Diagnostics", icon = Icons.Rounded.Memory)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            DiagnosticsRow(vm)
        }

        // --- About ---------------------------------------------------------------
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
                    "Personal AI · Version 0.3.0\nLocal-first. Models are user-supplied under their own licenses.",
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
                    modifier = Modifier.heightIn(max = 340.dp),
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
                            border = if (selected) BorderStroke(2.dp, spec.gold) else null,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                ) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            listOf(theme.gradientStart, theme.gradientEnd)
                                        )
                                    )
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
private fun SettingNavRow(
    icon: ImageVector,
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
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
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
private fun SettingInfoRow(icon: ImageVector, title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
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
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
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


/** App + device memory and storage — no special permissions needed. */
@Composable
private fun DiagnosticsRow(vm: AppViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val info = remember(refresh) { diagnostics(context) }
    Column(Modifier.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(
                "App memory: ${info.appMb} MB · Device free: ${info.deviceFreeMb} MB",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { refresh++ }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", modifier = Modifier.height(18.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Device total: ${info.deviceTotalMb} MB · Storage free: ${info.storageFreeGb} GB",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "A loaded model needs roughly its file size in free RAM. " +
                "If replies fail to start, close other apps or use a smaller model.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private data class DiagInfo(
    val appMb: Long, val deviceTotalMb: Long, val deviceFreeMb: Long, val storageFreeGb: Long,
)

private fun diagnostics(context: android.content.Context): DiagInfo {
    val rt = Runtime.getRuntime()
    val appMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
    val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE)
        as android.app.ActivityManager
    val memInfo = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    val stat = android.os.StatFs(context.filesDir.absolutePath)
    return DiagInfo(
        appMb = appMb,
        deviceTotalMb = memInfo.totalMem / (1024 * 1024),
        deviceFreeMb = memInfo.availMem / (1024 * 1024),
        storageFreeGb = stat.availableBytes / (1024L * 1024 * 1024),
    )
}
