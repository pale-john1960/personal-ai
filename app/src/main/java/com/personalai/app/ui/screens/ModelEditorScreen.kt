package com.personalai.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.AppResult
import com.personalai.app.domain.ModelCapabilities
import com.personalai.app.domain.ModelSource
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.i18n.t
import com.personalai.app.ui.theme.LocalThemeSpec

/** Add / Edit Model — the five sources from the mockup, per-source fields,
 *  context size, GPU layer, sampler config, capability switches, and a
 *  real Test Model action (loads local models, validates API configs). */
@Composable
fun ModelEditorScreen(
    vm: AppViewModel,
    modelId: Long?,
    onDone: () -> Unit,
) {
    val models by vm.models.collectAsState()
    val spec = LocalThemeSpec.current
    val context = LocalContext.current
    val existing = models.firstOrNull { it.id == modelId }

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var source by remember { mutableStateOf(existing?.source ?: ModelSource.LOCAL) }
    var localPath by remember { mutableStateOf(existing?.localPath ?: "") }
    var baseUrl by remember { mutableStateOf(existing?.baseUrl ?: "") }
    var remoteModelName by remember { mutableStateOf(existing?.remoteModelName ?: "") }
    var apiKey by remember { mutableStateOf(existing?.apiKey ?: "") }
    var contextSize by remember { mutableStateOf((existing?.contextSize ?: 8192).toString()) }
    var gpuLayers by remember { mutableStateOf(existing?.gpuLayers ?: "Auto") }
    var temperature by remember { mutableStateOf((existing?.temperature ?: 0.8).toString()) }
    var topK by remember { mutableStateOf((existing?.topK ?: 40).toString()) }
    var topP by remember { mutableStateOf((existing?.topP ?: 0.95).toString()) }
    var historyTurns by remember { mutableStateOf((existing?.historyTurns ?: 12).toString()) }
    var caps by remember { mutableStateOf(existing?.capabilities ?: ModelCapabilities()) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }

    LaunchedEffect(existing?.id) {
        existing?.let {
            name = it.name; source = it.source; localPath = it.localPath ?: ""
            baseUrl = it.baseUrl ?: ""; remoteModelName = it.remoteModelName ?: ""
            apiKey = it.apiKey ?: ""; contextSize = it.contextSize.toString()
            gpuLayers = it.gpuLayers; temperature = it.temperature.toString()
            topK = it.topK.toString(); topP = it.topP.toString()
            historyTurns = it.historyTurns.toString(); caps = it.capabilities
        }
    }

    fun buildModel(): AiModel = AiModel(
        id = modelId ?: 0,
        name = name.trim(),
        source = source,
        localPath = localPath.trim().ifBlank { null },
        baseUrl = baseUrl.trim().ifBlank { null },
        remoteModelName = remoteModelName.trim().ifBlank { null },
        apiKey = apiKey.trim().ifBlank { null },
        contextSize = contextSize.toIntOrNull()?.coerceIn(512, 32768) ?: 8192,
        gpuLayers = gpuLayers,
        temperature = temperature.toDoubleOrNull()?.coerceIn(0.0, 2.0) ?: 0.8,
        topK = topK.toIntOrNull()?.coerceIn(1, 100) ?: 40,
        topP = topP.toDoubleOrNull()?.coerceIn(0.0, 1.0) ?: 0.95,
        historyTurns = historyTurns.toIntOrNull()?.coerceIn(0, 50) ?: 12,
        capabilities = caps,
    )

    // SAF picker: the picked content:// URI is COPIED into app storage and
    // replaced by the real filesystem path the native engine can open.
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importModelFromUri(uri) { path -> if (path != null) localPath = path }
        }
    }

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
            IconButton(onClick = onDone) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("common.back"))
            }
            Text(
                text = if (modelId == null) t("modelEditor.addTitle") else t("modelEditor.editTitle"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    val model = buildModel()
                    if (model.name.isBlank()) {
                        vm.notify(com.personalai.app.domain.L10n.t("modelEditor.nameRequired"))
                        return@IconButton
                    }
                    vm.saveModel(model) { result ->
                        if (result is AppResult.Ok) onDone()
                    }
                },
            ) {
                Icon(Icons.Rounded.Check, contentDescription = t("common.save"), tint = spec.gold)
            }
        }

        SectionHeader(t("modelEditor.sourceSection"))
        Column(Modifier.padding(horizontal = 16.dp)) {
            listOf(
                ModelSource.LOCAL to t("modelEditor.source.local"),
                ModelSource.OPENAI_COMPATIBLE to t("modelEditor.source.openaiCompatible"),
                ModelSource.ANTHROPIC to t("modelEditor.source.anthropic"),
                ModelSource.GEMINI to t("modelEditor.source.gemini"),
                ModelSource.OTHER_API to t("modelEditor.source.other"),
            ).forEach { (option, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RadioButton(selected = source == option, onClick = { source = option })
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(t("modelEditor.name")) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (source == ModelSource.LOCAL) {
                OutlinedTextField(
                    value = localPath,
                    onValueChange = { localPath = it },
                    label = { Text(t("modelEditor.path")) },
                    supportingText = {
                        Text(
                            if (localPath.startsWith("content://")) {
                                t("modelEditor.pathPickerUri")
                            } else {
                                t("modelEditor.pathNote")
                            }
                        )
                    },
                    isError = localPath.startsWith("content://"),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        IconButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = t("modelEditor.browse"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (localPath.startsWith("/storage/") || localPath.startsWith("/sdcard/")) {
                    androidx.compose.material3.TextButton(onClick = {
                        // API 30+: open the All-files-access page for this app.
                        val intent = android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            android.net.Uri.parse("package:${context.packageName}"),
                        )
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                runCatching {
                                    context.startActivity(
                                        android.content.Intent(
                                            android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                                        )
                                    )
                                }
                            }
                        vm.notify(com.personalai.app.domain.L10n.t("modelEditor.allFilesHint"))
                    }) {
                        Icon(Icons.Rounded.FolderOpen, null, Modifier.height(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t("modelEditor.grantStorage"))
                    }
                }
            } else {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = {
                        Text(
                            when (source) {
                                ModelSource.ANTHROPIC -> t("modelEditor.baseUrlAnthropic")
                                ModelSource.GEMINI -> t("modelEditor.baseUrlGemini")
                                else -> t("modelEditor.baseUrlGeneric")
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = remoteModelName,
                    onValueChange = { remoteModelName = it },
                    label = { Text(t("modelEditor.remoteModelName")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(t("modelEditor.apiKey")) },
                    supportingText = {
                        Text(t("modelEditor.apiKeyNote"))
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = contextSize,
                    onValueChange = { contextSize = it.filter(Char::isDigit).take(5) },
                    label = { Text(t("modelEditor.contextSize")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = historyTurns,
                    onValueChange = { historyTurns = it.filter(Char::isDigit).take(2) },
                    label = { Text(t("modelEditor.historyTurns")) },
                    supportingText = { Text(t("modelEditor.historyTurnsHint")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        t("modelEditor.gpuLayer"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        listOf("Auto", "GPU", "CPU").forEach { option ->
                            RadioButton(
                                selected = gpuLayers == option,
                                onClick = { gpuLayers = option },
                                modifier = Modifier.height(36.dp),
                            )
                            Text(option, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = temperature,
                    onValueChange = { temperature = it },
                    label = { Text(t("modelEditor.temp")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = topK,
                    onValueChange = { topK = it.filter(Char::isDigit).take(3) },
                    label = { Text(t("modelEditor.topK")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = topP,
                    onValueChange = { topP = it },
                    label = { Text(t("modelEditor.topP")) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            SectionHeader(t("modelEditor.capabilities"))
            Text(
                t("modelEditor.capabilitiesNote"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CapabilitySwitch(t("modelEditor.cap.vision"), caps.visionInput) {
                caps = caps.copy(visionInput = it)
            }
            CapabilitySwitch(t("modelEditor.cap.imageGeneration"), caps.imageGeneration) {
                caps = caps.copy(imageGeneration = it)
            }
            CapabilitySwitch(t("modelEditor.cap.speechInput"), caps.speechInput) {
                caps = caps.copy(speechInput = it)
            }
            CapabilitySwitch(t("modelEditor.cap.speechOutput"), caps.speechOutput) {
                caps = caps.copy(speechOutput = it)
            }
            CapabilitySwitch(t("modelEditor.cap.fileUpload"), caps.fileUpload) {
                caps = caps.copy(fileUpload = it)
            }
            CapabilitySwitch(t("modelEditor.cap.webAccess"), caps.webAccess) {
                caps = caps.copy(webAccess = it)
            }
            CapabilitySwitch(t("modelEditor.cap.tools"), caps.tools) {
                caps = caps.copy(tools = it)
            }

            Button(
                onClick = {
                    testing = true
                    testStatus = null
                    val model = buildModel()
                    if (model.name.isBlank()) {
                        vm.notify(com.personalai.app.domain.L10n.t("modelEditor.nameRequired"))
                        testing = false
                        return@Button
                    }
                    vm.testModel(model) { result ->
                        testing = false
                        testOk = result is AppResult.Ok
                        // Runs later (async) — outside composable context, so
                        // resolve via the synced non-composable resolver.
                        val L = com.personalai.app.domain.L10n
                        testStatus = when (result) {
                            is AppResult.Ok ->
                                if (model.source == ModelSource.LOCAL) {
                                    L.t("modelEditor.ready") + (vm.activeBackend()?.let { " · $it" } ?: "")
                                } else {
                                    L.t("modelEditor.configValid")
                                }
                            is AppResult.Err -> (result as AppResult.Err).error.userMessage
                        }
                    }
                },
                enabled = !testing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                if (testing) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.height(20.dp).width(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(t("modelEditor.testModel"))
                }
            }
            testStatus?.let { status ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (testOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (testOk) androidx.compose.ui.graphics.Color(0xFF66BB6A)
                        else MaterialTheme.colorScheme.error,
                        modifier = Modifier.height(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(status, style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun CapabilitySwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
