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
import com.personalai.app.ui.i18n.t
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = t("common.back"))
            }
            Text(
                text = t("models.title"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDownloadModel) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = t("models.downloadModel"), tint = spec.gold)
            }
            IconButton(onClick = onAddModel) {
                Icon(Icons.Rounded.Add, contentDescription = t("models.addModel"), tint = spec.gold)
            }
        }

        Text(
            text = t("models.licenseNote"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )

        if (models.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.Memory,
                title = t("models.empty"),
                subtitle = t("models.emptySubtitle"),
            )
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDownloadModel, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CloudDownload, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("models.downloadStarter"))
                }
                OutlinedButton(onClick = onAddModel, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t("models.addManually"))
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
            title = { Text(t("models.deleteTitle", model.name)) },
            text = {
                Column {
                    Text(t("models.deleteConfigText"))
                    if (model.localPath != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = deleteFileToo,
                                onCheckedChange = { deleteFileToo = it },
                            )
                            Text(t("models.deleteFileToo"))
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
                }) { Text(t("common.delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(t("common.cancel")) }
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
                if (loaded) StatusDot(t("models.loaded"))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (model.source == ModelSource.LOCAL) {
                    if (loaded) {
                        TextButton(onClick = onUnload) { Text(t("models.unload")) }
                    } else {
                        TextButton(onClick = onLoad) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.height(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t("models.load"))
                        }
                    }
                }
                TextButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, null, Modifier.height(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(t("common.edit"))
                }
                TextButton(onClick = onDelete) { Text(t("common.delete"), color = MaterialTheme.colorScheme.error) }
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
    ModelSource.LOCAL -> com.personalai.app.domain.L10n.t("models.source.local")
    ModelSource.OPENAI_COMPATIBLE -> com.personalai.app.domain.L10n.t("models.source.openaiCompatible")
    ModelSource.ANTHROPIC -> com.personalai.app.domain.L10n.t("models.source.anthropic")
    ModelSource.GEMINI -> com.personalai.app.domain.L10n.t("models.source.gemini")
    ModelSource.OTHER_API -> com.personalai.app.domain.L10n.t("models.source.otherApi")
}

private fun capabilitySummary(model: AiModel): String {
    val L = com.personalai.app.domain.L10n
    val caps = model.capabilities
    val parts = mutableListOf<String>()
    if (caps.visionInput) parts += L.t("models.cap.vision")
    if (caps.imageGeneration) parts += L.t("models.cap.imageGeneration")
    if (caps.speechInput) parts += L.t("models.cap.speechInput")
    if (caps.speechOutput) parts += L.t("models.cap.speechOutput")
    if (caps.fileUpload) parts += L.t("models.cap.fileUpload")
    if (caps.webAccess) parts += L.t("models.cap.webAccess")
    if (caps.tools) parts += L.t("models.cap.tools")
    return if (parts.isEmpty()) L.t("models.cap.textOnly") else parts.joinToString(" · ")
}
