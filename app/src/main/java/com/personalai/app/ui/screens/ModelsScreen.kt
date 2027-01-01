package com.personalai.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.ModelFormat
import com.personalai.app.domain.ModelSource
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.EmptyState
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.StatusDot
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.R

/** Model Manager — every configured brain: local files, API providers.
 *  Load/Unload on-device models, edit configs, delete (blocked while a
 *  persona still links to it). */
@Composable
fun ModelsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onAddModel: () -> Unit,
    onEditModel: (Long) -> Unit,
    onDownloadModel: () -> Unit,
) {
    val models by vm.models.collectAsState()
    val spec = LocalThemeSpec.current
    var loadedName by remember { mutableStateOf(vm.loadedModelName()) }
    var deleteTarget by remember { mutableStateOf<AiModel?>(null) }
    var deleteFileToo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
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
                text = stringResource(R.string.models_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDownloadModel) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = stringResource(R.string.models_download), tint = spec.gold)
            }
            IconButton(onClick = onAddModel) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.models_add_manual), tint = spec.gold)
            }
        }

        Text(
            text = "Models are supplied by you and governed by their own licenses — " +
                "check the model's license before importing. Never bundled with this app.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )

        // The built-in demo brain is always present: no file, no setup.
        DemoEngineCard()

        if (models.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Memory,
                title = stringResource(R.string.models_empty),
                subtitle = "Download a real on-device model (works fully offline) or " +
                    "add an API provider — or keep chatting with the demo engine.",
            )
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDownloadModel, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CloudDownload, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.models_download_starter))
                }
                OutlinedButton(onClick = onAddModel, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.models_add_manual_hint))
                }
            }
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(models, key = { it.id }) { model ->
                    val isLoaded = loadedName == model.name
                    ModelRow(
                        model = model,
                        loaded = isLoaded,
                        onLoad = {
                            vm.testModel(model) { result ->
                                if (result is com.personalai.app.domain.AppResult.Ok) {
                                    loadedName = vm.loadedModelName() ?: model.name
                                }
                            }
                        },
                        onUnload = {
                            vm.unloadModels()
                            loadedName = null
                        },
                        onEdit = { onEditModel(model.id) },
                        onDelete = { deleteTarget = model },
                    )
                }
            }
        }
    }

    deleteTarget?.let { model ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${model.name}?") },
            text = {
                Column {
                    Text("The model config is removed from Model Manager.")
                    if (model.localPath != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = deleteFileToo,
                                onCheckedChange = { deleteFileToo = it },
                            )
                            Text(stringResource(R.string.models_delete_file_too))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteModel(model, deleteFileToo)
                    if (loadedName == model.name) loadedName = null
                    deleteFileToo = false
                    deleteTarget = null
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** The always-available demo brain: a visible entry point for the engine
 *  that answers without any model file. */
@Composable
private fun DemoEngineCard() {
    val spec = LocalThemeSpec.current
    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = spec.gold,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.engine_demo),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.models_demo_card_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ModelRow(
    model: AiModel,
    loaded: Boolean,
    onLoad: () -> Unit,
    onUnload: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val spec = LocalThemeSpec.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (model.source == ModelSource.LOCAL) Icons.Rounded.Memory
                    else Icons.Rounded.Cloud,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = model.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (model.source == ModelSource.LOCAL) {
                            Spacer(Modifier.width(6.dp))
                            FormatBadge(model.format)
                        }
                    }
                    Text(
                        text = modelSubtitle(model),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (loaded) StatusDot(stringResource(R.string.models_loaded))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (model.source == ModelSource.LOCAL) {
                    if (loaded) {
                        TextButton(onClick = onUnload) { Text(stringResource(R.string.models_unload)) }
                    } else {
                        TextButton(onClick = onLoad) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.height(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.models_load))
                        }
                    }
                }
                TextButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, null, Modifier.height(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.explore_edit))
                }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.weight(1f))
                Text(
                    text = capabilitySummary(model),
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.gold.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun sourceLabel(source: ModelSource): String = when (source) {
    ModelSource.LOCAL -> stringResource(R.string.models_source_local)
    ModelSource.OPENAI_COMPATIBLE -> stringResource(R.string.models_source_openai)
    ModelSource.ANTHROPIC -> stringResource(R.string.models_source_anthropic)
    ModelSource.GEMINI -> stringResource(R.string.models_source_gemini)
    ModelSource.OTHER_API -> "Other API"
}

/** One-line technical summary under the model name. */
@Composable
private fun modelSubtitle(model: AiModel): String {
    val parts = mutableListOf<String>()
    parts += sourceLabel(model.source)
    if (model.source == ModelSource.LOCAL) {
        parts += if (model.format == ModelFormat.GGUF) "llama.cpp · CPU" else model.gpuLayers
    }
    parts += "context ${model.contextSize}"
    parts += "t=${model.temperature} k=${model.topK} p=${model.topP}"
    return parts.joinToString(" · ")
}

/** Which engine runs a local model: the container format, as a small chip. */
@Composable
private fun FormatBadge(format: ModelFormat) {
    val spec = LocalThemeSpec.current
    val label = when (format) {
        ModelFormat.GGUF -> stringResource(R.string.model_format_gguf)
        ModelFormat.LITERT -> stringResource(R.string.model_format_litert)
    }
    val tint = if (format == ModelFormat.GGUF) spec.gold else MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .border(BorderStroke(1.dp, tint.copy(alpha = 0.7f)), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
        )
    }
}

private fun capabilitySummary(model: AiModel): String {
    val caps = model.capabilities
    val parts = mutableListOf<String>()
    if (caps.visionInput) parts += "vision"
    if (caps.imageGeneration) parts += "img-gen"
    if (caps.speechInput) parts += "speech-in"
    if (caps.speechOutput) parts += "speech-out"
    if (caps.fileUpload) parts += "files"
    if (caps.webAccess) parts += "web"
    if (caps.tools) parts += "tools"
    return if (parts.isEmpty()) "text only" else parts.joinToString(" · ")
}
