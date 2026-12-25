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
import androidx.compose.material.icons.rounded.ContentCopy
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
import androidx.compose.material3.RadioButton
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
import com.personalai.app.domain.Languages
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.i18n.t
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
    var languagePicker by remember { mutableStateOf(false) }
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("common.back"))
            }
            Text(
                text = t("settings.title"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }

        // --- General ---------------------------------------------------------
        SectionHeader(t("settings.general"), icon = Icons.Rounded.Palette)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(Modifier.fillMaxWidth()) {
                SettingNavRow(
                    icon = Icons.Rounded.Palette,
                    title = t("settings.appearance"),
                    value = themeById(settings.themeId).displayName,
                    onClick = { themePicker = true },
                )
                SettingDivider()
                SettingNavRow(
                    icon = Icons.Rounded.Language,
                    title = t("settings.language"),
                    value = Languages.byTag(settings.languageTag).let {
                        if (it.rtl) "${it.nativeName} · ${it.englishName}" else "${it.englishName} · ${it.nativeName}"
                    },
                    onClick = { languagePicker = true },
                )
            }

            OutlinedTextField(
                value = settings.globalSystemPrompt,
                onValueChange = { prompt -> vm.updateSettings { it.copy(globalSystemPrompt = prompt) } },
                label = { Text(t("settings.globalPrompt")) },
                supportingText = {
                    Text(t("settings.globalPromptHint"))
                },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // --- Reply feedback ----------------------------------------------------
        SectionHeader(t("settings.replyFeedback"), icon = Icons.Rounded.VolumeUp)
        GlassCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SettingToggleRow(
                icon = Icons.Rounded.VolumeUp,
                title = t("settings.sound"),
                subtitle = t("settings.soundHint"),
                checked = settings.soundEnabled,
            ) { enabled -> vm.updateSettings { it.copy(soundEnabled = enabled) } }
            SettingDivider()
            SettingToggleRow(
                icon = Icons.Rounded.Vibration,
                title = t("settings.vibration"),
                subtitle = t("settings.vibrationHint"),
                checked = settings.vibrationEnabled,
            ) { enabled -> vm.updateSettings { it.copy(vibrationEnabled = enabled) } }
            SettingDivider()
            SettingToggleRow(
                icon = Icons.Rounded.ContentCopy,
                title = t("settings.copyFormat"),
                subtitle = t("settings.copyFormatHint"),
                checked = settings.copyFormat == "plain",
            ) { enabled ->
                vm.updateSettings { it.copy(copyFormat = if (enabled) "plain" else "raw") }
            }
        }

        // --- Privacy & data -----------------------------------------------------
        SectionHeader(t("settings.privacyData"), icon = Icons.Rounded.Security)
        GlassCard(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SettingToggleRow(
                icon = Icons.Rounded.Security,
                title = t("settings.privacyMode"),
                subtitle = t("settings.privacyModeHint"),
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
                    Text(t("settings.clearData"), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        t("settings.clearDataHint"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { clearConfirm = true }) {
                    Text(t("settings.clearButton"), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // --- Diagnostics ---------------------------------------------------------
        SectionHeader(t("settings.diagnostics"), icon = Icons.Rounded.Memory)
        GlassCard(Modifier.padding(horizontal = 16.dp)) {
            DiagnosticsRow(vm)
        }

        // --- About ---------------------------------------------------------------
        SectionHeader(t("settings.about"), icon = Icons.Rounded.Info)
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
                    t("settings.aboutVersion"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(32.dp))
    }

    if (languagePicker) {
        AlertDialog(
            onDismissRequest = { languagePicker = false },
            title = { Text(t("settings.language")) },
            text = {
                Column {
                    Text(
                        t("settings.languageHint"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Languages.ALL.forEach { language ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                        ) {
                            RadioButton(
                                selected = settings.languageTag == language.tag,
                                onClick = {
                                    vm.updateSettings { it.copy(languageTag = language.tag) }
                                },
                            )
                            Column {
                                Text(
                                    text = language.nativeName,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = language.englishName +
                                        if (language.rtl) " · RTL" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { languagePicker = false }) { Text(t("common.done")) }
            },
        )
    }

    if (themePicker) {
        AlertDialog(
            onDismissRequest = { themePicker = false },
            title = { Text(t("settings.appearance")) },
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
                TextButton(onClick = { themePicker = false }) { Text(t("common.done")) }
            },
        )
    }

    if (clearConfirm) {
        AlertDialog(
            onDismissRequest = { clearConfirm = false },
            title = { Text(t("settings.clearTitle")) },
            text = { Text(t("settings.clearText")) },
            confirmButton = {
                TextButton(onClick = {
                    clearConfirm = false
                    vm.clearAllData()
                }) { Text(t("settings.clearButton"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { clearConfirm = false }) { Text(t("common.cancel")) }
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


/** Expanded system monitor — device identity, screen, CPU, battery, engine
 *  state, memory and storage, all refreshable without permissions. */
@Composable
private fun DiagnosticsRow(vm: AppViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val info = remember(refresh) { diagnostics(context) }
    val loadedModel = remember(refresh) { vm.loadedModelName() }
    val backend = remember(refresh) { vm.activeBackend() }

    Column(Modifier.padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(
                t("diag.appMemory", info.appMb, info.deviceFreeMb),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { refresh++ }) {
                Icon(Icons.Rounded.Refresh, contentDescription = t("common.refresh"), modifier = Modifier.height(18.dp))
            }
        }
        Spacer(Modifier.height(6.dp))

        // --- Engine / model state (the thing that matters most for replies) ---
        Text(
            text = if (loadedModel != null) t("diag.engineLoaded", loadedModel, backend ?: "-")
            else t("diag.engineIdle"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))

        // --- Device identity, Android, CPU, screen ---
        DiagLine(t("diag.device", android.os.Build.MODEL, android.os.Build.MANUFACTURER))
        DiagLine(t("diag.android", android.os.Build.VERSION.RELEASE, android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: ""))
        DiagLine(t("diag.screen", info.screenW, info.screenH, info.refreshHz))
        DiagLine(t("diag.cpu", Runtime.getRuntime().availableProcessors()))
        if (info.lowRam) {
            DiagLine(t("diag.lowRam"), emphasize = true)
        }

        // --- Battery ---
        DiagLine(
            t(
                "diag.battery", info.batteryPct,
                when {
                    info.batteryFull -> t("diag.batteryFull")
                    info.batteryCharging -> t("diag.batteryCharging")
                    else -> t("diag.batteryDischarging")
                },
            )
        )
        if (info.thermal != null) {
            DiagLine(t("diag.thermal", info.thermal))
        }

        Spacer(Modifier.height(4.dp))
        Text(
            t("diag.deviceTotal", info.deviceTotalMb, info.storageFreeGb),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            t("diag.appStorage", info.appStorageMb),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            t("diag.note"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DiagLine(text: String, emphasize: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = if (emphasize) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 1.dp),
    )
}

private data class DiagInfo(
    val appMb: Long, val deviceTotalMb: Long, val deviceFreeMb: Long,
    val storageFreeGb: Long, val appStorageMb: Long,
    val screenW: Int, val screenH: Int, val refreshHz: Int,
    val batteryPct: Int, val batteryCharging: Boolean, val batteryFull: Boolean,
    val lowRam: Boolean, val thermal: String?,
)

private fun diagnostics(context: android.content.Context): DiagInfo {
    val rt = Runtime.getRuntime()
    val appMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
    val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE)
        as android.app.ActivityManager
    val memInfo = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
    val stat = android.os.StatFs(context.filesDir.absolutePath)

    // App's own storage footprint (code + data + cache dirs).
    fun dirSize(f: java.io.File?): Long =
        f?.walkBottomUp()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    val appStorageMb = (
        dirSize(context.filesDir) + dirSize(context.cacheDir) +
            dirSize(context.getExternalFilesDir(null))
        ) / (1024 * 1024)

    // Screen metrics (real display when available).
    val wm = context.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager
    val display = wm.defaultDisplay
    val metrics = android.util.DisplayMetrics().also { display.getRealMetrics(it) }
    val refreshHz = display.refreshRate.toInt()

    // Battery via sticky intent — no runtime permission needed.
    val batteryIntent = context.registerReceiver(
        null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)
    )
    val batteryPct = batteryIntent?.let {
        val level = it.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
        val scale = it.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) level * 100 / scale else -1
    } ?: -1
    val batteryStatus = batteryIntent?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
    val batteryCharging = batteryStatus == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
        batteryStatus == android.os.BatteryManager.BATTERY_STATUS_FULL
    val batteryFull = batteryStatus == android.os.BatteryManager.BATTERY_STATUS_FULL

    // Thermal status (API 29+), translated to a short word.
    val thermal: String? = if (android.os.Build.VERSION.SDK_INT >= 29) {
        runCatching {
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            when (pm.getCurrentThermalStatus()) {
                android.os.PowerManager.THERMAL_STATUS_NONE -> "none"
                android.os.PowerManager.THERMAL_STATUS_LIGHT -> "light"
                android.os.PowerManager.THERMAL_STATUS_MODERATE -> "moderate"
                android.os.PowerManager.THERMAL_STATUS_SEVERE -> "severe"
                android.os.PowerManager.THERMAL_STATUS_CRITICAL -> "critical"
                else -> "?"
            }
        }.getOrNull()
    } else null

    return DiagInfo(
        appMb = appMb,
        deviceTotalMb = memInfo.totalMem / (1024 * 1024),
        deviceFreeMb = memInfo.availMem / (1024 * 1024),
        storageFreeGb = stat.availableBytes / (1024L * 1024 * 1024),
        appStorageMb = appStorageMb,
        screenW = metrics.widthPixels,
        screenH = metrics.heightPixels,
        refreshHz = refreshHz,
        batteryPct = batteryPct,
        batteryCharging = batteryCharging,
        batteryFull = batteryFull,
        lowRam = am.isLowRamDevice,
        thermal = thermal,
    )
}
