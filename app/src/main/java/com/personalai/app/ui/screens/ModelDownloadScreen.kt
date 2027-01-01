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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import com.personalai.app.engine.ModelCatalog
import com.personalai.app.ui.AppViewModel
import com.personalai.app.ui.components.GlassCard
import com.personalai.app.ui.components.SectionHeader
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.R

/** Get a real model — the built-in downloader (resume + progress) for
 *  verified Hugging Face `.litertlm` files, plus file import. This is the
 *  screen that turns the demo app into a real on-device AI app. */
@Composable
fun ModelDownloadScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val downloads by vm.downloads.collectAsState()
    val importProgress by vm.importProgress.collectAsState()
    val models by vm.models.collectAsState()
    val spec = LocalThemeSpec.current

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importModelFromUri(uri) { }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
    ) {
        item {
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
                    text = stringResource(R.string.models_get_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = stringResource(R.string.models_get_intro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }

        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = importProgress == null,
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (importProgress != null) stringResource(R.string.models_importing, importProgress ?: 0)
                        else stringResource(R.string.models_import_file)
                    )
                }
            }
        }

        item { SectionHeader(stringResource(R.string.models_starter_section), icon = Icons.Rounded.CloudDownload) }

        items(ModelCatalog.MODELS, key = { it.id }) { model ->
            CatalogEntry(model, models, downloads, vm)
        }

        item { SectionHeader(stringResource(R.string.models_gguf_section), icon = Icons.Rounded.Memory) }
        item {
            Text(
                text = stringResource(R.string.models_gguf_section_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        items(ModelCatalog.GGUF_MODELS, key = { it.id }) { model ->
            CatalogEntry(model, models, downloads, vm)
        }
    }
}

/** One catalog card wired to the ViewModel's download state. */
@Composable
private fun CatalogEntry(
    model: com.personalai.app.engine.CatalogModel,
    models: List<com.personalai.app.domain.AiModel>,
    downloads: Map<String, com.personalai.app.ui.AppViewModel.DownloadUi>,
    vm: AppViewModel,
) {
    val state = downloads[model.id]
    val registered = models.any { it.localPath?.endsWith(model.file) == true }
    val downloaded = vm.isCatalogDownloaded(model) || state?.percent == 100
    CatalogRow(
        model = model,
        statePercent = state?.percent ?: 0,
        error = state?.error,
        downloaded = downloaded,
        registered = registered,
        onPause = { vm.cancelDownload(model.id) },
        onDownload = { vm.startDownload(model) },
    )
}

@Composable
private fun CatalogRow(
    model: com.personalai.app.engine.CatalogModel,
    statePercent: Int,
    error: String?,
    downloaded: Boolean,
    registered: Boolean,
    onPause: () -> Unit,
    onDownload: () -> Unit,
) {
    val spec = LocalThemeSpec.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = model.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = ModelCatalog.formatSize(model.sizeBytes) + " · " +
                            stringResource(
                                if (model.format == com.personalai.app.domain.ModelFormat.GGUF) {
                                    R.string.model_format_gguf
                                } else {
                                    R.string.model_format_litert
                                }
                            ) + " · ctx ${model.contextSize} · t=${model.temperature} · " +
                            model.blurb,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (model.note.isNotBlank()) {
                        Text(
                            text = model.note,
                            style = MaterialTheme.typography.labelSmall,
                            color = spec.gold.copy(alpha = 0.85f),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                when {
                    downloaded -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = androidx.compose.ui.graphics.Color(0xFF66BB6A),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            " Ready",
                            style = MaterialTheme.typography.labelMedium,
                            color = androidx.compose.ui.graphics.Color(0xFF66BB6A),
                        )
                    }
                    statePercent in 1..99 -> IconButton(onClick = onPause) {
                        Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.models_pause))
                    }
                    else -> Button(onClick = onDownload) {
                        Text(stringResource(R.string.models_download_action))
                    }
                }
            }

            if (!downloaded && statePercent > 0) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { statePercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = spec.gold,
                )
                Text(
                    text = "$statePercent%" + (error?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (error != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else if (error != null) {
                Spacer(Modifier.height(6.dp))
                Text(error, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onDownload) { Text(stringResource(R.string.models_resume)) }
            }

            if (registered) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Registered in Model Manager — link it to a persona from any AI Profile.",
                    style = MaterialTheme.typography.labelSmall,
                    color = spec.gold.copy(alpha = 0.85f),
                )
            }
        }
    }
}
