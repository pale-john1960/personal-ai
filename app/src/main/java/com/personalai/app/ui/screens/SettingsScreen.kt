package com.personalai.app.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalai.app.R
import com.personalai.app.data.Diagnostics
import com.personalai.app.data.DiagnosticsSnapshot
import com.personalai.app.ui.AppLanguage
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.BackgroundMode
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.theme.THEMES

/**
 * Settings — every control is wired: theme, language, copy format, web
 * search, auto-scroll, reply feedback, privacy, biometric lock, and a full
 * diagnostics monitor.
 */
@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    var themePicker by remember { mutableStateOf(false) }
    var languagePicker by remember { mutableStateOf(false) }
    var backgroundPicker by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        SectionHeader(stringResource(R.string.settings_general), icon = Icons.Rounded.Palette)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SettingRow(
                    icon = Icons.Rounded.Palette,
                    title = stringResource(R.string.settings_appearance),
                    value = com.personalai.app.ui.theme.themeById(settings.themeId).displayName,
                    onClick = { themePicker = true },
                )
                SettingRow(
                    icon = Icons.Rounded.Language,
                    title = stringResource(R.string.settings_language),
                    value = languageName(settings.languageTag),
                    onClick = { languagePicker = true },
                )
                SettingRow(
                    icon = Icons.Rounded.Wallpaper,
                    title = stringResource(R.string.settings_background),
                    value = backgroundLabel(settings.backgroundMode),
                    onClick = { backgroundPicker = true },
                )
            }
        }

        OutlinedTextField(
            value = settings.globalSystemPrompt,
            onValueChange = { value -> vm.updateSettings { it.copy(globalSystemPrompt = value) } },
            label = { Text(stringResource(R.string.settings_global_prompt)) },
            supportingText = { Text(stringResource(R.string.settings_global_prompt_help)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            minLines = 3,
        )

        SectionHeader(stringResource(R.string.settings_chat), icon = Icons.Rounded.Memory)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SettingRow(
                    icon = Icons.Rounded.Brush,
                    title = stringResource(R.string.settings_copy_mode),
                    value = vm.copyModeLabel(),
                    onClick = { vm.updateSettings { it.copy(copyRawMarkdown = !it.copyRawMarkdown) } },
                )
                SwitchRow(
                    title = stringResource(R.string.settings_web_search),
                    subtitle = stringResource(R.string.settings_web_search_desc),
                    checked = settings.webSearchEnabled,
                ) { enabled -> vm.updateSettings { it.copy(webSearchEnabled = enabled) } }
                SwitchRow(
                    title = stringResource(R.string.settings_auto_scroll),
                    subtitle = stringResource(R.string.settings_auto_scroll_desc),
                    checked = settings.autoScrollEnabled,
                ) { enabled -> vm.updateSettings { it.copy(autoScrollEnabled = enabled) } }
            }
        }

        SectionHeader(stringResource(R.string.settings_reply_feedback), icon = Icons.AutoMirrored.Rounded.VolumeUp)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SwitchRow(
                    title = stringResource(R.string.settings_sound),
                    subtitle = stringResource(R.string.settings_sound_desc),
                    checked = settings.soundEnabled,
                ) { enabled -> vm.updateSettings { it.copy(soundEnabled = enabled) } }
                SwitchRow(
                    title = stringResource(R.string.settings_vibration),
                    subtitle = stringResource(R.string.settings_vibration_desc),
                    checked = settings.vibrationEnabled,
                ) { enabled -> vm.updateSettings { it.copy(vibrationEnabled = enabled) } }
            }
        }

        SectionHeader(stringResource(R.string.settings_privacy), icon = Icons.Rounded.Security)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SwitchRow(
                    title = stringResource(R.string.settings_privacy_mode),
                    subtitle = stringResource(R.string.settings_privacy_mode_desc),
                    checked = settings.privacyMode,
                ) { enabled -> vm.updateSettings { it.copy(privacyMode = enabled) } }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_clear_data), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.settings_clear_data_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { clearDialog = true }) {
                        Text(stringResource(R.string.settings_clear), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        SectionHeader(stringResource(R.string.settings_security), icon = Icons.Rounded.Security)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            val context = LocalContext.current
            val lockAvailable = remember {
                BiometricManager.from(context).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                ) == BiometricManager.BIOMETRIC_SUCCESS
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SwitchRow(
                    title = stringResource(R.string.settings_app_lock),
                    subtitle = if (lockAvailable) stringResource(R.string.settings_app_lock_desc)
                    else stringResource(R.string.settings_app_lock_unavailable),
                    checked = settings.appLockEnabled && lockAvailable,
                ) { enabled ->
                    when {
                        !lockAvailable -> vm.notify(R.string.settings_app_lock_unavailable)
                        else -> vm.updateSettings { it.copy(appLockEnabled = enabled) }
                    }
                }
            }
        }

        // --- Diagnostics ---------------------------------------------------------
        SectionHeader(stringResource(R.string.settings_diagnostics), icon = Icons.Rounded.Memory)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            DiagnosticsPanel(vm)
        }

        // --- About ----------------------------------------------------------------
        SectionHeader(stringResource(R.string.settings_about), icon = Icons.Rounded.Info)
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
                    stringResource(R.string.about_version, com.personalai.app.BuildConfig.VERSION_NAME) + "\n" +
                        stringResource(R.string.about_local_first),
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
            title = { Text(stringResource(R.string.settings_appearance)) },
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
                            border = if (selected) {
                                androidx.compose.foundation.BorderStroke(2.dp, theme.gold)
                            } else null,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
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
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { themePicker = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    if (backgroundPicker) {
        AlertDialog(
            onDismissRequest = { backgroundPicker = false },
            title = { Text(stringResource(R.string.settings_background)) },
            text = {
                Column {
                    BackgroundMode.entries.forEach { mode ->
                        val selected = mode.id == settings.backgroundMode
                        Surface(
                            onClick = {
                                vm.updateSettings { it.copy(backgroundMode = mode.id) }
                                backgroundPicker = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = if (selected) {
                                androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(mode.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = backgroundLabel(mode.id),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(backgroundHelp(mode)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { backgroundPicker = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    if (languagePicker) {
        AlertDialog(
            onDismissRequest = { languagePicker = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column {
                    AppLanguage.entries.forEach { language ->
                        Surface(
                            onClick = {
                                vm.updateSettings { it.copy(languageTag = language.tag) }
                                languagePicker = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = languageName(language.tag),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                color = if (settings.languageTag == language.tag) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { languagePicker = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    if (clearDialog) {
        AlertDialog(
            onDismissRequest = { clearDialog = false },
            title = { Text(stringResource(R.string.settings_clear_data)) },
            text = { Text(stringResource(R.string.settings_clear_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearAllData()
                    clearDialog = false
                }) { Text(stringResource(R.string.settings_clear), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { clearDialog = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onClick) { Text(stringResource(R.string.change)) }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun backgroundLabel(modeId: String): String = when (BackgroundMode.byId(modeId)) {
    BackgroundMode.ARTWORK -> stringResource(R.string.settings_background_artwork)
    BackgroundMode.SOFT -> stringResource(R.string.settings_background_soft)
    BackgroundMode.NONE -> stringResource(R.string.settings_background_none)
}

private fun backgroundHelp(mode: BackgroundMode): Int = when (mode) {
    BackgroundMode.ARTWORK -> R.string.settings_background_artwork_desc
    BackgroundMode.SOFT -> R.string.settings_background_soft_desc
    BackgroundMode.NONE -> R.string.settings_background_none_desc
}

@Composable
private fun languageName(tag: String): String = when {
    tag.startsWith("en") -> stringResource(R.string.lang_en)
    tag.startsWith("ja") -> stringResource(R.string.lang_ja)
    tag.startsWith("fa") -> stringResource(R.string.lang_fa)
    tag.startsWith("zh-CN") -> stringResource(R.string.lang_zh_cn)
    tag.startsWith("zh-TW") -> stringResource(R.string.lang_zh_tw)
    else -> tag
}

@Composable
private fun DiagnosticsPanel(vm: AppViewModel) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf<DiagnosticsSnapshot?>(null) }
    val models by vm.models.collectAsState()
    LaunchedEffect(refresh, models.size) {
        val loaded = vm.loadedModelName()
        val model = models.firstOrNull { it.name == loaded }
        info = Diagnostics.snapshot(
            context = context,
            loadedModel = loaded,
            modelBackend = vm.activeBackend(),
            modelFile = model?.localPath?.let { java.io.File(it) },
            modelContextTokens = model?.contextSize ?: 0,
        )
    }
    val snapshot = info ?: return
    Column(Modifier.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.settings_diagnostics),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { refresh++ }) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.refresh),
                    modifier = Modifier.height(18.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        DiagSection(stringResource(R.string.diag_section_device)) {
            DiagLine(stringResource(R.string.diag_device_model, snapshot.deviceModel))
            DiagLine(stringResource(R.string.diag_android, snapshot.androidVersion, snapshot.sdkInt))
            DiagLine(stringResource(R.string.diag_abi, snapshot.abis.joinToString(", ")))
            DiagLine(stringResource(R.string.diag_screen, snapshot.screenW, snapshot.screenH, snapshot.screenDpi))
        }
        DiagSection(stringResource(R.string.diag_section_memory)) {
            DiagLine(stringResource(R.string.diag_app_memory, snapshot.appUsedMb))
            DiagLine(stringResource(R.string.diag_device_memory, snapshot.deviceFreeMb, snapshot.deviceTotalMb))
            DiagLine(stringResource(R.string.diag_memory_class, snapshot.memoryClassMb, snapshot.largeMemoryClassMb))
        }
        DiagSection(stringResource(R.string.diag_section_storage)) {
            DiagLine(
                stringResource(
                    R.string.diag_storage,
                    Diagnostics.formatBytes(snapshot.storageFreeBytes),
                    Diagnostics.formatBytes(snapshot.storageTotalBytes),
                )
            )
            DiagLine(stringResource(R.string.diag_app_data, Diagnostics.formatBytes(snapshot.appDataBytes)))
        }
        DiagSection(stringResource(R.string.diag_section_battery)) {
            DiagLine(
                stringResource(R.string.diag_battery_level, snapshot.batteryPercent) + "% · " +
                    when {
                        snapshot.batteryFull -> stringResource(R.string.diag_battery_full)
                        snapshot.batteryCharging -> stringResource(R.string.diag_battery_charging)
                        else -> stringResource(R.string.diag_battery_discharging)
                    }
            )
            if (snapshot.batteryTempC > 0) {
                DiagLine(stringResource(R.string.diag_battery_temp, snapshot.batteryTempC))
            }
            DiagLine(
                stringResource(
                    R.string.diag_battery_health,
                    when (snapshot.batteryHealth) {
                        "good" -> stringResource(R.string.diag_health_good)
                        "overheat" -> stringResource(R.string.diag_health_overheat)
                        "dead" -> stringResource(R.string.diag_health_dead)
                        "over_voltage" -> stringResource(R.string.diag_health_over_voltage)
                        "cold" -> stringResource(R.string.diag_health_cold)
                        else -> stringResource(R.string.diag_health_unknown)
                    },
                )
            )
            if (snapshot.thermalStatus != "unknown") {
                DiagLine(
                    stringResource(
                        R.string.diag_thermal,
                        when (snapshot.thermalStatus) {
                            "none" -> stringResource(R.string.diag_thermal_none)
                            "light" -> stringResource(R.string.diag_thermal_light)
                            "moderate" -> stringResource(R.string.diag_thermal_moderate)
                            "severe" -> stringResource(R.string.diag_thermal_severe)
                            "critical" -> stringResource(R.string.diag_thermal_critical)
                            "emergency" -> stringResource(R.string.diag_thermal_emergency)
                            "shutdown" -> stringResource(R.string.diag_thermal_shutdown)
                            else -> snapshot.thermalStatus
                        },
                    )
                )
            }
        }
        DiagSection(stringResource(R.string.diag_section_cpu)) {
            DiagLine(stringResource(R.string.diag_cpu_cores, snapshot.cpuCores))
            DiagLine(stringResource(R.string.diag_cpu_usage, snapshot.cpuUsagePercent))
            if (snapshot.cpuMaxFreqMhz > 0) {
                DiagLine(stringResource(R.string.diag_cpu_freq, snapshot.cpuMaxFreqMhz))
            }
        }
        DiagSection(stringResource(R.string.diag_section_network)) {
            DiagLine(
                stringResource(
                    R.string.diag_network,
                    when (snapshot.network) {
                        "wifi" -> stringResource(R.string.diag_network_wifi)
                        "cellular" -> stringResource(R.string.diag_network_cellular)
                        "ethernet" -> stringResource(R.string.diag_network_ethernet)
                        else -> stringResource(R.string.diag_network_none)
                    },
                )
            )
        }
        DiagSection(stringResource(R.string.diag_section_model)) {
            val loadedModel = snapshot.loadedModel
            DiagLine(
                if (loadedModel == null) stringResource(R.string.diag_model_none)
                else stringResource(R.string.diag_model_loaded, loadedModel)
            )
            snapshot.modelBackend?.let { DiagLine(stringResource(R.string.diag_model_backend, it)) }
            if (snapshot.modelFileSize > 0) {
                DiagLine(stringResource(R.string.diag_model_size, Diagnostics.formatBytes(snapshot.modelFileSize)))
            }
            if (snapshot.modelContextTokens > 0) {
                DiagLine(stringResource(R.string.diag_model_context, snapshot.modelContextTokens))
            }
        }
        DiagSection(stringResource(R.string.diag_section_app)) {
            DiagLine(stringResource(R.string.diag_app_version, snapshot.appVersion))
            DiagLine(stringResource(R.string.diag_app_language, snapshot.languageTag))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.diag_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DiagSection(title: String, content: @Composable () -> Unit) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
    content()
}

@Composable
private fun DiagLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 1.dp),
    )
}
