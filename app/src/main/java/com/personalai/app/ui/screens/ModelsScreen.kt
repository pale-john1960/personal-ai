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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personalai.app.domain.AiModel
import com.personalai.app.domain.ModelSource
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.EmptyState
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.StatusDot
import com.personalai.app.ui.theme.LocalThemeSpec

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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Model Manager",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDownloadModel) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = "Download a model", tint = spec.gold)
            }
            IconButton(onClick = onAddModel) {
                Icon(Icons.Rounded.Add, contentDescription = "Add model manually", tint = spec.gold)
            }
        }

        Text(
            text = "Models are supplied by you and governed by their own licenses — " +
                "check the model's license before importing. Never bundled with this app.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )

        if (models.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Memory,
                title = "No models yet",
                subtitle = "Download a real on-device model (works fully offline) or " +
                    "add an API provider — or keep chatting with the demo engine.",
            )
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDownloadModel, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CloudDownload, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Download a starter model")
                }
                OutlinedButton(onClick = onAddModel, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add a model or API manually")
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
                            Text("Also delete the model file from storage")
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
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            },
        )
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
                    Text(
                        text = model.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = sourceLabel(model.source) + " · context ${model.contextSize}" +
                            " · ${model.gpuLayers}" +
                            " · t=${model.temperature} k=${model.topK} p=${model.topP}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (loaded) StatusDot("Loaded")
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (model.source == ModelSource.LOCAL) {
                    if (loaded) {
                        TextButton(onClick = onUnload) { Text("Unload") }
                    } else {
                        TextButton(onClick = onLoad) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.height(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Load")
                        }
                    }
                }
                TextButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, null, Modifier.height(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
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

private fun sourceLabel(source: ModelSource): String = when (source) {
    ModelSource.LOCAL -> "Local"
    ModelSource.OPENAI_COMPATIBLE -> "OpenAI-compatible"
    ModelSource.ANTHROPIC -> "Anthropic"
    ModelSource.GEMINI -> "Gemini"
    ModelSource.OTHER_API -> "Other API"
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
